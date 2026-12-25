package com.personallife.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

data class Segment(val label: String, val testTag: String, val enabled: Boolean = true, val alias: String? = null)

@Composable
fun SegmentedControl(
    options: List<Segment>,
    selectedIndex: Int,
    testTag: String,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    require(selectedIndex == -1 || selectedIndex in options.indices)
    require(options.map { it.testTag }.distinct().size == options.size)
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().testTag(testTag).selectableGroup()
            .background(colors.surfaceVariant, CircleShape).padding(horizontal = Spacing.half)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, option ->
            val selected = selectedIndex == index
            val fill by animateColorAsState(
                if (selected) colors.surface else Color.Transparent,
                tween(Motion.controlMillis, easing = Motion.standard), label = "Segment",
            )
            val shape = CircleShape
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = Spacing.circle)
                    .testTag(option.testTag).alpha(if (option.enabled) 1f else .5f)
                    .selectable(selected, option.enabled, role = Role.Tab) { onSelect(index) }
                    .padding(vertical = Spacing.half)
                    .shadow(if (selected && !lifeDarkMode) 1.dp else 0.dp, shape).clip(shape).background(fill)
                    .padding(horizontal = 1.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option.label, modifier = option.alias?.let { Modifier.testTag(it) } ?: Modifier, color = if (selected) colors.secondary else colors.onSurfaceVariant,
                    style = if (options.size >= 4) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
