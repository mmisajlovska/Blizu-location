package com.example.mpip_locationteam.data.location

import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.model.ElderlyLocation
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface ElderlyLocationRepository {
    suspend fun updateLocation(elderlyUid: String, point: LatLngPoint, isSharing: Boolean): Result<Unit>
    suspend fun setSharingOff(elderlyUid: String): Result<Unit>
    fun observeLocation(elderlyUid: String): Flow<ElderlyLocation?>
}

class FirebaseElderlyLocationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ElderlyLocationRepository {

    private val collection get() = firestore.collection("elderly_locations")

    override suspend fun updateLocation(
        elderlyUid: String,
        point: LatLngPoint,
        isSharing: Boolean,
    ): Result<Unit> = runCatching {
        val data = hashMapOf(
            "elderlyUid" to elderlyUid,
            "latitude" to point.latitude,
            "longitude" to point.longitude,
            "isSharing" to isSharing,
            "updatedAt" to Timestamp.now(),
        )
        collection.document(elderlyUid).set(data, SetOptions.merge()).await()
    }

    override suspend fun setSharingOff(elderlyUid: String): Result<Unit> = runCatching {
        val data = hashMapOf<String, Any>(
            "elderlyUid" to elderlyUid,
            "isSharing" to false,
        )
        collection.document(elderlyUid).set(data, SetOptions.merge()).await()
    }

    override fun observeLocation(elderlyUid: String): Flow<ElderlyLocation?> = callbackFlow {
        val registration = collection.document(elderlyUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snap?.toElderlyLocation(elderlyUid))
            }
        awaitClose { registration.remove() }
    }

    private fun DocumentSnapshot.toElderlyLocation(elderlyUid: String): ElderlyLocation? {
        if (!exists()) return null
        val lat = getDouble("latitude")
        val lng = getDouble("longitude")
        val point = if (lat != null && lng != null) LatLngPoint(lat, lng) else null
        val isSharing = getBoolean("isSharing") ?: false
        val updatedAt = getTimestamp("updatedAt")?.toDate()?.time ?: 0L
        return ElderlyLocation(
            elderlyUid = elderlyUid,
            location = point,
            isSharing = isSharing,
            updatedAtMillis = updatedAt,
        )
    }
}
