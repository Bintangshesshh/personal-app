package com.personallife.app.feature.fitness

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.personallife.app.core.designsystem.Segment
import com.personallife.app.core.designsystem.SegmentedControl
import com.personallife.app.core.ui.Destination
import com.personallife.app.core.ui.DestinationLink
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
fun FitnessScreen(open: (Destination) -> Unit, requested: Section? = null, consumed: () -> Unit = {}) {
    val tab = Tab.FITNESS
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
            Section.ACTIVITY -> DestinationLink(Destination.ROUTE, open)
            Section.NUTRITION -> NutritionScreen()
            Section.WORKOUT -> DestinationLink(Destination.SESSION, open)
        }
    }
}
