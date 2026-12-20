package ru.viktor.ritm

import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

class TaskRepository(private val dao: TaskDao) {
    fun day(epochDay: Long) = dao.day(epochDay)

    fun occupiedDays(month: YearMonth): Flow<List<Long>> {
        val start = month.atDay(1).toEpochDay()
        return dao.occupiedDays(start, start + month.lengthOfMonth())
    }

    fun task(id: Long) = dao.observe(id)

    suspend fun add(task: Task) = dao.insert(task)
    suspend fun update(task: Task) = dao.update(task) == 1
    suspend fun delete(task: Task) = dao.delete(task) == 1
    suspend fun setDone(id: Long, done: Boolean) = dao.setDone(id, done) == 1
}
