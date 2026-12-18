package com.example.mpip_locationteam.data

import com.example.mpip_locationteam.data.auth.AuthRepository
import com.example.mpip_locationteam.data.auth.AuthUser
import com.example.mpip_locationteam.data.auth.FirebaseAuthRepository
import com.example.mpip_locationteam.data.link.CareLinkRepository
import com.example.mpip_locationteam.data.link.FirebaseCareLinkRepository
import com.example.mpip_locationteam.data.user.FirebaseUserRepository
import com.example.mpip_locationteam.data.user.UserRepository
import com.example.mpip_locationteam.domain.model.CareLink
import com.example.mpip_locationteam.domain.model.PairInvite
import com.example.mpip_locationteam.domain.model.UserProfile
import com.example.mpip_locationteam.domain.model.UserRole
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

object AppDependencies {
    private val isFirebaseInitialized: Boolean
        get() = runCatching { FirebaseApp.getInstance() }.isSuccess

    val authRepository: AuthRepository by lazy {
        if (isFirebaseInitialized) FirebaseAuthRepository() else UnconfiguredAuthRepository()
    }

    val userRepository: UserRepository by lazy {
        if (isFirebaseInitialized) FirebaseUserRepository() else UnconfiguredUserRepository()
    }

    val careLinkRepository: CareLinkRepository by lazy {
        if (isFirebaseInitialized) FirebaseCareLinkRepository() else UnconfiguredCareLinkRepository()
    }
}

private class UnconfiguredAuthRepository : AuthRepository {
    private fun notConfigured(): Nothing =
        error("Firebase is not configured. Add app/google-services.json.")

    override fun currentUser(): AuthUser? = null
    override suspend fun signInWithEmail(email: String, password: String) = runCatching { notConfigured() }
    override suspend fun signUpWithEmail(email: String, password: String) = runCatching { notConfigured() }
    override suspend fun signInWithGoogleIdToken(idToken: String) = runCatching { notConfigured() }
    override fun signOut() {}
}

private class UnconfiguredUserRepository : UserRepository {
    private fun notConfigured(): Nothing =
        error("Firebase is not configured. Add app/google-services.json.")

    override suspend fun getUser(uid: String): Result<UserProfile?> = Result.success(null)
    override suspend fun upsertUserOnAuth(
        uid: String,
        email: String,
        displayName: String?,
        photoUrl: String?,
    ) = runCatching { notConfigured() }

    override suspend fun completeOnboarding(
        uid: String,
        role: UserRole,
        displayName: String,
        phoneNumber: String,
        relationshipLabel: String?,
        preferredName: String?,
    ) = runCatching { notConfigured() }
}

private class UnconfiguredCareLinkRepository : CareLinkRepository {
    private fun notConfigured(): Nothing =
        error("Firebase is not configured. Add app/google-services.json.")

    override suspend fun generateInviteCode(elderlyUid: String, elderlyName: String): Result<PairInvite> =
        runCatching { notConfigured() }

    override suspend fun redeemInviteCode(
        code: String,
        caretakerUid: String,
        caretakerName: String,
        relationshipLabel: String?,
    ): Result<CareLink> = runCatching { notConfigured() }

    override fun observeActiveLinks(uid: String, role: UserRole): Flow<List<CareLink>> = flowOf(emptyList())
    override suspend fun revokeLink(linkId: String): Result<Unit> = runCatching { notConfigured() }
}
