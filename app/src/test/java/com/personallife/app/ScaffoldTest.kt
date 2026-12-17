package com.personallife.app

import com.personallife.app.core.data.task.Task
import com.personallife.app.core.data.you.ThemeMode
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScaffoldTest {
    @Test fun themeFallback() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("unknown"))
        assertTrue(ThemeMode.SYSTEM.isDark(true))
        assertTrue(ThemeMode.fromStored("DARK").isDark(false))
        assertTrue(!ThemeMode.LIGHT.isDark(true))
    }

    @Test fun navigationContract() {
        assertEquals(listOf("Home", "Jurnal", "Task", "Fitness", "You"), Tab.entries.map { it.label })
        val ids = Tab.entries.flatMap { listOf(TestTags.tab(it), TestTags.screen(it)) }
        assertEquals(10, ids.distinct().size)
        assertTrue(ids.all { it.matches(Regex("[a-z]+_[a-z]+")) })
    }

    @Test fun taskValidation() {
        val task = Task(title = "Belajar", dueDay = 20000, minute = 1439)
        assertEquals(null, task.reminderMinutes)
        listOf(0, 15, 60).forEach { task.copy(reminderMinutes = it) }
        assertTrue(runCatching { task.copy(reminderMinutes = -1) }.isFailure)
        assertTrue(runCatching { task.copy(title = " ") }.isFailure)
        assertTrue(runCatching { task.copy(minute = 1440) }.isFailure)
    }
}
