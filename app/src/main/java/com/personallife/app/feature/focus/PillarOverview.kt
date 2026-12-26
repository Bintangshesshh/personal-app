package com.personallife.app.feature.focus

import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import com.personallife.app.R
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags

@Composable
fun PillarOverview(state: PillarUiState, onPillar: (Pillar) -> Unit, read: () -> Unit) {
    var history by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Progres hari ini", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { history = true }, modifier = Modifier.heightIn(min = Spacing.circle).testTag("home_history"), contentPadding = PaddingValues(0.dp)) {
                SymbolIcon(Symbol.SCHEDULE, size = Spacing.iconSmall)
                Spacer(Modifier.width(Spacing.half))
                Text("Riwayat", style = MaterialTheme.typography.labelMedium)
            }
        }
        AppCard(testTag = TestTags.HOME_PILLARS, padding = PaddingValues(vertical = Spacing.half)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Pillar.entries.filter { it != Pillar.NONE }.forEach { pillar ->
                    if (pillar != Pillar.AKADEMIK) VerticalDivider(Modifier.height(34.dp))
                    val (color, icon) = pillarVisual(pillar)
                    val value = state.values.value(pillar)
                    val target = state.targets.forPillar(pillar)
                    Column(
                        Modifier.weight(1f).heightIn(min = Spacing.action)
                            .testTag(TestTags.homePillar(pillar)).clickable { onPillar(pillar) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        ProgressRing(
                            value, target.toLong(), spokenUnit(pillar), pillar.label, color,
                            TestTags.homePillar(pillar) + "_ring", diameter = 34.dp,
                            centerVector = when (pillar) {
                                Pillar.AKADEMIK -> R.drawable.v3_study
                                Pillar.CODING -> R.drawable.v3_code
                                Pillar.OLAHRAGA -> R.drawable.v3_lift
                                else -> null
                            },
                            centerSymbol = icon,
                        )
                        Text(pillar.label, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Text("$value/$target ${pillarUnit(pillar)}", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
            val next = state.suggestedPillar()
            val message = when {
                next == null -> "Empat target tercapai. Saatnya rehat!"
                state.values == PillarValues() && state.streak.current == 0 -> "Mulai hari ini dengan fokus ${next.label}"
                else -> {
                    val prefix = if (state.streak.current > 0 && state.today !in state.earned)
                        "Jaga streak" else "Lanjutkan"
                    "$prefix · ${next.label} · ${state.remaining(next)} ${pillarUnit(next)} lagi"
                }
            }
            val action = if (next == null) Modifier else Modifier.clickable { onPillar(next) }
            Row(Modifier.fillMaxWidth().testTag("home_next_pillar").then(action)
                .heightIn(min = Spacing.touch).padding(horizontal = Spacing.gap),
                verticalAlignment = Alignment.CenterVertically) {
                val ink = if (next == null) lifeColors.success else pillarVisual(next).first
                SymbolIcon(if (next == null) Symbol.CHECK_CIRCLE else Symbol.ARROW_OUTWARD,
                    tint = ink, size = Spacing.iconSmall)
                Spacer(Modifier.width(Spacing.unit))
                androidx.compose.animation.Crossfade(message, modifier = Modifier.weight(1f), label = "Capaian") { label ->
                    Text(label, style = MaterialTheme.typography.labelMedium)
                }
                if (next != null) SymbolIcon(Symbol.CHEVRON_RIGHT, size = Spacing.iconSmall)
            }
        }
    }
    if (history) FocusHistory(state, { history = false }) { history = false; read() }
}

@Composable
fun StreakBadge(streak: Streak, tag: String = TestTags.DAILY_STREAK, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.testTag(tag).clickable(onClick = onClick).padding(vertical = 6.dp),
        color = if (lifeDarkMode) Color(0xFF492D16) else Color(0xFFFFECCE),
        contentColor = if (lifeDarkMode) Color(0xFFFFCE8F) else Color(0xFF984809),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Row(
            Modifier.heightIn(min = 32.dp).padding(horizontal = Spacing.unit),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.half),
        ) {
            SymbolIcon(Symbol.LOCAL_FIRE_DEPARTMENT, filled = true, size = 17.dp)
            Text("${streak.current} hari", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun pillarVisual(pillar: Pillar): Pair<Color, Symbol> = when (pillar) {
    Pillar.AKADEMIK -> lifeColors.academic to Symbol.AUTO_STORIES
    Pillar.CODING -> lifeColors.coding to Symbol.EDIT_SQUARE
    Pillar.BACA -> lifeColors.reading to Symbol.AUTO_STORIES
    Pillar.OLAHRAGA -> lifeColors.workout to Symbol.DIRECTIONS_WALK
    Pillar.NONE -> error("Tanpa pilar")
}

internal fun spokenUnit(pillar: Pillar) = when (pillar) {
    Pillar.BACA -> "halaman"
    Pillar.OLAHRAGA -> "set"
    else -> "menit"
}

fun pillarUnit(pillar: Pillar): String = when (pillar) {
    Pillar.BACA -> "hal"
    Pillar.OLAHRAGA -> "set"
    else -> "mnt"
}

internal fun PillarUiState.suggestedPillar(): Pillar? = Pillar.entries
    .filter { it != Pillar.NONE && remaining(it) > 0 }
    .minByOrNull { remaining(it).toDouble() / targets.forPillar(it) }
