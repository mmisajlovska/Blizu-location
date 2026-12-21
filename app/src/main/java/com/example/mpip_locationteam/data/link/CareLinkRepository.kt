package com.example.mpip_locationteam.data.link

import com.example.mpip_locationteam.domain.model.CareLink
import com.example.mpip_locationteam.domain.model.LinkStatus
import com.example.mpip_locationteam.domain.model.PairInvite
import com.example.mpip_locationteam.domain.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date

sealed interface InviteValidationResult {
    data object Valid : InviteValidationResult
    data class Invalid(val message: String) : InviteValidationResult
}

fun validateInviteForRedemption(
    invite: PairInvite?,
    caretakerUid: String,
    nowMillis: Long,
    alreadyLinked: Boolean,
): InviteValidationResult {
    if (invite == null) return InviteValidationResult.Invalid("Invalid invite code.")
    if (invite.used) return InviteValidationResult.Invalid("This invite code has already been used.")
    if (invite.expiresAtMillis <= nowMillis) return InviteValidationResult.Invalid("This invite code has expired.")
    if (invite.elderlyUid == caretakerUid) return InviteValidationResult.Invalid("You cannot link your own account.")
    if (alreadyLinked) return InviteValidationResult.Invalid("Already linked to this elderly account.")
    return InviteValidationResult.Valid
}

interface CareLinkRepository {
    suspend fun generateInviteCode(elderlyUid: String, elderlyName: String): Result<PairInvite>
    suspend fun redeemInviteCode(
        code: String,
        caretakerUid: String,
        caretakerName: String,
        relationshipLabel: String?,
    ): Result<CareLink>
    fun observeActiveLinks(uid: String, role: UserRole): Flow<List<CareLink>>
    suspend fun revokeLink(linkId: String): Result<Unit>
}

class FirebaseCareLinkRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : CareLinkRepository {

    private val invitesCollection get() = firestore.collection("pair_invites")
    private val linksCollection get() = firestore.collection("care_links")

    override suspend fun generateInviteCode(elderlyUid: String, elderlyName: String): Result<PairInvite> =
        runCatching {
            val code = generateSixCharCode()
            val nowMillis = System.currentTimeMillis()
            val expiresAtMillis = nowMillis + 24L * 60L * 60L * 1000L
            val data = hashMapOf(
                "code" to code,
                "elderlyUid" to elderlyUid,
                "elderlyName" to elderlyName,
                "expiresAt" to Timestamp(Date(expiresAtMillis)),
                "used" to false,
            )
            invitesCollection.document(code).set(data).await()
            PairInvite(
                code = code,
                elderlyUid = elderlyUid,
                elderlyName = elderlyName,
                expiresAtMillis = expiresAtMillis,
                used = false,
            )
        }

    override suspend fun redeemInviteCode(
        code: String,
        caretakerUid: String,
        caretakerName: String,
        relationshipLabel: String?,
    ): Result<CareLink> = runCatching {
        val normalizedCode = code.trim().uppercase()
        if (normalizedCode.length != 6) error("Enter a valid 6-character code.")

        val inviteSnap = invitesCollection.document(normalizedCode).get().await()
        val invite = if (inviteSnap.exists()) {
            PairInvite(
                code = inviteSnap.getString("code") ?: normalizedCode,
                elderlyUid = inviteSnap.getString("elderlyUid").orEmpty(),
                elderlyName = inviteSnap.getString("elderlyName").orEmpty(),
                expiresAtMillis = inviteSnap.getTimestamp("expiresAt")?.toDate()?.time ?: 0L,
                used = inviteSnap.getBoolean("used") ?: false,
            )
        } else null

        val existingLinks = if (invite != null) {
            linksCollection
                .whereEqualTo("elderlyUid", invite.elderlyUid)
                .whereEqualTo("caretakerUid", caretakerUid)
                .whereEqualTo("status", LinkStatus.ACTIVE.name)
                .get()
                .await()
        } else null

        val validation = validateInviteForRedemption(
            invite = invite,
            caretakerUid = caretakerUid,
            nowMillis = System.currentTimeMillis(),
            alreadyLinked = existingLinks != null && !existingLinks.isEmpty,
        )
        if (validation is InviteValidationResult.Invalid) {
            error(validation.message)
        }

        val validInvite = invite!!
        val linkRef = linksCollection.document("${validInvite.elderlyUid}_$caretakerUid")
        val now = Timestamp.now()

        firestore.runTransaction { tx ->
            val freshInvite = tx.get(invitesCollection.document(normalizedCode))
            if (!freshInvite.exists() || (freshInvite.getBoolean("used") == true)) {
                throw IllegalStateException("This invite code is no longer valid.")
            }
            tx.update(invitesCollection.document(normalizedCode), "used", true)
            tx.set(
                linkRef,
                hashMapOf(
                    "linkId" to linkRef.id,
                    "elderlyUid" to validInvite.elderlyUid,
                    "caretakerUid" to caretakerUid,
                    "elderlyName" to validInvite.elderlyName,
                    "caretakerName" to caretakerName,
                    "relationshipLabel" to relationshipLabel,
                    "status" to LinkStatus.ACTIVE.name,
                    "createdAt" to now,
                ),
            )
        }.await()

        CareLink(
            linkId = linkRef.id,
            elderlyUid = validInvite.elderlyUid,
            caretakerUid = caretakerUid,
            elderlyName = validInvite.elderlyName,
            caretakerName = caretakerName,
            relationshipLabel = relationshipLabel,
            status = LinkStatus.ACTIVE,
            createdAtMillis = now.toDate().time,
        )
    }

    override fun observeActiveLinks(uid: String, role: UserRole): Flow<List<CareLink>> = callbackFlow {
        val field = if (role == UserRole.ELDERLY) "elderlyUid" else "caretakerUid"
        val registration = linksCollection
            .whereEqualTo(field, uid)
            .whereEqualTo("status", LinkStatus.ACTIVE.name)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val links = snapshot?.documents?.map { doc ->
                    CareLink(
                        linkId = doc.getString("linkId") ?: doc.id,
                        elderlyUid = doc.getString("elderlyUid").orEmpty(),
                        caretakerUid = doc.getString("caretakerUid").orEmpty(),
                        elderlyName = doc.getString("elderlyName").orEmpty(),
                        caretakerName = doc.getString("caretakerName").orEmpty(),
                        relationshipLabel = doc.getString("relationshipLabel"),
                        status = LinkStatus.fromString(doc.getString("status")),
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                    )
                }.orEmpty()
                trySend(links)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun revokeLink(linkId: String): Result<Unit> = runCatching {
        linksCollection.document(linkId).update("status", LinkStatus.REVOKED.name).await()
    }

    private fun generateSixCharCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(6) {
            repeat(6) { append(chars[random.nextInt(chars.length)]) }
        }
    }
}
