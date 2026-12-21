package com.personallife.app

import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.journal.MoodEntry
import com.personallife.app.core.data.journal.MoodRepository
import com.personallife.app.feature.journal.JournalEvent
import com.personallife.app.feature.journal.MoodViewModel
import com.personallife.app.feature.journal.localDays
import java.time.Duration
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MoodTest {
    private class Moods : MoodRepository {
        val rows = MutableStateFlow(emptyMap<Long, MoodEntry>())
        override fun observe(day: Long) = rows.map { it[day] }
        override suspend fun save(entry: MoodEntry) {
            rows.value += entry.day to entry
        }
        override suspend fun clear(day: Long) {
            rows.value -= day
        }
    }

    @Test fun oneEntryPerDayCanBeReplacedAndCleared() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val repo = Moods()
        val model = MoodViewModel(repo)
        try {
            backgroundScope.launch(dispatcher) { model.state.collect {} }
            assertNull(model.state.value)
            for (level in 1..5) {
                model.onEvent(JournalEvent.Mood(level))
                assertEquals(level, model.state.value?.level)
                assertEquals(1, repo.rows.value.size)
            }
            model.onEvent(JournalEvent.Mood(0))
            model.onEvent(JournalEvent.Mood(6))
            assertEquals(5, model.state.value?.level)
            model.onEvent(JournalEvent.Mood(5))
            assertNull(model.state.value)
            assertEquals(0, repo.rows.value.size)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test fun midnightSwitchesObservationWithoutDeletingYesterday() = runTest {
        val start = ZonedDateTime.parse("2026-12-31T23:59:59+07:00[Asia/Jakarta]")
        val day = start.toLocalDate().toEpochDay()
        val repo = Moods()
        repo.save(MoodEntry(day, 3))
        val results = mutableListOf<MoodEntry?>()
        backgroundScope.launch {
            localDays { start.plus(Duration.ofMillis(testScheduler.currentTime)) }
                .flatMapLatest(repo::observe).collect { results += it }
        }
        advanceTimeBy(1_000)
        assertEquals(listOf(MoodEntry(day, 3)), results)
        runCurrent()
        assertNull(results.last())
        repo.save(MoodEntry(day + 1, 4))
        runCurrent()
        assertEquals(MoodEntry(day + 1, 4), results.last())
        assertEquals(2, repo.rows.value.size)
    }
}
