package com.personallife.app.feature.fitness

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.R
import com.personallife.app.core.data.fitness.*
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val nutritionLabels = listOf("Air cukup", "Ada protein", "Ada sayur/buah", "Minim gula")
private val dayFormat = DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag("id-ID"))
private val historyFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("id-ID"))
private fun foodTime(minute: Int) = String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)
private data class FoodEditor(val slot: MealSlot, val food: Food? = null)

@Composable
fun ColumnScope.NutritionScreen(model: NutritionViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var editor by remember { mutableStateOf<FoodEditor?>(null) }
    var pillar by rememberSaveable { mutableStateOf<Int?>(null) }
    var historyDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var remove by remember { mutableStateOf<Food?>(null) }
    var editTarget by rememberSaveable { mutableStateOf(false) }
    val send = model::onEvent

    LaunchedEffect(state.savedVersion) {
        if (state.savedVersion > 0) {
            Toast.makeText(context, "Makanan tersimpan", Toast.LENGTH_SHORT).show()
            editor = null
        }
    }
    LaunchedEffect(state.undoId) {
        if (state.undoId != null) {
            val result = snackbar.showSnackbar("Makanan tercatat", actionLabel = "Urungkan", duration = SnackbarDuration.Long)
            send(if (result == SnackbarResult.ActionPerformed) NutritionEvent.Undo else NutritionEvent.DismissUndo)
        }
    }
    Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Spacing.unit),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            NutritionHero(state) { pillar = it }
            WaterCard(state, send) { editTarget = true }
            AppCard(padding = PaddingValues(Spacing.margin)) {
                mainMealSlots.forEachIndexed { index, slot ->
                    val meal = state.currentMeals.find { it.meal.slot == slot }
                    MealSlotView(slot, meal, state.busy, { editor = FoodEditor(slot, it) }, { remove = it },
                        { send(NutritionEvent.Skip(slot, it)) })
                    if (index < mainMealSlots.lastIndex) HorizontalDivider(Modifier.padding(vertical = Spacing.unit))
                }
            }
            val snack = state.currentMeals.find { it.meal.slot == MealSlot.SNACK }
            if (snack != null && snack.foods.isNotEmpty()) {
                AppCard(padding = PaddingValues(Spacing.margin)) {
                    MealSlotView(MealSlot.SNACK, snack, state.busy, { editor = FoodEditor(MealSlot.SNACK, it) }, { remove = it }, {})
                }
            }
            if (state.recordedMeals < 3 && snack?.foods.isNullOrEmpty()) {
                TextButton({ editor = FoodEditor(MealSlot.SNACK) }, Modifier.testTag(TestTags.NUTRITION_SNACK), enabled = !state.busy) { Text("Catat camilan") }
            }
            NutritionWeek(state) { historyDay = it }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    Button({ editor = FoodEditor(state.nextSlot) }, Modifier.fillMaxWidth().padding(bottom = Spacing.unit).heightIn(min = Spacing.action).testTag(TestTags.NUTRITION_MAIN_ACTION),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE440D), contentColor = Color.White), enabled = !state.busy) {
        Text(if (state.nextSlot == MealSlot.SNACK) "+ Camilan" else "Catat makan ${state.nextSlot.label.lowercase()}")
    }
    editor?.let { selected ->
        FoodComposer(selected, state, close = { editor = null }, save = { food, favorite, quick ->
            send(NutritionEvent.Record(selected.slot, food, favorite, quick))
        }, skip = { skipped -> send(NutritionEvent.Skip(selected.slot, skipped)) })
    }
    pillar?.let { index -> PillarInfo(index, state.summary(state.day)) { pillar = null } }
    historyDay?.let { date -> DayInfo(state, date) { historyDay = null } }
    remove?.let { food -> AlertDialog(onDismissRequest = { remove = null }, title = { Text("Hapus makanan?") }, text = { Text(food.description) },
        confirmButton = { TextButton({ send(NutritionEvent.Remove(food.id)); remove = null }) { Text("Hapus") } },
        dismissButton = { TextButton({ remove = null }) { Text("Batal") } }) }
    if (editTarget) TargetDialog(state.target, { editTarget = false }) { target -> send(NutritionEvent.Target(target)); editTarget = false }
}

@Composable
private fun NutritionHero(state: NutritionUiState, showPillar: (Int) -> Unit) {
    val summary = state.summary(state.day)
    AppCard(hero = true, container = if (lifeDarkMode) Color(0xFF422619) else Color(0xFFFFEBD9), padding = PaddingValues(Spacing.margin)) {
        Text("Asupan hari ini", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(Spacing.gap))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            Text("${state.recordedMeals}/3", Modifier.testTag(TestTags.NUTRITION_MEAL_COUNT), style = MaterialTheme.typography.headlineLarge)
            Text("makan utama", style = MaterialTheme.typography.bodyMedium)
        }
        for (row in 0..1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            for (column in 0..1) {
                val index = row * 2 + column
                val reached = summary.status[index]
                Surface(Modifier.weight(1f).padding(vertical = Spacing.half).testTag(TestTags.nutritionPillar(index))
                    .clickable { showPillar(index) }, shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface) {
                    Row(Modifier.padding(horizontal = Spacing.unit, vertical = Spacing.gap), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                        SymbolIcon(if (reached) Symbol.CHECK_CIRCLE else Symbol.RADIO_BUTTON_UNCHECKED,
                            size = 18.dp, filled = reached, tint = if (reached) lifeColors.warning else MaterialTheme.colorScheme.onSurfaceVariant)
                        Column {
                            Text(listOf("Air", "Protein", "Sayur/Buah", "Minim gula")[index], style = MaterialTheme.typography.labelMedium)
                            Text(if (reached) "Tercapai" else "Belum tercapai", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        val remaining = (state.target - (state.water[state.day] ?: 0)).coerceAtLeast(0)
        val missing = buildList {
            if (!summary.status[1]) add("protein")
            if (!summary.status[2]) add("sayur/buah")
            if (remaining > 0) add("$remaining gelas air")
        }
        Spacer(Modifier.height(Spacing.unit))
        Text(if (missing.isEmpty()) "Protein, sayur/buah, dan air sudah tercatat." else "Belum terpenuhi — ${missing.joinToString()}.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun WaterCard(state: NutritionUiState, send: (NutritionEvent) -> Unit, editTarget: () -> Unit) {
    val glasses = state.water[state.day] ?: 0
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Air minum", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButton(editTarget, Modifier.testTag(TestTags.WATER_TOTAL)) { Text("$glasses / ${state.target} gelas", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
            for (n in 1..8) {
                val filled = glasses >= n
                Box(Modifier.weight(1f).height(Spacing.circle).background(if (filled) Color(0x220CA6B4) else Color.Transparent, MaterialTheme.shapes.small)
                    .testTag(TestTags.waterGlass(n))
                    .semantics { contentDescription = "Gelas $n" }
                    .toggleable(filled, enabled = !state.busy, role = Role.Checkbox) {
                        send(NutritionEvent.WaterSet(if (glasses == n) n - 1 else n))
                    }, contentAlignment = Alignment.Center) {
                    Icon(painterResource(if (filled) R.drawable.ic_water_glass_filled else R.drawable.ic_water_glass), null,
                        tint = if (lifeDarkMode) Color(0xFF8FE7F0) else Color(0xFF007B88))
                }
            }
        }
        Text("1 gelas = 250 ml", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (state.target > 8 || glasses >= 8) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            OutlinedButton({ send(NutritionEvent.WaterDelta(-1)) }, Modifier.testTag(TestTags.WATER_MINUS), enabled = !state.busy && glasses > 0) { Text("−1") }
            OutlinedButton({ send(NutritionEvent.WaterDelta(1)) }, Modifier.testTag(TestTags.WATER_PLUS), enabled = !state.busy) { Text("+1") }
        }
    }
}

@Composable
private fun MealSlotView(slot: MealSlot, meal: MealWithFoods?, busy: Boolean, edit: (Food?) -> Unit, remove: (Food) -> Unit, skip: (Boolean) -> Unit) {
    val skipped = meal?.meal?.skipped == true
    val foods = meal?.foods.orEmpty().sortedWith(compareBy<Food> { it.minute }.thenBy { it.id })
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(slot.label, style = MaterialTheme.typography.titleMedium)
            slot.plannedMinute?.let { Text("Jam ${foodTime(it)}", Modifier.testTag(TestTags.nutritionMeal(slot, "time")), style = MaterialTheme.typography.labelSmall) }
        }
        if (!skipped) RoundIconButton(Symbol.ADD, "Tambah ${slot.label}", TestTags.nutritionMeal(slot, "add"), enabled = !busy) { edit(null) }
    }
    when {
        skipped -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tidak makan", Modifier.weight(1f).testTag(TestTags.nutritionMeal(slot, "skipped")), style = MaterialTheme.typography.bodyMedium)
            TextButton({ skip(false) }, Modifier.testTag(TestTags.nutritionMeal(slot, "undo")), enabled = !busy) { Text("Urungkan") }
        }
        foods.isEmpty() -> {
            Text("Belum dicatat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (slot != MealSlot.SNACK) TextButton({ skip(true) }, Modifier.testTag(TestTags.nutritionMeal(slot, "skip")), enabled = !busy) { Text("Tidak makan") }
        }
        else -> foods.forEachIndexed { index, food ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { edit(food) }.padding(vertical = Spacing.unit).testTag(TestTags.nutritionMeal(slot, "food_$index"))) {
                    Text(food.description, style = MaterialTheme.typography.bodyLarge)
                    Text(buildList {
                        add("Jam ${foodTime(food.minute)}")
                        food.portion?.let { add(it) }
                        food.calories?.let { add("~$it kkal") }
                        addAll(FoodTag.entries.filter { food.hasTag(it) }.map { it.label })
                    }.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton({ edit(food) }, Modifier.testTag(TestTags.nutritionMeal(slot, "edit_$index")), enabled = !busy) { SymbolIcon(Symbol.EDIT, description = "Ubah ${food.description}") }
                IconButton({ remove(food) }, Modifier.testTag(TestTags.nutritionMeal(slot, "remove_$index")), enabled = !busy) { SymbolIcon(Symbol.REMOVE, description = "Hapus ${food.description}") }
            }
        }
    }
}

@Composable
private fun FoodComposer(editor: FoodEditor, state: NutritionUiState, close: () -> Unit,
    save: (Food, Boolean, Boolean) -> Unit, skip: (Boolean) -> Unit) {
    val context = LocalContext.current
    val slot = editor.slot
    val existing = editor.food
    val defaultMinute = slot.plannedMinute ?: state.minute
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var minute by rememberSaveable(existing?.id) { mutableIntStateOf(existing?.minute ?: defaultMinute) }
    var tags by rememberSaveable(existing?.id) { mutableIntStateOf(existing?.tags ?: 0) }
    var overrides by rememberSaveable(existing?.id) { mutableIntStateOf(if (existing == null) 0 else 7) }
    var portion by rememberSaveable(existing?.id) { mutableStateOf(existing?.portion) }
    var calories by rememberSaveable(existing?.id) { mutableStateOf(existing?.calories) }
    var favorite by rememberSaveable(existing?.id) { mutableStateOf(false) }
    var detail by rememberSaveable(existing?.id) { mutableStateOf(portion != null || calories != null) }
    val colors = MaterialTheme.colorScheme
    val accent = if (lifeDarkMode) Color(0xFFFFB48A) else Color(0xFFAD3E0A)
    val tint = if (lifeDarkMode) Color(0xFF422619) else Color(0xFFFFEBD9)
    LifeSheet(close) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.margin).semantics { testTagsAsResourceId = true },
            verticalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                val icon = when (slot) {
                    MealSlot.MORNING -> Symbol.LIGHT_MODE
                    MealSlot.MIDDAY -> Symbol.SUNNY
                    MealSlot.EVENING -> Symbol.WB_TWILIGHT
                    MealSlot.SNACK -> Symbol.LOCAL_CAFE
                }
                Box(Modifier.size(36.dp).background(tint, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
                    SymbolIcon(icon, tint = accent, size = 21.dp)
                }
                Text(if (existing == null) slot.label else "Ubah ${slot.label.lowercase()}", style = MaterialTheme.typography.headlineMedium)
                Text("· ${foodTime(minute)}", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                RoundIconButton(Symbol.CLOSE, "Tutup form", "form_close", onClick = close)
            }
            if (existing == null && (state.favorites.isNotEmpty() || state.yesterdayFoods.isNotEmpty())) {
                Column(Modifier.fillMaxWidth().background(colors.surfaceVariant, MaterialTheme.shapes.medium)
                    .padding(horizontal = Spacing.gap, vertical = Spacing.unit)) {
                    Text("Cepat tambah", style = MaterialTheme.typography.titleMedium)
                    if (state.favorites.isNotEmpty()) QuickFoodRow("Favorit", state.favorites.map { favorite ->
                        Food(mealId = 0, description = favorite.description, calories = favorite.calories, minute = defaultMinute, tags = favorite.tags, portion = favorite.portion)
                    }, "favorite_menu") { save(it, false, true) }
                    if (state.yesterdayFoods.isNotEmpty()) QuickFoodRow("Kemarin", state.yesterdayFoods.map {
                        it.copy(id = 0, mealId = 0, minute = defaultMinute)
                    }, "yesterday_menu") { save(it, false, true) }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                Column(Modifier.weight(1f)) {
                    Text("Nama", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    OutlinedTextField(name, { value ->
                        name = value.take(80)
                        tags = (suggestFoodTags(name) and overrides.inv()) or (tags and overrides)
                    }, Modifier.fillMaxWidth().testTag(TestTags.FOOD_NAME), placeholder = { Text("Misalnya soto", style = MaterialTheme.typography.bodyMedium) },
                        shape = MaterialTheme.shapes.medium, singleLine = true, colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = colors.outlineVariant))
                }
                IconToggleButton(favorite, { favorite = it }, Modifier.size(Spacing.action).testTag(TestTags.FOOD_FAVORITE)
                    .background(if (favorite) tint else colors.surfaceVariant, MaterialTheme.shapes.medium)) {
                    SymbolIcon(Symbol.STAR, description = "Simpan ke favorit", filled = favorite, tint = if (favorite) accent else colors.onSurface)
                }
                Column {
                    Text("Jam", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    OutlinedButton({
                        TimePickerDialog(context, { _, hour, min -> minute = hour * 60 + min }, minute / 60, minute % 60, true).show()
                    }, Modifier.heightIn(min = 56.dp).testTag(TestTags.FOOD_TIME), shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = Spacing.gap),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)) {
                        Text(foodTime(minute), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                    }
                }
            }
            Text("Saran dari nama makanan. Ketuk untuk mengubah.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                FoodTag.entries.forEach { tag ->
                    val active = tags and tag.bit != 0
                    val shape = MaterialTheme.shapes.small
                    Surface(Modifier.weight(if (tag == FoodTag.SWEET) 1.38f else 1f).fillMaxHeight().heightIn(min = Spacing.circle)
                        .testTag(TestTags.foodQuality(tag.testKey)).toggleable(active, role = Role.Checkbox) {
                            overrides = overrides or tag.bit
                            tags = tags xor tag.bit
                        }, shape = shape, color = if (active) tint else colors.surface,
                        contentColor = if (active) accent else colors.onSurfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) accent else colors.outlineVariant)) {
                        Row(Modifier.padding(Spacing.half), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            if (active) SymbolIcon(Symbol.CHECK, size = 16.dp)
                            Text(tag.label.replace("/", "/\u200B"), style = MaterialTheme.typography.labelSmall,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
            }
            TextButton({ detail = !detail }, Modifier.testTag(TestTags.FOOD_DETAILS), contentPadding = PaddingValues(0.dp)) {
                SymbolIcon(if (detail) Symbol.EXPAND_LESS else Symbol.CHEVRON_RIGHT, size = Spacing.iconSmall)
                Text("Detail (opsional)", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            }
            if (detail) {
                Text("Porsi", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    listOf("Kecil", "Normal", "Besar").forEachIndexed { index, item -> LifeChip(item, portion == item, TestTags.foodPortion(index)) { portion = if (portion == item) null else item } }
                }
                Text("Perkiraan kalori", Modifier.testTag(TestTags.NUTRITION_ESTIMATE), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    listOf(250, 500, 750).forEachIndexed { index, amount -> LifeChip("~$amount kkal", calories == amount, TestTags.foodEstimate(index)) { calories = if (calories == amount) null else amount } }
                }
            }
            Button(onClick = {
                if (name.isBlank()) {
                    Toast.makeText(context, "Isi nama makanan dulu.", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                save(Food(id = existing?.id ?: 0L, mealId = existing?.mealId ?: 0L, description = name.trim(), calories = calories, minute = minute, tags = tags, portion = portion), favorite, false)
            }, Modifier.fillMaxWidth().heightIn(min = Spacing.action).testTag(TestTags.NUTRITION_FOOD_SAVE), enabled = !state.busy,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE440D), contentColor = Color.White)) { Text("Simpan makanan") }
            if (slot != MealSlot.SNACK) {
                val skipped = state.currentMeals.any { it.meal.slot == slot && it.meal.skipped }
                TextButton({ skip(!skipped) }, Modifier.align(Alignment.CenterHorizontally).testTag(TestTags.FOOD_SKIP_ACTION)) { Text(if (skipped) "Urungkan tidak makan" else "Tidak makan") }
            }
            Spacer(Modifier.height(Spacing.margin))
        }
    }
}

@Composable
private fun QuickFoodRow(label: String, foods: List<Food>, tag: String, add: (Food) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
            foods.forEachIndexed { index, food ->
                Surface(onClick = { add(food) }, modifier = Modifier.heightIn(min = Spacing.circle).testTag(TestTags.quickFood(tag, index)),
                    shape = MaterialTheme.shapes.small) {
                    Row(Modifier.padding(horizontal = Spacing.unit), verticalAlignment = Alignment.CenterVertically) {
                        SymbolIcon(Symbol.ADD, size = 16.dp)
                        Text(food.description, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionWeek(state: NutritionUiState, showDay: (Long) -> Unit) {
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Text("7 hari terakhir", style = MaterialTheme.typography.titleLarge)
        Text("Pilar tercapai", style = MaterialTheme.typography.labelSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
            for (index in 0..6) {
                val day = state.day - 6 + index
                val label = LocalDate.ofEpochDay(day).format(dayFormat)
                val count = state.summary(day).status.count { it }
                Column(Modifier.weight(1f).testTag(TestTags.nutritionDay(index)).semantics { contentDescription = "$label, $count dari 4 pilar" }
                    .clickable { showDay(day) }.padding(vertical = Spacing.unit), horizontalAlignment = Alignment.CenterHorizontally) {
                    for (bar in 0..3) Box(Modifier.fillMaxWidth().height(Spacing.unit).padding(Spacing.half / 2)
                        .background(if (bar >= 4 - count) lifeColors.workout else MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small))
                    Text(label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun PillarInfo(index: Int, summary: NutritionSummary, close: () -> Unit) {
    val detail = when (index) {
        0 -> "Air tercatat: ${summary.water}/${summary.target} gelas. Tercapai saat jumlah gelas memenuhi target."
        1 -> summary.protein.takeIf { it.isNotEmpty() }?.joinToString { it.description }?.let { "Sumber: $it" } ?: "Belum ada makanan berlabel Protein."
        2 -> summary.produce.takeIf { it.isNotEmpty() }?.joinToString { it.description }?.let { "Sumber: $it" } ?: "Belum ada makanan berlabel Sayur/Buah."
        else -> if (summary.foods.isEmpty()) "Belum ada makanan yang bisa dinilai." else if (summary.sweet.isEmpty()) "Tidak ada catatan bertanda Manis/Gorengan." else "Manis/Gorengan: ${summary.sweet.joinToString { it.description }}"
    }
    AlertDialog(onDismissRequest = close, title = { Text(nutritionLabels[index]) }, text = { Text(detail) }, confirmButton = { TextButton(close) { Text("Tutup") } })
}

@Composable
private fun DayInfo(state: NutritionUiState, day: Long, close: () -> Unit) {
    val summary = state.summary(day)
    LifeSheet(close) {
        Column(Modifier.fillMaxWidth().padding(Spacing.margin).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            Text("Catatan nutrisi", style = MaterialTheme.typography.titleLarge)
            Text(LocalDate.ofEpochDay(day).format(historyFormat))
            Text("${summary.status.count { it }}/4 pilar · ${summary.water} gelas")
            Text(nutritionLabels.filterIndexed { index, _ -> summary.status[index] }.joinToString(" · ").ifEmpty { "Belum ada pilar tercapai" })
            val recorded = state.mealsOn(day).filter { it.recorded }
            if (recorded.isEmpty()) Text("Belum ada catatan makan.")
            recorded.forEach { item ->
                Text(item.meal.slot.label, style = MaterialTheme.typography.titleMedium)
                if (item.meal.skipped) Text("Tidak makan") else item.foods.forEach { Text("${it.description} · Jam ${foodTime(it.minute)}") }
            }
        }
    }
}

@Composable
private fun TargetDialog(target: Int, close: () -> Unit, save: (Int) -> Unit) {
    var value by rememberSaveable { mutableStateOf(target.toString()) }
    val valid = value.toIntOrNull()?.takeIf { it in 1..99 }
    AlertDialog(onDismissRequest = close, title = { Text("Target air harian") }, text = {
        OutlinedTextField(value, { value = it.filter(Char::isDigit).take(2) }, label = { Text("Gelas") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
    }, confirmButton = { TextButton({ valid?.let(save) }, enabled = valid != null) { Text("Simpan") } }, dismissButton = { TextButton(close) { Text("Batal") } })
}
