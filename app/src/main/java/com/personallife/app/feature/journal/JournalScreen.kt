package com.personallife.app.feature.journal

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.personallife.app.core.designsystem.Spacing
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

@Composable
fun JournalScreen(create: () -> Unit) {
    val tab = Tab.JOURNAL
    LargeTitleScaffold(tab.label, TestTags.screen(tab)) {
        Box(Modifier.fillMaxSize().padding(bottom = Spacing.margin), contentAlignment = Alignment.BottomEnd) {
            FloatingActionButton(create, Modifier.testTag(TestTags.JOURNAL_NEW)
                .semantics { contentDescription = "Catatan baru" }) { Text("+") }
        }
    }
}
