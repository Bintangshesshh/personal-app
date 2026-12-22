package com.personallife.app

import com.personallife.app.feature.home.dailyInsightIndex
import org.junit.Assert.assertEquals
import org.junit.Test

class InsightLogicTest {
    @Test fun rotatesOnLocalDayAndWraps() {
        assertEquals(39, dailyInsightIndex(19999, 40))
        assertEquals(0, dailyInsightIndex(20000, 40))
        assertEquals(1, dailyInsightIndex(20001, 40))
        assertEquals(39, dailyInsightIndex(-1, 40))
    }
}
