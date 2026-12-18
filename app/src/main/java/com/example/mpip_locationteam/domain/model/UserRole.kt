package com.example.mpip_locationteam.domain.model

enum class UserRole {
    ELDERLY,
    CARETAKER;

    companion object {
        fun fromString(value: String?): UserRole? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}
