package ru.viktor.ritm

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class SaveState { IDLE, BUSY, SAVED, ERROR }

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository = (application as TaskApplication).repository
    private val saving = MutableStateFlow(SaveState.IDLE)
    val saveState = saving.asStateFlow()

    private val sharing = SharingStarted.WhileSubscribed(5_000)
    val selectedDay = savedState.getStateFlow("selected_epoch", LocalDate.now().toEpochDay())
    val tasks = selectedDay.flatMapLatest { day ->
        // Сразу убираем строки прошлого дня, пока Room читает новый.
        repository.day(day).onStart { emit(emptyList()) }
    }.stateIn(viewModelScope, sharing, emptyList())

    val markedDays = selectedDay
        .map { YearMonth.from(LocalDate.ofEpochDay(it)) }
        .distinctUntilChanged()
        .flatMapLatest { month -> repository.occupiedDays(month) }
        .map { it.toSet() }
        .stateIn(viewModelScope, sharing, emptySet())

    fun selectDay(day: Long) {
        savedState["selected_epoch"] = day
    }

    fun changeMonth(offset: Long) {
        val current = LocalDate.ofEpochDay(selectedDay.value)
        selectDay(current.plusMonths(offset).toEpochDay())
    }

    fun task(id: Long) = repository.task(id)

    fun addTask(task: Task) = save { repository.add(task) > 0 }
    fun updateTask(task: Task) = save { repository.update(task) }
    fun deleteTask(task: Task) = save { repository.delete(task) }

    fun setDone(id: Long, done: Boolean) {
        viewModelScope.launch {
            try {
                repository.setDone(id, done)
            } catch (error: SQLiteException) {
                saving.value = SaveState.ERROR
            }
        }
    }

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
