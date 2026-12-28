package com.personallife.app.feature.fitness

import android.annotation.SuppressLint
import android.Manifest
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.fitness.StepAction
import com.personallife.app.core.data.fitness.StepDay
import com.personallife.app.core.data.fitness.StepSourceDecision
import com.personallife.app.core.data.fitness.formatStepKm
import com.personallife.app.core.data.fitness.stepBarFraction
import com.personallife.app.core.designsystem.AppCard
import com.personallife.app.core.designsystem.ProgressRing
import com.personallife.app.core.designsystem.Spacing
import com.personallife.app.core.designsystem.Symbol
import com.personallife.app.core.designsystem.SymbolIcon
import com.personallife.app.core.designsystem.formatCount
import com.personallife.app.core.designsystem.lifeColors
import com.personallife.app.core.ui.TestTags
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val stepWeekday = DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag("id-ID"))
private val stepDate = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.forLanguageTag("id-ID"))

@Composable
fun ColumnScope.StepsScreen(pillars: com.personallife.app.feature.focus.PillarViewModel, model: StepsViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val recording by routeActive.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableIntStateOf(6) }
    var watchSetupOpen by rememberSaveable { mutableStateOf(false) }
    var watchMac by rememberSaveable { mutableStateOf("") }
    var watchKey by remember { mutableStateOf("") }
    var watchSetupError by rememberSaveable { mutableStateOf<String?>(null) }
    var watchSetupPending by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val bluetoothLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (watchSetupPending) {
            watchSetupPending = false
            watchMac = if (granted) pairedRedmiWatchMac(context).orEmpty() else ""
            watchSetupOpen = true
            if (!granted) watchSetupError = "Izin perangkat sekitar diperlukan untuk menemukan jam yang sudah dipasangkan."
        } else if (granted) model.sync(restart = true)
    }
    val healthLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { model.sync(restart = true) }
    val activityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { model.sync(restart = true) }
    val setupScope = rememberCoroutineScope()
    val watchLogPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) setupScope.launch {
            runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("File log tidak bisa dibaca")
                }
            }.onSuccess { log ->
                val key = Regex("(?i)\\\"?encryptKey\\\"?\\s*[:=]\\s*\\\"?([0-9a-f]{32,})").find(log)?.groupValues?.get(1)
                val mac = Regex("(?i)\\\"?(?:address|macAddress|mac)\\\"?\\s*[:=]\\s*\\\"?([0-9a-f]{2}(?::[0-9a-f]{2}){5})").find(log)?.groupValues?.get(1)
                    ?: pairedRedmiWatchMac(context)
                if (key == null) watchSetupError = "Auth key tidak ditemukan di log itu."
                else if (mac == null) {
                    watchKey = key
                    watchSetupError = "Auth key ditemukan. Alamat jam tidak ada di log; izinkan perangkat sekitar dan pastikan jam sudah dipasangkan lewat Bluetooth."
                } else { watchKey = key; watchMac = mac; watchSetupError = null }
            }.onFailure {
                if (it is kotlinx.coroutines.CancellationException) throw it
                watchSetupError = "Log Mi Fitness tidak bisa dibaca."
            }
        }
    }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(model, lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                model.sync()
                kotlinx.coroutines.delay(120_000)
            }
        }
    }

    val openWatchSetup = {
        watchSetupError = null
        if (Build.VERSION.SDK_INT >= 31 && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            watchSetupPending = true
            bluetoothLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            watchMac = pairedRedmiWatchMac(context).orEmpty()
            watchSetupOpen = true
        }
    }

    val act: (StepAction) -> Unit = { action ->
        when (action) {
            StepAction.REQUEST_HEALTH -> healthLauncher.launch(model.healthPermissions)
            StepAction.REQUEST_ACTIVITY -> activityLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            StepAction.CONFIGURE_WATCH -> openWatchSetup()
            StepAction.SYNC -> model.sync()
        }
    }

    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Spacing.unit),
        verticalArrangement = Arrangement.spacedBy(Spacing.gap),
    ) {
        if (state.today.recorded) {
            if (state.today.steps > 0) StepsHero(state)
            else Text("0 langkah", Modifier.testTag(TestTags.STEPS_TODAY), style = MaterialTheme.typography.titleLarge)
        }
        StepsSource(state, act, openWatchSetup)
        if (state.today.recorded) {
            if (state.week.any { it.steps > 0 }) StepsChart(state, selected) { selected = it }
        }
        if (state.today.recorded || recording) RouteCard(model, state.day)
        MovementCard(pillars)
    }
    if (watchSetupOpen) AlertDialog(
        onDismissRequest = { watchSetupOpen = false },
        title = { Text("Sambungkan Redmi Watch 5 Lite") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                Text("Masukkan alamat Bluetooth dan auth key dari log Mi Fitness. Key disimpan terenkripsi di HP.")
                OutlinedTextField(watchMac, { watchMac = it }, Modifier.testTag(TestTags.STEPS_WATCH_MAC), label = { Text("Alamat Bluetooth") }, singleLine = true)
                OutlinedTextField(watchKey, { watchKey = it }, Modifier.testTag(TestTags.STEPS_WATCH_KEY), label = { Text("Auth key") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                TextButton(onClick = { watchLogPicker.launch(arrayOf("text/*", "application/octet-stream")) }, Modifier.testTag(TestTags.STEPS_WATCH_LOG_PICKER)) {
                    Text("Pilih log Mi Fitness")
                }
                Text("Di Mi Fitness buka Profil > Tentang, ketuk logo 10 kali lalu pilih log XiaomiFit.main.log.", style = MaterialTheme.typography.bodySmall)
                watchSetupError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching { model.configureWatch(watchMac.trim(), watchKey.trim()) }
                    .onSuccess {
                        watchSetupOpen = false
                        watchSetupError = null
                        if (Build.VERSION.SDK_INT >= 31 && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                            bluetoothLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else model.sync()
                    }.onFailure { watchSetupError = "Alamat jam atau auth key belum valid." }
            }, enabled = watchMac.isNotBlank() && watchKey.isNotBlank()) { Text("Simpan & sinkronkan") }
        },
        dismissButton = { TextButton(onClick = { watchSetupOpen = false }) { Text("Batal") } },
    )
}

@SuppressLint("MissingPermission")
private fun pairedRedmiWatchMac(context: Context): String? {
    if (Build.VERSION.SDK_INT >= 31 && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return null
    val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter ?: return null
    return adapter.bondedDevices.firstOrNull { it.name?.contains("Redmi Watch 5 Lite", ignoreCase = true) == true }?.address
}

@Composable
private fun StepsHero(state: StepsUiState) {
    val today = state.today
    val detail = today.distanceMeters?.let { "${formatStepKm(it)} km" } ?: "Jarak belum tersedia"
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            ProgressRing(
                value = today.steps,
                target = state.target.toLong(),
                unit = "langkah",
                label = "Langkah hari ini",
                color = lifeColors.steps,
                testTag = TestTags.STEPS_RING,
                diameter = 64.dp,
                centerSymbol = Symbol.FOOTPRINT,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                if (!today.recorded) Text("Belum ada data hari ini", style = MaterialTheme.typography.labelMedium)
                Text(
                    "${formatCount(today.steps)} langkah",
                    Modifier.testTag(TestTags.STEPS_TODAY),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "$detail, Hari ini",
                    Modifier.testTag(TestTags.STEPS_TODAY_DETAIL),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Target ${formatCount(state.target.toLong())} langkah",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StepsChart(state: StepsUiState, selected: Int, select: (Int) -> Unit) {
    val peak = (state.week.maxOfOrNull { it.steps } ?: 0L).coerceAtLeast(1L)
    val chosen = state.week.getOrNull(selected)
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("7 hari terakhir", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(
                "${formatCount(chosen?.steps ?: 0L)} langkah",
                Modifier.testTag(TestTags.STEPS_WEEK_COUNT),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.height(Spacing.gap))
        Row(
            Modifier.fillMaxWidth().height(144.dp).testTag(TestTags.STEPS_WEEK).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.half),
        ) {
            state.week.forEachIndexed { index, day ->
                StepsBar(index, day, peak, index == selected, Modifier.weight(1f).fillMaxHeight()) { select(index) }
            }
        }
    }
}

@Composable
private fun StepsBar(index: Int, day: StepDay, peak: Long, selected: Boolean, modifier: Modifier, select: () -> Unit) {
    val date = LocalDate.ofEpochDay(day.day)
    val rawHeight = 104.dp * stepBarFraction(day.steps, peak)
    val barHeight = if (rawHeight < 2.dp) 2.dp else rawHeight
    Column(
        modifier.testTag(TestTags.stepsBar(index))
            .semantics {
                contentDescription = "${date.format(stepDate)}, ${formatCount(day.steps)} langkah"
            }
            .selectable(selected = selected, role = Role.Tab, onClick = select),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.width(21.dp).height(barHeight).background(
                if (selected) lifeColors.steps else lifeColors.steps.copy(alpha = .30f),
                RoundedCornerShape(8.dp),
            ),
        )
        Spacer(Modifier.height(Spacing.unit))
        Text(
            date.format(stepWeekday),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StepsSource(state: StepsUiState, act: (StepAction) -> Unit, onWatchSetup: () -> Unit) {
    val source: StepSourceDecision = state.source
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) {
        com.personallife.app.core.designsystem.FormSheet("Sumber langkah", { choosing = false }) {
            if (state.readiness.health == com.personallife.app.core.data.fitness.HealthAvailability.AVAILABLE) {
                TextButton({ choosing = false; act(if (state.readiness.healthSteps) StepAction.SYNC else StepAction.REQUEST_HEALTH) }) {
                    Text("Mi Fitness via Health Connect")
                }
            }
            if (state.readiness.sensor != com.personallife.app.core.data.fitness.PhoneSensorState.UNAVAILABLE) {
                TextButton({ choosing = false; act(if (state.readiness.sensor == com.personallife.app.core.data.fitness.PhoneSensorState.PERMISSION_REQUIRED) StepAction.REQUEST_ACTIVITY else StepAction.SYNC) }) {
                    Text("Sensor langkah HP")
                }
            }
            TextButton({ choosing = false; onWatchSetup() }, Modifier.testTag(TestTags.STEPS_WATCH_CONNECT)) {
                Text("Redmi Watch 5 Lite")
            }
        }
    }
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Sumber data", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            SymbolIcon(
                if (source.synced) Symbol.CLOUD_DONE else Symbol.WARNING,
                tint = if (source.synced) lifeColors.success else lifeColors.warning,
                description = if (source.synced) "Tersinkron" else "Perlu perhatian",
            )
        }
        Spacer(Modifier.height(Spacing.unit))
        Text(source.title, Modifier.testTag(TestTags.STEPS_SOURCE), style = MaterialTheme.typography.bodyLarge)
        Text(
            source.detail,
            Modifier.testTag(TestTags.STEPS_SOURCE_STATUS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        source.warning?.let { warning ->
            Spacer(Modifier.height(Spacing.half))
            Text(warning, style = MaterialTheme.typography.bodySmall, color = lifeColors.warning)
        }
        if (!state.today.recorded) {
            TextButton({ choosing = true }, Modifier.testTag(TestTags.STEPS_SYNC), enabled = !state.busy) {
                Text(if (state.busy) "Memeriksa…" else "Sambungkan")
            }
        } else if (source.action != null && source.actionLabel != null) {
            TextButton(
                onClick = { act(source.action) },
                Modifier.testTag(TestTags.STEPS_SYNC),
                enabled = !state.busy,
            ) {
                if (state.busy) {
                    CircularProgressIndicator(Modifier.size(Spacing.iconSmall), strokeWidth = 2.dp)
                    Spacer(Modifier.width(Spacing.unit))
                }
                Text(source.actionLabel)
            }
        }
        if (state.today.recorded) TextButton(onClick = onWatchSetup, Modifier.testTag(TestTags.STEPS_WATCH_CONNECT)) {
            Text(if (state.watchConfigured) "Ubah koneksi jam" else "Sambungkan Redmi Watch 5 Lite")
        }
        state.error?.let { message ->
            Spacer(Modifier.height(Spacing.half))
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}
