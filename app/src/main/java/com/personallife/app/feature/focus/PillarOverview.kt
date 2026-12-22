package com.personallife.app.feature.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags

@Composable
fun PillarOverview(state: PillarUiState, onPillar: (Pillar) -> Unit) {
    var showStreak by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.unit)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Progres hari ini", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            StreakBadge(state.streak) { showStreak = true }
        }
        AppCard(testTag = TestTags.HOME_PILLARS, padding = PaddingValues(Spacing.unit)) {
            Row(Modifier.fillMaxWidth()) {
                Pillar.entries.filter { it != Pillar.NONE }.forEach { pillar ->
                    val (color, icon) = pillarVisual(pillar)
                    val value = state.values.value(pillar)
                    val target = state.targets.forPillar(pillar)
                    Column(
                        Modifier.weight(1f).heightIn(min = Spacing.action)
                            .testTag(TestTags.homePillar(pillar)).clickable { onPillar(pillar) }
                            .padding(vertical = Spacing.unit),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.half),
                    ) {
                        ProgressRing(
                            value, target.toLong(), pillarUnit(pillar), pillar.label, color,
                            TestTags.homePillar(pillar) + "_ring", diameter = Spacing.circle,
                            centerSymbol = icon,
                        )
                        Text(pillar.label, style = MaterialTheme.typography.labelSmall)
                        Text("$value/$target", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
        TextButton(onClick = { history = true }, modifier = Modifier.align(Alignment.End).testTag("home_history")) {
            SymbolIcon(Symbol.SCHEDULE, size = Spacing.iconSmall)
            Spacer(Modifier.width(Spacing.half))
            Text("Riwayat")
        }
    }
    if (showStreak) StreakDetail(state.streak) { showStreak = false }
    if (history) LifeSheet(onDismissRequest = { history = false }) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.margin)
                .semantics { testTagsAsResourceId = true },
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            Text("Ringkasan hari ini", style = MaterialTheme.typography.titleLarge)
            Text("${state.values.focusMinutes} menit fokus")
            Pillar.entries.filter { it != Pillar.NONE }.forEach { pillar ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(pillar.label, Modifier.weight(1f))
                    Text("${state.values.value(pillar)} / ${state.targets.forPillar(pillar)} ${pillarUnit(pillar)}")
                }
            }
            if (state.todaySessions.isEmpty()) Text("Belum ada sesi fokus hari ini", color = MaterialTheme.colorScheme.onSurfaceVariant)
            LifeCta("Tutup", "focus_history_close") { history = false }
        }
    }
}

@Composable
fun StreakBadge(streak: Streak, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.testTag(TestTags.DAILY_STREAK).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Row(
            Modifier.heightIn(min = Spacing.touch).padding(horizontal = Spacing.unit),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.half),
        ) {
            SymbolIcon(Symbol.LOCAL_FIRE_DEPARTMENT, filled = true, tint = lifeColors.reading, size = Spacing.iconSmall)
            Text("${streak.current} hari", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun StreakDetail(streak: Streak, close: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Streak") },
        text = { Text("Saat ini ${streak.current} hari. Rekor ${streak.longest} hari.") },
        confirmButton = { TextButton(close) { Text("Tutup") } },
    )
}

@Composable
private fun pillarVisual(pillar: Pillar): Pair<Color, Symbol> = when (pillar) {
    Pillar.AKADEMIK -> lifeColors.academic to Symbol.AUTO_STORIES
    Pillar.CODING -> lifeColors.coding to Symbol.EDIT_SQUARE
    Pillar.BACA -> lifeColors.reading to Symbol.AUTO_STORIES
    Pillar.OLAHRAGA -> lifeColors.workout to Symbol.DIRECTIONS_WALK
    Pillar.NONE -> error("Tanpa pilar")
}

fun pillarUnit(pillar: Pillar): String = when (pillar) {
    Pillar.BACA -> "hal"
    Pillar.OLAHRAGA -> "set"
    else -> "mnt"
}
