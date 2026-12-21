package com.example.mpip_locationteam.data.safezone

import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.model.SafeZone
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface RemoteSafeZoneRepository {
    suspend fun getSafeZone(elderlyUid: String): Result<SafeZone?>
    fun observeSafeZone(elderlyUid: String): Flow<SafeZone?>
    suspend fun saveSafeZone(zone: SafeZone): Result<Unit>
    suspend fun deleteSafeZone(elderlyUid: String): Result<Unit>
}

class FirebaseRemoteSafeZoneRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : RemoteSafeZoneRepository {

    private val collection get() = firestore.collection("safe_zones")

    override suspend fun getSafeZone(elderlyUid: String): Result<SafeZone?> = runCatching {
        val snap = collection.document(elderlyUid).get().await()
        snap.toSafeZone(elderlyUid)
    }

    override fun observeSafeZone(elderlyUid: String): Flow<SafeZone?> = callbackFlow {
        val registration = collection.document(elderlyUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snap?.toSafeZone(elderlyUid))
            }
        awaitClose { registration.remove() }
    }

    override suspend fun saveSafeZone(zone: SafeZone): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val data = hashMapOf(
            "elderlyUid" to zone.elderlyUid,
            "latitude" to zone.center.latitude,
            "longitude" to zone.center.longitude,
            "radiusMeters" to zone.radiusMeters,
            "updatedAt" to now,
            "updatedByUid" to zone.updatedByUid,
            "updatedByName" to zone.updatedByName,
        )
        collection.document(zone.elderlyUid).set(data).await()
    }

    override suspend fun deleteSafeZone(elderlyUid: String): Result<Unit> = runCatching {
        collection.document(elderlyUid).delete().await()
    }

    private fun DocumentSnapshot.toSafeZone(elderlyUid: String): SafeZone? {
        if (!exists()) return null
        val lat = getDouble("latitude") ?: return null
        val lng = getDouble("longitude") ?: return null
        val radius = getDouble("radiusMeters") ?: return null
        val updatedAt = getTimestamp("updatedAt")?.toDate()?.time ?: 0L
        val updatedBy = getString("updatedByUid").orEmpty()
        val updatedByName = getString("updatedByName").orEmpty()
        return SafeZone(
            elderlyUid = elderlyUid,
            center = LatLngPoint(latitude = lat, longitude = lng),
            radiusMeters = radius.coerceAtLeast(1.0),
            updatedAtMillis = updatedAt,
            updatedByUid = updatedBy,
            updatedByName = updatedByName,
        )
    }
}
