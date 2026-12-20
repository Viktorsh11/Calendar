package ru.viktor.ritm

import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class TaskRepository(
    private val dao: TaskDao,
    private val reminders: ReminderScheduler
) {
    private val lock = Mutex()

    fun day(epochDay: Long) = dao.day(epochDay)

    fun occupiedDays(month: YearMonth): Flow<List<Long>> {
        val start = month.atDay(1).toEpochDay()
        return dao.occupiedDays(start, start + month.lengthOfMonth())
    }

    fun task(id: Long) = dao.observe(id)
    suspend fun find(id: Long) = dao.find(id)

    suspend fun add(task: Task): Long = serialized {
        val id = dao.insert(task)
        reminders.sync(task.copy(id = id))
        id
    }

    suspend fun update(task: Task, keepStatus: Boolean): Boolean = serialized {
        // Пока открыта форма, статус можно поменять в карточке из уведомления.
        val next = if (keepStatus) {
            val current = dao.find(task.id) ?: return@serialized false
            task.copy(isDone = current.isDone)
        } else task
        val updated = dao.update(next) == 1
        if (updated) reminders.sync(next)
        updated
    }

    suspend fun delete(task: Task): Boolean = serialized {
        val deleted = dao.delete(task) == 1
        if (deleted) reminders.cancel(task.id)
        deleted
    }

    suspend fun setDone(id: Long, done: Boolean): Boolean = serialized {
        if (dao.setDone(id, done) == 0) return@serialized false
        dao.find(id)?.let { reminders.sync(it) }
        true
    }

    suspend fun restoreReminders() = serialized {
        val today = LocalDate.now().toEpochDay()
        dao.upcoming(today).forEach { reminders.sync(it, restoring = true) }
    }

    suspend fun deliverReminder(id: Long, dueMillis: Long) = serialized {
        dao.find(id)?.let { reminders.deliver(it, dueMillis) }
    }

    // Удаление, перенос и показ уведомления проходят через один замок.
    // Закрытие экрана после записи в Room не должно прерывать настройку будильника.
    private suspend fun <T> serialized(operation: suspend () -> T): T =
        withContext(Dispatchers.IO) {
            lock.withLock {
                withContext(NonCancellable) { operation() }
            }
        }
}
