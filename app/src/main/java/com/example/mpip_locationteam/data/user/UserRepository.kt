package com.example.mpip_locationteam.data.user

import com.example.mpip_locationteam.domain.model.UserProfile
import com.example.mpip_locationteam.domain.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

interface UserRepository {
    suspend fun getUser(uid: String): Result<UserProfile?>
    suspend fun upsertUserOnAuth(
        uid: String,
        email: String,
        displayName: String?,
        photoUrl: String?,
    ): Result<UserProfile>
    suspend fun completeOnboarding(
        uid: String,
        role: UserRole,
        displayName: String,
        phoneNumber: String,
        relationshipLabel: String?,
        preferredName: String?,
    ): Result<Unit>
}

class FirebaseUserRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : UserRepository {

    private val usersCollection get() = firestore.collection("users")

    override suspend fun getUser(uid: String): Result<UserProfile?> = runCatching {
        val snapshot = usersCollection.document(uid).get().await()
        if (!snapshot.exists()) return@runCatching null
        UserProfile(
            uid = snapshot.getString("uid") ?: uid,
            email = snapshot.getString("email").orEmpty(),
            displayName = snapshot.getString("displayName").orEmpty(),
            photoUrl = snapshot.getString("photoUrl"),
            role = UserRole.fromString(snapshot.getString("role")),
            phoneNumber = snapshot.getString("phoneNumber").orEmpty(),
            relationshipLabel = snapshot.getString("relationshipLabel"),
            preferredName = snapshot.getString("preferredName"),
            onboardingCompleted = snapshot.getBoolean("onboardingCompleted") ?: false,
            createdAtMillis = snapshot.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
        )
    }

    override suspend fun upsertUserOnAuth(
        uid: String,
        email: String,
        displayName: String?,
        photoUrl: String?,
    ): Result<UserProfile> = runCatching {
        val existing = getUser(uid).getOrNull()
        if (existing != null) {
            val updates = buildMap<String, Any?> {
                if (email.isNotBlank()) put("email", email)
                if (existing.displayName.isBlank() && !displayName.isNullOrBlank()) {
                    put("displayName", displayName)
                }
                if (existing.photoUrl.isNullOrBlank() && !photoUrl.isNullOrBlank()) {
                    put("photoUrl", photoUrl)
                }
            }
            if (updates.isNotEmpty()) {
                usersCollection.document(uid).set(updates, SetOptions.merge()).await()
            }
            return@runCatching getUser(uid).getOrThrow() ?: existing
        }

        val now = Timestamp.now()
        val data = hashMapOf(
            "uid" to uid,
            "email" to email,
            "displayName" to displayName.orEmpty(),
            "photoUrl" to photoUrl,
            "role" to null,
            "phoneNumber" to "",
            "relationshipLabel" to null,
            "preferredName" to null,
            "onboardingCompleted" to false,
            "createdAt" to now,
        )
        usersCollection.document(uid).set(data).await()
        UserProfile(
            uid = uid,
            email = email,
            displayName = displayName.orEmpty(),
            photoUrl = photoUrl,
            onboardingCompleted = false,
            createdAtMillis = now.toDate().time,
        )
    }

    override suspend fun completeOnboarding(
        uid: String,
        role: UserRole,
        displayName: String,
        phoneNumber: String,
        relationshipLabel: String?,
        preferredName: String?,
    ): Result<Unit> = runCatching {
        val updates = hashMapOf<String, Any?>(
            "role" to role.name,
            "displayName" to displayName.trim(),
            "phoneNumber" to phoneNumber.trim(),
            "relationshipLabel" to if (role == UserRole.CARETAKER) relationshipLabel?.takeIf { it.isNotBlank() } else null,
            "preferredName" to if (role == UserRole.ELDERLY) preferredName?.trim()?.takeIf { it.isNotBlank() } else null,
            "onboardingCompleted" to true,
        )
        usersCollection.document(uid).set(updates, SetOptions.merge()).await()
    }
}
