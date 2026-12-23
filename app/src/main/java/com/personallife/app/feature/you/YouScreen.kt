package com.personallife.app.feature.you

import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import com.personallife.app.feature.focus.*
import com.personallife.app.core.data.you.openChat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalContext
import com.personallife.app.core.ui.Destination
import com.personallife.app.core.ui.DestinationLink
import com.personallife.app.core.ui.Tab

@Composable
fun YouScreen(pillars: PillarViewModel, open: (Destination) -> Unit, read: () -> Unit, model: YouViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val progress by pillars.state.collectAsStateWithLifecycle()
    var show by rememberSaveable { mutableStateOf(false) }
    if (show) StreakDetail(progress) { show = false }
    val context = LocalContext.current
    val probe = Intent().setClassName(context, "com.personallife.app.probe.ProbeActivity")
    LargeTitleScaffold(Tab.YOU.label, TestTags.screen(Tab.YOU), action = {
        RoundIconButton(Symbol.SETTINGS, "Pengaturan", "you_settings") { open(Destination.SETTINGS) }
    }) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            AppCard(hero = true, tinted = true, padding = PaddingValues(Spacing.margin)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatar()
                    Spacer(Modifier.width(Spacing.gap))
                    Column(Modifier.weight(1f).testTag("you_profile").clickable { open(Destination.PROFILE) }) {
                        Text(state.profile.name, style = MaterialTheme.typography.titleLarge)
                        Text("Profil dan target", style = MaterialTheme.typography.labelMedium)
                    }
                    SymbolIcon(Symbol.CHEVRON_RIGHT, size = Spacing.iconSmall)
                    Spacer(Modifier.width(Spacing.unit))
                    StreakBadge(progress.streak) { show = true }
                }
            }
            WeeklyReport(progress, read)
            AppCard {
                listOf(Destination.APPS, Destination.BANK_INSIGHT, Destination.SETTINGS).forEach { page ->
                    Row(Modifier.fillMaxWidth().testTag(if (page == Destination.SETTINGS) "you_settings_row" else TestTags.link(page))
                        .clickable { open(page) }.padding(vertical = Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
                        val (icon, ink) = when (page) {
                            Destination.APPS -> Symbol.GRID_VIEW to lifeColors.academic
                            Destination.BANK_INSIGHT -> Symbol.LIGHT_MODE to lifeColors.reading
                            else -> Symbol.SETTINGS to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(Modifier.size(Spacing.circle), shape = MaterialTheme.shapes.medium, color = ink) {
                            Box(contentAlignment = Alignment.Center) { SymbolIcon(icon, tint = androidx.compose.ui.graphics.Color.White) }
                        }
                        Column(Modifier.weight(1f).padding(horizontal = Spacing.gap)) {
                            Text(if (page == Destination.APPS) "Semua Aplikasi" else page.title, style = MaterialTheme.typography.titleMedium)
                            Text(when (page) {
                                Destination.APPS -> "App Drawer · ${state.apps.size} pintasan"
                                Destination.BANK_INSIGHT -> "Insight harian dan favorit"
                                else -> "Tampilan, izin, dan backup"
                            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SymbolIcon(Symbol.CHEVRON_RIGHT)
                    }
                    if (page != Destination.SETTINGS) HorizontalDivider()
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Kontak favorit", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton({ open(Destination.CHAT) }, Modifier.testTag("you_contacts_all")) { Text("Semua") }
            }
            AppCard {
                Row {
                    state.contacts.take(3).forEach { contact ->
                        TextButton({ (context as? android.app.Activity)?.openChat(contact) }, Modifier.weight(1f)) { Text(contact.name) }
                    }
                }
                DestinationLink(Destination.CHAT, open)
            }
        if (probe.resolveActivityInfo(context.packageManager, 0) != null) {
            TextButton({ context.startActivity(probe) }, Modifier.testTag(TestTags.PROBE)) { Text("Uji Xiaomi") }
        }
        }
    }
}
