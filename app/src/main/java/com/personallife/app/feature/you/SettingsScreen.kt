package com.personallife.app.feature.you

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.you.MaterialMode
import com.personallife.app.core.data.you.ThemeMode
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags

@Composable
fun SettingsScreen(model: YouViewModel, back: () -> Unit, openBackup: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(state.profile.name) }
    var academic by rememberSaveable { mutableStateOf(state.targets.academic.toString()) }
    var coding by rememberSaveable { mutableStateOf(state.targets.coding.toString()) }
    var reading by rememberSaveable { mutableStateOf(state.targets.reading.toString()) }
    var workout by rememberSaveable { mutableStateOf(state.targets.workout.toString()) }
    var water by rememberSaveable { mutableStateOf(state.waterTarget.toString()) }
    LaunchedEffect(state.profile.name) { name = state.profile.name }
    LaunchedEffect(state.targets, state.waterTarget) {
        academic = state.targets.academic.toString(); coding = state.targets.coding.toString()
        reading = state.targets.reading.toString(); workout = state.targets.workout.toString(); water = state.waterTarget.toString()
    }
    val values = listOf(academic, coding, reading, workout, water).map { it.toIntOrNull() }
    val targetsValid = values.take(4).all { it != null && it in 1..9999 } && values.last()?.let { it in 1..99 } == true
    LargeTitleScaffold("Pengaturan", TestTags.YOU_SETTINGS_SCREEN, action = {
        IconButton(onClick = back, modifier = Modifier.testTag(TestTags.YOU_BACK)) { SymbolIcon(Symbol.ARROW_BACK, description = "Kembali") }
    }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            AppCard {
                Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                    Text("Profil", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth().testTag(TestTags.YOU_PROFILE_NAME), label = { Text("Nama") }, singleLine = true)
                    TextButton(onClick = { model.saveProfile(name) }, modifier = Modifier.testTag(TestTags.YOU_PROFILE_SAVE), enabled = !state.busy && name.isNotBlank()) { Text("Simpan nama") }
                }
            }
            AppCard {
                Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                    Text("Tampilan", style = MaterialTheme.typography.titleLarge)
                    Text("Tema", style = MaterialTheme.typography.titleMedium)
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        Row(Modifier.fillMaxWidth().clickable { model.setTheme(mode) }.testTag(TestTags.youTheme(index)), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(when (mode) { ThemeMode.SYSTEM -> "Ikuti perangkat"; ThemeMode.LIGHT -> "Terang"; ThemeMode.DARK -> "Gelap" })
                            RadioButton(mode == state.theme, null)
                        }
                    }
                    Text("Material", style = MaterialTheme.typography.titleMedium)
                    MaterialMode.entries.forEachIndexed { index, mode ->
                        Row(Modifier.fillMaxWidth().clickable { model.setMaterial(mode) }.testTag(TestTags.youMaterial(index)), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (mode == MaterialMode.TINTED) "Tinted" else "Solid")
                            RadioButton(mode == state.material, null)
                        }
                    }
                }
            }
            AppCard {
                Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    Text("Target harian", style = MaterialTheme.typography.titleLarge)
                    TargetField("Akademik · menit", academic, { academic = it }, TestTags.YOU_TARGET_ACADEMIC)
                    TargetField("Coding · menit", coding, { coding = it }, TestTags.YOU_TARGET_CODING)
                    TargetField("Baca · halaman", reading, { reading = it }, TestTags.YOU_TARGET_READING)
                    TargetField("Olahraga · set", workout, { workout = it }, TestTags.YOU_TARGET_WORKOUT)
                    TargetField("Air · gelas", water, { water = it }, TestTags.YOU_TARGET_WATER)
                    Button(onClick = {
                        val parsed = values.map { it!! }
                        model.saveTargets(PillarTargets(parsed[0], parsed[1], parsed[2], parsed[3]), parsed[4])
                    }, Modifier.fillMaxWidth().testTag(TestTags.YOU_TARGET_SAVE), enabled = !state.busy && targetsValid) { Text("Simpan target") }
                }
            }
            OutlinedButton(onClick = openBackup, Modifier.fillMaxWidth().testTag(TestTags.YOU_BACKUP_OPEN)) { Text("Backup dan pemulihan") }
            AppCard {
                Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    Text("Izin aplikasi", style = MaterialTheme.typography.titleLarge)
                    Text("Kelola izin melalui pengaturan Android. Izin langkah dan Health Connect dapat berubah sesuai perangkat.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                        }.recoverCatching {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS))
                        }
                    }, Modifier.testTag(TestTags.YOU_PERMISSION_OPEN)) { Text("Buka izin Android") }
                }
            }
            AppCard {
                Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    Text("Panduan baterai Xiaomi", Modifier.testTag(TestTags.YOU_BATTERY_GUIDE), style = MaterialTheme.typography.titleLarge)
                    Text("Untuk membantu pelacakan lokasi di latar belakang:")
                    Text("1. Aktifkan Autostart untuk Personal Life.")
                    Text("2. Pilih penghemat baterai ‘Tanpa batasan’.")
                    Text("3. Kunci aplikasi di Recent apps.")
                    Text("4. Untuk pelacakan rute, izinkan lokasi ‘Izinkan sepanjang waktu’.")
                    Text("Label menu dapat berbeda menurut versi HyperOS/MIUI.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TargetField(label: String, value: String, onValue: (String) -> Unit, tag: String) {
    OutlinedTextField(value, { onValue(it.filter(Char::isDigit).take(4)) }, Modifier.fillMaxWidth().testTag(tag), label = { Text(label) }, singleLine = true)
}
