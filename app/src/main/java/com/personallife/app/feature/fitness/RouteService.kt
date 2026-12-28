package com.personallife.app.feature.fitness

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.*
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.personallife.app.MainActivity
import com.personallife.app.core.data.fitness.LocationPoint
import com.personallife.app.core.data.fitness.LocationRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

private val tracking = MutableStateFlow(false)
internal val routeActive: kotlinx.coroutines.flow.StateFlow<Boolean> = tracking
private fun Context.granted(permission: String) = checkSelfPermission(permission) == PERMISSION_GRANTED
private fun Context.canLocate() = granted(Manifest.permission.ACCESS_FINE_LOCATION) ||
    granted(Manifest.permission.ACCESS_COARSE_LOCATION)
private fun Context.notice(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

@AndroidEntryPoint
class RouteService : Service(), LocationListener {
    @Inject lateinit var repo: LocationRepository
    private val writes = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val manager by lazy { getSystemService(LocationManager::class.java) }
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop" || !canLocate()) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            val channel = "route"
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channel, "Lacak rute", NotificationManager.IMPORTANCE_LOW))
            val stop = PendingIntent.getService(this, 0, Intent(this, javaClass).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
            val open = PendingIntent.getActivity(this, 2, Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_STEPS, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            startForeground(602, Notification.Builder(this, channel)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("Lacak rute aktif")
                .setContentText("Lokasi tersimpan di perangkat").setContentIntent(open).setOngoing(true)
                .addAction(Notification.Action.Builder(null, "Berhenti", stop).build()).build())
            val providers = manager.getProviders(true).filter {
                it == LocationManager.NETWORK_PROVIDER || (it == LocationManager.GPS_PROVIDER &&
                    granted(Manifest.permission.ACCESS_FINE_LOCATION))
            }
            check(providers.isNotEmpty())
            for (provider in providers) manager.requestLocationUpdates(provider, 10_000L, 10f, this)
            tracking.value = true
        } catch (_: RuntimeException) {
            notice("Aktifkan lokasi dan periksa izin lokasi presisi.")
            stopSelf()
        }
        return START_NOT_STICKY
    }
    override fun onLocationChanged(location: Location) {
        if (!tracking.value || !canLocate()) return
        val point = LocationPoint(location.time, location.latitude, location.longitude, location.accuracy)
        writes.launch {
            try { repo.append(listOf(point)) }
            catch (_: android.database.SQLException) {
                withContext(Dispatchers.Main) { notice("Rute gagal disimpan."); stopSelf() }
            }
        }
    }
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) {
        if (!manager.isLocationEnabled) stopSelf()
    }
    @Deprecated("Android 28")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onDestroy() {
        tracking.value = false
        manager.removeUpdates(this)
        writes.cancel()
        super.onDestroy()
    }
}

@Composable
internal fun RouteToggle() {
    val context = LocalContext.current
    val active by tracking.collectAsState()
    var explain by remember { mutableStateOf(false) }
    fun begin() {
        runCatching { context.startForegroundService(Intent(context, RouteService::class.java)) }
            .onFailure { context.notice("Tidak dapat memulai pelacakan. Periksa izin lokasi.") }
    }
    fun background() {
        if (!context.canLocate()) context.notice("Izin lokasi diperlukan untuk merekam rute.")
        else if (Build.VERSION.SDK_INT >= 29 && !context.granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) explain = true
        else begin()
    }
    val always = rememberLauncherForActivityResult(RequestPermission()) { begin() }
    val foreground = rememberLauncherForActivityResult(RequestMultiplePermissions()) { background() }
    fun locate() {
        if (context.canLocate()) background()
        else foreground.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    val notify = rememberLauncherForActivityResult(RequestPermission()) { locate() }
    Switch(active, { enable ->
        if (!enable) context.stopService(Intent(context, RouteService::class.java))
        else if (Build.VERSION.SDK_INT >= 33 && !context.granted(Manifest.permission.POST_NOTIFICATIONS))
            notify.launch(Manifest.permission.POST_NOTIFICATIONS)
        else locate()
    }, Modifier.testTag("fitness_route_toggle"))
    if (explain) AlertDialog(onDismissRequest = { explain = false },
        title = { Text("Lokasi latar belakang") },
        text = { Text("Untuk merekam saat layar mati, pilih Lokasi lalu Izinkan sepanjang waktu. Kamu juga bisa melanjutkan dengan izin saat ini.") },
        confirmButton = { TextButton({
            explain = false
            if (Build.VERSION.SDK_INT >= 30) {
                begin()
                runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:${context.packageName}"))) }
            } else always.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }) { Text("Atur izin") } },
        dismissButton = { TextButton({ explain = false; begin() }) { Text("Lanjut") } })
}
