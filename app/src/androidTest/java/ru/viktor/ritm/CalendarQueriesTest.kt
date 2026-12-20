package ru.viktor.ritm

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CalendarQueriesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val dao = db.taskDao()
    private val february = LocalDate.of(2028, 2, 1).toEpochDay()
    private val march = LocalDate.of(2028, 3, 1).toEpochDay()
    private val base = Task(title = "Защита", description = "", date = march - 1)

    @After
    fun close() = db.close()

    @Test
    fun onlyDatesInsideMonthAreMarkedUntilLastTaskLeaves() = runBlocking {
        dao.insert(base.copy(date = february - 1))
        dao.insert(base.copy(date = march))
        val first = dao.insert(base)
        val second = dao.insert(base.copy(isDone = true))
        val marks = dao.occupiedDays(february, march)
        assertEquals(listOf(march - 1), marks.first())
        dao.delete(base.copy(id = first))
        assertEquals(listOf(march - 1), marks.first())
        dao.update(base.copy(id = second, date = march))
        assertTrue(marks.first().isEmpty())
    }

    @Test
    fun reminderRecoverySkipsDoneUntimedAndEarlierDates() = runBlocking {
        val timed = base.copy(time = 10 * 60)
        val today = dao.insert(timed)
        val later = dao.insert(timed.copy(date = march))
        dao.insert(timed.copy(date = march - 2))
        dao.insert(timed.copy(isDone = true))
        dao.insert(base)
        assertEquals(setOf(today, later), dao.upcoming(march - 1).map { it.id }.toSet())
    }
}
