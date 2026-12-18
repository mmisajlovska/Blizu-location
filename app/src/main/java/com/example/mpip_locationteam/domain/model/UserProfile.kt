package com.example.mpip_locationteam.domain.model

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: UserRole? = null,
    val phoneNumber: String = "",
    val relationshipLabel: String? = null,
    val preferredName: String? = null,
    val onboardingCompleted: Boolean = false,
    val createdAtMillis: Long = 0L,
)
