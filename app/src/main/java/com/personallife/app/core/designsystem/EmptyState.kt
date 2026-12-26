package com.personallife.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun EmptyState(message: String, testTag: String, modifier: Modifier = Modifier) {
    Text(
        message,
        modifier.fillMaxWidth().testTag(testTag).padding(horizontal = 4.dp, vertical = 22.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** A small stack of cards drawn in the current tab's palette. */
@Composable
fun EmptyCards(modifier: Modifier = Modifier, chat: Boolean = false) {
    val ink = lifePalette.action
    val paper = lifePalette.onAction
    Canvas(modifier.size(92.dp, 68.dp)) {
        val u = size.width / 92
        fun point(x: Int, y: Int) = Offset(x * u, y * u)
        val radius = CornerRadius(9 * u)
        drawCircle(ink.copy(alpha = .09f), 33 * u)
        rotate(-14f) {
            drawRoundRect(ink.copy(alpha = .32f), point(14, 10), Size(48 * u, 39 * u), radius)
        }
        rotate(7f) {
            drawRoundRect(ink, point(26, 17), Size(48 * u, 36 * u), radius)
            if (chat) {
                drawLine(ink, point(39, 51), point(35, 57), 6 * u, StrokeCap.Round)
                for (x in 40..60 step 10) drawCircle(paper, 2.6f * u, point(x, 35))
            } else {
                drawLine(paper, point(39, 35), point(46, 42), 4 * u, StrokeCap.Round)
                drawLine(paper, point(46, 42), point(60, 28), 4 * u, StrokeCap.Round)
            }
        }
        drawLine(ink, point(77, 5), point(77, 15), 2 * u, StrokeCap.Round)
        drawLine(ink, point(72, 10), point(82, 10), 2 * u, StrokeCap.Round)
        drawCircle(ink, 2 * u, point(13, 54))
    }
}
