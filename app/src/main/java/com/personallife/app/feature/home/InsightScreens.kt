package com.personallife.app.feature.home

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.personallife.app.R
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.insight.InsightCategory
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import kotlin.math.abs

@Composable
fun InsightNotice(model: HomeViewModel, message: String?) {
    val context = LocalContext.current
    LaunchedEffect(message) {
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            model.clearMessage()
        }
    }
}

@Composable
fun DailyInsight(state: HomeInsightState, model: HomeViewModel) {
    val insight = state.insight ?: return
    val saved = state.states[insight.id]
    val progress by animateFloatAsState(
        targetValue = (state.selected + 1).toFloat() / state.library.size.coerceAtLeast(1),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "daily-insight-progress",
    )
    AppCard(hero = true, tinted = true, testTag = TestTags.HOME_INSIGHT,
        padding = PaddingValues(horizontal = Spacing.margin, vertical = Spacing.gap), modifier = Modifier.pointerInput(insight.id) {
            var distance = 0f
            detectHorizontalDragGestures(onDragStart = { distance = 0f }, onDragEnd = {
                if (abs(distance) > 40.dp.toPx()) model.turn(if (distance > 0) -1 else 1)
            }) { change, amount -> change.consume(); distance += amount }
        }) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Daily Insight, ${insight.category.label}", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            IconButton({ model.makeTask(insight.id) }, Modifier.size(Spacing.circle).testTag(TestTags.HOME_INSIGHT_TASK), enabled = !state.busy) {
                if (insight.id in state.assigned) SymbolIcon(Symbol.CHECK, description = "Sudah dijadikan tugas")
                else SymbolIcon(Symbol.ADD, description = "Jadikan tugas")
            }
            IconButton({ model.saveNote(insight.id) }, Modifier.size(Spacing.circle).testTag(TestTags.HOME_INSIGHT_SAVE), enabled = !state.busy) {
                if (saved?.savedNoteId != null) SymbolIcon(Symbol.CHECK, description = "Tersimpan di Jurnal")
                else Icon(painterResource(R.drawable.ic_insight_bookmark), contentDescription = "Simpan ke Jurnal")
            }
        }
        Text(insight.headline, Modifier.fillMaxWidth(if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.1f) 1f else .70f), style = MaterialTheme.typography.headlineMedium,
            color = if (lifeDarkMode) LocalContentColor.current else androidx.compose.ui.graphics.Color(0xFF19345E))
        Spacer(Modifier.height(Spacing.gap))
        Text("Coba hari ini: ${insight.action}", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun BankInsightScreen(model: HomeViewModel, back: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    InsightNotice(model, state.message)
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<InsightCategory?>(null) }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf<Int?>(null) }
    if (adding) FormSheet("Insight pribadi", { adding = false }) {
        var type by rememberSaveable { mutableStateOf(category ?: InsightCategory.CODING) }
        var title by rememberSaveable { mutableStateOf("") }
        var body by rememberSaveable { mutableStateOf("") }
        var action by rememberSaveable { mutableStateOf("") }
        Row(Modifier.horizontalScroll(rememberScrollState()).testTag("ins_cat")) {
            InsightCategory.entries.forEach { c -> LifeChip(c.label, c == type, "ins_cat_${c.ordinal}") { type = c } }
        }
        OutlinedTextField(title, { title = it.take(70) }, Modifier.fillMaxWidth().testTag("ins_title"), label = { Text("Judul") })
        OutlinedTextField(body, { body = it.take(400) }, Modifier.fillMaxWidth().testTag("ins_body"), minLines = 4, label = { Text("Isi") })
        OutlinedTextField(action, { action = it.take(30) }, Modifier.fillMaxWidth().testTag("ins_action"), label = { Text("Coba hari ini (opsional)") })
        LifeCta("Simpan insight", "bank_create", enabled = title.isNotBlank() && body.isNotBlank() && !state.busy) {
            model.create(type, title, body, action) {
                adding = false
                category = null
                query = ""
                favorites = false
                savedOnly = false
            }
        }
    }
    removing?.let { id ->
        FormSheet("Hapus insight pribadi?", { removing = null }) {
            Text("Salinan di Jurnal tetap disimpan.")
            LifeCta("Hapus insight", "bank_confirm_delete") { model.deletePersonal(id); removing = null }
        }
    }
    val visible = state.library.sortedByDescending { it.id >= 40 }.filter { insight ->
        val row = state.states[insight.id]
        (category == null || insight.category == category) && (!favorites || row?.favorite == true) &&
            (!savedOnly || row?.savedNoteId != null) && (insight.title + " " + insight.body).contains(query.trim(), ignoreCase = true)
    }
    ParityPage("Bank Insight", back, TestTags.BANK_SCREEN, legacyBack = TestTags.BANK_BACK, action = {
        Box(Modifier.testTag("bank_new")) {
            RoundIconButton(Symbol.ADD, "Tambah insight", "bank_add", primary = true) { adding = true }
        }
    }) {
        OutlinedTextField(query, { query = it.take(150) }, Modifier.fillMaxWidth().testTag(TestTags.BANK_SEARCH),
            placeholder = { Text("Cari insight") }, leadingIcon = { SymbolIcon(Symbol.SEARCH) },
            trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }, Modifier.testTag("bank_clear")) {
                SymbolIcon(Symbol.CLOSE, description = "Hapus pencarian")
            } }, shape = androidx.compose.foundation.shape.CircleShape, singleLine = true)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
            LifeChip("Semua", category == null, "bankcat_0") { category = null }
            InsightCategory.entries.forEachIndexed { index, item -> LifeChip(item.label, category == item, "bankcat_${index + 1}") { category = item } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
            LifeChip("Favorit", favorites, TestTags.BANK_FAVORITES) { favorites = !favorites }
            LifeChip("Tersimpan", savedOnly, TestTags.BANK_SAVED) { savedOnly = !savedOnly }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.gap), contentPadding = PaddingValues(bottom = Spacing.margin)) {
            if (visible.isEmpty()) item { EmptyState("Belum ada hasil", TestTags.BANK_EMPTY) }
            items(visible, key = { it.id }) { insight ->
                val saved = state.states[insight.id]
                AppCard(padding = PaddingValues(Spacing.margin)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(insight.category.label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        IconToggleButton(saved?.favorite == true, { model.toggleFavorite(insight.id) },
                            Modifier.testTag(TestTags.bankFavorite(insight.id)), enabled = !state.busy) {
                            SymbolIcon(Symbol.STAR, description = "Favorit ${insight.title}", filled = saved?.favorite == true)
                        }
                    }
                    Text(insight.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(Spacing.unit))
                    Text(insight.body, style = MaterialTheme.typography.bodyMedium)
                    if (insight.id >= 40) TextButton({ removing = insight.id }, Modifier.testTag("bank_delete_${insight.id}")) {
                        Text("Hapus insight pribadi")
                    }
                    TextButton({ model.saveNote(insight.id) }, Modifier.testTag(TestTags.bankSave(insight.id)), enabled = !state.busy) {
                        if (saved?.savedNoteId != null) SymbolIcon(Symbol.CHECK, size = Spacing.iconSmall)
                        else Icon(painterResource(R.drawable.ic_insight_bookmark), contentDescription = null, modifier = Modifier.size(Spacing.iconSmall))
                        Spacer(Modifier.width(Spacing.half))
                        Text(if (saved?.savedNoteId != null) "Tersimpan" else "Simpan ke Jurnal")
                    }
                }
            }
        }
    }
}
