package ru.viktor.ritm

import java.text.Collator
import java.util.Locale

enum class TaskOrder {
    DATE, TITLE, OPEN_FIRST;

    fun applyTo(day: List<Task>, query: String): List<Task> {
        val needle = query.trim().searchKey()
        val matches = if (needle.isEmpty()) day else day.filter { needle in it.title.searchKey() }

        // Room уже выдал строки по времени и id. Устойчивые сортировки сохраняют
        // этот порядок для одноимённых задач и задач с одинаковым статусом.
        return when (this) {
            DATE -> matches
            TITLE -> {
                val alphabet = Collator.getInstance(Locale.forLanguageTag("ru-RU"))
                alphabet.strength = Collator.SECONDARY
                matches.sortedWith { a, b -> alphabet.compare(a.title, b.title) }
            }
            OPEN_FIRST -> matches.sortedBy { it.isDone }
        }
    }

    private fun String.searchKey(): String = lowercase().replace('ё', 'е')
}
