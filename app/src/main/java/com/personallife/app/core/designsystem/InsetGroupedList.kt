package com.personallife.app.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Small grouped lists. For interactive rows, supply the tagged control in [row]. */
@Composable
fun <T> InsetGroupedList(
    items: List<T>,
    itemKey: (T) -> Any,
    testTag: String,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    row: @Composable RowScope.(T) -> Unit,
) {
    AppCard(modifier, testTag) {
        if (items.isEmpty()) EmptyState(emptyMessage, "${testTag}_empty")
        items.forEachIndexed { index, item ->
            key(itemKey(item)) {
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.unit),
                ) { row(item) }
            }
        }
    }
}
