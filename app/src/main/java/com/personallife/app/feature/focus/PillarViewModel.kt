package com.personallife.app.feature.focus

import com.personallife.app.core.data.growth.*
import com.personallife.app.core.data.task.Pillar
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.fitness.WorkoutRepository
import com.personallife.app.core.data.focus.FocusRepository
import com.personallife.app.core.data.focus.FocusSession
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.focus.PillarDayTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.personallife.app.core.data.you.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class PillarUiState(
    val values: PillarValues = PillarValues(),
    val targets: PillarTargets = PillarTargets(),
    val streak: Streak = Streak(0, 0),
    val today: Long = java.time.LocalDate.now().toEpochDay(),
    val history: Map<Long, PillarValues> = emptyMap(),
    val earned: Set<Long> = emptySet(),
    val sessions: List<FocusSession> = emptyList(),
    val weekWorkouts: Int = 0,
    val habits: List<Habit> = emptyList(),
    val checked: Map<Long, Set<Long>> = emptyMap(),
    val books: List<Book> = emptyList(),
    val reading: List<ReadingLog> = emptyList(),
    val breaks: Int = 0,
    val bookCovers: Map<Long, String> = emptyMap(),
)

@HiltViewModel
class PillarViewModel @Inject constructor(
    focus: FocusRepository,
    workouts: WorkoutRepository,
    private val settings: SettingsRepository,
    private val growth: GrowthRepository,
) : ViewModel() {
    private val days = flow {
        while (true) {
            val now = ZonedDateTime.now()
            emit(now.toLocalDate().toEpochDay())
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            delay(java.time.Duration.between(now, midnight).toMillis().coerceIn(1L, 30_000L))
        }
    }.distinctUntilChanged().map { day ->
        focus.saveDayTarget(PillarDayTarget(day, settings.pillarTargets.first()))
        day
    }

    private val activity = combine(
        combine(growth.habits(), growth.checks(), growth.books(), growth.reading(), growth.breaks()) { habits, checks, books, logs, breaks ->
            ActivityData(habits, checks, books, logs, breaks)
        },
        settings.bookCovers,
    ) { current, covers -> current.copy(bookCovers = covers) }

    val state = combine(
        focus.sessions(), workouts.history(), focus.dayTargets(), days, activity,
    ) { sessions, workoutHistory, pastTargets, day, data ->
        val values = dailyPillarValues(sessions, workoutHistory, data.logs)
        val snapshot = pastTargets.find { it.day == day } ?: run {
            focus.saveDayTarget(PillarDayTarget(day, settings.pillarTargets.first()))
            requireNotNull(focus.dayTarget(day))
        }
        val checked = habitDays(data.habits, data.checks, values)
        val earned = earnedDays(values, pastTargets + snapshot) + checked.values.flatten()
        PillarUiState(
            values[day] ?: PillarValues(), snapshot.targets(), streak(earned, day), day,
            values, earned, sessions, workoutHistory.count { it.session.day in day-6..day },
            data.habits, checked, data.books, data.logs, data.breaks.count { it.day == day }, data.bookCovers,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PillarUiState())

    val links = growth.links().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun follow(note: com.personallife.app.core.data.journal.Note, action: String) = write {
        val task = com.personallife.app.core.data.task.Task(
            title = action.trim().take(150), notes = note.title + "\n" + action,
            category = com.personallife.app.core.data.task.Category.CODING,
            pillar = Pillar.CODING, dueDay = state.value.today, minute = 18 * 60)
        follow(note.id, task)
    }
    val error = MutableStateFlow<String?>(null)
    private var savingForm = false
    private fun write(onSaved: (() -> Unit)? = null, operation: suspend GrowthRepository.() -> Unit) {
        if (onSaved != null && savingForm) return
        if (onSaved != null) savingForm = true
        viewModelScope.launch {
            try { growth.operation(); onSaved?.invoke() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { error.value = "Perubahan gagal disimpan. Periksa data dan coba lagi." }
            finally { if (onSaved != null) savingForm = false }
        }
    }

    fun save(habit: Habit, onSaved: () -> Unit) {
        val today = java.time.LocalDate.now().toEpochDay()
        val current = state.value
        val old = current.habits.find { it.id == habit.id }
        val changed = old == null || old.target != habit.target || old.pillar != habit.pillar
        val frozen = if (old != null && changed) current.checked[habit.id].orEmpty()
            .filter { it < today }.map { HabitLog(habit.id, it) } else null
        write(onSaved) { saveHabit(if (changed) habit.copy(since = today) else habit, frozen) }
    }
    fun delete(habit: Habit) = write { removeHabit(habit.id) }
    fun check(habit: Habit, done: Boolean) {
        val day = java.time.LocalDate.now().toEpochDay()
        if (habit.pillar == Pillar.NONE) write { checkHabit(HabitLog(habit.id, day), done) }
    }
    fun add(book: Book, onSaved: () -> Unit) = write(onSaved) { addBook(book) }
    fun select(book: Book, onSaved: () -> Unit) = write(onSaved) { selectBook(book.id) }
    fun setBookCover(bookId: Long, uri: String) {
        viewModelScope.launch {
            try { settings.setBookCover(bookId, uri) }
            catch (_: Exception) { error.value = "Cover buku gagal disimpan. Coba lagi." }
        }
    }
    fun read(book: Book, pages: Int, minutes: Int = 0, note: String = "", eventId: Long, onSaved: () -> Unit) = write(onSaved) {
        log(book, ReadingLog(id = eventId, bookId = book.id, day = java.time.LocalDate.now().toEpochDay(), time = System.currentTimeMillis(),
            pages = pages, seconds = minutes * 60L), note.trim())
    }
    fun movement(start: Long, minutes: Int) = write {
        completeBreak(MovementBreak(start, state.value.today, minutes))
    }
}

internal fun PillarUiState.remaining(pillar: Pillar): Long =
    (targets.forPillar(pillar) - values.value(pillar)).coerceAtLeast(0L)

private data class ActivityData(
    val habits: List<Habit>, val checks: List<HabitLog>, val books: List<Book>,
    val logs: List<ReadingLog>, val breaks: List<MovementBreak>,
    val bookCovers: Map<Long, String> = emptyMap(),
)
