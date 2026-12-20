package ru.viktor.ritm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ReminderTimeTest {
    private val task = Task(
        title = "Занятие", description = "",
        date = LocalDate.of(2028, 2, 29).toEpochDay(), time = 0
    )

    @Test
    fun midnightAndLastMinuteAreInTheSelectedLocalDay() {
        val utc = ZoneOffset.UTC
        assertEquals(Instant.parse("2028-02-29T00:00:00Z").toEpochMilli(), task.reminderAt(utc))
        val lastMinute = task.copy(time = 23 * 60 + 59)
        assertEquals(Instant.parse("2028-02-29T23:59:00Z").toEpochMilli(), lastMinute.reminderAt(utc))
    }

    @Test
    fun theSameWallClockTimeUsesTheCurrentZone() {
        val moscow = ZoneId.of("Europe/Moscow")
        val tokyo = ZoneId.of("Asia/Tokyo")
        assertEquals(Instant.parse("2028-02-28T21:00:00Z").toEpochMilli(), task.reminderAt(moscow))
        assertEquals(Instant.parse("2028-02-28T15:00:00Z").toEpochMilli(), task.reminderAt(tokyo))
    }

    @Test
    fun doneAndUntimedTasksHaveNoAlarm() {
        assertNull(task.copy(isDone = true).reminderAt())
        assertNull(task.copy(time = null).reminderAt())
    }
}
