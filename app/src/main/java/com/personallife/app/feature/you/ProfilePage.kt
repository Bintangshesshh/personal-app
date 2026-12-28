package com.personallife.app.feature.you

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import android.widget.Toast

@Composable
fun EditProfilePage(model: YouViewModel, back: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(state.profile.name) }
    var academic by rememberSaveable { mutableStateOf(state.targets.academic.toString()) }
    var coding by rememberSaveable { mutableStateOf(state.targets.coding.toString()) }
    var reading by rememberSaveable { mutableStateOf(state.targets.reading.toString()) }
    var workout by rememberSaveable { mutableStateOf(state.targets.workout.toString()) }
    var water by rememberSaveable { mutableStateOf(state.waterTarget.toString()) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            model.saveProfilePhoto(uri.toString())
        }
    }
    LaunchedEffect(state.profile.name) { name = state.profile.name }
    LaunchedEffect(state.targets, state.waterTarget) {
        academic = state.targets.academic.toString(); coding = state.targets.coding.toString()
        reading = state.targets.reading.toString(); workout = state.targets.workout.toString(); water = state.waterTarget.toString()
    }
    val values = listOf(academic, coding, reading, workout, water).map { it.toIntOrNull() }
    val targetsValid = values.take(4).all { it != null && it in 1..9999 } && values.last()?.let { it in 1..99 } == true
    ParityPage("Profil dan target", back, "you_profile_edit_screen") {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            ProfileAvatar(Modifier.align(Alignment.CenterHorizontally).size(76.dp), name = state.profile.name, photoUri = state.profile.photoUri, size = 76.dp)
            TextButton(
                onClick = { photoPicker.launch(arrayOf("image/*")) },
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag("you_profile_change_photo"),
            ) { Text("Ganti foto") }
            Box(Modifier.testTag(TestTags.YOU_PROFILE_NAME)) {
                FormInput("Nama", "profile_name", name, "Nama") { name = it.take(40) }
            }
            Text("Target harian", style = MaterialTheme.typography.titleLarge)
            if (!targetsValid) Text("Gunakan 1 sampai 9.999 untuk pilar dan 1 sampai 99 gelas untuk air.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            Box(Modifier.testTag(TestTags.YOU_TARGET_ACADEMIC)) {
                NumberInput("Akademik (mnt)", "profile_academic", academic, 4) { academic = it }
            }
            Box(Modifier.testTag(TestTags.YOU_TARGET_CODING)) {
                NumberInput("Coding (mnt)", "profile_coding", coding, 4) { coding = it }
            }
            Box(Modifier.testTag(TestTags.YOU_TARGET_READING)) {
                NumberInput("Baca (halaman)", "profile_reading", reading, 4) { reading = it }
            }
            Box(Modifier.testTag(TestTags.YOU_TARGET_WORKOUT)) {
                NumberInput("Olahraga (set)", "profile_workout", workout, 4) { workout = it }
            }
            Box(Modifier.testTag(TestTags.YOU_TARGET_WATER)) {
                NumberInput("Minum air (gelas)", "profile_water", water, 2) { water = it }
            }
        }
        Box(Modifier.testTag(TestTags.YOU_PROFILE_SAVE).padding(bottom = Spacing.gap)) {
            Box(Modifier.testTag(TestTags.YOU_TARGET_SAVE)) {
                LifeCta("Simpan", "profile_save", enabled = !state.busy && name.isNotBlank() && targetsValid) {
                    val n = values.requireNoNulls()
                    model.saveProfileTargets(name, PillarTargets(n[0], n[1], n[2], n[3]), n[4])
                }
            }
        }
    }
    state.message?.let { msg -> LaunchedEffect(msg) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        model.clearMessage()
    } }
}
