package com.personallife.app.probe

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.hardware.*
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import kotlinx.coroutines.launch

private const val POLICY = "Uji lokal membaca langkah dan jarak Mi Fitness hari ini tanpa mengirim atau menyimpan hasil. Sensor HP dihitung terpisah selama layar uji terbuka. Uji lokasi hanya menyimpan ringkasan waktu dan jumlah sampel di perangkat, tanpa koordinat."

class PrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LifeTheme { Surface(Modifier.safeDrawingPadding()) { Text(POLICY, Modifier.padding(Spacing.margin)) } } }
    }
}

class ProbeActivity : ComponentActivity(), SensorEventListener {
    private var health by mutableStateOf("Belum dibaca")
    private var sensor by mutableStateOf("Sensor HP belum diaktifkan")
    private var baseline: Long? = null
    private var message by mutableStateOf("")
    private val prefs by lazy { getSharedPreferences(PROBE_PREFS, MODE_PRIVATE) }
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }
    private val sensors by lazy { getSystemService(SensorManager::class.java) }
    private val service by lazy { Intent(this, LocationProbeService::class.java) }

    private val healthRequest = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { readHealth(false) }
    private val motionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) startCounter() else sensor = "Izin aktivitas ditolak"
    }
    private val gpsRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PERMISSION_GRANTED &&
            (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PERMISSION_GRANTED)) {
            try {
                startForegroundService(service)
            } catch (_: RuntimeException) { message = "Gagal memulai layanan dari layar ini" }
        } else message = "Diperlukan lokasi presisi dan notifikasi"
    }

    private fun readHealth(request: Boolean) {
        lifecycleScope.launch {
            try {
                if (HealthConnectClient.getSdkStatus(this@ProbeActivity) != HealthConnectClient.SDK_AVAILABLE) {
                    health = "Health Connect belum tersedia. Periksa pemasangan atau pembaruan. Gunakan sensor HP untuk uji pembanding."
                    return@launch
                }
                val client = HealthConnectClient.getOrCreate(this@ProbeActivity)
                val granted = client.permissionController.getGrantedPermissions()
                if (request && !granted.containsAll(HealthProbe.permissions)) {
                    healthRequest.launch(HealthProbe.permissions)
                } else health = HealthProbe.read(this@ProbeActivity)
            } catch (_: Exception) {
                health = "Gagal membaca Health Connect. Periksa izin dan sinkronisasi."
            }
        }
    }

    private fun startCounter() {
        val counter = sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        baseline = null
        sensor = if (counter != null && sensors.registerListener(this, counter, SensorManager.SENSOR_DELAY_NORMAL)) {
            "Berjalan untuk memulai pengukuran sensor HP"
        } else "Sensor langkah tidak tersedia"
    }

    override fun onSensorChanged(event: SensorEvent) {
        val total = event.values[0].toLong()
        if (baseline == null || total < baseline!!) baseline = total
        sensor = "Sumber HP saja · +${total - baseline!!} langkah sejak sampel awal"
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    private fun refresh() { message = prefs.getString(REPORT, null) ?: "Belum ada sampel" }

    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(listener)
        refresh()
    }
    override fun onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        sensors.unregisterListener(this)
        if (baseline != null) sensor = "Sesi sensor berakhir. Mulai lagi untuk membandingkan."
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LifeTheme {
                val active by LocationProbeService.running.collectAsStateWithLifecycle()
                Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
                    color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Spacing.margin),
                        verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                        Text("Uji Xiaomi", Modifier.testTag("probe_screen"), style = MaterialTheme.typography.headlineLarge)
                        Text(POLICY, style = MaterialTheme.typography.bodySmall)
                        AppCard(padding = PaddingValues(Spacing.margin)) {
                            Text("T-001 · Mi Fitness", style = MaterialTheme.typography.titleLarge)
                            Text(health)
                            Button({ readHealth(true) }, Modifier.testTag(TestTags.HEALTH)) { Text("Baca hari ini") }
                            Text(sensor)
                            TextButton({
                                if (Build.VERSION.SDK_INT >= 29) motionRequest.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                else startCounter()
                            }, Modifier.testTag(TestTags.COUNTER)) { Text("Uji sensor HP") }
                        }
                        AppCard(padding = PaddingValues(Spacing.margin)) {
                            Text("T-002 · Lokasi", style = MaterialTheme.typography.titleLarge)
                            Text(if (active) "Aktif · 30 detik" else "Tidak aktif")
                            Text(message, Modifier.testTag("probe_report"))
                            Button({
                                if (active) stopService(service)
                                else gpsRequest.launch(buildList {
                                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                                    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                                }.toTypedArray())
                            }, Modifier.testTag(TestTags.LOCATION)) { Text(if (active) "Hentikan" else "Mulai uji lokasi") }
                        }
                        Text("HyperOS · Bandingkan setelan awal dengan Autostart aktif, baterai Tanpa batasan, dan kunci di Recents.")
                    }
                }
            }
        }
    }
}
