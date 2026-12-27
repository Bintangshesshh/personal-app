package com.personallife.app.feature.you

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.you.MaterialMode
import com.personallife.app.core.data.you.ThemeMode
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
private fun MenuItem(title: String, detail: String, icon: Symbol, tag: String, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).testTag(tag).clickable(onClick = action)
        .padding(horizontal = Spacing.gap, vertical = Spacing.half), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
        Surface(shape = MaterialTheme.shapes.medium, color = lifePalette.action, contentColor = lifePalette.onAction) {
            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) { SymbolIcon(icon) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
        SymbolIcon(Symbol.CHEVRON_RIGHT)
    }
}

@Composable
fun SettingsScreen(model: YouViewModel, back: () -> Unit, openProfile: () -> Unit, openBackup: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf("") }
    val close = { page = "" }
    BackHandler(page.isNotEmpty(), close)
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("launcher", Context.MODE_PRIVATE) }
    var done by remember { mutableIntStateOf(prefs.getInt("done", 0)) }
    val themes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
    val materials = listOf(MaterialMode.CLEAR, MaterialMode.TINTED, MaterialMode.SOLID)
    val theme = themes.indexOf(state.theme)
    val glass = materials.indexOf(state.material)
    val label = listOf("Terang", "Gelap", "Otomatis")[theme] + ", " + listOf("Jernih", "Default", "Tinted")[glass]
    val count = "${Integer.bitCount(done)} dari 5 langkah selesai"
    when (page) {
        "permissions" -> PermissionsPage(model, close)
        "look" -> ParityPage("Tampilan", close, "look_screen") {
            var selected by rememberSaveable { mutableStateOf(Tab.YOU) }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                Box(Modifier.fillMaxWidth().testTag("look_preview")) {
                    LookPreview(selected) { selected = it }
                }
                Text("Tema", style = MaterialTheme.typography.titleLarge)
                SegmentedControl(listOf(
                    Segment("Terang", "theme_light", alias = TestTags.youTheme(ThemeMode.LIGHT.ordinal)),
                    Segment("Gelap", "theme_dark", alias = TestTags.youTheme(ThemeMode.DARK.ordinal)),
                    Segment("Otomatis", "theme_auto", alias = TestTags.youTheme(ThemeMode.SYSTEM.ordinal))
                ), theme, "look_theme") { model.setTheme(themes[it]) }
                Text("Transparansi", style = MaterialTheme.typography.titleLarge)
                SegmentedControl(listOf(
                    Segment("Jernih", "glass_clear"),
                    Segment("Default", "glass_default", alias = TestTags.youMaterial(0)),
                    Segment("Tinted", "glass_solid", alias = TestTags.youMaterial(1))
                ), glass, "look_material") { model.setMaterial(materials[it]) }
                Text(if (Build.VERSION.SDK_INT >= 31) "Kaca dengan latar lembut agar label tetap terbaca."
                    else "Perangkat ini memakai latar Tinted.", style = MaterialTheme.typography.bodySmall)
                AppCard(padding = PaddingValues(Spacing.gap)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Contoh kontrol", style = MaterialTheme.typography.titleMedium)
                            Text("Tampilan berubah seketika", style = MaterialTheme.typography.bodySmall)
                        }
                        SymbolIcon(Symbol.CHECK)
                    }
                }
            }
        }
        "battery" -> ParityPage("Baterai Xiaomi", close, "battery_screen") {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                AppCard(hero = true, tinted = true, padding = PaddingValues(Spacing.margin)) {
                    Text("Launcher dan baterai Xiaomi", style = MaterialTheme.typography.titleLarge)
                    Text(count)
                    LinearProgressIndicator(progress = { Integer.bitCount(done) / 5f }, Modifier.fillMaxWidth())
                }
                AppCard {
                    listOf("Set sebagai launcher default" to "Aplikasi default, Layar utama",
                        "Periksa gestur layar penuh" to "Cek kompatibilitas MIUI atau HyperOS",
                        "Autostart aktif" to "Izin mulai otomatis",
                        "Penghemat baterai “Tanpa batasan”" to "Info aplikasi, Baterai",
                        "Kunci aplikasi di Recents" to "Aplikasi terkini, Ikon kunci"
                    ).forEachIndexed { i, (title, detail) ->
                        val mask = 1 shl i
                        val checked = done and mask != 0
                        Row(Modifier.fillMaxWidth().testTag("battery_item_$i").clickable {
                            done = done xor mask
                            prefs.edit().putInt("done", done).apply()
                        }.padding(Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
                            SymbolIcon(if (checked) Symbol.CHECK_CIRCLE else Symbol.RADIO_BUTTON_UNCHECKED)
                            Column(Modifier.weight(1f).padding(start = Spacing.gap)) {
                                Text(title, style = MaterialTheme.typography.titleMedium)
                                Text(detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Text("Untuk kembali, buka pengaturan layar utama dan pilih Peluncur sistem. Nama menu dapat berbeda pada tiap perangkat.")
                LifeCta("Pengaturan layar utama", "battery_home") { context.openSettings(Settings.ACTION_HOME_SETTINGS) }
                TextButton({ context.openSettings() }, Modifier.testTag(TestTags.YOU_PERMISSION_OPEN)) { Text("Info aplikasi") }
            }
        }
        else -> ParityPage("Pengaturan", back, TestTags.YOU_SETTINGS_SCREEN) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                Text("Pribadi", style = MaterialTheme.typography.titleLarge)
                AppCard {
                    MenuItem("Profil dan target", state.profile.name, Symbol.PERSON, "go_profile", openProfile)
                    HorizontalDivider()
                    SoundSetting()
                    HorizontalDivider()
                    MenuItem("Tampilan", label, Symbol.DARK_MODE, "go_look") { page = "look" }
                    HorizontalDivider()
                    MenuItem("Izin", "Lokasi, Health Connect, Notifikasi", Symbol.CHECK_CIRCLE, "go_permissions") { page = "permissions" }
                }
                Text("Mode Fokus", style = MaterialTheme.typography.titleLarge)
                AppCard(padding = PaddingValues(Spacing.gap)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Ringan", style = MaterialTheme.typography.titleMedium)
                            Text("Jeda 5 detik sebelum membuka hiburan", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(state.focusMode, model::setFocusMode, Modifier.testTag("settings_focus"))
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ketat, Android native", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        SymbolIcon(Symbol.LOCK, description = "Terkunci")
                    }
                    Text("Terkunci. Memerlukan izin Do Not Disturb untuk membisukan notifikasi saat Focus Timer berjalan.", style = MaterialTheme.typography.bodySmall)
                }
                Text("Perangkat dan data", style = MaterialTheme.typography.titleLarge)
                AppCard {
                    Box(Modifier.testTag(TestTags.YOU_BATTERY_GUIDE)) {
                        MenuItem("Launcher dan baterai Xiaomi", count, Symbol.BATTERY_SAVER, "go_battery") { page = "battery" }
                    }
                    HorizontalDivider()
                    Box(Modifier.testTag(TestTags.YOU_BACKUP_OPEN)) {
                        MenuItem("Backup dan Restore", "Ekspor dan impor JSON", Symbol.CLOUD_DONE, "go_backup", openBackup)
                    }
                }
            }
        }
    }
}

private fun Context.openSettings(action: String = Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
    val intent = Intent(action)
    if (action != Settings.ACTION_HOME_SETTINGS) intent.data = Uri.parse("package:$packageName")
    runCatching { startActivity(intent) }.onFailure {
        Toast.makeText(this, "Buka pengaturan perangkat secara manual.", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun PermissionsPage(model: YouViewModel, back: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var healthReady by remember { mutableStateOf(false) }
    var enabled by remember { mutableStateOf(List(5) { false }) }
    val activity = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    val health = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { refresh++ }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose {}
    }
    LaunchedEffect(refresh) {
        fun has(p: String) = context.checkSelfPermission(p) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val healthState = runCatching { model.health.readiness() }.getOrNull()
        healthReady = healthState?.availability == com.personallife.app.core.data.fitness.HealthAvailability.AVAILABLE
        enabled = listOf(
            has(Manifest.permission.ACCESS_FINE_LOCATION) || has(Manifest.permission.ACCESS_COARSE_LOCATION),
            healthState?.stepsGranted == true && healthState.distanceGranted,
            context.getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled(),
            Build.VERSION.SDK_INT < 29 || has(Manifest.permission.ACTIVITY_RECOGNITION),
            Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        )
    }
    val labels = listOf("Lokasi" to "Peta dan riwayat rute", "Health Connect" to "Langkah dari Mi Fitness",
        "Notifikasi" to "Pengingat tugas", "Pengenalan aktivitas" to "Sensor langkah perangkat",
        "Alarm tepat" to "Timer dan pengingat")
    fun request(i: Int) {
        try {
            when {
                i == 1 -> when {
                    !healthReady -> context.toast("Health Connect tidak tersedia. Gunakan sensor langkah perangkat.")
                    enabled[i] -> context.startActivity(Intent(androidx.health.connect.client.HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))
                    else -> health.launch(model.health.permissions)
                }
                i == 4 && Build.VERSION.SDK_INT >= 31 -> context.openSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                enabled[i] -> context.openSettings()
                i == 0 -> activity.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                i == 2 && Build.VERSION.SDK_INT >= 33 -> activity.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                i == 3 && Build.VERSION.SDK_INT >= 29 -> activity.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
                else -> context.openSettings()
            }
        } catch (_: RuntimeException) { context.openSettings() }
    }
    ParityPage("Izin", back, "permissions_screen") {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            AppCard(hero = true, tinted = true, padding = PaddingValues(Spacing.margin)) {
                Text("${enabled.count { it }} dari ${enabled.size} izin aktif", style = MaterialTheme.typography.titleLarge)
                Text(labels.mapIndexed { i, l -> l.first + if (enabled[i]) " aktif" else " belum aktif" }
                    .joinToString(", "), style = MaterialTheme.typography.bodySmall)
            }
            Text("Akses perangkat", style = MaterialTheme.typography.titleLarge)
            AppCard {
                labels.forEachIndexed { i, (title, detail) ->
                    if (i > 0) HorizontalDivider()
                    Row(Modifier.fillMaxWidth().testTag("permissions_$i").clickable { request(i) }
                        .padding(vertical = Spacing.half), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                        Surface(shape = MaterialTheme.shapes.medium, color = listOf(lifeColors.academic,
                            lifeColors.workout, lifeColors.reading, lifeColors.coding, lifePalette.action)[i]) {
                            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                SymbolIcon(listOf(Symbol.ROUTE, Symbol.MONITOR_HEART, Symbol.NOTIFICATIONS, Symbol.PERSON, Symbol.SCHEDULE)[i])
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(detail, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(enabled[i], null)
                    }
                }
            }
            Text("Data tetap di perangkat. Kamu bisa mengubah izin kapan saja.", style = MaterialTheme.typography.bodySmall)
            TextButton({ context.openSettings() }) { Text("Buka izin aplikasi") }
        }
    }
}

private fun Context.toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
