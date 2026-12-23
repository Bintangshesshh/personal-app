package com.personallife.app.feature.fitness

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.personallife.app.core.designsystem.Segment
import com.personallife.app.core.designsystem.SegmentedControl
import com.personallife.app.core.ui.Destination
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags
import com.personallife.app.feature.focus.PillarViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun FitnessScreen(open: (Destination) -> Unit, requested: Section? = null, pillarModel: PillarViewModel,
    launchPlan: Boolean = false, planConsumed: () -> Unit = {}, consumed: () -> Unit = {}) {
    val tab = Tab.FITNESS
    val pillars by pillarModel.state.collectAsStateWithLifecycle()
    var section by rememberSaveable { mutableStateOf(Section.WORKOUT) }
    LaunchedEffect(requested) {
        if (requested != null) {
            section = requested
            consumed()
        }
    }
    LargeTitleScaffold(tab.label, TestTags.screen(tab)) {
        val labels = listOf("Workout", "Nutrisi", "Langkah")
        SegmentedControl(Section.entries.map { Segment(labels[it.ordinal], TestTags.section(if (it == Section.ACTIVITY) "steps" else it.name.lowercase())) },
            section.ordinal, TestTags.section("tabs")) { section = Section.entries[it] }
        when (section) {
            Section.ACTIVITY -> StepsScreen(pillarModel)
            Section.NUTRITION -> NutritionScreen()
            Section.WORKOUT -> WorkoutScreen(pillars, launchPlan = launchPlan, consumed = planConsumed)
        }
    }
}
