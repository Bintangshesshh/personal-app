package com.personallife.app.core.data.task

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderAccessTest {
    @Test fun permissionGrantedSchedulesExactlyOnce() {
        val calls = mutableListOf<String>()
        scheduleReminder(true, { calls.add("exact") }, { calls.add("approximate") })
        assertEquals(listOf("exact"), calls)
    }

    @Test fun denialAndRevocationKeepTheReminder() {
        for (allowed in listOf(false, true)) {
            var runs = 0
            scheduleReminder(allowed, { check(allowed); throw SecurityException() }, { runs++ })
            assertEquals(1, runs)
        }
    }
}
