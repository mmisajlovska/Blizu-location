package com.example.mpip_locationteam.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.link.CareLinkRepository
import com.example.mpip_locationteam.data.user.UserRepository
import com.example.mpip_locationteam.domain.model.CareLink
import com.example.mpip_locationteam.domain.model.PairInvite
import com.example.mpip_locationteam.domain.model.UserProfile
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: UserProfile? = null,
    val activeLinks: List<CareLink> = emptyList(),
    val activeInvite: PairInvite? = null,
    val inviteCodeInput: String = "",
    val isLoading: Boolean = true,
    val isActionLoading: Boolean = false,
)

sealed interface ProfileEvent {
    data class ShowMessage(val message: String) : ProfileEvent
    data object SignedOut : ProfileEvent
}

class ProfileViewModel(
    private val authRepository: AuthRepository = AppDependencies.authRepository,
    private val userRepository: UserRepository = AppDependencies.userRepository,
    private val careLinkRepository: CareLinkRepository = AppDependencies.careLinkRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        val uid = authRepository.currentUser()?.uid ?: run {
            _uiState.update { it.copy(isLoading = false) }
            return
        }
        viewModelScope.launch {
            val profile = userRepository.getUser(uid).getOrNull()
            _uiState.update { it.copy(profile = profile, isLoading = false) }
            val role = profile?.role ?: return@launch
            careLinkRepository.observeActiveLinks(uid, role).collect { links ->
                _uiState.update { it.copy(activeLinks = links) }
            }
        }
    }

    fun onInviteCodeInputChange(value: String) {
        _uiState.update { it.copy(inviteCodeInput = value.uppercase().take(6)) }
    }

    fun generateInviteCode() {
        val profile = _uiState.value.profile ?: return
        if (_uiState.value.isActionLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            careLinkRepository.generateInviteCode(
                elderlyUid = profile.uid,
                elderlyName = profile.preferredName ?: profile.displayName,
            ).fold(
                onSuccess = { invite ->
                    _uiState.update { it.copy(isActionLoading = false, activeInvite = invite) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(ProfileEvent.ShowMessage(err.localizedMessage ?: "Failed to generate code."))
                },
            )
        }
    }

    fun redeemInviteCode() {
        val profile = _uiState.value.profile ?: return
        val code = _uiState.value.inviteCodeInput.trim()
        if (_uiState.value.isActionLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            careLinkRepository.redeemInviteCode(
                code = code,
                caretakerUid = profile.uid,
                caretakerName = profile.displayName,
                relationshipLabel = profile.relationshipLabel,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isActionLoading = false, inviteCodeInput = "") }
                    _events.send(ProfileEvent.ShowMessage("Account linked successfully."))
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(ProfileEvent.ShowMessage(err.localizedMessage ?: "Failed to link account."))
                },
            )
        }
    }

    fun revokeLink(linkId: String) {
        if (_uiState.value.isActionLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            careLinkRepository.revokeLink(linkId).fold(
                onSuccess = {
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(ProfileEvent.ShowMessage("Link removed."))
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(ProfileEvent.ShowMessage(err.localizedMessage ?: "Failed to remove link."))
                },
            )
        }
    }

    fun signOut() {
        authRepository.signOut()
        viewModelScope.launch {
            _events.send(ProfileEvent.SignedOut)
        }
    }
}
