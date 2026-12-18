package com.example.mpip_locationteam.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String?,
    val photoUrl: String?,
)

interface AuthRepository {
    fun currentUser(): AuthUser?
    suspend fun signInWithEmail(email: String, password: String): Result<AuthUser>
    suspend fun signUpWithEmail(email: String, password: String): Result<AuthUser>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthUser>
    fun signOut()
}

class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) : AuthRepository {

    override fun currentUser(): AuthUser? = auth.currentUser?.let { user ->
        AuthUser(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName,
            photoUrl = user.photoUrl?.toString(),
        )
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> =
        runCatching {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: error("Authentication failed.")
            AuthUser(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = user.displayName,
                photoUrl = user.photoUrl?.toString(),
            )
        }

    override suspend fun signUpWithEmail(email: String, password: String): Result<AuthUser> =
        runCatching {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: error("Account creation failed.")
            AuthUser(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = user.displayName,
                photoUrl = user.photoUrl?.toString(),
            )
        }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthUser> =
        runCatching {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user ?: error("Google sign-in failed.")
            AuthUser(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = user.displayName,
                photoUrl = user.photoUrl?.toString(),
            )
        }

    override fun signOut() {
        auth.signOut()
    }
}
