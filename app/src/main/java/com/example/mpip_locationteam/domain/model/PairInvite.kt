package com.example.mpip_locationteam.domain.model

data class PairInvite(
    val code: String = "",
    val elderlyUid: String = "",
    val elderlyName: String = "",
    val expiresAtMillis: Long = 0L,
    val used: Boolean = false,
)
