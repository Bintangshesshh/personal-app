package com.personallife.app.feature.you

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Composable
fun BackupScreen(model: YouViewModel, back: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val json = withContext(Dispatchers.IO) { model.exportBackup() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                        ?: error("Berkas tidak dapat ditulis.")
                }
                model.recordBackup(uri.toString())
            } catch (_: Exception) { error = "Backup gagal dibuat. Periksa ruang penyimpanan dan coba lagi." }
            finally { busy = false }
        }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= MAX_BACKUP_BYTES) { "Berkas backup terlalu besar." }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray().toString(Charsets.UTF_8)
                    } ?: error("Berkas tidak dapat dibaca.")
                }
                val root = JSONObject(json)
                val schema = root.getInt("schemaVersion")
                require(root.getInt("format") == 1 && schema in 3..com.personallife.app.core.data.BACKUP_VERSION && root.getInt("schema") == schema)
                pending = json to schema
            } catch (_: Exception) { error = "File JSON tidak valid atau tidak didukung." }
            finally { busy = false }
        }
    }
    LargeTitleScaffold("Backup dan pemulihan", TestTags.YOU_BACKUP_SCREEN, action = {
        IconButton(onClick = back, modifier = Modifier.testTag(TestTags.YOU_BACK)) { SymbolIcon(Symbol.ARROW_BACK, description = "Kembali") }
    }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            AppCard {
                Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                    Text("Simpan data lokal", style = MaterialTheme.typography.titleLarge)
                    Text("File JSON berisi jurnal, tugas, fokus, nutrisi, workout, langkah, pintasan, kontak, lampiran foto, dan pengaturan.")
                    Text("Simpan file di tempat aman. Data aplikasi tetap offline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = { saveLauncher.launch("personal-life-${LocalDate.now()}.json") }, Modifier.fillMaxWidth().testTag(TestTags.YOU_BACKUP_EXPORT), enabled = !busy) {
                        Text(if (busy) "Memproses…" else "Ekspor JSON")
                    }
                }
            }
            AppCard {
                Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                    Text("Pulihkan backup", style = MaterialTheme.typography.titleLarge)
                    Text("Pemulihan mengganti data lokal saat ini. Pastikan memilih file JSON dari Personal Life.")
                    OutlinedButton(onClick = { openLauncher.launch(arrayOf("application/json", "text/*")) }, Modifier.fillMaxWidth().testTag(TestTags.YOU_BACKUP_IMPORT), enabled = !busy) { Text("Pilih file JSON") }
                }
            }
            Text("Backup terakhir: ${stateBackupLabel(state)}", Modifier.testTag(TestTags.YOU_BACKUP_STATUS), style = MaterialTheme.typography.bodySmall)
        }
    }
    pending?.let { (json, schema) -> AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = { pending = null },
        title = { Text("Timpa data lokal?") },
        text = { Text("Backup skema $schema akan memulihkan semua data dan pengaturan yang tercantum. Data saat ini akan diganti.") },
        confirmButton = { TextButton(onClick = {
            pending = null
            scope.launch {
                busy = true
                try { model.restoreBackup(json); error = "Backup berhasil dipulihkan." }
                catch (_: Exception) { error = "Backup tidak valid atau pemulihan gagal. Periksa data yang tampil sebelum melanjutkan." }
                finally { busy = false }
            }
        }, modifier = Modifier.testTag(TestTags.YOU_BACKUP_CONFIRM)) { Text("Pulihkan") } },
        dismissButton = { TextButton(onClick = { pending = null }, modifier = Modifier.testTag(TestTags.YOU_BACKUP_CANCEL)) { Text("Batal") } },
    ) }
    error?.let { message -> AlertDialog(onDismissRequest = { error = null }, title = { Text("Backup") }, text = { Text(message) }, confirmButton = { TextButton({ error = null }) { Text("Tutup") } }) }
}

private fun stateBackupLabel(state: YouAppsState): String = state.backup.lastSuccess?.let { "${java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()}" } ?: "belum ada"

private const val MAX_BACKUP_BYTES = 64 * 1024 * 1024
