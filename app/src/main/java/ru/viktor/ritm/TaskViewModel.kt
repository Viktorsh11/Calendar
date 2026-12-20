package ru.viktor.ritm

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SaveState { IDLE, BUSY, SAVED, ERROR }

class TaskViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository = (application as TaskApplication).repository
    private val saving = MutableStateFlow(SaveState.IDLE)
    val saveState = saving.asStateFlow()

    // При повороте система быстро присоединит новый экран к той же подписке.
    val tasks = repository.all()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun task(id: Long) = repository.task(id)

    fun addTask(task: Task) = save { repository.add(task) > 0 }
    fun updateTask(task: Task) = save { repository.update(task) }
    fun deleteTask(task: Task) = save { repository.delete(task) }
    fun addSamples(tasks: List<Task>) = save { repository.addSamples(tasks).size == tasks.size }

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
