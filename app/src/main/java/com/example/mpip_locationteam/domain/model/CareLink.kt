package com.example.mpip_locationteam.domain.model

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
