package com.example.mpip_locationteam.ui.location

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.SafeZoneRepository
import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.link.CareLinkRepository
import com.example.mpip_locationteam.data.location.ElderlyLocationRepository
import com.example.mpip_locationteam.data.safezone.RemoteSafeZoneRepository
import com.example.mpip_locationteam.data.user.UserRepository
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.geo.distanceMetersBetween
import com.example.mpip_locationteam.domain.model.CareLink
import com.example.mpip_locationteam.domain.model.ElderlyLocation
import com.example.mpip_locationteam.domain.model.SafeZone
import com.example.mpip_locationteam.domain.model.UserRole
import com.example.mpip_locationteam.notifications.SafeZoneNotifier
import com.example.mpip_locationteam.service.SafeZoneMonitorService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ElderlyMonitorSummary(
    val elderlyUid: String,
    val elderlyName: String,
    val safeZone: SafeZone? = null,
    val location: ElderlyLocation? = null,
    val isOutsideZone: Boolean = false,
    val needsAttention: Boolean = false,
    val attentionReason: String? = null,
)

data class LocationUiState(
    val isLoading: Boolean = true,
    val role: UserRole? = null,
    val currentUserName: String = "",
    // Elderly state
    val caretakerNames: List<String> = emptyList(),
    // Caretaker state
    val linkedElderly: List<CareLink> = emptyList(),
    val elderlySummaries: Map<String, ElderlyMonitorSummary> = emptyMap(),
    val selectedElderlyUid: String? = null,
    val savedZone: SafeZone? = null,
    val draftCenter: LatLngPoint? = null,
    val draftRadiusMeters: Double = DEFAULT_RADIUS_METERS,
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
) {
    companion object {
        const val DEFAULT_RADIUS_METERS = 250.0
    }
}

class LocationViewModel(
    private val authRepository: AuthRepository = AppDependencies.authRepository,
    private val userRepository: UserRepository = AppDependencies.userRepository,
    private val careLinkRepository: CareLinkRepository = AppDependencies.careLinkRepository,
    private val remoteSafeZoneRepository: RemoteSafeZoneRepository = AppDependencies.remoteSafeZoneRepository,
    private val elderlyLocationRepository: ElderlyLocationRepository = AppDependencies.elderlyLocationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocationUiState())
    val uiState: StateFlow<LocationUiState> = _uiState.asStateFlow()

    private var elderlySyncJob: Job? = null
    private var elderlyLinksJob: Job? = null
    private var caretakerLinksJob: Job? = null
    private var caretakerMonitorsJob: Job? = null
    private var initialized = false
    private var appContext: Context? = null
    private val previousAlertStates = mutableMapOf<String, String?>()

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        SafeZoneRepository.initCache(context)

        val uid = authRepository.currentUser()?.uid ?: run {
            _uiState.update { it.copy(isLoading = false) }
            return
        }

        viewModelScope.launch {
            val profile = userRepository.getUser(uid).getOrNull()
            val role = profile?.role
            val name = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Caretaker"
            _uiState.update { it.copy(role = role, currentUserName = name, isLoading = false) }

            when (role) {
                UserRole.ELDERLY -> startElderlyFlow(uid)
                UserRole.CARETAKER -> startCaretakerFlow(uid)
                null -> Unit
            }
        }
    }

    private fun startElderlyFlow(elderlyUid: String) {
        SafeZoneRepository.loadFromCache(elderlyUid)

        elderlySyncJob?.cancel()
        elderlySyncJob = viewModelScope.launch {
            remoteSafeZoneRepository.getSafeZone(elderlyUid).onSuccess { remoteZone ->
                SafeZoneRepository.updateSafeZone(remoteZone, elderlyUid)
            }
            remoteSafeZoneRepository.observeSafeZone(elderlyUid)
                .catch { /* Keep cached zone if offline. */ }
                .collect { remoteZone ->
                    SafeZoneRepository.updateSafeZone(remoteZone, elderlyUid)
                }
        }

        elderlyLinksJob?.cancel()
        elderlyLinksJob = viewModelScope.launch {
            careLinkRepository.observeActiveLinks(elderlyUid, UserRole.ELDERLY)
                .catch { /* Ignore link errors while offline. */ }
                .collect { links ->
                    _uiState.update { state ->
                        state.copy(caretakerNames = links.map { it.caretakerName }.filter { it.isNotBlank() })
                    }
                }
        }
    }

    fun toggleLocationSharing(context: Context, enabled: Boolean) {
        if (enabled) {
            SafeZoneMonitorService.start(context)
        } else {
            SafeZoneMonitorService.stop(context)
            SafeZoneRepository.setSharingLocation(false)
            val uid = authRepository.currentUser()?.uid ?: return
            viewModelScope.launch {
                elderlyLocationRepository.setSharingOff(uid)
            }
        }
    }

    private fun startCaretakerFlow(caretakerUid: String) {
        caretakerLinksJob?.cancel()
        caretakerLinksJob = viewModelScope.launch {
            careLinkRepository.observeActiveLinks(caretakerUid, UserRole.CARETAKER)
                .collect { links ->
                    val currentSelected = _uiState.value.selectedElderlyUid
                    val nextSelected = links.firstOrNull { it.elderlyUid == currentSelected }?.elderlyUid
                        ?: links.firstOrNull()?.elderlyUid

                    _uiState.update {
                        it.copy(
                            linkedElderly = links,
                            selectedElderlyUid = nextSelected,
                        )
                    }

                    observeAllLinkedElderly(links)
                }
        }
    }

    private fun observeAllLinkedElderly(links: List<CareLink>) {
        caretakerMonitorsJob?.cancel()
        if (links.isEmpty()) {
            _uiState.update {
                it.copy(
                    elderlySummaries = emptyMap(),
                    savedZone = null,
                    draftCenter = null,
                    draftRadiusMeters = LocationUiState.DEFAULT_RADIUS_METERS,
                )
            }
            return
        }

        caretakerMonitorsJob = viewModelScope.launch {
            val perElderlyFlows = links.map { link ->
                combine(
                    remoteSafeZoneRepository.observeSafeZone(link.elderlyUid).catch { emit(null) },
                    elderlyLocationRepository.observeLocation(link.elderlyUid).catch { emit(null) },
                ) { zone, loc ->
                    val isSharing = loc?.isSharing == true
                    val point = loc?.location
                    val isOutside = if (zone != null && point != null && isSharing) {
                        distanceMetersBetween(point, zone.center) > zone.radiusMeters
                    } else {
                        false
                    }
                    val attentionReason = when {
                        !isSharing -> "Sharing off"
                        isOutside -> "Outside zone"
                        else -> null
                    }
                    ElderlyMonitorSummary(
                        elderlyUid = link.elderlyUid,
                        elderlyName = link.elderlyName.ifBlank { "Elderly" },
                        safeZone = zone,
                        location = loc,
                        isOutsideZone = isOutside,
                        needsAttention = attentionReason != null,
                        attentionReason = attentionReason,
                    )
                }
            }

            combine(perElderlyFlows) { summaries ->
                summaries.associateBy { it.elderlyUid }
            }.collect { summaryMap ->
                notifyCaretakerIfNeeded(summaryMap)

                val selectedUid = _uiState.value.selectedElderlyUid
                val selectedSummary = selectedUid?.let { summaryMap[it] }
                val remoteZone = selectedSummary?.safeZone
                val previousSaved = _uiState.value.savedZone

                _uiState.update { state ->
                    val zoneChangedRemotely = remoteZone != previousSaved
                    state.copy(
                        elderlySummaries = summaryMap,
                        savedZone = remoteZone,
                        draftCenter = if (zoneChangedRemotely) remoteZone?.center else state.draftCenter,
                        draftRadiusMeters = if (zoneChangedRemotely) {
                            remoteZone?.radiusMeters ?: LocationUiState.DEFAULT_RADIUS_METERS
                        } else {
                            state.draftRadiusMeters
                        },
                    )
                }
            }
        }
    }

    private fun notifyCaretakerIfNeeded(summaryMap: Map<String, ElderlyMonitorSummary>) {
        val ctx = appContext ?: return
        val notifier = SafeZoneNotifier(ctx)

        summaryMap.values.forEach { summary ->
            val currentReason = summary.attentionReason
            val prevReason = previousAlertStates[summary.elderlyUid]
            if (currentReason != null && currentReason != prevReason) {
                val (title, message) = when (currentReason) {
                    "Outside zone" -> "Outside Safe Zone: ${summary.elderlyName}" to
                        "${summary.elderlyName} has moved outside their safe zone."
                    else -> "Location Sharing Off: ${summary.elderlyName}" to
                        "${summary.elderlyName} turned off location sharing."
                }
                notifier.showCaretakerAlert(summary.elderlyUid, title, message)
            }
            previousAlertStates[summary.elderlyUid] = currentReason
        }
    }

    fun selectElderly(elderlyUid: String) {
        if (_uiState.value.selectedElderlyUid == elderlyUid) return
        val zone = _uiState.value.elderlySummaries[elderlyUid]?.safeZone
        _uiState.update {
            it.copy(
                selectedElderlyUid = elderlyUid,
                savedZone = zone,
                draftCenter = zone?.center,
                draftRadiusMeters = zone?.radiusMeters ?: LocationUiState.DEFAULT_RADIUS_METERS,
                statusMessage = null,
            )
        }
    }

    fun onMapTapped(point: LatLngPoint) {
        if (_uiState.value.role != UserRole.CARETAKER) return
        _uiState.update { it.copy(draftCenter = point, statusMessage = null) }
    }

    fun onRadiusChanged(meters: Double) {
        if (_uiState.value.role != UserRole.CARETAKER) return
        _uiState.update { it.copy(draftRadiusMeters = meters.coerceIn(50.0, 2000.0), statusMessage = null) }
    }

    fun saveSafeZone() {
        val state = _uiState.value
        val elderlyUid = state.selectedElderlyUid ?: return
        val center = state.draftCenter ?: return
        val caretakerUid = authRepository.currentUser()?.uid ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, statusMessage = null) }
            val zone = SafeZone(
                elderlyUid = elderlyUid,
                center = center,
                radiusMeters = state.draftRadiusMeters,
                updatedAtMillis = System.currentTimeMillis(),
                updatedByUid = caretakerUid,
                updatedByName = state.currentUserName,
            )
            remoteSafeZoneRepository.saveSafeZone(zone)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            savedZone = zone,
                            statusMessage = "Safe zone saved",
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            statusMessage = error.message ?: "Failed to save safe zone",
                        )
                    }
                }
        }
    }

    fun deleteSafeZone() {
        val elderlyUid = _uiState.value.selectedElderlyUid ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, statusMessage = null) }
            remoteSafeZoneRepository.deleteSafeZone(elderlyUid)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            savedZone = null,
                            draftCenter = null,
                            draftRadiusMeters = LocationUiState.DEFAULT_RADIUS_METERS,
                            statusMessage = "Safe zone deleted",
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            statusMessage = error.message ?: "Failed to delete safe zone",
                        )
                    }
                }
        }
    }
}
