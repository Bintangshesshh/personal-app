package com.personallife.app.feature.task

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.growth.*
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import com.personallife.app.feature.focus.*

@Composable
fun HabitList(model: PillarViewModel, start: (Pillar) -> Unit, editing: Long?, edit: (Long?) -> Unit) {
    val s by model.state.collectAsStateWithLifecycle()
    var detail by rememberSaveable { mutableStateOf<Long?>(null) }
    var initial by rememberSaveable { mutableStateOf(Pillar.NONE) }
    val today = s.today
    val count = s.checked.values.count { today in it }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
        if (s.habits.isNotEmpty()) AppCard(tinted = true, hero = true, padding = PaddingValues(Spacing.margin)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Habit hari ini", style = MaterialTheme.typography.labelMedium)
                    Text("$count/${s.habits.size} selesai", style = MaterialTheme.typography.titleMedium)
                }
                StreakBadge(s.streak, "habit_streak") { detail = 0L }
            }
        }
        if (s.habits.isEmpty()) {
            AppCard(tinted = true, padding = PaddingValues(Spacing.margin)) {
                EmptyCards(Modifier.align(Alignment.CenterHorizontally))
                Text("Belum ada habit", Modifier.testTag(TestTags.task("habit_empty")), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(Spacing.unit))
                Text("Pilih pilar agar habit tercentang otomatis saat targetnya tercapai.",
                    style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(Spacing.gap))
                Pillar.entries.filter { it != Pillar.NONE }.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                        pair.forEach { pillar ->
                            FilledTonalButton({ initial = pillar; edit(0L) },
                                Modifier.weight(1f).testTag("habit_from_${pillar.name.lowercase()}")) {
                                Text(pillar.label)
                            }
                        }
                    }
                }
            }
            LifeCta("Tambah habit manual", "habit_new") { initial = Pillar.NONE; edit(0L) }
        } else Text("7 hari terakhir, ${shortDate(today-6)} sampai ${shortDate(today)}", style = MaterialTheme.typography.labelMedium)
        s.habits.forEach { habit ->
            val id = habit.id
            val days = s.checked[id].orEmpty()
            val manual = habit.pillar == Pillar.NONE
            AppCard(padding = PaddingValues(Spacing.unit)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundCheckbox(today in days, habit.name, "habit_check_$id", Modifier.size(Spacing.circle), enabled = manual) { model.check(habit, it) }
                    Column(Modifier.weight(1f).testTag("habit_edit_$id").clickable { edit(id) }.padding(vertical = Spacing.unit)) {
                        Text(habit.name, style = MaterialTheme.typography.titleSmall)
                        val left = habit.target - s.values.value(habit.pillar)
                        Text(when {
                            today in days -> "Tuntas hari ini"
                            manual -> "Centang manual"
                            else -> "$left ${pillarUnit(habit.pillar)} lagi"
                        },
                            style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton({
                        if (manual) model.check(habit, today !in days) else start(habit.pillar)
                    }, Modifier.testTag("habit_start_$id"), contentPadding = PaddingValues(Spacing.half)) {
                        if (!manual) V3Glyph(com.personallife.app.R.drawable.v3_play, modifier = Modifier.size(14.dp))
                        Text(if (!manual) " Mulai" else if (today in days) "Urungkan" else "Centang",
                            style = MaterialTheme.typography.titleSmall)
                    }
                    StreakBadge(streak(days, today), "habit_streak_$id") { detail = id }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    for (day in today-6..today) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(dayName(day), style = MaterialTheme.typography.labelSmall)
                        Box(Modifier.padding(Spacing.half).size(20.dp)
                            .border(1.dp, if (day == today) lifePalette.action else androidx.compose.ui.graphics.Color.Transparent,
                                androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                            .padding(3.dp).background(
                            if (day in days) lifePalette.action else MaterialTheme.colorScheme.outlineVariant,
                            androidx.compose.foundation.shape.RoundedCornerShape(5.dp)))
                    }
                }
            }
        }
    }
    detail?.let { id -> StreakDetail(s, if (id == 0L) s.earned else s.checked[id].orEmpty(),
        s.habits.find { it.id == id }?.name ?: "Streak") { detail = null } }
    editing?.let { id ->
        val h = s.habits.find { it.id == id } ?: Habit(name = "", since = today, pillar = initial,
            target = if (initial == Pillar.NONE) 1 else s.targets.forPillar(initial))
        if (id == 0L && s.habits.size >= 5) FormSheet("Maksimal 5 habit", { edit(null) }) {
            Text("Hapus salah satu habit untuk menambah rutinitas baru.")
        } else key(id) { HabitForm(h, model) { initial = Pillar.NONE; edit(null) } }
    }
}

@Composable
private fun HabitForm(h: Habit, model: PillarViewModel, close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(h.name) }
    var pillar by rememberSaveable { mutableStateOf(h.pillar) }
    var target by rememberSaveable { mutableStateOf(h.target.toString()) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    FormSheet(if (h.id == 0L) "Habit baru" else "Edit habit", close) {
        FormInput("Nama habit", "habit_name", name, "Misalnya Latihan mengetik") { name = it.take(60) }
        val links = listOf(Pillar.NONE) + Pillar.entries.dropLast(1)
        Choice("Terhubung dengan", "habit_link", links.map { if (it == Pillar.NONE) "Centang manual" else it.label }, links.indexOf(pillar)) { index ->
            pillar = links[index]
            target = when (pillar) {
                h.pillar -> h.target.toString()
                Pillar.BACA -> "15"
                Pillar.OLAHRAGA -> "10"
                else -> "30"
            }
        }
        if (pillar != Pillar.NONE) NumberInput("Target otomatis (${pillarUnit(pillar)})", "habit_target", target, 4) { target = it }
        val limit = if (pillar == Pillar.NONE) 1 else target.toIntOrNull() ?: 0
        LifeCta("Simpan habit", "habit_save", enabled = name.isNotBlank() && limit > 0) {
            model.save(h.copy(name = name.trim(), pillar = pillar, target = limit), close)
        }
        if (h.id != 0L) TextButton({ deleting = true }, Modifier.testTag("habit_delete")) { Text("Hapus habit") }
        if (deleting) AlertDialog(modifier = Modifier.semantics { testTagsAsResourceId = true }, onDismissRequest = { deleting = false }, title = { Text("Hapus habit?") },
            text = { Text("Riwayat centang habit ini juga akan dihapus.") },
            dismissButton = { TextButton({ deleting = false }) { Text("Batal") } },
            confirmButton = { TextButton({ model.delete(h); close() }, Modifier.testTag("habit_confirm_delete")) { Text("Hapus habit") } })
    }
}
