package ru.viktor.ritm

data class Task(
    val id: Long = 0,
    val title: String,
    val description: String,
    val date: Long,
    val time: Int? = null,
    val isDone: Boolean = false
)
