package com.example.mpip_locationteam.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.SafeZoneRepository
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.geo.distanceMetersBetween
import com.example.mpip_locationteam.notifications.SafeZoneNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import mk.ukim.finki.blizu.core.designsystem.R

class SafeZoneMonitorService : Service() {

    companion object {
        const val ACTION_START = "com.example.mpip_locationteam.action.START_MONITORING"
        const val ACTION_STOP = "com.example.mpip_locationteam.action.STOP_MONITORING"
        private const val SERVICE_CHANNEL_ID = "safe_zone_service"
        private const val SERVICE_NOTIFICATION_ID = 2001
        private const val TAG = "SafeZoneMonitor"

        fun start(context: Context) {
            val intent = Intent(context, SafeZoneMonitorService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, SafeZoneMonitorService::class.java))
        }
    }

    private lateinit var notifier: SafeZoneNotifier
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var locationManager: LocationManager? = null
    private var wasOutside = false
    private var hasLocationUpdates = false

    private val locationListener = LocationListener { location: Location ->
        val current = LatLngPoint(
            latitude = location.latitude,
            longitude = location.longitude,
        )

        val uid = AppDependencies.authRepository.currentUser()?.uid
        if (uid != null) {
            serviceScope.launch {
                AppDependencies.elderlyLocationRepository.updateLocation(
                    elderlyUid = uid,
                    point = current,
                    isSharing = true,
                )
            }
        }

        val zone = SafeZoneRepository.safeZone.value ?: run {
            SafeZoneRepository.setOutsideSafeZone(false)
            wasOutside = false
            return@LocationListener
        }

        val distance = distanceMetersBetween(current, zone.center)
        val outsideNow = distance > zone.radiusMeters

        SafeZoneRepository.setOutsideSafeZone(outsideNow)

        if (outsideNow && !wasOutside) {
            notifier.showOutsideSafeZoneAlert(
                distanceMeters = distance.toInt(),
                radiusMeters = zone.radiusMeters.toInt(),
            )
        }
        wasOutside = outsideNow
    }

    override fun onCreate() {
        super.onCreate()
        SafeZoneRepository.initCache(this)
        notifier = SafeZoneNotifier(this)
        createServiceChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            markSharingStopped()
            stopLocationUpdates()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        if (!hasLocationPermission()) {
            reportLocationError("Cannot monitor without location permission.")
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        val notification = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(SERVICE_NOTIFICATION_ID, notification)
        }
        SafeZoneRepository.setSharingLocation(true)
        startLocationUpdates()
        return START_STICKY
    }

    private fun hasLocationPermission(): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return hasFine || hasCoarse
    }

    private fun startLocationUpdates() {
        if (!hasLocationPermission()) {
            reportLocationError("Location permission is no longer available.")
            return
        }

        hasLocationUpdates = false
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val manager = getSystemService(LocationManager::class.java)
        if (manager == null) {
            reportLocationError("Location services are unavailable.")
            return
        }
        locationManager = manager
        manager.removeUpdates(locationListener)

        val providers = buildList {
            if (hasFine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }

        if (providers.isEmpty()) {
            reportLocationError("Enable location services to resume safe-zone monitoring.")
            return
        }

        providers.forEach { provider ->
            try {
                manager.requestLocationUpdates(
                    provider,
                    5_000L, // every 5s
                    5f,     // or 5 meters movement
                    locationListener,
                )
                hasLocationUpdates = true
            } catch (exception: SecurityException) {
                Log.e(TAG, "Location permission denied for provider $provider", exception)
            } catch (exception: IllegalArgumentException) {
                Log.e(TAG, "Invalid location provider: $provider", exception)
            }
        }

        if (!hasLocationUpdates) {
            reportLocationError("Could not start location updates. Check location permissions and settings.")
        }
    }

    private fun reportLocationError(message: String) {
        Log.e(TAG, message)
        getSystemService(NotificationManager::class.java)?.notify(
            SERVICE_NOTIFICATION_ID,
            buildForegroundNotification(message, monitoringActive = false),
        )
    }

    private fun stopLocationUpdates() {
        locationManager?.removeUpdates(locationListener)
        locationManager = null
        hasLocationUpdates = false
    }

    private fun createServiceChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                SERVICE_CHANNEL_ID,
                "Safe Zone Background Monitoring",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Keeps safe-zone boundary monitoring active"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(
        contentText: String = "Checking distance from home location.",
        monitoringActive: Boolean = true,
    ): Notification {
        return NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(
                if (monitoringActive) "Safe Zone Monitoring Active" else "Safe Zone Monitoring Paused"
            )
            .setContentText(contentText)
            .setOngoing(true)
            .build()
    }

    private fun markSharingStopped() {
        SafeZoneRepository.setSharingLocation(false)
        val uid = AppDependencies.authRepository.currentUser()?.uid ?: return
        serviceScope.launch {
            AppDependencies.elderlyLocationRepository.setSharingOff(uid)
        }
    }

    override fun onDestroy() {
        markSharingStopped()
        stopLocationUpdates()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}