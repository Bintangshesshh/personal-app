package com.personallife.app.feature.focus

import androidx.compose.foundation.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
private val fullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
private val weekday = DateTimeFormatter.ofPattern("EEE", locale)
internal fun shortDate(day: Long) = LocalDate.ofEpochDay(day).format(date)
internal fun dayName(day: Long) = LocalDate.ofEpochDay(day).format(weekday).take(3)

@Composable
fun StreakDetail(s: PillarUiState, days: Set<Long> = s.earned, title: String = "Streak", close: () -> Unit) {
    val stats = streak(days, s.today)
    var selected by rememberSaveable(s.today) { mutableStateOf(s.today) }
    FormSheet(if (title == "Streak") "Streak harian" else title, close) {
        AppCard(hero = true, padding = PaddingValues(Spacing.gap)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${stats.current} hari", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Text("Rekor sepanjang waktu, ${stats.longest} hari", style = MaterialTheme.typography.labelSmall)
            }
            Text(if (s.today in days) "Sudah aman hari ini" else "Belum tercapai hari ini")
        }
        val start = s.today - 29
        Row {
            Text("30 hari terakhir", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text("${shortDate(start)} sampai ${shortDate(s.today)}", style = MaterialTheme.typography.bodySmall)
        }
        val first = start - LocalDate.ofEpochDay(start).dayOfWeek.value + 1
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            Row {
                repeat(7) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(dayName(first + it), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            repeat(((s.today - first) / 7).toInt() + 1) { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                    repeat(7) { i ->
                        val d = first + week * 7 + i
                        if (d !in start..s.today) Spacer(Modifier.weight(1f)) else
                        Surface(onClick = { selected = d }, modifier = Modifier.weight(1f).height(Spacing.touch)
                        .testTag("streak_day_${d - start}"), shape = MaterialTheme.shapes.medium,
                        color = if (d in days) lifePalette.action else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (d in days) lifePalette.onAction else MaterialTheme.colorScheme.onSurfaceVariant,
                        border = if (selected == d) BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) else null) {
                        Box(contentAlignment = Alignment.Center) { Text(LocalDate.ofEpochDay(d).dayOfMonth.toString()) }
                    }
                }
            }
        }
        }
        AppCard(padding = PaddingValues(Spacing.gap)) {
            Text(LocalDate.ofEpochDay(selected).format(fullDate), style = MaterialTheme.typography.titleMedium)
            val v = s.history[selected] ?: PillarValues()
            s.habits.filter { selected in s.checked[it.id].orEmpty() }.forEach { Text(it.name) }
            if (v == PillarValues() && selected !in days) Text("Belum tercapai")
            if (v != PillarValues()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                    Text("Akademik ${v.academicSeconds / 60} mnt", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("Coding ${v.codingSeconds / 60} mnt", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                    Text("Baca ${v.pages} hal", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("Olahraga ${v.workoutSets} set", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (s.habits.isNotEmpty()) {
            Text("Streak per habit", style = MaterialTheme.typography.titleMedium)
            AppCard(padding = PaddingValues(Spacing.gap)) {
                s.habits.forEach { habit ->
                    val count = streak(s.checked[habit.id].orEmpty(), s.today)
                    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.half), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(habit.name)
                            Text("Rekor ${count.longest} hari", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${count.current} hari")
                    }
                }
            }
        }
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
    if (totals.all { it == PillarValues() } && longest == 0 && s.weekWorkouts == 0) {
        AppCard(testTag = "weekly_report", padding = PaddingValues(Spacing.gap)) {
            Text("Belum ada aktivitas minggu ini.", style = MaterialTheme.typography.bodyMedium)
            TextButton({ history = true }, Modifier.testTag("you_focus_history")) { Text("Riwayat fokus") }
        }
        if (history) FocusHistory(s, { history = false }) { history = false; read() }
        return
    }
    val pillar = Pillar.entries[plot]
    val numbers = totals.map { it.value(pillar) }
    val peak = numbers.max().coerceAtLeast(1)
    val color = pillarVisual(pillar).first
    AppCard(testTag = "weekly_report", hero = true, padding = PaddingValues(Spacing.margin)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Rapor mingguan", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text("${shortDate(week.first())} sampai ${shortDate(s.today)}", style = MaterialTheme.typography.labelSmall)
        }
        val stats = listOf(
            "Menit fokus" to weeklyMinutes(totals).toString(),
            "Halaman" to totals.sumOf { it.pages }.toString(),
            "Sesi latihan" to s.weekWorkouts.toString(), "Streak terlama" to "$longest hari",
        )
        Spacer(Modifier.height(Spacing.unit))
        stats.chunked(2).forEach { pair ->
            Row(Modifier.padding(vertical = Spacing.unit)) {
                pair.forEachIndexed { i, (label, number) ->
                    if (i > 0) {
                        VerticalDivider(Modifier.height(Spacing.circle))
                        Spacer(Modifier.width(Spacing.gap))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(number, style = MaterialTheme.typography.headlineMedium)
                        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        val tags = listOf("academic", "coding", "reading", "workout")
        Spacer(Modifier.height(Spacing.unit))
        SegmentedControl(tags.mapIndexed { i, tag -> Segment(Pillar.entries[i].label, "chart_$tag") }, plot, "chart_pillars") { plot = it }
        if (numbers.all { it == 0L }) {
            Text("Belum ada aktivitas ${pillar.label} minggu ini.", Modifier.padding(vertical = Spacing.unit))
        } else {
            Row(Modifier.padding(vertical = Spacing.margin), verticalAlignment = Alignment.CenterVertically) {
                Text(LocalDate.ofEpochDay(week[index]).format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)),
                    Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                Text("${numbers[index]} ${pillarUnit(pillar)}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
            }
            Box {
                Column(Modifier.fillMaxWidth().height(96.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    repeat(4) { HorizontalDivider() }
                }
                Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.Bottom) {
                    week.forEachIndexed { i, day ->
                        val spokenDay = LocalDate.ofEpochDay(day).format(fullDate)
                        val amount = numbers[i]
                        val unit = spokenUnit(pillar)
                        Column(Modifier.weight(1f).testTag("reportday_column_$i")
                            .selectable(selected = i == index, role = Role.RadioButton) { index = i }
                            .semantics { contentDescription = "$spokenDay, ${pillar.label}, $amount $unit" }
                            .height(148.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Box(Modifier.width(21.dp).height((2f+102f*numbers[i]/peak).dp)
                                .background(color.copy(alpha = if (i == index) 1f else .36f), MaterialTheme.shapes.small))
                            Text(dayName(day), Modifier.padding(vertical = Spacing.half).clearAndSetSemantics {}, style = MaterialTheme.typography.labelSmall,
                                textDecoration = if (index == i) androidx.compose.ui.text.style.TextDecoration.Underline else null)
                        }
                    }
                }
            }
            Text(weeklyComparison(s.history, s.today, pillar),
                Modifier.fillMaxWidth().padding(top = Spacing.unit).testTag("weekly_comparison"),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton({ history = true }, Modifier.fillMaxWidth().testTag("you_focus_history")) {
            Text(" Riwayat fokus", style = MaterialTheme.typography.titleSmall)
            SymbolIcon(Symbol.CHEVRON_RIGHT, size = Spacing.iconSmall)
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
        it.startedAt to "$title, ${shortDate(it.day)}, ${it.durationSec/60} mnt ${it.durationSec%60} dtk" +
            (if (it.pages > 0) ", ${it.pages} hal" else "")
    } + s.reading.filter { it.sessionId == null }.map {
        it.time to "${names[it.bookId]}, ${shortDate(it.day)}, ${it.seconds/60} mnt, ${it.pages} hal"
    }
    FormSheet("Riwayat fokus", close) {
        Text("Hari ini", style = MaterialTheme.typography.titleMedium)
        if (s.values != PillarValues()) Text("Akademik ${s.values.academicSeconds/60} mnt, Coding ${s.values.codingSeconds/60} mnt, Baca ${s.values.readingSeconds/60} mnt")
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
            .padding(Spacing.gap), verticalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            Text("Target hari ini", style = MaterialTheme.typography.titleSmall)
            Pillar.entries.filterNot { it == Pillar.NONE }.forEach { pillar ->
                val left = s.remaining(pillar)
                val (color, symbol) = pillarVisual(pillar)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                    SymbolIcon(symbol, tint = color, size = Spacing.iconSmall)
                    Text(pillar.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text(if (left == 0L) "Tercapai" else "$left ${pillarUnit(pillar)} lagi",
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        TextButton(read, Modifier.testTag("history_read")) { Text("Mulai Fokus Baca") }
        if (rows.isEmpty()) Text("Belum ada sesi.")
        rows.sortedByDescending { it.first }.forEach { (_, label) -> Text(label); HorizontalDivider() }
        LifeCta("Tutup", "focus_history_close", onClick = close)
    }
}
