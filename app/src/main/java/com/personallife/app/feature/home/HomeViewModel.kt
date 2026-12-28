package com.personallife.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.insight.*
import com.personallife.app.core.data.task.TaskRepository
import com.personallife.app.core.data.task.Task
import com.personallife.app.core.data.you.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

fun dailyInsightIndex(day: Long, size: Int): Int = Math.floorMod(day, size.toLong()).toInt()

data class HomeInsightState(
    val library: List<Insight> = emptyList(),
    val selected: Int = 0,
    val states: Map<Int, InsightState> = emptyMap(),
    val assigned: Set<Int> = emptySet(),
    val busy: Boolean = false,
    val message: String? = null,
) {
    val insight get() = library.getOrNull(selected)
}

fun nextFocusTasks(tasks: List<Task>, today: Long): List<Task> = tasks.asSequence()
    .filter { !it.completed && it.dueDay == today }
    .sortedWith(compareByDescending<Task> { it.isMit }.thenBy { it.minute }.thenBy { it.id })
    .take(3).toList()

data class DashboardState(val profile: Profile = Profile(), val apps: List<QuickApp> = emptyList(), val focusMode: Boolean = false, val loaded: Boolean = false)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val insights: InsightRepository,
    tasks: TaskRepository,
    private val settings: SettingsRepository,
    private val apps: QuickAppRepository,
) : ViewModel() {
    private data class Selection(val day: Long, val index: Int)
    private fun selection(day: Long) = Selection(day, dailyInsightIndex(day, insights.library.size))
    private val selected = MutableStateFlow(selection(LocalDate.now().toEpochDay()))
    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)
    private val library = insights.personal().map { rows -> insights.library + rows.map { it.asInsight() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, insights.library)
    private val content = combine(library, insights.states()) { items, states -> items to states }
    val state = combine(selected, content, tasks.tasks, busy, message) { selection, (items, states), allTasks, writing, notice ->
        val assigned = allTasks.filter { it.dueDay == selection.day }.mapNotNull { it.insightId }.toSet()
        HomeInsightState(items, selection.index.coerceAtMost(items.lastIndex), states.associateBy(InsightState::insightId), assigned, writing, notice)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeInsightState(insights.library, selected.value.index))

    val dashboard = combine(settings.profile, apps.observe(), settings.focusMode) { profile, apps, focus -> DashboardState(profile, apps, focus, true) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DashboardState())

    fun saveName(name: String) = write {
        settings.setProfile(dashboard.value.profile.copy(name = name.trim()))
        null
    }

    fun setFocusMode(value: Boolean) = write { settings.setFocusMode(value); null }
    fun addShortcut(name: String, packageName: String, category: QuickAppCategory) = write {
        val current = apps.observe().first()
        if (current.none { it.packageName == packageName }) {
            apps.save(QuickApp(name = name, packageName = packageName,
                position = (current.maxOfOrNull { it.position } ?: -1) + 1, category = category))
        }
        "Pintasan ditambahkan."
    }

    init {
        viewModelScope.launch {
            while (true) {
                val day = LocalDate.now().toEpochDay()
                selected.update { if (it.day == day) it else selection(day) }
                delay(5_000)
            }
        }
        viewModelScope.launch {
            selected.collect { selection ->
                try { library.value.getOrNull(selection.index)?.let { insights.markShown(it.id, selection.day) } } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { message.value = "Insight gagal diperbarui." }
            }
        }
    }

    fun turn(step: Int) {
        val day = LocalDate.now().toEpochDay()
        selected.update {
            val current = if (it.day == day) it else selection(day)
            current.copy(index = Math.floorMod(current.index + step, library.value.size))
        }
    }
    fun create(category: InsightCategory, title: String, body: String, action: String, onSaved: () -> Unit) = write {
        insights.addPersonal(PersonalInsight(0, category, title.trim(), body.trim(), action.trim()))
        onSaved()
        "Insight pribadi ditambahkan."
    }
    fun deletePersonal(id: Int) = write {
        insights.deletePersonal(id)
        selected.value = selection(LocalDate.now().toEpochDay())
        "Insight pribadi dihapus."
    }
    fun toggleFavorite(id: Int) = write { insights.toggleFavorite(id); null }
    fun saveNote(id: Int) = write { insights.saveNote(id); "Insight tersimpan di Jurnal." }
    fun makeTask(id: Int) = write { insights.makeTask(id, LocalDateTime.now()); "Ditambahkan ke Task hari ini." }
    fun clearMessage() { message.value = null }

    private fun write(operation: suspend () -> String?) {
        if (!busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try { message.value = operation() } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message.value = "Insight gagal disimpan. Coba lagi." }
            finally { busy.value = false }
        }
    }
}
