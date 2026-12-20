package ru.viktor.ritm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskOrderTest {
    private val tasks = listOf(
        Task(1, "Сдать отчёт", "Почта", 10, time = 480, isDone = true),
        Task(2, "Черновик отчёта", "", 10, time = 510),
        Task(3, "Анализ отчета", "", 10, time = 630),
        Task(4, "Анализ отчета", "", 10)
    )

    @Test
    fun searchIgnoresCaseAndDottedYoButOnlyMatchesTitles() {
        assertEquals(tasks, TaskOrder.DATE.applyTo(tasks, "  ОтЧёТ "))
        assertEquals(tasks, TaskOrder.DATE.applyTo(tasks, "отчет"))
        assertTrue(TaskOrder.DATE.applyTo(tasks, "Почта").isEmpty())
    }

    @Test
    fun russianAlphabetPreservesTimeWhenTitlesMatch() {
        val sorted = TaskOrder.TITLE.applyTo(tasks, "оТчЕт")
        assertEquals(listOf(3L, 4L, 1L, 2L), sorted.map { it.id })
    }

    @Test
    fun statusOrderKeepsChronologyAndDoesNotMutateInput() {
        val sorted = TaskOrder.OPEN_FIRST.applyTo(tasks, " ")
        assertEquals(listOf(2L, 3L, 4L, 1L), sorted.map { it.id })
        assertEquals(listOf(1L, 2L, 3L, 4L), tasks.map { it.id })
    }
}
