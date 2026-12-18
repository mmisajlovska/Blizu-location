package com.example.mpip_locationteam.domain.model

enum class UserRole {
    ELDERLY,
    CARETAKER;

    companion object {
        fun fromString(value: String?): UserRole? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

enum class LinkStatus {
    ACTIVE,
    REVOKED;

    companion object {
        fun fromString(value: String?): LinkStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}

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

data class PairInvite(
    val code: String = "",
    val elderlyUid: String = "",
    val elderlyName: String = "",
    val expiresAtMillis: Long = 0L,
    val used: Boolean = false,
)

data class CareLink(
    val linkId: String = "",
    val elderlyUid: String = "",
    val caretakerUid: String = "",
    val elderlyName: String = "",
    val caretakerName: String = "",
    val relationshipLabel: String? = null,
    val status: LinkStatus = LinkStatus.ACTIVE,
    val createdAtMillis: Long = 0L,
)
