package com.personallife.app.feature.focus

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.designsystem.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val locale = Locale.forLanguageTag("id-ID")
private val date = DateTimeFormatter.ofPattern("d MMM", locale)
private val weekday = DateTimeFormatter.ofPattern("EEE", locale)
internal fun shortDate(day: Long) = LocalDate.ofEpochDay(day).format(date)
internal fun dayName(day: Long) = LocalDate.ofEpochDay(day).format(weekday).take(3)

@Composable
fun StreakDetail(s: PillarUiState, days: Set<Long> = s.earned, title: String = "Streak", close: () -> Unit) {
    val stats = streak(days, s.today)
    var selected by rememberSaveable(s.today) { mutableStateOf(s.today) }
    FormSheet(title, close) {
        Text("Saat ini ${stats.current} hari · Rekor ${stats.longest} hari", style = MaterialTheme.typography.titleMedium)
        Text("30 hari terakhir")
        (s.today-29..s.today).toList().chunked(6).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                week.forEach { d ->
                    Surface(onClick = { selected = d }, modifier = Modifier.weight(1f).height(Spacing.touch)
                        .testTag("streak_day_${LocalDate.ofEpochDay(d)}"), shape = MaterialTheme.shapes.medium,
                        color = if (d in days) lifePalette.action else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (d in days) lifePalette.onAction else MaterialTheme.colorScheme.onSurfaceVariant,
                        border = if (selected == d) BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) else null) {
                        Box(contentAlignment = Alignment.Center) { Text(LocalDate.ofEpochDay(d).dayOfMonth.toString()) }
                    }
                }
            }
        }
        Text("${dayName(selected)}, ${shortDate(selected)} · " + if (selected in days) "Tercapai" else "Belum tercapai")
        val values = s.history[selected] ?: PillarValues()
        Text("${values.academicSeconds/60} mnt Akademik · ${values.codingSeconds/60} mnt Coding · ${values.pages} hal · ${values.workoutSets} set")
        s.habits.filter { selected in s.checked[it.id].orEmpty() }.forEach { Text("✓ ${it.name}") }
        LifeCta("Tutup", "streak_close", onClick = close)
    }
}

@Composable
fun WeeklyReport(s: PillarUiState, read: () -> Unit) {
    var plot by rememberSaveable { mutableIntStateOf(0) }
    var index by rememberSaveable(s.today) { mutableIntStateOf(6) }
    var history by rememberSaveable { mutableStateOf(false) }
    val week = (s.today-6..s.today).toList()
    val totals = week.map { s.history[it] ?: PillarValues() }
    val longest = streak(s.earned.intersect(week.toSet()), s.today).longest
    val pillar = Pillar.entries[plot]
    val numbers = totals.map { it.value(pillar) }
    val peak = numbers.max().coerceAtLeast(1)
    val color = pillarVisual(pillar).first
    AppCard(testTag = "weekly_report", hero = true, padding = PaddingValues(Spacing.margin)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Rapor mingguan", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text("${shortDate(week.first())} – ${shortDate(s.today)}", style = MaterialTheme.typography.labelSmall)
        }
        val stats = listOf(
            "Menit fokus" to (totals.sumOf { it.academicSeconds + it.codingSeconds } / 60).toString(),
            "Halaman" to totals.sumOf { it.pages }.toString(),
            "Sesi latihan" to s.weekWorkouts.toString(), "Streak terlama" to "$longest hari",
        )
        stats.chunked(2).forEach { pair ->
            Row(Modifier.padding(vertical = Spacing.unit)) {
                pair.forEach { (label, number) ->
                    Column(Modifier.weight(1f)) {
                        Text(number, style = MaterialTheme.typography.titleLarge)
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        val tags = listOf("academic", "coding", "reading", "workout")
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            tags.forEachIndexed { i, tag -> LifeChip(Pillar.entries[i].label, plot == i, "chart_$tag") { plot = i } }
        }
        Text("${dayName(week[index])}, ${shortDate(week[index])} · ${numbers[index]} ${pillarUnit(pillar)}",
            style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().padding(top = Spacing.unit), verticalAlignment = Alignment.Bottom) {
            week.forEachIndexed { i, day ->
                Column(Modifier.weight(1f).testTag("reportday_column_$i").clickable { index = i }
                    .background(color.copy(alpha = if (index == i) .12f else 0f), MaterialTheme.shapes.small)
                    .height(132.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(Modifier.width(18.dp).height((2f+100f*numbers[i]/peak).dp)
                        .background(color.copy(alpha = if (i == index) 1f else .55f), MaterialTheme.shapes.small))
                    Text(dayName(day), Modifier.padding(vertical = Spacing.half), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        TextButton({ history = true }, Modifier.testTag("you_focus_history")) {
            SymbolIcon(Symbol.SCHEDULE)
            Text(" Riwayat fokus")
        }
    }
    if (history) FocusHistory(s, { history = false }) { history = false; read() }
}

@Composable
fun FocusHistory(s: PillarUiState, close: () -> Unit, read: () -> Unit) {
    val names = s.books.associate { it.id to it.title }
    val entries = s.reading.associateBy { it.sessionId }
    val rows = s.sessions.map {
        val title = names[entries[it.id]?.bookId] ?: it.pillar.label
        it.startedAt to "$title · ${shortDate(it.day)} · ${it.durationSec/60} mnt ${it.durationSec%60} dtk" +
            (if (it.pages > 0) " · ${it.pages} hal" else "")
    } + s.reading.filter { it.sessionId == null }.map {
        it.time to "${names[it.bookId]} · ${shortDate(it.day)} · ${it.seconds/60} mnt · ${it.pages} hal"
    }
    FormSheet("Riwayat fokus", close) {
        Text("Hari ini", style = MaterialTheme.typography.titleMedium)
        Text("Akademik ${s.values.academicSeconds/60} mnt · Coding ${s.values.codingSeconds/60} mnt · Baca ${s.values.readingSeconds/60} mnt")
        TextButton(read, Modifier.testTag("history_read")) { Text("Mulai Fokus Baca") }
        if (rows.isEmpty()) Text("Belum ada sesi.")
        rows.sortedByDescending { it.first }.forEach { (_, label) -> Text(label); HorizontalDivider() }
        LifeCta("Tutup", "focus_history_close", onClick = close)
    }
}
