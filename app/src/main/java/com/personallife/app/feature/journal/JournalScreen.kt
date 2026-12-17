package com.personallife.app.feature.journal

import androidx.compose.runtime.Composable
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
fun JournalScreen() {
    val tab = Tab.JOURNAL
    LargeTitleScaffold(tab.label, TestTags.screen(tab)) {}
}
