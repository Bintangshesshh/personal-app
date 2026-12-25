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
    val file = remember(context) { android.util.AtomicFile(java.io.File(context.noBackupFilesDir, "personal-life.json")) }
    var saved by remember { mutableLongStateOf(file.baseFile.lastModified()) }
    fun localBackup(restore: Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                if (restore) {
                    val pair = withContext(Dispatchers.IO) {
                        val json = file.readFully().toString(Charsets.UTF_8)
                        val root = JSONObject(json)
                        val schema = root.getInt("schemaVersion")
                        require(root.getInt("format") == 1 && schema in 3..com.personallife.app.core.data.BACKUP_VERSION &&
                            root.getInt("schema") == schema)
                        json to schema
                    }
                    pending = pair
                } else {
                    saved = withContext(Dispatchers.IO) {
                        val data = model.exportBackup().toByteArray(Charsets.UTF_8)
                        require(data.size <= MAX_BACKUP_BYTES)
                        val output = file.startWrite()
                        try {
                            output.write(data)
                            file.finishWrite(output)
                        } catch (failure: Throwable) {
                            file.failWrite(output)
                            throw failure
                        }
                        file.baseFile.lastModified()
                    }
                    error = "Backup lokal tersimpan."
                }
            } catch (_: Exception) { error = "Backup lokal gagal. Periksa data dan ruang penyimpanan." }
            finally { busy = false }
        }
    }
    ParityPage("Backup dan Restore", back, TestTags.YOU_BACKUP_SCREEN) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            AppCard(hero = true, tinted = true, padding = PaddingValues(Spacing.margin)) {
                SymbolIcon(Symbol.CLOUD_DONE)
                Text(if (saved == 0L) "Belum ada salinan" else "Salinan · ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(saved))}",
                    Modifier.testTag(TestTags.YOU_BACKUP_STATUS), style = MaterialTheme.typography.titleLarge)
                Text("Satu cadangan di perangkat ini. Salinan ikut hilang jika aplikasi dihapus.", style = MaterialTheme.typography.bodySmall)
            }
            LifeCta("Buat backup", "backup_create", enabled = !busy) { localBackup(false) }
            LifeCta("Restore data", "backup_restore", enabled = !busy && saved > 0) { localBackup(true) }
            Text("Pindahkan data", style = MaterialTheme.typography.titleLarge)
            Text("Berkas JSON berisi jurnal dan aktivitas pribadi. Simpan di tempat yang aman.", style = MaterialTheme.typography.bodyMedium)
            AppCard {
                Box(Modifier.testTag(TestTags.YOU_BACKUP_EXPORT)) {
                    TextButton({ saveLauncher.launch("personal-life-${LocalDate.now()}.json") },
                        Modifier.fillMaxWidth().testTag("backup_export"), enabled = !busy) {
                        SymbolIcon(Symbol.DOWNLOAD)
                            Spacer(Modifier.width(Spacing.half))
                            Text("Ekspor JSON", Modifier.weight(1f)); SymbolIcon(Symbol.CHEVRON_RIGHT)
                    }
                }
                HorizontalDivider()
                Box(Modifier.testTag(TestTags.YOU_BACKUP_IMPORT)) {
                    Box(Modifier.testTag("backup_file")) {
                        TextButton({ openLauncher.launch(arrayOf("application/json", "text/*")) },
                            Modifier.fillMaxWidth().testTag("backup_import"), enabled = !busy) {
                            SymbolIcon(Symbol.UPLOAD)
                            Spacer(Modifier.width(Spacing.half))
                            Text("Impor JSON", Modifier.weight(1f)); SymbolIcon(Symbol.CHEVRON_RIGHT)
                        }
                    }
                }
            }
            Text("Ekspor terakhir · ${stateBackupLabel(state)}", style = MaterialTheme.typography.bodySmall)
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
    error?.let { message -> LaunchedEffect(message) {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
        error = null
    } }
}

private fun stateBackupLabel(state: YouAppsState): String = state.backup.lastSuccess?.let { "${java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()}" } ?: "belum ada"

private const val MAX_BACKUP_BYTES = 64 * 1024 * 1024
