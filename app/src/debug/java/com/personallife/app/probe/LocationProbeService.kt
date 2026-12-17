package com.personallife.app.probe

import android.Manifest
import android.annotation.SuppressLint
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Looper
import com.google.android.gms.location.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.ZoneId

internal const val PROBE_PREFS = "location-probe"
internal const val REPORT = "report"

class LocationProbeService : Service() {
    companion object {
        private const val CHANNEL = "probe"
        private const val STOP = "stop"
        val running = MutableStateFlow(false)
    }

    private val fused by lazy { LocationServices.getFusedLocationProviderClient(this) }
    private var count = 0
    private var previous = 0L
    private var longest = 0L
    private var report = "Menunggu sampel lokasi pertama"
    private var stopping = false

    private fun save(message: String) {
        getSharedPreferences(PROBE_PREFS, MODE_PRIVATE).edit().putString(REPORT, message).apply()
    }

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            if (stopping) return
            for (sample in result.locations) {
                val time = sample.elapsedRealtimeNanos
                if (time <= previous) continue
                // EXECUTOR: setelah T-002 disetujui, di layanan Fase 6 saja, teruskan sampel
                // ke LocationRepository.append di luar main thread. Probe tetap tanpa koordinat.
                if (previous > 0) longest = maxOf(longest, (time - previous) / 1_000_000_000L)
                previous = time
                count++
                val last = Instant.ofEpochMilli(sample.time).atZone(ZoneId.systemDefault()).toLocalTime().withNano(0)
                report = "$count sampel · terakhir $last\nJeda terpanjang $longest detik"
                save(report)
            }
        }
    }

    private fun finishProbe(reason: String) {
        if (stopping) return
        stopping = true
        save("$reason · $report")
        stopSelf()
    }

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            finishProbe("Dihentikan")
            return START_NOT_STICKY
        }
        if (running.value) return START_NOT_STICKY
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Uji lokasi", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(
            this, 0, Intent(this, javaClass).setAction(STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("Uji lokasi Xiaomi aktif")
            .setContentText("Interval 30 detik · tanpa menyimpan koordinat")
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Hentikan", stop).build())
            .build()
        try {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                !getSystemService(LocationManager::class.java).isLocationEnabled || !manager.areNotificationsEnabled()) {
                finishProbe("Aktifkan lokasi presisi dan notifikasi")
                return START_NOT_STICKY
            }
            startForeground(710, notification)
            running.value = true
            save(report)
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 30_000L)
                .setMinUpdateIntervalMillis(30_000L).setMaxUpdateAgeMillis(0).build()
            fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
                .addOnFailureListener { finishProbe("Layanan lokasi gagal") }
        } catch (_: RuntimeException) {
            finishProbe("Layanan tidak dapat dimulai")
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopping = true
        running.value = false
        fused.removeLocationUpdates(callback)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}
