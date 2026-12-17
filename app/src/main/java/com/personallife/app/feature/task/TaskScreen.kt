package com.personallife.app.feature.task

import androidx.compose.runtime.Composable
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
fun TaskScreen() {
    val tab = Tab.TASK
    LargeTitleScaffold(tab.label, TestTags.screen(tab)) {}
}
