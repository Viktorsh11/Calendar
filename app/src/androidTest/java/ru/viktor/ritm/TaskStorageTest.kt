package ru.viktor.ritm

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class TaskStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val dao = db.taskDao()
    private val day = LocalDate.of(2028, 2, 29).toEpochDay()

    @After
    fun close() = db.close()

    @Test
    fun editStatusMoveAndDeleteById() = runBlocking {
        val draft = Task(title = "Репетиция", description = "Актовый зал", date = day)
        val id = dao.insert(draft)
        val created = draft.copy(id = id)
        assertEquals(created, dao.observe(id).first())

        val moved = created.copy(date = day + 1, title = "Прогон", time = 30)
        assertEquals(1, dao.update(moved))
        assertEquals(1, dao.setDone(id, true))
        assertTrue(dao.day(day).first().isEmpty())
        assertEquals(listOf(moved.copy(isDone = true)), dao.day(day + 1).first())

        assertEquals(1, dao.delete(created))
        assertNull(dao.find(id))
        assertTrue(dao.all().first().isEmpty())
        assertEquals(0, dao.update(moved))
    }

    @Test
    fun midnightComesBeforeTimedItemsAndUnscheduledItemsAreLast() = runBlocking {
        val base = Task(title = "Без времени", description = "", date = day)
        val anytime = dao.insert(base)
        val first = dao.insert(base.copy(time = 18 * 60))
        val second = dao.insert(base.copy(time = 18 * 60))
        val midnight = dao.insert(base.copy(time = 0))
        dao.insert(base.copy(date = day - 1))

        val actual = dao.day(day).first().map { it.id }
        assertEquals(listOf(midnight, first, second, anytime), actual)
    }
}
