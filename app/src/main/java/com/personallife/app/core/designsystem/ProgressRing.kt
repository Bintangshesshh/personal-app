package com.personallife.app.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

internal fun progressFraction(value: Long, target: Long): Float =
    if (target <= 0L) 0f else (value.toFloat() / target).coerceIn(0f, 1f)

internal fun formatCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(value)

@Composable
fun ProgressRing(
    value: Long,
    target: Long,
    unit: String,
    label: String,
    color: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    diameter: androidx.compose.ui.unit.Dp = Spacing.ring,
    centerSymbol: Symbol? = null,
    centerVector: Int? = null,
) {
    val amount = remember(value) { formatCount(value) }
    val goal = remember(target) { formatCount(target) }
    val fraction = progressFraction(value, target)
    val preview = LocalInspectionMode.current
    var started by remember { mutableStateOf(preview) }
    LaunchedEffect(Unit) { started = true }
    val progress by animateFloatAsState(
        if (started) fraction else 0f,
        tween(Motion.ringMillis, easing = Motion.standard), label = "Progress",
    )
    Box(
        modifier.size(diameter).clearAndSetSemantics {
            this.testTag = testTag
            contentDescription = if (target > 0) "$label, $amount dari $goal, $unit" else "$label, $amount, $unit"
            progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val scale = size.minDimension / 112f
            val radius = 49f * scale
            val stroke = Stroke(11f * scale, cap = StrokeCap.Round)
            drawCircle(color.copy(alpha = .16f), radius, style = stroke)
            if (progress > 0f) {
                drawArc(
                    color, -90f, progress * 360f, false,
                    topLeft = center - Offset(radius, radius),
                    size = Size(2 * radius, 2 * radius), style = stroke,
                )
            }
        }
        if ((centerVector != null || centerSymbol != null) && fraction == 1f && progress >= .999f) {
            SymbolIcon(Symbol.CHECK_CIRCLE, tint = color, filled = true, size = diameter / 2)
        } else if (centerVector != null) {
            V3Glyph(centerVector, modifier = Modifier.size(diameter / 2), color = color)
        } else if (centerSymbol != null) {
            SymbolIcon(centerSymbol, tint = color, filled = true, size = diameter / 2)
        } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                amount, style = MaterialTheme.typography.displaySmall,
                fontSize = when {
                    amount.length > 7 -> 14.sp
                    amount.length > 5 -> 18.sp
                    else -> 23.sp
                },
                maxLines = 1,
            )
            Spacer(Modifier.height(Spacing.half))
            Text(
                unit, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall, fontSize = 12.sp,
                letterSpacing = (-.015).em, maxLines = 1,
            )
        }
    }
}
