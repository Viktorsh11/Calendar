package ru.viktor.ritm

import java.time.LocalDate
import java.time.YearMonth

class MonthGrid(private val month: YearMonth) {
    // У LocalDate понедельник имеет номер 1, у сетки первый столбец имеет индекс 0.
    private val leading = month.atDay(1).dayOfWeek.value - 1
    val weeks = (leading + month.lengthOfMonth() + 6) / 7

    fun dateAt(cell: Int): LocalDate? {
        val day = cell - leading + 1
        return if (month.isValidDay(day)) month.atDay(day) else null
    }
}
