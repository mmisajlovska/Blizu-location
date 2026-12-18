package com.example.mpip_locationteam.domain.model

enum class LinkStatus {
    ACTIVE,
    REVOKED;

    companion object {
        fun fromString(value: String?): LinkStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}
