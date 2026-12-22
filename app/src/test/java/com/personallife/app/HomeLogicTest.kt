package com.personallife.app

import com.personallife.app.core.data.task.Task
import com.personallife.app.core.data.you.QuickAppCategory
import com.personallife.app.feature.home.nextFocusTasks
import com.personallife.app.feature.home.needsFocusConfirmation
import org.junit.Assert.*
import org.junit.Test

class HomeLogicTest {
    @Test fun todayOnlyMitBeforeDeadlineAndMaximumThree() {
        fun task(id: Long, day: Long, minute: Int, mit: Boolean = false, completed: Boolean = false) =
            Task(id = id, title = "Task $id", dueDay = day, minute = minute, isMit = mit, completed = completed)
        val today = 20000L
        val tasks = listOf(task(1, today, 100), task(2, today, 800, true), task(3, today, 300, true),
            task(4, today, 150), task(5, today + 1, 50, true), task(6, today - 1, 50, true), task(7, today, 50, true, true))
        assertEquals(listOf(3L, 2L, 1L), nextFocusTasks(tasks, today).map { it.id })
        assertTrue(nextFocusTasks(tasks, today + 5).isEmpty())
    }

    @Test fun focusConfirmationOnlyForEntertainmentWhenEnabled() {
        for (category in QuickAppCategory.entries) {
            assertFalse(needsFocusConfirmation(false, category))
            assertEquals(category == QuickAppCategory.HIBURAN, needsFocusConfirmation(true, category))
        }
    }
}
