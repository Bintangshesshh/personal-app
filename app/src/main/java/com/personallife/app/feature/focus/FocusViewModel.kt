package com.personallife.app.feature.focus

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.focus.*
import com.personallife.app.core.data.task.Category
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.data.task.TaskRepository
import com.personallife.app.core.data.you.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FocusClock @Inject constructor(@ApplicationContext private val context: Context) {
    private val boot = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
    }.getOrDefault(0)

    fun now() = ClockReading(SystemClock.elapsedRealtime(), System.currentTimeMillis(), boot)
}

data class FocusUiState(
    val draft: FocusDraft? = null,
    val taskTitle: String? = null,
    val elapsedMillis: Long = 0,
    val busy: Boolean = true,
    val saved: Boolean = false,
    val error: String? = null,
    val pendingChoice: String? = null,
    val minutes: String = "25",
    val pages: String = "0",
    val notice: String? = null,
) {
    val timerComplete get() = draft?.let { it.source != FocusSource.MANUAL && elapsedMillis >= it.maxMillis } == true
}

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val repository: FocusRepository,
    private val tasks: TaskRepository,
    private val settings: SettingsRepository,
    private val clock: FocusClock,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val ui = MutableStateFlow(FocusUiState())
    val state = ui.asStateFlow()
    private val requestId = savedState.get<Long>("id")?.takeIf { it > 0 }
    private val requestedPillar = runCatching {
        Pillar.valueOf(savedState.get<String>("pillar") ?: "AKADEMIK")
    }.getOrDefault(Pillar.AKADEMIK)

    private val changes = Mutex()
    private lateinit var requestedDraft: FocusDraft
    private var taskTitles: Map<Long, String> = emptyMap()

    init {
        viewModelScope.launch {
            try {
                val taskList = tasks.tasks.first()
                taskTitles = taskList.associate { it.id to it.title }
                val requestedTask = taskList.find { it.id == requestId }
                val pillar = when {
                    requestedTask == null -> requestedPillar
                    requestedTask.pillar in focusPillars -> requestedTask.pillar
                    requestedTask.category == Category.CODING -> Pillar.CODING
                    requestedTask.category == Category.BACA -> Pillar.BACA
                    else -> Pillar.AKADEMIK
                }.takeIf { it in focusPillars } ?: Pillar.AKADEMIK
                requestedDraft = FocusDraft(token = UUID.randomUUID().toString(), taskId = requestedTask?.id, pillar = pillar)
                val now = clock.now()
                repository.saveDayTarget(PillarDayTarget(now.day, settings.pillarTargets.first()))
                val existing = repository.current()
                val interrupted = existing?.interrupted(now) == true
                val old = existing?.old(now) == true
                val different = existing != null && (existing.taskId != requestedDraft.taskId ||
                    (existing.taskId == null && existing.pillar != pillar))
                val draft = when {
                    existing == null -> requestedDraft
                    interrupted || old -> existing.pause(now)
                    else -> existing
                }
                repository.saveDraft(draft)
                showDraft(draft, syncInputs = true)
                ui.update { it.copy(busy = false,
                    notice = when {
                        interrupted -> "Sesi terputus. Waktu terakhir yang tercatat dipertahankan."
                        old -> "Sesi akan dicatat pada ${java.time.LocalDate.ofEpochDay(draft.startDay ?: now.day)}."
                        else -> null
                    },
                    pendingChoice = when {
                        different -> "Sesi ${taskTitles[draft.taskId] ?: draft.pillar.label} belum dicatat. Lanjutkan sesi ini atau mulai sesi baru?"
                        old -> "Sesi dimulai pada ${java.time.LocalDate.ofEpochDay(draft.startDay ?: now.day)}. Catatan akan masuk ke tanggal mulai."
                        else -> null
                    }) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ui.update { it.copy(busy = false, error = "Sesi fokus tidak dapat dibuka.") }
            }
        }
        viewModelScope.launch {
            var lastCheckpoint = clock.now().elapsedMillis
            while (true) {
                delay(250)
                val now = clock.now()
                ui.update { it.copy(elapsedMillis = it.draft?.elapsedMillis(now) ?: 0L) }
                if (ui.value.draft?.running == true && now.elapsedMillis - lastCheckpoint >= 5_000L && !ui.value.busy) {
                    lastCheckpoint = now.elapsedMillis
                    change(input = true) { draft ->
                        val reading = clock.now()
                        if (draft.interrupted(reading)) ui.update { it.copy(notice = "Sesi terputus. Waktu terakhir yang tercatat dipertahankan.") }
                        repository.saveDraft(draft.checkpoint(reading))
                    }
                }
            }
        }
    }

    private fun showDraft(draft: FocusDraft?, syncInputs: Boolean = false) {
        ui.update { it.copy(draft = draft, taskTitle = taskTitles[draft?.taskId],
            elapsedMillis = draft?.elapsedMillis(clock.now()) ?: 0L,
            minutes = if (syncInputs) draft?.inputMinutes?.takeIf { value -> value >= 0 }?.toString().orEmpty() else it.minutes,
            pages = if (syncInputs) draft?.pages?.takeIf { value -> value >= 0 }?.toString().orEmpty() else it.pages) }
    }

    private fun change(syncInputs: Boolean = false, input: Boolean = false, operation: suspend (FocusDraft) -> Unit) {
        if (ui.value.busy || ui.value.saved || ui.value.draft == null) return
        if (!input) ui.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            changes.withLock {
                try {
                    val draft = repository.current()
                    require(draft != null && draft.token == ui.value.draft?.token) { "Sesi berubah. Buka kembali sesi fokus." }
                    operation(draft)
                    if (!ui.value.saved) showDraft(repository.current(), syncInputs)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: IllegalArgumentException) {
                    ui.update { it.copy(error = error.message ?: "Periksa durasi atau halaman.") }
                } catch (_: Exception) {
                    ui.update { it.copy(error = "Sesi fokus gagal disimpan. Coba lagi.") }
                } finally {
                    if (!input) ui.update { it.copy(busy = false) }
                }
            }
        }
    }

    fun continueOld() { ui.update { it.copy(pendingChoice = null) } }

    fun newSession() = change(syncInputs = true) {
        repository.saveDraft(requestedDraft)
        ui.update { it.copy(pendingChoice = null, notice = null) }
    }

    fun preset(source: FocusSource, seconds: Long, custom: Boolean = false) = change(syncInputs = true) { draft ->
        if (draft.startedAt == 0L) repository.saveDraft(draft.copy(source = source, limitSec = seconds,
            inputMinutes = (seconds / 60).toInt(), custom = custom))
    }

    fun minutes(value: String) {
        if (ui.value.busy || ui.value.saved) return
        val text = value.filter(Char::isDigit).take(3)
        ui.update { it.copy(minutes = text) }
        change(input = true) { repository.saveDraft(it.copy(inputMinutes = text.toIntOrNull() ?: -1)) }
    }

    fun pages(value: String) {
        if (ui.value.busy || ui.value.saved) return
        val text = value.filter(Char::isDigit).take(4)
        ui.update { it.copy(pages = text) }
        change(input = true) { repository.saveDraft(it.copy(pages = text.toIntOrNull() ?: -1)) }
    }

    fun pillar(value: Pillar) = change { draft ->
        if (draft.startedAt == 0L && value in focusPillars) repository.saveDraft(draft.copy(pillar = value))
    }

    fun toggle() = change { draft ->
        val now = clock.now()
        val next = if (draft.running) draft.pause(now) else {
            val configured = if (draft.source == FocusSource.TIMER && draft.startedAt == 0L) {
                require(draft.inputMinutes in 1..240) { "Isi durasi 1 sampai 240 menit." }
                draft.copy(limitSec = draft.inputMinutes * 60L)
            } else draft
            val day = configured.startDay ?: now.day
            repository.saveDayTarget(PillarDayTarget(day, if (day == now.day) settings.pillarTargets.first() else PillarTargets()))
            configured.start(now)
        }
        repository.saveDraft(next)
    }

    fun completeTask(value: Boolean) = change { repository.saveDraft(it.copy(completeTask = value)) }

    fun reset() = change(syncInputs = true) { draft ->
        repository.saveDraft(draft.copy(token = UUID.randomUUID().toString(), startedAt = 0, startDay = null, accumulatedMillis = 0,
            runningSinceElapsed = null, runningSinceWall = null, pages = 0, inputMinutes = (draft.limitSec / 60).toInt()))
        ui.update { it.copy(notice = null, pendingChoice = null) }
    }

    fun finish() = change { draft ->
        val now = clock.now()
        val countPages = if (draft.pillar == Pillar.BACA) {
            require(draft.pages in 0..9999) { "Isi jumlah halaman yang valid." }
            draft.pages
        } else 0
        val seconds = if (draft.source == FocusSource.MANUAL) {
            require(draft.inputMinutes in 1..240) { "Isi durasi 1 sampai 240 menit." }
            draft.inputMinutes * 60L
        } else draft.elapsedMillis(now) / 1000L
        require(seconds > 0) { "Catat durasi terlebih dahulu." }
        val day = draft.startDay ?: now.day
        val session = FocusSession(
            draft.token, draft.pillar, draft.taskId,
            if (draft.startedAt != 0L) draft.startedAt else now.wallMillis,
            day, seconds, draft.source, countPages,
        )
        val stored = repository.finish(session, PillarDayTarget(day, if (day == now.day) settings.pillarTargets.first() else PillarTargets()))
        require(stored) { "Sesi belum tersimpan. Coba lagi atau buka kembali sesi fokus." }
        if (draft.completeTask && draft.taskId != null) {
            try {
                tasks.toggle(draft.taskId, true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ui.update { it.copy(saved = true, error = "Sesi tersimpan. Tugas belum berhasil ditandai selesai.") }
                return@change
            }
        }
        ui.update { it.copy(saved = true) }
    }

    companion object {
        val focusPillars = com.personallife.app.core.data.focus.focusPillars
    }
}
