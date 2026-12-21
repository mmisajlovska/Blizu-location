package com.example.mpip_locationteam.ui.auth

import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.auth.AuthUser
import com.example.mpip_locationteam.data.user.UserRepository
import com.example.mpip_locationteam.domain.model.UserProfile
import com.example.mpip_locationteam.domain.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `invalid email sets emailError`() {
        val vm = AuthViewModel(FakeAuthRepository(), FakeUserRepository(onboardingCompleted = false))
        vm.onEmailChange("not-an-email")
        vm.onPasswordChange("123456")
        vm.submitEmailAuth()
        assertNotNull(vm.uiState.value.emailError)
    }

    @Test
    fun `sign in with incomplete onboarding emits ToOnboarding`() = runTest {
        val vm = AuthViewModel(FakeAuthRepository(), FakeUserRepository(onboardingCompleted = false))
        vm.onEmailChange("elderly.test@example.com")
        vm.onPasswordChange("123456")
        vm.submitEmailAuth()
        advanceUntilIdle()
        assertEquals(AuthNavEvent.ToOnboarding, vm.events.first())
    }

    @Test
    fun `sign in with completed onboarding emits ToMain`() = runTest {
        val vm = AuthViewModel(FakeAuthRepository(), FakeUserRepository(onboardingCompleted = true))
        vm.onEmailChange("caretaker.test@example.com")
        vm.onPasswordChange("123456")
        vm.submitEmailAuth()
        advanceUntilIdle()
        assertEquals(AuthNavEvent.ToMain, vm.events.first())
    }

    private class FakeAuthRepository : AuthRepository {
        private val user = AuthUser("uid-1", "test@example.com", "Test", null)
        override fun currentUser(): AuthUser? = user
        override suspend fun signInWithEmail(email: String, password: String) = Result.success(user)
        override suspend fun signUpWithEmail(email: String, password: String) = Result.success(user)
        override suspend fun signInWithGoogleIdToken(idToken: String) = Result.success(user)
        override fun isEmailPasswordAccount(): Boolean = true
        override suspend fun changePassword(currentPassword: String, newPassword: String) = Result.success(Unit)
        override suspend fun deleteAccount() = Result.success(Unit)
        override fun signOut() {}
    }

    private class FakeUserRepository(private val onboardingCompleted: Boolean) : UserRepository {
        override suspend fun getUser(uid: String) = Result.success(
            UserProfile(uid = uid, onboardingCompleted = onboardingCompleted),
        )
        override suspend fun upsertUserOnAuth(
            uid: String,
            email: String,
            displayName: String?,
            photoUrl: String?,
        ) = Result.success(UserProfile(uid = uid, email = email, onboardingCompleted = onboardingCompleted))
        override suspend fun completeOnboarding(
            uid: String,
            role: UserRole,
            displayName: String,
            phoneNumber: String,
            relationshipLabel: String?,
            preferredName: String?,
        ) = Result.success(Unit)
        override suspend fun updateProfile(
            uid: String,
            role: UserRole?,
            displayName: String,
            phoneNumber: String,
            preferredName: String?,
        ) = Result.success(Unit)
        override suspend fun deleteUserData(uid: String, role: UserRole?) = Result.success(Unit)
    }
}
