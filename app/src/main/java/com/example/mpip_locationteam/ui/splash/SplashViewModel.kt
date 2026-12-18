package com.example.mpip_locationteam.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.user.UserRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface SplashDestination {
    data object ToLogin : SplashDestination
    data object ToOnboarding : SplashDestination
    data object ToMain : SplashDestination
}

class SplashViewModel(
    private val authRepository: AuthRepository = AppDependencies.authRepository,
    private val userRepository: UserRepository = AppDependencies.userRepository,
) : ViewModel() {

    private val _events = Channel<SplashDestination>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        checkSession()
    }

    private fun checkSession() {
        viewModelScope.launch {
            val user = authRepository.currentUser()
            if (user == null) {
                _events.send(SplashDestination.ToLogin)
                return@launch
            }
            val profile = userRepository.getUser(user.uid).getOrNull()
            if (profile == null || !profile.onboardingCompleted) {
                _events.send(SplashDestination.ToOnboarding)
            } else {
                _events.send(SplashDestination.ToMain)
            }
        }
    }
}
