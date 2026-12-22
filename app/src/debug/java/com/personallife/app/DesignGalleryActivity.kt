package com.personallife.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags

/** Debug only. The sample data lives entirely in this activity. */
class DesignGalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Gallery { dark ->
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
}

@Composable
private fun Gallery(onTheme: (Boolean) -> Unit) {
    var theme by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(theme) { onTheme(theme == 1) }
    var checked by rememberSaveable { mutableStateOf(false) }
    var group by rememberSaveable { mutableIntStateOf(0) }
    var selectedMetric by rememberSaveable { mutableStateOf("") }
    var controls by rememberSaveable { mutableStateOf(false) }
    LifeTheme(darkMode = theme == 1) {
        Surface(
            modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(Modifier.safeDrawingPadding()) {
                LargeTitleScaffold(
                    "Pustaka komponen", TestTags.GALLERY,
                    action = {
                        RoundIconButton(Symbol.LAYERS, "Kontrol V3", TestTags.GALLERY_V3_CONTROLS) {
                            controls = true
                        }
                    },
                ) {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.margin),
                        verticalArrangement = Arrangement.spacedBy(Spacing.margin),
                    ) {
                        SegmentedControl(
                            listOf(Segment("Terang", TestTags.LIGHT), Segment("Gelap", TestTags.DARK)),
                            theme, TestTags.THEMES,
                        ) { theme = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                            AppCard(
                                modifier = Modifier.weight(1f), testTag = TestTags.CALORIES,
                                padding = PaddingValues(Spacing.gap), onClick = { selectedMetric = "Nutrisi" },
                            ) {
                                Text("Kalori", style = MaterialTheme.typography.titleMedium)
                                ProgressRing(
                                    1450, 2000, "kkal", "Kalori", lifeColors.calories,
                                    TestTags.CALORIE_RING, Modifier.align(Alignment.CenterHorizontally),
                                )
                                Text("dari 2.000 kkal", Modifier.align(Alignment.CenterHorizontally),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            AppCard(
                                modifier = Modifier.weight(1f), testTag = TestTags.STEPS,
                                padding = PaddingValues(Spacing.gap), onClick = { selectedMetric = "Aktivitas" },
                            ) {
                                Text("Langkah", style = MaterialTheme.typography.titleMedium)
                                ProgressRing(
                                    6820, 10000, "5,1 km", "Langkah", lifeColors.steps,
                                    TestTags.STEP_RING, Modifier.align(Alignment.CenterHorizontally),
                                )
                                Text("dari 10.000 langkah", Modifier.align(Alignment.CenterHorizontally),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (selectedMetric.isNotEmpty()) Text(selectedMetric, style = MaterialTheme.typography.titleMedium)
                        SegmentedControl(
                            listOf(
                                Segment("Hari ini", TestTags.TODAY),
                                Segment("Mendatang", TestTags.SOON),
                                Segment("Selesai", TestTags.DONE),
                            ),
                            group, TestTags.GROUP,
                        ) { group = it }
                        val rows = when (group) {
                            0 -> if (checked) listOf(1) else listOf(0, 1)
                            1 -> listOf(2)
                            else -> if (checked) listOf(0) else emptyList()
                        }
                        InsetGroupedList(rows, { it }, TestTags.ROWS, "Tidak ada tugas 🎉") { index ->
                            val name = listOf("Kirim revisi desain", "Belanja mingguan", "Yoga pagi")[index]
                            RoundCheckbox(
                                checked && index == 0, name, TestTags.sampleCheck(index), enabled = index == 0,
                            ) { checked = it }
                            Text(name, Modifier.weight(1f))
                            Text(
                                listOf("10:00", "17:00", "07:00")[index],
                                color = if (group == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
        if (controls) V3Controls { controls = false }
    }
}

@Composable
private fun V3Controls(close: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    LifeSheet(onDismissRequest = close) {
        StickyActionLayout(
            modifier = Modifier.fillMaxWidth().height(Spacing.action * 5)
                .semantics { testTagsAsResourceId = true }.padding(horizontal = Spacing.margin),
            action = { LifeCta("Selesai", TestTags.GALLERY_V3_CTA, onClick = close) },
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.gap),
            ) {
                AppCard(hero = true, tinted = true, padding = PaddingValues(Spacing.gap)) {
                    Text("Kontrol V3", style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                        ProgressRing(
                            35, 60, "mnt", "Akademik", lifeColors.academic, TestTags.GALLERY_V3_RING,
                            diameter = Spacing.circle, centerSymbol = Symbol.AUTO_STORIES,
                        )
                        LifeChip("Akademik", selected, TestTags.GALLERY_V3_CHIP) { selected = !selected }
                    }
                }
                LifeAccordion("Detail", expanded, TestTags.GALLERY_V3_DETAIL, { expanded = !expanded }) {
                    Text("Detail terbuka")
                }
            }
        }
    }
}
