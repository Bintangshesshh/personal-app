package com.personallife.app.core.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Terang", widthDp = 393)
@Preview(name = "Gelap", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
private annotation class ComponentPreview

@Composable
private fun Sample(content: @Composable ColumnScope.() -> Unit) {
    LifeTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.padding(Spacing.margin), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                content()
            }
        }
    }
}

@ComponentPreview
@Composable
private fun AppCardPreview() = Sample {
    AppCard(padding = PaddingValues(Spacing.margin)) { Text("Tugas", style = MaterialTheme.typography.titleLarge) }
}

@ComponentPreview
@Composable
private fun ProgressRingPreview() = Sample {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        ProgressRing(1450, 2000, "kkal", "Kalori", lifeColors.calories, "preview_calories")
        ProgressRing(6820, 10000, "5,1 km", "Langkah", lifeColors.steps, "preview_steps")
    }
}

@ComponentPreview
@Composable
private fun SegmentedControlPreview() = Sample {
    SegmentedControl(
        listOf(Segment("Hari ini", "today"), Segment("Mendatang", "soon"), Segment("Selesai", "done")),
        0, "preview_tabs",
    ) {}
}

@ComponentPreview
@Composable
private fun RoundCheckboxPreview() = Sample {
    Row {
        RoundCheckbox(false, "Tugas", "preview_open") {}
        RoundCheckbox(true, "Tugas", "preview_done") {}
        RoundCheckbox(false, "Tugas", "preview_disabled", enabled = false) {}
    }
}

@ComponentPreview
@Composable
private fun InsetGroupedListPreview() = Sample {
    InsetGroupedList(listOf("Chat", "Apps", "Pengaturan"), { it }, "preview_menu", "") { Text(it) }
}

@ComponentPreview
@Composable
private fun EmptyStatePreview() = Sample {
    AppCard { EmptyState("Tidak ada tugas 🎉", "preview_empty") }
}
