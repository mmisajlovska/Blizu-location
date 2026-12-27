package com.example.mpip_locationteam.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.auth.AuthUser
import com.example.mpip_locationteam.data.user.UserRepository
import com.example.mpip_locationteam.domain.validation.validateEmail
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isSignUpMode: Boolean = false,
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
)

sealed interface AuthNavEvent {
    data object ToOnboarding : AuthNavEvent
    data object ToMain : AuthNavEvent
}

class AuthViewModel(
    private val authRepository: AuthRepository = AppDependencies.authRepository,
    private val userRepository: UserRepository = AppDependencies.userRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthNavEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, generalError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, generalError = null) }
    }

    fun toggleMode() {
        _uiState.update {
            it.copy(
                isSignUpMode = !it.isSignUpMode,
                emailError = null,
                passwordError = null,
                generalError = null,
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submitEmailAuth() {
        val state = _uiState.value
        if (state.isLoading) return

        val email = state.email.trim()
        val password = state.password
        val emailErr = validateEmail(email)
        val passErr = if (password.length < 6) "Password must be at least 6 characters." else null

        if (emailErr != null || passErr != null) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            val result = if (state.isSignUpMode) {
                authRepository.signUpWithEmail(email, password)
            } else {
                authRepository.signInWithEmail(email, password)
            }
            result.fold(
                onSuccess = { authUser -> handlePostAuth(authUser) },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = err.localizedMessage ?: "Authentication failed.",
                        )
                    }
                },
            )
        }
    }

    fun onGoogleIdTokenReceived(idToken: String) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            authRepository.signInWithGoogleIdToken(idToken).fold(
                onSuccess = { authUser -> handlePostAuth(authUser) },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = err.localizedMessage ?: "Google Sign-In failed.",
                        )
                    }
                },
            )
        }
    }

    fun onGoogleSignInError(message: String) {
        _uiState.update { it.copy(isLoading = false, generalError = message) }
    }

    private suspend fun handlePostAuth(authUser: AuthUser) {
        userRepository.upsertUserOnAuth(
            uid = authUser.uid,
            email = authUser.email,
            displayName = authUser.displayName,
            photoUrl = authUser.photoUrl,
        ).fold(
            onSuccess = { profile ->
                _uiState.update { it.copy(isLoading = false) }
                if (profile.onboardingCompleted) {
                    _events.send(AuthNavEvent.ToMain)
                } else {
                    _events.send(AuthNavEvent.ToOnboarding)
                }
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        generalError = err.localizedMessage ?: "Failed to load user profile.",
                    )
                }
            },
        )
    }
}
