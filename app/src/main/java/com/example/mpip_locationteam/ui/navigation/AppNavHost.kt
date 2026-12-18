package com.example.mpip_locationteam.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.example.mpip_locationteam.ui.auth.LoginScreen
import com.example.mpip_locationteam.ui.onboarding.OnboardingScreen
import com.example.mpip_locationteam.ui.screens.HomeScreen
import com.example.mpip_locationteam.ui.screens.LocationScreen
import com.example.mpip_locationteam.ui.screens.ProfileScreen
import com.example.mpip_locationteam.ui.splash.SplashScreen

object NavGraphs {
    const val AUTH = "auth"
    const val ONBOARDING = "onboarding"
    const val MAIN = "main"
}

object NavRoutes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val ONBOARDING_FORM = "onboarding_form"
    const val HOME_SHELL = "home_shell"
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = NavGraphs.AUTH,
    ) {
        navigation(startDestination = NavRoutes.SPLASH, route = NavGraphs.AUTH) {
            composable(NavRoutes.SPLASH) {
                SplashScreen(
                    onNavigateToLogin = {
                        navController.navigate(NavRoutes.LOGIN) {
                            popUpTo(NavRoutes.SPLASH) { inclusive = true }
                        }
                    },
                    onNavigateToOnboarding = {
                        navController.navigate(NavGraphs.ONBOARDING) {
                            popUpTo(NavGraphs.AUTH) { inclusive = true }
                        }
                    },
                    onNavigateToMain = {
                        navController.navigate(NavGraphs.MAIN) {
                            popUpTo(NavGraphs.AUTH) { inclusive = true }
                        }
                    },
                )
            }
            composable(NavRoutes.LOGIN) {
                LoginScreen(
                    onNavigateToOnboarding = {
                        navController.navigate(NavGraphs.ONBOARDING) {
                            popUpTo(NavGraphs.AUTH) { inclusive = true }
                        }
                    },
                    onNavigateToMain = {
                        navController.navigate(NavGraphs.MAIN) {
                            popUpTo(NavGraphs.AUTH) { inclusive = true }
                        }
                    },
                )
            }
        }

        navigation(startDestination = NavRoutes.ONBOARDING_FORM, route = NavGraphs.ONBOARDING) {
            composable(NavRoutes.ONBOARDING_FORM) {
                OnboardingScreen(
                    onCompleted = {
                        navController.navigate(NavGraphs.MAIN) {
                            popUpTo(NavGraphs.ONBOARDING) { inclusive = true }
                        }
                    },
                )
            }
        }

        navigation(startDestination = NavRoutes.HOME_SHELL, route = NavGraphs.MAIN) {
            composable(NavRoutes.HOME_SHELL) {
                MainShellScreen(
                    onSignedOut = {
                        navController.navigate(NavRoutes.LOGIN) {
                            popUpTo(NavGraphs.MAIN) { inclusive = true }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun MainShellScreen(onSignedOut: () -> Unit) {
    var currentTab by rememberSaveable { mutableStateOf(AppTab.Home) }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            BlizuBottomBar(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (currentTab) {
            AppTab.Home -> HomeScreen(
                onGoToProfile = { currentTab = AppTab.Profile },
                modifier = contentModifier,
            )
            AppTab.Location -> LocationScreen(modifier = contentModifier)
            AppTab.Profile -> ProfileScreen(
                onSignedOut = onSignedOut,
                modifier = contentModifier,
            )
        }
    }
}
