package com.personallife.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.dp
import com.personallife.app.core.ui.Tab

@Composable
fun LookPreview(selected: Tab, select: (Tab) -> Unit) {
    val layer = rememberGraphicsLayer()
    Box(Modifier.fillMaxWidth().height(110.dp).clip(MaterialTheme.shapes.large), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize().drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }) {
            drawRect(Color(0xffe9e2cf))
            drawCircle(Color(0xffb2da98), size.height * .66f, Offset(0f, size.height))
            drawCircle(Color(0xff9ed6f3), size.height * .6f, Offset(size.width * .8f, 0f))
            repeat(12) {
                val x = it * size.width / 11
                drawLine(Color.White, Offset(x, 0f), Offset(x + 35.dp.toPx(), size.height), 4.dp.toPx())
            }
            drawLine(Color.White, Offset.Zero, Offset(size.width, size.height), 7.dp.toPx())
            drawLine(Color.White, Offset(0f, size.height), Offset(size.width, 0f), 8.dp.toPx())
        }
        AppBottomBar(selected, testTag = { tab ->
            when (tab) {
                Tab.HOME -> "preview_tab_home"
                Tab.JOURNAL -> "preview_tab_journal"
                Tab.TASK -> "preview_tab_task"
                Tab.FITNESS -> "preview_tab_fitness"
                Tab.YOU -> "preview_tab_you"
            }
        }, backdrop = layer, preview = true, onSelect = select)
    }
}
