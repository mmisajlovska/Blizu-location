package com.example.mpip_locationteam.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.user.UserRepository
import com.example.mpip_locationteam.domain.model.UserRole
import com.example.mpip_locationteam.domain.validation.validateMacedonianPhone
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val step: Int = 1,
    val selectedRole: UserRole? = null,
    val displayName: String = "",
    val phoneNumber: String = "",
    val relationshipLabel: String = "",
    val preferredName: String = "",
    val isLoading: Boolean = false,
    val nameError: String? = null,
    val phoneError: String? = null,
    val generalError: String? = null,
)

sealed interface OnboardingEvent {
    data object Completed : OnboardingEvent
}

class OnboardingViewModel(
    private val authRepository: AuthRepository = AppDependencies.authRepository,
    private val userRepository: UserRepository = AppDependencies.userRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _events = Channel<OnboardingEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        prefillFromUser()
    }

    private fun prefillFromUser() {
        val uid = authRepository.currentUser()?.uid ?: return
        viewModelScope.launch {
            val profile = userRepository.getUser(uid).getOrNull()
            if (profile != null && profile.displayName.isNotBlank()) {
                _uiState.update { it.copy(displayName = profile.displayName) }
            }
        }
    }

    fun selectRole(role: UserRole) {
        _uiState.update { it.copy(selectedRole = role, step = 2, generalError = null) }
    }

    fun goBackToRolePicker() {
        _uiState.update { it.copy(step = 1, generalError = null) }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update { it.copy(displayName = value, nameError = null) }
    }

    fun onPhoneNumberChange(value: String) {
        _uiState.update { it.copy(phoneNumber = value, phoneError = null) }
    }

    fun onRelationshipChange(value: String) {
        _uiState.update { it.copy(relationshipLabel = value) }
    }

    fun onPreferredNameChange(value: String) {
        _uiState.update { it.copy(preferredName = value) }
    }

    fun submit() {
        val state = _uiState.value
        val role = state.selectedRole ?: return
        if (state.isLoading) return

        val nameErr = if (state.displayName.isBlank()) "Display name is required." else null
        val phoneErr = validateMacedonianPhone(state.phoneNumber, required = true)

        if (nameErr != null || phoneErr != null) {
            _uiState.update { it.copy(nameError = nameErr, phoneError = phoneErr) }
            return
        }

        val uid = authRepository.currentUser()?.uid
        if (uid == null) {
            _uiState.update { it.copy(generalError = "Session expired. Please sign in again.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            userRepository.completeOnboarding(
                uid = uid,
                role = role,
                displayName = state.displayName,
                phoneNumber = state.phoneNumber,
                relationshipLabel = state.relationshipLabel,
                preferredName = state.preferredName,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(OnboardingEvent.Completed)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = err.localizedMessage ?: "Failed to save profile.",
                        )
                    }
                },
            )
        }
    }
}
