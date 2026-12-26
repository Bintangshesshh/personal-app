package com.personallife.app.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun RoundCheckbox(
    checked: Boolean,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val accent = lifePalette.action
    val mark = lifePalette.onAction
    val outline = lifeColors.check
    val progress by animateFloatAsState(
        if (checked) 1f else 0f, tween(Motion.controlMillis, easing = Motion.standard),
        label = "Check",
    )
    Box(
        modifier.size(Spacing.touch).testTag(testTag)
            .semantics { contentDescription = label }
            .toggleable(checked, enabled, role = Role.Checkbox) { next ->
                if (next) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                onCheckedChange(next)
            }
            .alpha(if (enabled) 1f else .5f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Spacing.checkbox).scale(if (checked) .65f + .35f * progress else 1f)) {
            val border = 1.6.dp.toPx()
            if (!checked) {
                drawCircle(outline, size.minDimension / 2 - border / 2, style = Stroke(border))
            } else {
                drawCircle(accent)
                val side = size.minDimension
                val middle = Offset(side * .43f, side * .67f)
                drawLine(mark, Offset(side * .24f, side * .48f), middle, 2.dp.toPx(), StrokeCap.Round)
                drawLine(mark, middle, Offset(side * .76f, side * .33f), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}
