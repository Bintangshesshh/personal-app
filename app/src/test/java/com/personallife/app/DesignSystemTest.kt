package com.personallife.app

import com.personallife.app.core.designsystem.formatCount
import com.personallife.app.core.designsystem.progressFraction
import com.personallife.app.core.designsystem.sectionPalette
import com.personallife.app.core.ui.Tab
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemTest {
    @Test fun v3SectionActionAndTintTextHaveSufficientContrast() {
        for (tab in Tab.entries) {
            val palette = sectionPalette(tab)
            val pairs = listOf(
                palette.action to palette.onAction,
                palette.lightTint to palette.lightInk,
                palette.darkTint to palette.darkInk,
            )
            for ((background, foreground) in pairs) {
                val a = background.luminance()
                val b = foreground.luminance()
                val ratio = (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
                assertTrue("${tab.label}: $ratio", ratio >= 4.5f)
            }
        }
    }

    @Test fun invalidTargetsNeverProduceAnArc() {
        assertEquals(0f, progressFraction(100, 0), 0f)
        assertEquals(0f, progressFraction(100, -5), 0f)
    }

    @Test fun onlyTheArcIsCapped() {
        assertEquals(0f, progressFraction(-1, 2000), 0f)
        assertEquals(.725f, progressFraction(1450, 2000), .0001f)
        assertEquals(1f, progressFraction(12000, 10000), 0f)
        assertEquals("12.000", formatCount(12000))
    }

    @Test fun indonesianGrouping() {
        assertEquals("0", formatCount(0))
        assertEquals("6.820", formatCount(6820))
        assertEquals("1.000.000", formatCount(1000000))
    }
}
