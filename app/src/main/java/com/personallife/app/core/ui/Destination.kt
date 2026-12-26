package com.personallife.app.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.personallife.app.core.designsystem.LargeTitleScaffold

enum class Destination(val tab: Tab, val title: String, val parent: Destination? = null) {
    NOTE(Tab.JOURNAL, "Catatan"),
    FOCUS(Tab.TASK, "Focus Timer"),
    ROUTE(Tab.FITNESS, "Rute"),
    MEAL(Tab.FITNESS, "Makanan"),
    SESSION(Tab.FITNESS, "Sesi workout"),
    BANK_INSIGHT(Tab.YOU, "Bank Insight"),
    CHAT(Tab.YOU, "Chat"),
    CONTACT(Tab.YOU, "Kontak favorit", CHAT),
    APPS(Tab.YOU, "Apps"),
    APP(Tab.YOU, "Tambah aplikasi", APPS),
    SETTINGS(Tab.YOU, "Pengaturan"),
    PROFILE_PHOTO(Tab.YOU, "Foto profil", SETTINGS),
    PROFILE_EDIT(Tab.YOU, "Profil dan target", SETTINGS),
    THEME(Tab.YOU, "Tema", SETTINGS),
    PERMISSIONS(Tab.YOU, "Izin", SETTINGS),
    BATTERY(Tab.YOU, "Panduan baterai", SETTINGS),
    BACKUP(Tab.YOU, "Backup dan pemulihan", SETTINGS);

    val path get() = "${tab.route}/${name.lowercase()}"
    val pattern get() = if (this == FOCUS) "$path?id={id}&pillar={pillar}" else "$path?id={id}"
    fun route(id: Long? = null) = if (id == null) path else "$path?id=$id"
}

@Composable
fun DestinationLink(page: Destination, open: (Destination) -> Unit) {
    TextButton({ open(page) }, Modifier.testTag(TestTags.link(page))) { Text(page.title) }
}

@Composable
fun Placeholder(page: Destination, open: (Destination) -> Unit, back: () -> Unit) {
    LargeTitleScaffold(page.title, TestTags.link(page) + "_screen", action = {
        TextButton(back, Modifier.testTag(TestTags.link(page) + "_back")) { Text("Kembali") }
    }) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Destination.entries.filter { it.parent == page }.forEach { DestinationLink(it, open) }
        }
    }
}
