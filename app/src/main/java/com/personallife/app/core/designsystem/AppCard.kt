package com.personallife.app.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Use one card action OR individual controls in the content. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    testTag: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(horizontal = Spacing.margin),
    content: @Composable ColumnScope.() -> Unit,
) {
    require(onClick == null || !testTag.isNullOrBlank()) { "Interactive cards require a testTag" }
    Surface(
        modifier = modifier.fillMaxWidth().alpha(if (enabled) 1f else .5f),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        shadowElevation = 1.dp,
    ) {
        val target = if (testTag == null) Modifier else Modifier.testTag(testTag)
        val action = if (onClick == null) Modifier else Modifier
            .heightIn(min = Spacing.touch)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        Column(target.then(action).padding(padding), content = content)
    }
}
