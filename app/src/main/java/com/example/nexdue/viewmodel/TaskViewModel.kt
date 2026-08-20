package com.example.nexdue.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nexdue.data.Task
import com.example.nexdue.data.TaskRepository
import com.example.nexdue.domain.Priority
import com.example.nexdue.domain.PriorityCalculator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** UI-ready task with priority values derived from [now]. */
data class TaskUi(
    val id: Long,
    val title: String,
    val tag: String,
    val notes: String,
    val dueAtEpochMillis: Long,
    val hasTime: Boolean,
    val completed: Boolean,
    val priority: Priority,
    val meterFill: Float,
    val dueLabel: String,
    val createdAtEpochMillis: Long
) {
    fun toEntity(): Task = Task(
        id = id,
        title = title,
        tag = tag,
        notes = notes,
        dueAtEpochMillis = dueAtEpochMillis,
        hasTime = hasTime,
        completed = completed,
        createdAtEpochMillis = createdAtEpochMillis
    )
}

/** At-a-glance counts shown under the app title. */
data class Summary(val active: Int, val overdue: Int)

enum class SortMode(val label: String) {
    PRIORITY("Priority"),
    DUE_DATE("Due date"),
    TAG("Tag")
}

/** One-shot events surfaced to the UI (e.g. snackbar with Undo). */
sealed interface UiEvent {
    data class MarkedComplete(val taskUi: TaskUi) : UiEvent
    data class Deleted(val taskUi: TaskUi) : UiEvent
}

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {

    /** Raw tasks straight from Room; everything below is derived from this. */
    private val rawTasks: StateFlow<List<Task>> =
        repository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** "Now" ticks every minute so priorities never go stale. */
    private val now = MutableStateFlow(System.currentTimeMillis())

    val selectedTag = MutableStateFlow<String?>(null)
    val selectedTab = MutableStateFlow(Tab.ACTIVE)
    val sortMode = MutableStateFlow(SortMode.PRIORITY)

    val tags: StateFlow<List<String>> = repository.observeTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Tags paired with the number of tasks carrying them, for chip badges. */
    val chipTags: StateFlow<List<Pair<String, Int>>> =
        combine(tags, rawTasks) { tagList, tasks ->
            val counts = tasks.groupingBy { it.tag }.eachCount()
            tagList.map { it to (counts[it] ?: 0) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val summary: StateFlow<Summary> =
        combine(rawTasks, now) { tasks, tick ->
            val active = tasks.filterNot { it.completed }
            Summary(
                active = active.size,
                overdue = active.count {
                    PriorityCalculator.priority(it.dueAtEpochMillis, it.hasTime, tick) == Priority.OVERDUE
                }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Summary(0, 0))

    val activeTasks: StateFlow<List<TaskUi>> =
        combine(rawTasks, now, selectedTag, selectedTab, sortMode) { tasks, tick, tag, tab, sort ->
            val filtered = if (tag == null) tasks else tasks.filter { it.tag == tag }
            val ui = filtered.map { toUi(it, tick) }
            val comparator = taskUiComparator(tick, sort)
            if (tab == Tab.ACTIVE) {
                ui.filterNot { it.completed }.sortedWith(comparator)
            } else {
                ui.filter { it.completed }.sortedWith(comparator)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    /** Last deleted task, kept so "Undo" can restore it. */
    private var lastDeleted: Task? = null

    private var tickerJob: Job? = null

    init {
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(60_000)
                now.value = System.currentTimeMillis()
            }
        }
    }

    fun setFilter(tag: String?) {
        selectedTag.value = tag
    }

    fun setTab(tab: Tab) {
        selectedTab.value = tab
    }

    fun setSortMode(mode: SortMode) {
        sortMode.value = mode
    }

    fun saveTask(
        id: Long,
        title: String,
        tag: String,
        notes: String,
        dueDate: LocalDate,
        dueTime: LocalTime?,
        zone: ZoneId = ZoneId.systemDefault()
    ) {
        val dueEpoch = if (dueTime == null) {
            // No time chosen: task stays due until the end of that day.
            dueDate.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
        } else {
            dueDate.atTime(dueTime).atZone(zone).toInstant().toEpochMilli()
        }
        viewModelScope.launch {
            repository.upsert(
                Task(
                    id = id,
                    title = title.trim(),
                    tag = tag.trim().ifEmpty { "General" },
                    notes = notes.trim(),
                    dueAtEpochMillis = dueEpoch,
                    hasTime = dueTime != null
                )
            )
        }
    }

    fun toggleCompleted(taskUi: TaskUi) {
        viewModelScope.launch {
            repository.setCompleted(taskUi.id, !taskUi.completed)
            if (!taskUi.completed) {
                _events.tryEmit(UiEvent.MarkedComplete(taskUi))
            }
        }
    }

    fun undoComplete(taskUi: TaskUi) {
        viewModelScope.launch {
            repository.setCompleted(taskUi.id, false)
        }
    }

    fun delete(taskUi: TaskUi) {
        viewModelScope.launch {
            lastDeleted = taskUi.toEntity()
            repository.delete(taskUi.toEntity())
            _events.tryEmit(UiEvent.Deleted(taskUi))
        }
    }

    fun undoDelete() {
        val task = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch {
            repository.reinsert(task)
        }
    }

    enum class Tab { ACTIVE, COMPLETED }

    companion object {
        /** Sort active tasks by urgency (overdue first, then earliest due). */
        private fun taskUiComparator(now: Long, mode: SortMode): Comparator<TaskUi> = when (mode) {
            SortMode.PRIORITY -> compareBy<TaskUi> {
                PriorityCalculator.priority(it.dueAtEpochMillis, it.hasTime, now).order
            }.thenBy { it.dueAtEpochMillis }
            SortMode.DUE_DATE -> compareBy { it.dueAtEpochMillis }
            SortMode.TAG -> compareBy<TaskUi> { it.tag.lowercase() }.thenBy { it.dueAtEpochMillis }
        }

        /** Builds a [TaskUi] for rendering, resolving priority against [now]. */
        fun toUi(task: Task, now: Long): TaskUi {
            val priority = if (task.completed) Priority.LOW
            else PriorityCalculator.priority(task.dueAtEpochMillis, task.hasTime, now)
            val fill = if (task.completed) 0f
            else PriorityCalculator.meterFill(task.dueAtEpochMillis, task.hasTime, now)
            return TaskUi(
                id = task.id,
                title = task.title,
                tag = task.tag,
                notes = task.notes,
                dueAtEpochMillis = task.dueAtEpochMillis,
                hasTime = task.hasTime,
                completed = task.completed,
                priority = priority,
                meterFill = fill,
                dueLabel = PriorityCalculator.dueLabel(task.dueAtEpochMillis),
                createdAtEpochMillis = task.createdAtEpochMillis
            )
        }

        fun instantToLocalDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
            Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

        fun instantToLocalTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalTime? =
            Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
    }
}