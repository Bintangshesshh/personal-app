package com.personallife.app.feature.home

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.graphics.drawable.toBitmap
import com.personallife.app.core.data.you.QuickApp
import com.personallife.app.core.data.you.QuickAppCategory
import com.personallife.app.core.data.you.launchShortcut
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun needsFocusConfirmation(enabled: Boolean, category: QuickAppCategory): Boolean = enabled && category == QuickAppCategory.HIBURAN

@Composable
fun HomeShortcuts(state: DashboardState, model: HomeViewModel, busy: Boolean) {
    val context = LocalContext.current
    var selected by rememberSaveable { mutableStateOf<QuickAppCategory?>(null) }
    var pending by remember { mutableStateOf<QuickApp?>(null) }
    var picker by rememberSaveable { mutableStateOf(false) }
    fun launch(app: QuickApp) {
        if ((context as? Activity)?.launchShortcut(app) != true) Toast.makeText(context, "Aplikasi tidak tersedia. Periksa pintasan di You.", Toast.LENGTH_SHORT).show()
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Pintasan", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text("Mode Fokus", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(Spacing.unit))
            Switch(state.focusMode, model::setFocusMode, Modifier.testTag(TestTags.HOME_FOCUS_TOGGLE), enabled = !busy,
                thumbContent = {}, colors = SwitchDefaults.colors(
                    uncheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                    uncheckedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                ))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
            LifeChip("Semua", selected == null, TestTags.homeCategory(0)) { selected = null }
            QuickAppCategory.entries.forEachIndexed { index, category ->
                LifeChip(category.label, selected == category, TestTags.homeCategory(index + 1)) { selected = category }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag(TestTags.HOME_APPS_STRIP),
            horizontalArrangement = Arrangement.spacedBy(Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
            val visible = state.apps.filter { selected == null || it.category == selected }
            visible.forEach { app ->
                Column(Modifier.width(60.dp).testTag(TestTags.homeApp(app.id)).clickable {
                    if (needsFocusConfirmation(state.focusMode, app.category)) pending = app else launch(app)
                }, horizontalAlignment = Alignment.CenterHorizontally) {
                    InstalledIcon(app.packageName, app.name)
                    Spacer(Modifier.height(Spacing.half))
                    Text(app.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (visible.isEmpty()) Text("Belum ada pintasan", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.width(60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                RoundIconButton(Symbol.ADD, "Tambah aplikasi", TestTags.HOME_APPS_ADD, enabled = !busy) { picker = true }
                Text("Tambah", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
    pending?.let { app ->
        AlertDialog(modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { pending = null }, title = { Text("Mode Fokus aktif") },
            text = { Text("Buka ${app.name} untuk hiburan?") },
            confirmButton = { TextButton({ pending = null; launch(app) }, Modifier.testTag(TestTags.HOME_APPS_CONFIRM)) { Text("Tetap Buka") } },
            dismissButton = { TextButton({ pending = null }, Modifier.testTag(TestTags.HOME_APPS_CANCEL)) { Text("Batal") } })
    }
    if (picker) AddShortcutSheet(state.apps, selected ?: QuickAppCategory.UTILITAS, { picker = false }) { name, packageName, category ->
        model.addShortcut(name, packageName, category)
        picker = false
    }
}

private data class InstalledApp(val name: String, val packageName: String)

@Composable
private fun AddShortcutSheet(
    current: List<QuickApp>, initialCategory: QuickAppCategory, close: () -> Unit,
    add: (String, String, QuickAppCategory) -> Unit,
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    val installed by produceState<List<InstalledApp>?>(null, context, com.personallife.app.core.ui.packageRevision()) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { InstalledApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                .filter { it.packageName != context.packageName }
                .distinctBy { it.packageName }.sortedBy { it.name.lowercase() }
        }
    }
    LifeSheet(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().padding(Spacing.margin).semantics { testTagsAsResourceId = true },
            verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            Text("Tambah aplikasi", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(query, { query = it.take(100) }, Modifier.fillMaxWidth().testTag("apps_search"),
                label = { Text("Cari aplikasi") }, singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                QuickAppCategory.entries.forEachIndexed { index, item -> LifeChip(item.label, item == category, "apps_category_$index") { category = item } }
            }
            val available = installed.orEmpty().filter { app -> current.none { it.packageName == app.packageName } &&
                (app.name.contains(query.trim(), true) || app.packageName.contains(query.trim(), true)) }
            Box(Modifier.fillMaxWidth().height(Spacing.ring * 3), contentAlignment = Alignment.Center) {
                if (installed == null) CircularProgressIndicator()
                else if (available.isEmpty()) EmptyState("Belum ada aplikasi yang cocok", "apps_empty")
                else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    items(available, key = { it.packageName }) { app ->
                        Row(Modifier.fillMaxWidth().testTag("apps_pick_${app.packageName}")
                            .clickable { add(app.name, app.packageName, category) }.padding(vertical = Spacing.half),
                            verticalAlignment = Alignment.CenterVertically) {
                            InstalledIcon(app.packageName)
                            Spacer(Modifier.width(Spacing.gap))
                            Text(app.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            SymbolIcon(Symbol.ADD, description = "Tambah ${app.name}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledIcon(packageName: String, name: String? = null) {
    val context = LocalContext.current
    val bitmap = remember(packageName, context) {
        try { context.packageManager.getApplicationIcon(packageName).toBitmap().asImageBitmap() }
        catch (_: PackageManager.NameNotFoundException) { null }
    }
    if (bitmap != null) Image(bitmap, contentDescription = null, Modifier.size(52.dp))
    else Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(52.dp)) {
        Box(contentAlignment = Alignment.Center) {
            if (name.isNullOrBlank()) SymbolIcon(Symbol.SMARTPHONE)
            else Text(name.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
