package com.personallife.app.feature.you

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personallife.app.core.data.you.*
import com.personallife.app.core.designsystem.*
import com.personallife.app.feature.home.needsFocusConfirmation
import com.personallife.app.core.ui.TestTags

@Composable
fun AppsScreen(model: YouViewModel, back: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var category by rememberSaveable { mutableStateOf<QuickAppCategory?>(null) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var pending by remember { mutableStateOf<QuickApp?>(null) }
    var deleting by remember { mutableStateOf<QuickApp?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    val installed by produceState<List<QuickApp>>(emptyList(), context, com.personallife.app.core.ui.packageRevision()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val pm = context.packageManager
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .filter { it.activityInfo.packageName != context.packageName }
                .distinctBy { it.activityInfo.packageName }
                .map { info ->
                    val kind = when (info.activityInfo.applicationInfo.category) {
                        android.content.pm.ApplicationInfo.CATEGORY_GAME,
                        android.content.pm.ApplicationInfo.CATEGORY_VIDEO,
                        android.content.pm.ApplicationInfo.CATEGORY_AUDIO -> QuickAppCategory.HIBURAN
                        android.content.pm.ApplicationInfo.CATEGORY_SOCIAL -> QuickAppCategory.KOMUNIKASI
                        else -> QuickAppCategory.UTILITAS
                    }
                    QuickApp(name = info.loadLabel(pm).toString(), packageName = info.activityInfo.packageName, position = 0, category = kind)
                }.sortedBy { it.name.lowercase() }
        }
    }
    val other = installed.filter { app -> state.apps.none { it.packageName == app.packageName } &&
        (category == null || app.category == category) && app.name.contains(search.trim(), true) }
    val visible = state.apps.filter { (category == null || it.category == category) && it.name.contains(search.trim(), true) }
    LargeTitleScaffold("Semua Aplikasi", TestTags.YOU_APPS_SCREEN, action = { BackButton(back) }) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.margin), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth().testTag("drawer_search"),
                label = { Text("Cari aplikasi") }, singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                LifeChip("Semua", category == null, TestTags.youAppCategory(0)) { category = null }
                QuickAppCategory.entries.forEachIndexed { index, item ->
                    LifeChip(item.label, category == item, TestTags.youAppCategory(index + 1)) { category = item }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FilledTonalButton({ showPicker = true }, Modifier.testTag(TestTags.YOU_APPS_ADD), enabled = !state.busy) {
                    SymbolIcon(Symbol.ADD); Spacer(Modifier.width(Spacing.half)); Text("Tambah aplikasi")
                }
            }
            if (visible.isEmpty() && other.isEmpty()) EmptyState("Belum ada aplikasi", TestTags.YOU_APPS_EMPTY)
            else LazyColumn(Modifier.fillMaxSize().testTag(TestTags.YOU_APPS_LIST), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                items(other.chunked(4)) { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { app ->
                            Column(Modifier.weight(1f).testTag("drawer_app_${app.packageName}").clickable {
                                if (needsFocusConfirmation(state.focusMode, app.category)) pending = app
                                else if ((context as? Activity)?.launchShortcut(app) != true)
                                    Toast.makeText(context, "Aplikasi tidak tersedia. Periksa instalasi atau hapus pintasannya.", Toast.LENGTH_SHORT).show()
                            }.padding(vertical = Spacing.unit), horizontalAlignment = Alignment.CenterHorizontally) {
                                AppIcon(app.packageName)
                                Text(app.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        repeat(4-row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                if (visible.isNotEmpty()) item { Text("Pintasan", style = MaterialTheme.typography.titleMedium) }
                items(visible, key = { it.id }) { app ->
                    AppManagementRow(if (installed.none { it.packageName == app.packageName })
                            app.copy(name = "Tidak terpasang · ${app.name}") else app, moveUp = { model.moveApp(app.id, -1) }, moveDown = { model.moveApp(app.id, 1) },
                        delete = { deleting = app }, open = {
                            if (needsFocusConfirmation(state.focusMode, app.category)) pending = app
                            else if ((context as? Activity)?.launchShortcut(app) != true) Toast.makeText(context, "Aplikasi tidak tersedia. Periksa instalasi atau hapus pintasannya.", Toast.LENGTH_SHORT).show()
                        })
                }
            }
        }
    }
    if (showPicker) InstalledAppPicker(state.apps, { showPicker = false }) { appName, packageName, selected ->
        model.addApp(appName, packageName, selected); showPicker = false
    }
    pending?.let { app ->
        var remaining by remember(app.id) { mutableIntStateOf(5) }
        LaunchedEffect(app.id) { while (remaining > 0) { kotlinx.coroutines.delay(1000); remaining-- } }
        AlertDialog(modifier = Modifier.semantics { testTagsAsResourceId = true }, onDismissRequest = { pending = null }, title = { Text("Mode Fokus aktif") },
        text = { Text("Buka ${app.name} untuk hiburan?") },
        confirmButton = { TextButton({ pending = null; (context as? Activity)?.launchShortcut(app) }, Modifier.testTag(TestTags.HOME_APPS_CONFIRM), enabled = remaining == 0) { Text(if (remaining > 0) "Tunggu $remaining dtk" else "Tetap Buka") } },
        dismissButton = { TextButton({ pending = null }, Modifier.testTag(TestTags.HOME_APPS_CANCEL)) { Text("Batal") } }) }
    deleting?.let { app -> AlertDialog(modifier = Modifier.semantics { testTagsAsResourceId = true }, onDismissRequest = { deleting = null }, title = { Text("Hapus pintasan?") },
        text = { Text("${app.name} akan dihapus dari daftar pintasan.") },
            confirmButton = { TextButton({ model.removeApp(app.id); deleting = null }, Modifier.testTag(TestTags.YOU_APPS_DELETE_CONFIRM)) { Text("Hapus") } },
        dismissButton = { TextButton({ deleting = null }) { Text("Batal") } }) }
    state.message?.let { message -> LaunchedEffect(message) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show(); model.clearMessage() } }
}

@Composable
private fun AppManagementRow(app: QuickApp, moveUp: () -> Unit, moveDown: () -> Unit, delete: () -> Unit, open: () -> Unit) {
    AppCard {
        Row(Modifier.fillMaxWidth().padding(Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app.packageName)
            Spacer(Modifier.width(Spacing.gap))
            Column(Modifier.weight(1f).clickable(onClick = open)) {
                Text(app.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.category.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = moveUp, modifier = Modifier.testTag(TestTags.youAppAction("up", app.id))) { SymbolIcon(Symbol.ARROW_UPWARD, description = "Naikkan") }
            IconButton(onClick = moveDown, modifier = Modifier.testTag(TestTags.youAppAction("down", app.id))) { SymbolIcon(Symbol.ARROW_DOWNWARD, description = "Turunkan") }
            IconButton(onClick = delete, modifier = Modifier.testTag(TestTags.youAppAction("delete", app.id))) { SymbolIcon(Symbol.DELETE, description = "Hapus") }
        }
    }
}

@Composable
private fun InstalledAppPicker(current: List<QuickApp>, close: () -> Unit, add: (String, String, QuickAppCategory) -> Unit) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(QuickAppCategory.UTILITAS) }
    val installed = remember(context, com.personallife.app.core.ui.packageRevision()) {
        context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.loadLabel(context.packageManager).toString() to it.activityInfo.packageName }
            .filter { it.second != context.packageName }.distinctBy { it.second }.sortedBy { it.first.lowercase() }
    }
    LifeSheet(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().padding(Spacing.margin).semantics { testTagsAsResourceId = true }, verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            Text("Tambah aplikasi", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(query, { query = it.take(100) }, Modifier.fillMaxWidth().testTag(TestTags.YOU_APPS_SEARCH), label = { Text("Cari aplikasi") }, singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                QuickAppCategory.entries.forEachIndexed { i, item -> LifeChip(item.label, category == item, TestTags.youAppPickCategory(i)) { category = item } }
            }
            val results = installed.filter { (name, pkg) -> current.none { it.packageName == pkg } && (name.contains(query, true) || pkg.contains(query, true)) }
            if (results.isEmpty()) EmptyState("Belum ada aplikasi yang cocok", TestTags.YOU_APPS_PICKER_EMPTY)
            else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                items(results, key = { it.second }) { (name, pkg) -> Row(Modifier.fillMaxWidth().testTag(TestTags.youAppPick(pkg)).clickable { add(name, pkg, category) }.padding(vertical = Spacing.half), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(pkg); Spacer(Modifier.width(Spacing.gap)); Text(name, Modifier.weight(1f)); SymbolIcon(Symbol.ADD, description = "Tambah $name")
                } }
            }
        }
    }
}

@Composable
fun ChatScreen(model: YouViewModel, back: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<FavoriteContact?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var messenger by rememberSaveable { mutableStateOf(Messenger.WHATSAPP) }
    LargeTitleScaffold("Chat", TestTags.YOU_CHAT_SCREEN, action = { BackButton(back) }) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.margin), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            Text("Buka aplikasi pesan", style = MaterialTheme.typography.titleLarge)
            state.apps.filter { it.category == QuickAppCategory.KOMUNIKASI }.forEach { app ->
                AppCard(Modifier.fillMaxWidth().clickable {
                    if ((context as? Activity)?.launchShortcut(app) != true) Toast.makeText(context, "Aplikasi tidak tersedia. Periksa instalasi atau hapus pintasannya.", Toast.LENGTH_SHORT).show()
                }) { Row(Modifier.padding(Spacing.gap), verticalAlignment = Alignment.CenterVertically) { AppIcon(app.packageName); Spacer(Modifier.width(Spacing.gap)); Text(app.name, Modifier.weight(1f)); SymbolIcon(Symbol.CHEVRON_RIGHT) } }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Kontak favorit", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                FilledTonalButton({ adding = !adding }, Modifier.testTag(TestTags.YOU_CHAT_ADD)) { SymbolIcon(Symbol.ADD); Spacer(Modifier.width(Spacing.half)); Text("Tambah") }
            }
            if (adding) AppCard {
                Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    OutlinedTextField(name, { name = it.take(80) }, Modifier.fillMaxWidth().testTag(TestTags.YOU_CHAT_NAME), label = { Text("Nama") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                        Messenger.entries.forEachIndexed { i, item -> LifeChip(if (item == Messenger.WHATSAPP) "WhatsApp" else "Telegram", messenger == item, TestTags.youChatMessenger(i)) { messenger = item } }
                    }
                    OutlinedTextField(address, { address = it.take(40) }, Modifier.fillMaxWidth().testTag(TestTags.YOU_CHAT_ADDRESS), label = { Text(if (messenger == Messenger.WHATSAPP) "Nomor telepon" else "Username Telegram") }, singleLine = true)
                    Text("Membuka tautan chat. Pesan tidak dikirim otomatis.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = { model.saveContact(name, messenger, address); name = ""; address = ""; adding = false }, Modifier.testTag(TestTags.YOU_CHAT_SAVE), enabled = !state.busy && name.isNotBlank() && address.isNotBlank()) { Text("Simpan kontak") }
                }
            }
            if (state.contacts.isEmpty()) EmptyState("Belum ada kontak favorit", TestTags.YOU_CONTACTS_EMPTY)
            else LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                items(state.contacts, key = { it.id }) { contact ->
                    AppCard { Row(Modifier.fillMaxWidth().padding(Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(contact.name, style = MaterialTheme.typography.titleMedium); Text(if (contact.messenger == Messenger.WHATSAPP) "WhatsApp" else "Telegram", style = MaterialTheme.typography.bodySmall) }
                        TextButton(onClick = { if ((context as? Activity)?.openChat(contact) != true) Toast.makeText(context, "Tautan chat tidak dapat dibuka.", Toast.LENGTH_SHORT).show() }, modifier = Modifier.testTag(TestTags.youChatAction("open", contact.id))) { Text("Buka") }
                        IconButton({ deleting = contact }, Modifier.testTag(TestTags.youChatAction("delete", contact.id))) { SymbolIcon(Symbol.DELETE, description = "Hapus") }
                    } }
                }
            }
        }
    }
    deleting?.let { contact -> AlertDialog(modifier = Modifier.semantics { testTagsAsResourceId = true }, onDismissRequest = { deleting = null }, title = { Text("Hapus kontak?") },
        confirmButton = { TextButton({ model.removeContact(contact.id); deleting = null }, Modifier.testTag(TestTags.YOU_CHAT_DELETE_CONFIRM)) { Text("Hapus") } },
        dismissButton = { TextButton({ deleting = null }) { Text("Batal") } }) }
    state.message?.let { message -> LaunchedEffect(message) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show(); model.clearMessage() } }
}

@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val icon = remember(packageName) { runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap().asImageBitmap() }.getOrNull() }
    if (icon != null) Image(icon, null, Modifier.size(Spacing.circle)) else Surface(Modifier.size(Spacing.circle), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) { Box(contentAlignment = Alignment.Center) { SymbolIcon(Symbol.SMARTPHONE) } }
}

@Composable
private fun BackButton(back: () -> Unit) {
    IconButton(onClick = back, modifier = Modifier.testTag(TestTags.YOU_BACK)) { SymbolIcon(Symbol.ARROW_BACK, description = "Kembali") }
}
