package com.personallife.app.feature.fitness

import androidx.compose.runtime.Composable
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
fun FitnessScreen() {
    val tab = Tab.FITNESS
    LargeTitleScaffold(tab.label, TestTags.screen(tab)) {}
}
