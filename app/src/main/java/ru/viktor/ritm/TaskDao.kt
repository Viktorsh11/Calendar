package ru.viktor.ritm

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task): Int

    @Delete
    suspend fun delete(task: Task): Int

    @Query("UPDATE tasks SET isDone = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean): Int

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun find(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observe(id: Long): Flow<Task?>

    // Выражение time IS NULL помещает дела без назначенного времени в конец дня.
    @Query("SELECT * FROM tasks ORDER BY date, time IS NULL, time, id")
    fun all(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE date = :epochDay ORDER BY time IS NULL, time, id")
    fun day(epochDay: Long): Flow<List<Task>>

    @Query("SELECT DISTINCT date FROM tasks WHERE date >= :start AND date < :end")
    fun occupiedDays(start: Long, end: Long): Flow<List<Long>>

    @Query("SELECT * FROM tasks WHERE date >= :today AND time IS NOT NULL AND isDone = 0")
    suspend fun upcoming(today: Long): List<Task>
}
