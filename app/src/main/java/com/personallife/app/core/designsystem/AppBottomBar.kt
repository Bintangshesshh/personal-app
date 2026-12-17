package com.personallife.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import com.personallife.app.core.ui.TestTags
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.personallife.app.core.ui.Tab

@Composable
fun AppBottomBar(
    selected: Tab,
    testTag: (Tab) -> String = TestTags::tab,
    onSelect: (Tab) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.background(colors.surface).navigationBarsPadding()) {
        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
        Row(
            Modifier.fillMaxWidth().selectableGroup()
                .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 2.dp),
        ) {
            Tab.entries.forEach { tab ->
                val active = tab == selected
                val tint = if (active) colors.secondary else colors.onSurfaceVariant
                Column(
                    Modifier.weight(1f).heightIn(min = 49.dp).testTag(testTag(tab))
                        .selectable(active, role = Role.Tab) { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) {
                    Icon(painterResource(if (active) tab.activeIcon else tab.icon), null, tint = tint)
                    Text(
                        tab.label, color = tint, style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight(if (active) 625 else 520),
                    )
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
