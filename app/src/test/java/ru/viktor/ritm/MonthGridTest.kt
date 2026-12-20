package ru.viktor.ritm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class MonthGridTest {
    @Test
    fun shortFebruaryFitsExactlyFourWeeks() {
        val month = YearMonth.of(2021, 2)
        val grid = MonthGrid(month)
        assertEquals(4, grid.weeks)
        assertEquals(month.atDay(1), grid.dateAt(0))
        assertEquals(month.atDay(28), grid.dateAt(27))
    }

    @Test
    fun leapDayIsSelectableButMarchIsOutsideTheGrid() {
        val month = YearMonth.of(2028, 2)
        val grid = MonthGrid(month)
        assertEquals(5, grid.weeks)
        assertNull(grid.dateAt(0))
        assertEquals(month.atDay(29), grid.dateAt(29))
        assertNull(grid.dateAt(30))
    }

    @Test
    fun sundayStartPushesLastMondayIntoSixthWeek() {
        val month = YearMonth.of(2026, 11)
        val grid = MonthGrid(month)
        assertEquals(6, grid.weeks)
        assertNull(grid.dateAt(5))
        assertEquals(month.atDay(1), grid.dateAt(6))
        assertEquals(month.atDay(30), grid.dateAt(35))
        assertNull(grid.dateAt(36))
    }
}
