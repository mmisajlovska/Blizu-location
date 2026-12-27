package com.example.mpip_locationteam.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.SafeZoneRepository
import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.link.CareLinkRepository
import com.example.mpip_locationteam.data.user.UserRepository
import com.example.mpip_locationteam.domain.model.CareLink
import com.example.mpip_locationteam.domain.model.PairInvite
import com.example.mpip_locationteam.domain.model.UserProfile
import com.example.mpip_locationteam.domain.model.UserRole
import com.example.mpip_locationteam.domain.validation.validateMacedonianPhone
import com.example.mpip_locationteam.service.SafeZoneMonitorService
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
    val isEmailPasswordUser: Boolean = false,
    val editDisplayName: String = "",
    val editPhoneNumber: String = "",
    val editPhoneError: String? = null,
    val editPreferredName: String = "",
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
            _uiState.update {
                it.copy(
                    profile = profile,
                    isEmailPasswordUser = authRepository.isEmailPasswordAccount(),
                    editDisplayName = profile?.displayName.orEmpty(),
                    editPhoneNumber = profile?.phoneNumber.orEmpty(),
                    editPreferredName = profile?.preferredName.orEmpty(),
                    isLoading = false,
                )
            }
            val role = profile?.role ?: return@launch
            careLinkRepository.observeActiveLinks(uid, role).collect { links ->
                _uiState.update { it.copy(activeLinks = links) }
            }
        }
    }

    fun onInviteCodeInputChange(value: String) {
        _uiState.update { it.copy(inviteCodeInput = value.uppercase().take(6)) }
    }

    fun onQrCodeScanned(rawValue: String) {
        val code = parseInviteCodeFromQr(rawValue)
        if (code == null) {
            showMessage("Invalid QR code. Please scan a valid Blizu invite code.")
            return
        }
        _uiState.update { it.copy(inviteCodeInput = code) }
        redeemInviteCode()
    }

    fun showMessage(message: String) {
        viewModelScope.launch { _events.send(ProfileEvent.ShowMessage(message)) }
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

    fun onEditDisplayNameChange(value: String) {
        _uiState.update { it.copy(editDisplayName = value) }
    }

    fun onEditPhoneNumberChange(value: String) {
        _uiState.update { it.copy(editPhoneNumber = value, editPhoneError = null) }
    }

    fun onEditPreferredNameChange(value: String) {
        _uiState.update { it.copy(editPreferredName = value) }
    }

    fun saveProfile() {
        val state = _uiState.value
        val profile = state.profile ?: return
        if (state.isActionLoading) return

        val name = state.editDisplayName.trim()
        val phone = state.editPhoneNumber.trim()
        val preferred = state.editPreferredName.trim()

        if (name.isBlank()) {
            viewModelScope.launch { _events.send(ProfileEvent.ShowMessage("Full name cannot be empty.")) }
            return
        }
        val phoneErr = validateMacedonianPhone(phone, required = false)
        if (phoneErr != null) {
            _uiState.update { it.copy(editPhoneError = phoneErr) }
            viewModelScope.launch { _events.send(ProfileEvent.ShowMessage(phoneErr)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            userRepository.updateProfile(
                uid = profile.uid,
                role = profile.role,
                displayName = name,
                phoneNumber = phone,
                preferredName = preferred.takeIf { it.isNotBlank() },
            ).fold(
                onSuccess = {
                    val updated = profile.copy(
                        displayName = name,
                        phoneNumber = phone,
                        preferredName = if (profile.role == UserRole.ELDERLY) {
                            preferred.takeIf { it.isNotBlank() }
                        } else {
                            profile.preferredName
                        },
                    )
                    _uiState.update { it.copy(isActionLoading = false, profile = updated) }
                    _events.send(ProfileEvent.ShowMessage("Profile updated."))
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(ProfileEvent.ShowMessage(err.localizedMessage ?: "Failed to update profile."))
                },
            )
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, confirmPassword: String) {
        if (_uiState.value.isActionLoading) return
        if (currentPassword.isBlank()) {
            viewModelScope.launch { _events.send(ProfileEvent.ShowMessage("Enter your current password.")) }
            return
        }
        if (newPassword.length < 6) {
            viewModelScope.launch { _events.send(ProfileEvent.ShowMessage("New password must be at least 6 characters.")) }
            return
        }
        if (newPassword != confirmPassword) {
            viewModelScope.launch { _events.send(ProfileEvent.ShowMessage("New passwords do not match.")) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            authRepository.changePassword(currentPassword, newPassword).fold(
                onSuccess = {
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(ProfileEvent.ShowMessage("Password updated."))
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(ProfileEvent.ShowMessage(err.localizedMessage ?: "Failed to change password."))
                },
            )
        }
    }

    fun signOut(context: Context) {
        SafeZoneMonitorService.stop(context)
        authRepository.signOut()
        viewModelScope.launch {
            _events.send(ProfileEvent.SignedOut)
        }
    }

    fun deleteAccount(context: Context) {
        val profile = _uiState.value.profile ?: return
        if (_uiState.value.isActionLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true) }
            SafeZoneMonitorService.stop(context)
            SafeZoneRepository.initCache(context)
            if (profile.role == UserRole.ELDERLY) {
                SafeZoneRepository.updateSafeZone(null, profile.uid)
            }

            userRepository.deleteUserData(profile.uid, profile.role).onFailure { err ->
                _uiState.update { it.copy(isActionLoading = false) }
                _events.send(ProfileEvent.ShowMessage(err.localizedMessage ?: "Failed to delete user data."))
                return@launch
            }

            authRepository.deleteAccount().fold(
                onSuccess = {
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(ProfileEvent.SignedOut)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isActionLoading = false) }
                    _events.send(
                        ProfileEvent.ShowMessage(
                            err.localizedMessage ?: "Failed to delete account. Please sign in again and retry."
                        )
                    )
                },
            )
        }
    }
}
