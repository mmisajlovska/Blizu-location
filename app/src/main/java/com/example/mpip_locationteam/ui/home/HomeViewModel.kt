package com.example.mpip_locationteam.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.link.CareLinkRepository
import com.example.mpip_locationteam.data.user.UserRepository
import com.example.mpip_locationteam.domain.model.CareLink
import com.example.mpip_locationteam.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val profile: UserProfile? = null,
    val activeLinks: List<CareLink> = emptyList(),
    val isLoading: Boolean = true,
)

class HomeViewModel(
    private val authRepository: AuthRepository = AppDependencies.authRepository,
    private val userRepository: UserRepository = AppDependencies.userRepository,
    private val careLinkRepository: CareLinkRepository = AppDependencies.careLinkRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadHome()
    }

    private fun loadHome() {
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
}
