package ru.viktor.ritm

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SaveState { IDLE, BUSY, SAVED, ERROR }

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {
    private val app = application as TaskApplication
    private val repository = app.repository
    private val saving = MutableStateFlow(SaveState.IDLE)
    val saveState = saving.asStateFlow()

    private val sharing = SharingStarted.WhileSubscribed(5_000)
    val selectedDay = savedState.getStateFlow("selected_epoch", LocalDate.now().toEpochDay())
    val query = savedState.getStateFlow("query", "")
    private val sorting = MutableStateFlow(app.taskOrder)
    val order = sorting.asStateFlow()

    private val dayTasks = selectedDay.flatMapLatest { day ->
        // Сразу убираем строки прошлого дня, пока Room читает новый.
        repository.day(day).onStart { emit(emptyList()) }
    }.stateIn(viewModelScope, sharing, emptyList())

    val hasTasks = dayTasks.map { it.isNotEmpty() }.stateIn(viewModelScope, sharing, false)
    val tasks = combine(dayTasks, query, order) { rows, text, mode ->
        mode.applyTo(rows, text)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, sharing, emptyList())

    val markedDays = selectedDay
        .map { YearMonth.from(LocalDate.ofEpochDay(it)) }
        .distinctUntilChanged()
        .flatMapLatest { month -> repository.occupiedDays(month) }
        .map { it.toSet() }
        .stateIn(viewModelScope, sharing, emptySet())

    fun setQuery(value: String) {
        savedState["query"] = value
    }

    fun setOrder(value: TaskOrder) {
        app.taskOrder = value
        sorting.value = value
    }

    fun selectDay(day: Long) {
        savedState["selected_epoch"] = day
    }

    fun changeMonth(offset: Long) {
        val current = LocalDate.ofEpochDay(selectedDay.value)
        selectDay(current.plusMonths(offset).toEpochDay())
    }

    fun task(id: Long) = repository.task(id)

    fun addTask(task: Task) = save { repository.add(task) > 0 }
    fun updateTask(task: Task, keepStatus: Boolean) = save { repository.update(task, keepStatus) }
    fun deleteTask(task: Task) = save { repository.delete(task) }

    fun setDone(id: Long, done: Boolean) = save { repository.setDone(id, done) }

    fun resetSaveState() {
        if (saving.value != SaveState.BUSY) saving.value = SaveState.IDLE
    }

    private fun save(operation: suspend () -> Boolean) {
        if (saving.value == SaveState.BUSY) return
        saving.value = SaveState.BUSY
        viewModelScope.launch {
            saving.value = try {
                if (operation()) SaveState.SAVED else SaveState.ERROR
            } catch (error: SQLiteException) {
                SaveState.ERROR
            }
        }
    }
}
