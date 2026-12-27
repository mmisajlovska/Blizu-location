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
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.mpip_locationteam.data.AppDependencies
import com.example.mpip_locationteam.data.SafeZoneRepository
import com.example.mpip_locationteam.domain.geo.LatLngPoint
import com.example.mpip_locationteam.domain.geo.LocationTrackingMode
import com.example.mpip_locationteam.domain.geo.LocationTrackingPolicy
import com.example.mpip_locationteam.domain.geo.distanceMetersBetween
import com.example.mpip_locationteam.domain.model.SafeZone
import com.example.mpip_locationteam.notifications.SafeZoneNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    private var safeZoneObserverJob: Job? = null
    private var locationManager: LocationManager? = null
    private var wasOutside = false
    private var hasLocationUpdates = false
    private var isMonitoringActive = false
    private var currentTrackingMode: LocationTrackingMode? = null
    private var lastKnownPoint: LatLngPoint? = null
    private var lastUploadElapsedMs: Long? = null

    private val locationListener = LocationListener { location: Location ->
        val current = LatLngPoint(
            latitude = location.latitude,
            longitude = location.longitude,
        )
        lastKnownPoint = current
        handleLocationOrZoneChange(current = current, fromLocationFix = true)
    }

    override fun onCreate() {
        super.onCreate()
        SafeZoneRepository.initCache(this)
        notifier = SafeZoneNotifier(this)
        createServiceChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoringAndMarkOff()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        if (!hasLocationPermission()) {
            reportLocationError("Cannot monitor without location permission.")
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        val initialMode = LocationTrackingPolicy.resolveTrackingMode(
            currentLocation = lastKnownPoint,
            safeZone = SafeZoneRepository.safeZone.value,
        )
        val notification = buildForegroundNotification(
            contentText = notificationTextFor(initialMode, SafeZoneRepository.safeZone.value, lastKnownPoint),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(SERVICE_NOTIFICATION_ID, notification)
        }

        isMonitoringActive = true
        SafeZoneRepository.setSharingLocation(true)
        observeSafeZoneChanges()
        applyTrackingMode(initialMode, forceRestart = true)
        return START_STICKY
    }

    private fun observeSafeZoneChanges() {
        safeZoneObserverJob?.cancel()
        safeZoneObserverJob = serviceScope.launch(Dispatchers.Main.immediate) {
            SafeZoneRepository.safeZone.collect {
                if (!isMonitoringActive) return@collect
                lastKnownPoint?.let { point ->
                    handleLocationOrZoneChange(current = point, fromLocationFix = false)
                } ?: applyTrackingMode(LocationTrackingMode.ACTIVE_TRACKING, forceRestart = false)
            }
        }
    }

    private fun handleLocationOrZoneChange(current: LatLngPoint, fromLocationFix: Boolean) {
        val zone = SafeZoneRepository.safeZone.value
        val previousOutside = wasOutside
        val outsideNow = if (zone != null) {
            distanceMetersBetween(current, zone.center) > zone.radiusMeters
        } else {
            false
        }

        SafeZoneRepository.setOutsideSafeZone(outsideNow)
        wasOutside = outsideNow

        if (zone != null && outsideNow && !previousOutside) {
            val distance = distanceMetersBetween(current, zone.center)
            notifier.showOutsideSafeZoneAlert(
                distanceMeters = distance.toInt(),
                radiusMeters = zone.radiusMeters.toInt(),
            )
        }

        val desiredMode = LocationTrackingPolicy.resolveTrackingMode(current, zone)

        if (fromLocationFix) {
            val nowElapsed = SystemClock.elapsedRealtime()
            val lastUpload = lastUploadElapsedMs
            val shouldUpload = LocationTrackingPolicy.shouldUploadLocationUpdate(
                mode = desiredMode,
                isFirstFix = lastUpload == null,
                outsideChanged = outsideNow != previousOutside,
                elapsedSinceLastUploadMs = if (lastUpload != null) nowElapsed - lastUpload else Long.MAX_VALUE,
            )
            if (shouldUpload) {
                lastUploadElapsedMs = nowElapsed
                uploadLocation(current)
            }
        }

        applyTrackingMode(desiredMode, forceRestart = false)
    }

    private fun uploadLocation(point: LatLngPoint) {
        val uid = AppDependencies.authRepository.currentUser()?.uid ?: return
        serviceScope.launch {
            AppDependencies.elderlyLocationRepository.updateLocation(
                elderlyUid = uid,
                point = point,
                isSharing = true,
            )
        }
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

    private fun applyTrackingMode(mode: LocationTrackingMode, forceRestart: Boolean) {
        if (!forceRestart && currentTrackingMode == mode && hasLocationUpdates) {
            updateForegroundNotification(mode)
            return
        }

        if (!hasLocationPermission()) {
            reportLocationError("Location permission is no longer available.")
            return
        }

        val config = LocationTrackingPolicy.trackingConfigFor(mode)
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
        hasLocationUpdates = false

        val hasGps = hasFine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val hasNetwork = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        val providers = if (config.preferLowPower) {
            // Inside safe zone: prefer low-power network provider, falling back to GPS only if unavailable.
            buildList {
                if (hasNetwork) {
                    add(LocationManager.NETWORK_PROVIDER)
                } else if (hasGps) {
                    add(LocationManager.GPS_PROVIDER)
                }
            }
        } else {
            // Outside safe zone (or initial fix / no zone): constant high-accuracy tracking.
            buildList {
                if (hasGps) add(LocationManager.GPS_PROVIDER)
                if (hasNetwork) add(LocationManager.NETWORK_PROVIDER)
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
                    config.intervalMillis,
                    config.minDistanceMeters,
                    locationListener,
                    Looper.getMainLooper(),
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
            return
        }

        currentTrackingMode = mode
        SafeZoneRepository.setTrackingMode(mode)
        updateForegroundNotification(mode)
        Log.i(
            TAG,
            "Switched tracking mode to $mode (interval=${config.intervalMillis}ms, providers=$providers)",
        )
    }

    private fun notificationTextFor(
        mode: LocationTrackingMode,
        zone: SafeZone?,
        point: LatLngPoint?,
    ): String = when {
        zone == null -> "No safe zone set • Live tracking active."
        point == null -> "Checking your location..."
        mode == LocationTrackingMode.SAFE_ZONE_IDLE ->
            "In safe zone • Battery saver (checking every 20 min)."
        else -> "Outside safe zone • Live location tracking active."
    }

    private fun updateForegroundNotification(mode: LocationTrackingMode) {
        val text = notificationTextFor(mode, SafeZoneRepository.safeZone.value, lastKnownPoint)
        getSystemService(NotificationManager::class.java)?.notify(
            SERVICE_NOTIFICATION_ID,
            buildForegroundNotification(contentText = text, monitoringActive = true),
        )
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
        currentTrackingMode = null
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

    private fun stopMonitoringAndMarkOff() {
        isMonitoringActive = false
        safeZoneObserverJob?.cancel()
        safeZoneObserverJob = null
        markSharingStopped()
        stopLocationUpdates()
    }

    private fun markSharingStopped() {
        SafeZoneRepository.setSharingLocation(false)
        SafeZoneRepository.setTrackingMode(null)
        val uid = AppDependencies.authRepository.currentUser()?.uid ?: return
        serviceScope.launch {
            AppDependencies.elderlyLocationRepository.setSharingOff(uid)
        }
    }

    override fun onDestroy() {
        stopMonitoringAndMarkOff()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
