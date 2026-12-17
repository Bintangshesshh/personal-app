package com.personallife.app.feature.home

import androidx.compose.runtime.Composable
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
fun HomeScreen() {
    val tab = Tab.HOME
    LargeTitleScaffold(tab.label, TestTags.screen(tab)) {}
}
