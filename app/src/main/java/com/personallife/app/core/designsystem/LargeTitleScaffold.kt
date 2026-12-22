package com.personallife.app.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun LargeTitleScaffold(
    title: String,
    testTag: String,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = Spacing.margin).padding(top = Spacing.half),
        verticalArrangement = Arrangement.spacedBy(Spacing.margin),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = Spacing.circle), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title, Modifier.weight(1f).testTag(testTag).semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
            )
            action()
        }
        content()
    }
}

@Preview
@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TitlePreview() {
    LifeTheme { LargeTitleScaffold("Jurnal", "journal_screen") {} }
}
