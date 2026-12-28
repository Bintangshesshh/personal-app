package com.personallife.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.personallife.app.core.data.you.MaterialMode
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags

private fun Tab.symbol() = when (this) {
    Tab.HOME -> Symbol.HOME
    Tab.JOURNAL -> Symbol.AUTO_STORIES
    Tab.TASK -> Symbol.CHECK_CIRCLE
    Tab.FITNESS -> Symbol.MONITOR_HEART
    Tab.YOU -> Symbol.PERSON
}

@Composable
fun AppBottomBar(
    selected: Tab,
    testTag: (Tab) -> String = TestTags::tab,
    backdrop: GraphicsLayer? = null,
    preview: Boolean = false,
    onSelect: (Tab) -> Unit,
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val palette = sectionPalette(selected)
    val glass = if (android.os.Build.VERSION.SDK_INT >= 31 && androidx.compose.ui.platform.LocalView.current.isHardwareAccelerated)
        lifeMaterialMode else MaterialMode.SOLID
    val radius = if (glass == MaterialMode.CLEAR) 8.dp else 16.dp
    val alpha = when (glass) {
        MaterialMode.CLEAR -> .58f
        MaterialMode.TINTED -> .85f
        MaterialMode.SOLID -> 1f
    }
    Box(
        Modifier.fillMaxWidth().then(if (preview) Modifier else Modifier.navigationBarsPadding())
            .padding(horizontal = Spacing.navigationInset).padding(bottom = Spacing.unit),
    ) {
        if (glass == MaterialMode.CLEAR && backdrop != null) {
            Box(Modifier.fillMaxWidth().height(Spacing.navigationHeight).clip(CircleShape).blur(radius).drawBehind {
                if (backdrop.size.height > 0) {
                    translate(-Spacing.navigationInset.toPx(), size.height - backdrop.size.height) { drawLayer(backdrop) }
                }
            })
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = alpha),
            border = androidx.compose.foundation.BorderStroke(androidx.compose.ui.unit.Dp(1f), MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = Spacing.half,
        ) {
            BoxWithConstraints(
                Modifier.fillMaxWidth().height(Spacing.navigationHeight)
                    .padding(Spacing.navigationPadding),
            ) {
                val slot = maxWidth / Tab.entries.size
                val offset by animateDpAsState(
                    slot * selected.ordinal, tween(Motion.navigationMillis, easing = Motion.standard),
                    label = "Tab selection",
                )
                val indicator by animateColorAsState(
                    palette.tint(lifeDarkMode), tween(Motion.controlMillis), label = "Tab color",
                )
                Box(
                    Modifier.offset { androidx.compose.ui.unit.IntOffset(offset.roundToPx(), 0) }.width(slot).fillMaxHeight()
                        .background(indicator, CircleShape),
                )
                Row(Modifier.fillMaxSize().selectableGroup()) {
                    Tab.entries.forEach { tab ->
                        val active = tab == selected
                        val tint = if (active) palette.ink(lifeDarkMode) else MaterialTheme.colorScheme.onSurface
                        Column(
                            Modifier.weight(1f).fillMaxHeight().testTag(testTag(tab))
                                .selectable(active, role = Role.Tab) {
                                    if (!active && !preview) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                    onSelect(tab)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            SymbolIcon(tab.symbol(), tint = tint, filled = active)
                            Text(
                                tab.label, color = tint, style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 393)
@Preview(widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BarPreview() {
    LifeTheme { AppBottomBar(Tab.HOME) {} }
}
