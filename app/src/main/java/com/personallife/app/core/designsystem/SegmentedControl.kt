package com.personallife.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Segment(val label: String, val testTag: String, val enabled: Boolean = true)

@Composable
fun SegmentedControl(
    options: List<Segment>,
    selectedIndex: Int,
    testTag: String,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    require(selectedIndex in options.indices)
    require(options.map { it.testTag }.distinct().size == options.size)
    val colors = MaterialTheme.colorScheme
    val compact = LocalConfiguration.current.screenWidthDp <= 360
    Row(
        modifier.fillMaxWidth().testTag(testTag).selectableGroup()
            .background(colors.surfaceVariant, MaterialTheme.shapes.medium).padding(3.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, option ->
            val selected = selectedIndex == index
            val fill by animateColorAsState(
                if (selected) colors.surface else Color.Transparent,
                tween(Motion.controlMillis, easing = Motion.standard), label = "Segment",
            )
            val shape = MaterialTheme.shapes.small
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 42.dp)
                    .testTag(option.testTag).alpha(if (option.enabled) 1f else .5f)
                    .shadow(if (selected) 2.dp else 0.dp, shape).clip(shape).background(fill)
                    .selectable(selected, option.enabled, role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 3.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option.label, color = colors.onSurface, style = MaterialTheme.typography.labelMedium,
                    fontSize = if (compact) 13.sp else 14.sp,
                    fontWeight = FontWeight(if (selected) 620 else 530), textAlign = TextAlign.Center,
                )
            }
        }
    }
}
