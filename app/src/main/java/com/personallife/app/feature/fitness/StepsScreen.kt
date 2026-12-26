package com.personallife.app.feature.fitness

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.fitness.StepAction
import com.personallife.app.core.data.fitness.StepDay
import com.personallife.app.core.data.fitness.StepSourceDecision
import com.personallife.app.core.data.fitness.formatStepKm
import com.personallife.app.core.data.fitness.stepBarFraction
import com.personallife.app.core.designsystem.AppCard
import com.personallife.app.core.designsystem.ProgressRing
import com.personallife.app.core.designsystem.Spacing
import com.personallife.app.core.designsystem.Symbol
import com.personallife.app.core.designsystem.SymbolIcon
import com.personallife.app.core.designsystem.formatCount
import com.personallife.app.core.designsystem.lifeColors
import com.personallife.app.core.ui.TestTags
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val stepWeekday = DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag("id-ID"))
private val stepDate = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.forLanguageTag("id-ID"))

@Composable
fun ColumnScope.StepsScreen(pillars: com.personallife.app.feature.focus.PillarViewModel, model: StepsViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableIntStateOf(6) }
    val healthLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { model.sync() }
    val activityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { model.sync() }
    LaunchedEffect(Unit) { model.sync() }

    val act: (StepAction) -> Unit = { action ->
        when (action) {
            StepAction.REQUEST_HEALTH -> healthLauncher.launch(model.healthPermissions)
            StepAction.REQUEST_ACTIVITY -> activityLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            StepAction.SYNC -> model.sync()
        }
    }

    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Spacing.unit),
        verticalArrangement = Arrangement.spacedBy(Spacing.gap),
    ) {
        MovementCard(pillars)
        Text("Langkah & Rute Jalan", style = MaterialTheme.typography.titleLarge)
        if (!state.today.recorded) StepsSource(state, act)
        StepsHero(state)
        StepsChart(state, selected) { selected = it }
        RouteCard(model, state.day)
        if (state.today.recorded) StepsSource(state, act)
    }
}

@Composable
private fun StepsHero(state: StepsUiState) {
    val today = state.today
    val detail = today.distanceMeters?.let { "${formatStepKm(it)} km" } ?: "Jarak belum tersedia"
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            ProgressRing(
                value = today.steps,
                target = state.target.toLong(),
                unit = "langkah",
                label = "Langkah hari ini",
                color = lifeColors.steps,
                testTag = TestTags.STEPS_RING,
                diameter = 64.dp,
                centerSymbol = Symbol.FOOTPRINT,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                if (!today.recorded) Text("Belum ada data hari ini", style = MaterialTheme.typography.labelMedium)
                Text(
                    "${formatCount(today.steps)} langkah",
                    Modifier.testTag(TestTags.STEPS_TODAY),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "$detail · Hari ini",
                    Modifier.testTag(TestTags.STEPS_TODAY_DETAIL),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Target ${formatCount(state.target.toLong())} langkah",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StepsChart(state: StepsUiState, selected: Int, select: (Int) -> Unit) {
    val peak = (state.week.maxOfOrNull { it.steps } ?: 0L).coerceAtLeast(1L)
    val chosen = state.week.getOrNull(selected)
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("7 hari terakhir", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(
                "${formatCount(chosen?.steps ?: 0L)} langkah",
                Modifier.testTag(TestTags.STEPS_WEEK_COUNT),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.height(Spacing.gap))
        Row(
            Modifier.fillMaxWidth().height(144.dp).testTag(TestTags.STEPS_WEEK).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.half),
        ) {
            state.week.forEachIndexed { index, day ->
                StepsBar(index, day, peak, index == selected, Modifier.weight(1f).fillMaxHeight()) { select(index) }
            }
        }
    }
}

@Composable
private fun StepsBar(index: Int, day: StepDay, peak: Long, selected: Boolean, modifier: Modifier, select: () -> Unit) {
    val date = LocalDate.ofEpochDay(day.day)
    val rawHeight = 104.dp * stepBarFraction(day.steps, peak)
    val barHeight = if (rawHeight < 2.dp) 2.dp else rawHeight
    Column(
        modifier.testTag(TestTags.stepsBar(index))
            .semantics {
                contentDescription = "${date.format(stepDate)}, ${formatCount(day.steps)} langkah"
            }
            .selectable(selected = selected, role = Role.Tab, onClick = select),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.width(21.dp).height(barHeight).background(
                if (selected) lifeColors.steps else lifeColors.steps.copy(alpha = .30f),
                RoundedCornerShape(8.dp),
            ),
        )
        Spacer(Modifier.height(Spacing.unit))
        Text(
            date.format(stepWeekday),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StepsSource(state: StepsUiState, act: (StepAction) -> Unit) {
    val source: StepSourceDecision = state.source
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Sumber data", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            SymbolIcon(
                if (source.synced) Symbol.CLOUD_DONE else Symbol.WARNING,
                tint = if (source.synced) lifeColors.success else lifeColors.warning,
                description = if (source.synced) "Tersinkron" else "Perlu perhatian",
            )
        }
        Spacer(Modifier.height(Spacing.unit))
        Text(source.title, Modifier.testTag(TestTags.STEPS_SOURCE), style = MaterialTheme.typography.bodyLarge)
        Text(
            source.detail,
            Modifier.testTag(TestTags.STEPS_SOURCE_STATUS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        source.warning?.let { warning ->
            Spacer(Modifier.height(Spacing.half))
            Text(warning, style = MaterialTheme.typography.bodySmall, color = lifeColors.warning)
        }
        if (source.action != null && source.actionLabel != null) {
            TextButton(
                onClick = { act(source.action) },
                Modifier.testTag(TestTags.STEPS_SYNC),
                enabled = !state.busy,
            ) {
                if (state.busy) {
                    CircularProgressIndicator(Modifier.size(Spacing.iconSmall), strokeWidth = 2.dp)
                    Spacer(Modifier.width(Spacing.unit))
                }
                Text(source.actionLabel)
            }
        }
        state.error?.let { message ->
            Spacer(Modifier.height(Spacing.half))
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}
