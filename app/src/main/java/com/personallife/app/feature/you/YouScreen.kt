package com.personallife.app.feature.you

import androidx.compose.runtime.Composable
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
fun YouScreen() {
    val tab = Tab.YOU
    LargeTitleScaffold(tab.label, TestTags.screen(tab)) {}
}
