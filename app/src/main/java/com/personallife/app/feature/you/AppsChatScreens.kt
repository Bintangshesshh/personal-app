package com.personallife.app.feature.you

import android.app.Activity
import android.content.pm.LauncherApps
import android.os.UserHandle
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.compose.BackHandler
import com.personallife.app.core.data.task.Pillar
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
fun AppsScreen(model: YouViewModel, pillars: com.personallife.app.feature.focus.PillarViewModel, back: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editing by rememberSaveable { mutableStateOf(false) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var pending by remember { mutableStateOf<QuickApp?>(null) }
    var deleting by remember { mutableStateOf<QuickApp?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    val loadedApps = launcherApplications()
    val installed = loadedApps.orEmpty()
    val shortcuts = remember(state.apps) { state.apps.associateBy { it.packageName } }
    val apps = (installed.map { shortcuts[it.packageName] ?: it } +
        state.apps.filter { app -> installed.none { it.packageName == app.packageName } })
        .filter { it.name.contains(search.trim(), true) || it.packageName.contains(search.trim(), true) }
        .sortedWith(compareBy<QuickApp> { shortcuts[it.packageName]?.position ?: Int.MAX_VALUE }
            .thenBy { it.name.lowercase() })
    fun open(app: QuickApp) {
        if ((context as? Activity)?.launchShortcut(app) != true)
            Toast.makeText(context, "Aplikasi tidak terpasang. Periksa pintasan.", Toast.LENGTH_SHORT).show()
    }
    fun exit() { if (editing) editing = false else back() }
    BackHandler(editing) { editing = false }
    ParityPage(if (editing) "Edit pintasan" else "Semua Aplikasi", ::exit, TestTags.YOU_APPS_SCREEN, action = {
        TextButton({ editing = !editing }, Modifier.testTag("apps_edit")) {
            Text(if (editing) "Selesai" else "Edit pintasan")
        }
    }) {
        if (editing) {
            if (state.apps.size > 1) Text("Geser pegangan atau gunakan panah untuk mengurutkan pintasan di Home.", style = MaterialTheme.typography.bodyMedium)
        } else {
            Box(Modifier.testTag("drawer_search")) {
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth().testTag("app_search"),
                    leadingIcon = { SymbolIcon(Symbol.SEARCH) }, shape = androidx.compose.foundation.shape.CircleShape,
                    trailingIcon = { if (search.isNotEmpty()) IconButton({ search = "" }, Modifier.testTag("app_clear")) {
                        SymbolIcon(Symbol.CLOSE, description = "Hapus pencarian")
                    } }, placeholder = { Text("Cari aplikasi") }, singleLine = true)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mode Fokus", style = MaterialTheme.typography.titleMedium)
                    Text(if (state.focusMode) "Hiburan dijeda 5 detik" else "Semua aplikasi dapat dibuka",
                        style = MaterialTheme.typography.bodySmall)
                }
                Switch(state.focusMode, model::setFocusMode, Modifier.testTag("drawer_focus_toggle"))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Pintasan · ${state.apps.size}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Box(Modifier.testTag(TestTags.YOU_APPS_ADD)) {
                FilledTonalButton({ showPicker = true }, Modifier.testTag("apps_add"), enabled = !state.busy) {
                    SymbolIcon(Symbol.ADD)
                    Text(" Tambah")
                }
            }
        }
        AppCard(Modifier.weight(1f, fill = false).testTag("you_apps_grid")) {
            LazyColumn(Modifier.fillMaxWidth().testTag(TestTags.YOU_APPS_LIST).padding(horizontal = Spacing.gap)) {
                if (editing) {
                    items(state.apps, key = { it.id }) { app ->
                        AppManagementRow(app, { model.moveApp(app.id, it) }, { deleting = app })
                        HorizontalDivider()
                    }
                    if (state.apps.isEmpty()) item {
                        Column(Modifier.fillMaxWidth().padding(Spacing.margin), horizontalAlignment = Alignment.CenterHorizontally) {
                            EmptyCards()
                            Text("Pilih aplikasi pertamamu", style = MaterialTheme.typography.titleMedium)
                            Text("Ketuk Tambah untuk menaruhnya di Home.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    item {
                        if (loadedApps == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                        else if (apps.isEmpty()) EmptyState(if (search.isBlank()) "Belum ada aplikasi"
                            else "Tidak ada aplikasi yang cocok", TestTags.YOU_APPS_EMPTY)
                    }
                    items(apps, key = { it.packageName }) { app ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).testTag("drawer_app_${app.packageName}").clickable {
                            if (needsFocusConfirmation(state.focusMode, app.category)) pending = app else open(app)
                        }, horizontalArrangement = Arrangement.spacedBy(Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(app.packageName)
                            Column(Modifier.weight(1f)) {
                                Text(app.name, style = MaterialTheme.typography.titleSmall)
                                if (loadedApps != null && installed.none { it.packageName == app.packageName })
                                    Text("Tidak terpasang", style = MaterialTheme.typography.labelSmall)
                                else if (app.packageName in shortcuts)
                                    Text("Pintasan Home", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (app.category == QuickAppCategory.HIBURAN)
                                Text("Hiburan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            SymbolIcon(Symbol.CHEVRON_RIGHT)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
    if (showPicker) InstalledAppPicker(state.apps, { showPicker = false }) { appName, packageName, selected ->
        model.addApp(appName, packageName, selected); showPicker = false
    }
    pending?.let { app ->
        val progress by pillars.state.collectAsStateWithLifecycle()
        FocusPause(app, progress, { pending = null }) { pending = null; open(app) }
    }
    deleting?.let { app -> AlertDialog(modifier = Modifier.semantics { testTagsAsResourceId = true }, onDismissRequest = { deleting = null }, title = { Text("Hapus pintasan?") },
        text = { Text("${app.name} akan dihapus dari daftar pintasan.") },
            confirmButton = { TextButton({ model.removeApp(app.id); deleting = null }, Modifier.testTag(TestTags.YOU_APPS_DELETE_CONFIRM)) { Text("Hapus") } },
        dismissButton = { TextButton({ deleting = null }) { Text("Batal") } }) }
    state.message?.let { message -> LaunchedEffect(message) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show(); model.clearMessage() } }
}

@Composable
private fun AppManagementRow(app: QuickApp, move: (Int) -> Unit, delete: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.testTag(TestTags.youAppAction("delete", app.id))) {
            IconButton(delete, Modifier.testTag("apps_remove_${app.id}")) { SymbolIcon(Symbol.REMOVE, description = "Hapus") }
        }
        AppIcon(app.packageName)
        Text(app.name, Modifier.weight(1f).padding(start = Spacing.half), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.testTag(TestTags.youAppAction("up", app.id))) {
            IconButton({ move(-1) }, Modifier.size(40.dp).testTag("apps_up_${app.id}")) { SymbolIcon(Symbol.ARROW_UPWARD, description = "Naikkan") }
        }
        Box(Modifier.testTag(TestTags.youAppAction("down", app.id))) {
            IconButton({ move(1) }, Modifier.size(40.dp).testTag("apps_down_${app.id}")) { SymbolIcon(Symbol.ARROW_DOWNWARD, description = "Turunkan") }
        }
        Box(Modifier.size(44.dp).testTag("apps_drag_${app.id}").pointerInput(app.id) {
            var y = 0f
            detectVerticalDragGestures(onDragStart = { y = 0f }, onDragEnd = {
                move(kotlin.math.round(y / 64.dp.toPx()).toInt())
            }) { change, amount -> change.consume(); y += amount }
        }, contentAlignment = Alignment.Center) { SymbolIcon(Symbol.DRAG_HANDLE, description = "Geser") }
    }
}

@Composable
private fun launcherApplications(): List<QuickApp>? {
    val context = LocalContext.current
    val launcher = remember(context) { context.getSystemService(LauncherApps::class.java) }
    var version by remember { mutableIntStateOf(0) }
    DisposableEffect(launcher) {
        val listener = object : LauncherApps.Callback() {
            override fun onPackageAdded(name: String, user: UserHandle) { version++ }
            override fun onPackageChanged(name: String, user: UserHandle) { version++ }
            override fun onPackageRemoved(name: String, user: UserHandle) { version++ }
            override fun onPackagesAvailable(names: Array<out String>, user: UserHandle, replacing: Boolean) { version++ }
            override fun onPackagesUnavailable(names: Array<out String>, user: UserHandle, replacing: Boolean) { version++ }
        }
        launcher.registerCallback(listener)
        onDispose { launcher.unregisterCallback(listener) }
    }
    return produceState<List<QuickApp>?>(null, version, com.personallife.app.core.ui.packageRevision()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            launcher.getActivityList(null, android.os.Process.myUserHandle())
                .distinctBy { it.componentName.packageName }.filter { it.componentName.packageName != context.packageName }
                .map { info ->
                    val kind = when (info.applicationInfo.category) {
                        android.content.pm.ApplicationInfo.CATEGORY_GAME,
                        android.content.pm.ApplicationInfo.CATEGORY_VIDEO,
                        android.content.pm.ApplicationInfo.CATEGORY_AUDIO -> QuickAppCategory.HIBURAN
                        android.content.pm.ApplicationInfo.CATEGORY_SOCIAL -> QuickAppCategory.KOMUNIKASI
                        else -> QuickAppCategory.UTILITAS
                    }
                    QuickApp(name = info.label.toString(), packageName = info.componentName.packageName, position = 0, category = kind)
                }
        }
    }.value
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
    if (adding) FormSheet("Kontak baru", { adding = false }) {
        val phone = messenger == Messenger.WHATSAPP
        val valid = contactAddress(messenger, address) != null
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            Messenger.entries.forEachIndexed { i, item ->
                LifeChip(if (item == Messenger.WHATSAPP) "WhatsApp" else "Telegram",
                    messenger == item, TestTags.youChatMessenger(i)) { messenger = item }
            }
        }
        OutlinedTextField(name, { name = it.take(80) }, Modifier.fillMaxWidth().testTag(TestTags.YOU_CHAT_NAME),
            label = { Text("Nama") }, singleLine = true)
        OutlinedTextField(address, { address = it.take(40) }, Modifier.fillMaxWidth().testTag(TestTags.YOU_CHAT_ADDRESS),
            label = { Text(if (phone) "Nomor telepon" else "Username Telegram") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType =
                if (phone) androidx.compose.ui.text.input.KeyboardType.Phone else androidx.compose.ui.text.input.KeyboardType.Text),
            isError = address.isNotEmpty() && !valid, singleLine = true,
            supportingText = { Text(if (phone) "6–15 digit dengan kode negara, misalnya +62."
                else "5–32 huruf, angka atau garis bawah. Boleh diawali @.") })
        LifeCta("Simpan kontak", TestTags.YOU_CHAT_SAVE, enabled = !state.busy && name.isNotBlank() && valid) {
            model.saveContact(name, messenger, address) { name = ""; address = ""; adding = false }
        }
    }
    ParityPage("Chat", back, TestTags.YOU_CHAT_SCREEN) {
        val messaging = listOf("WhatsApp" to "com.whatsapp", "Telegram" to "org.telegram.messenger").map { (label, pkg) ->
            QuickApp(name = label, packageName = pkg, category = QuickAppCategory.KOMUNIKASI, position = 0)
        }
        val others = state.apps.filter { app -> app.category == QuickAppCategory.KOMUNIKASI &&
            messaging.none { it.packageName == app.packageName || it.name == app.name } }
        LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                    (messaging + others).forEachIndexed { index, app ->
                        AppCard(Modifier.width(158.dp).testTag("chat_open_${index + 1}").clickable {
                            if ((context as? Activity)?.launchShortcut(app) != true)
                                Toast.makeText(context, "Aplikasi tidak tersedia.", Toast.LENGTH_SHORT).show()
                        }, padding = PaddingValues(Spacing.gap)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppIcon(app.packageName)
                                Spacer(Modifier.width(Spacing.unit))
                                Text(app.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Kontak favorit", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    FilledTonalButton({ adding = true }, Modifier.testTag(TestTags.YOU_CHAT_ADD)) {
                        SymbolIcon(Symbol.ADD)
                        Text(" Tambah")
                    }
                }
            }
            if (state.contacts.isEmpty()) item {
                AppCard(padding = PaddingValues(Spacing.margin)) {
                    EmptyCards(Modifier.align(Alignment.CenterHorizontally), chat = true)
                    EmptyState("Belum ada kontak favorit", TestTags.YOU_CONTACTS_EMPTY)
                    Text("Tambahkan orang yang sering kamu hubungi. Ketuk namanya untuk membuka chat tanpa mengirim pesan.",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            items(state.contacts, key = { it.id }) { contact ->
                Surface(Modifier.fillMaxWidth().testTag("chat_contact_${contact.id}").clickable {
                    if ((context as? Activity)?.openChat(contact) != true)
                        Toast.makeText(context, "Tautan chat tidak dapat dibuka.", Toast.LENGTH_SHORT).show()
                }, shape = MaterialTheme.shapes.medium) { Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.gap, vertical = Spacing.unit), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = androidx.compose.foundation.shape.CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            Text(contact.name.split(" ").take(2).joinToString("") { it.take(1).uppercase() })
                        }
                    }
                    Spacer(Modifier.width(Spacing.half))
                    Column(Modifier.weight(1f)) { Text(contact.name, style = MaterialTheme.typography.titleMedium); Text(if (contact.messenger == Messenger.WHATSAPP) "WhatsApp" else "Telegram", style = MaterialTheme.typography.bodySmall) }
                    IconButton(onClick = { if ((context as? Activity)?.openChat(contact) != true) Toast.makeText(context, "Tautan chat tidak dapat dibuka.", Toast.LENGTH_SHORT).show() }, modifier = Modifier.testTag(TestTags.youChatAction("open", contact.id))) { SymbolIcon(Symbol.CHAT_BUBBLE, description = "Buka") }
                    IconButton({ deleting = contact }, Modifier.testTag(TestTags.youChatAction("delete", contact.id))) { SymbolIcon(Symbol.DELETE, description = "Hapus") }
                } }
                HorizontalDivider()
            }
            item { Text("Hanya pintasan, isi chat tidak dibaca.", Modifier.padding(vertical = Spacing.gap),
                style = MaterialTheme.typography.bodySmall) }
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
internal fun FocusPause(
    app: QuickApp,
    progress: com.personallife.app.feature.focus.PillarUiState,
    cancel: () -> Unit,
    open: () -> Unit,
) {
    var remaining by remember(app.packageName) { mutableIntStateOf(5) }
    LaunchedEffect(app.packageName) { while (remaining > 0) { kotlinx.coroutines.delay(1000); remaining-- } }
    FormSheet("Mode Fokus aktif", cancel) {
        Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app.packageName)
            Text("  ${app.name}", style = MaterialTheme.typography.titleLarge)
        }
        Text("Yakin mau buka sekarang? Cek dulu target hari ini.")
        AppCard {
            Column(Modifier.fillMaxWidth().padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                Pillar.entries.filter { it != Pillar.NONE }.forEach { p ->
                    val unit = when(p) { Pillar.BACA -> "hal"; Pillar.OLAHRAGA -> "set"; else -> "mnt" }
                    Row { Text(p.label, Modifier.weight(1f))
                        Text("${progress.values.value(p)} / ${progress.targets.forPillar(p)} $unit") }
                }
            }
        }
        Text(if (remaining > 0) "Jeda $remaining detik" else "Siap dibuka", Modifier.align(Alignment.CenterHorizontally))
        Box(Modifier.testTag(TestTags.HOME_APPS_CANCEL)) {
            LifeCta("Batal & Kembali Fokus", "focus_cancel", onClick = cancel)
        }
        Box(Modifier.testTag(TestTags.HOME_APPS_CONFIRM)) {
            LifeCta("Tetap Buka", "focus_open_anyway", enabled = remaining == 0) { open() }
        }
    }
}
