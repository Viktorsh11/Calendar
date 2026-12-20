package ru.viktor.ritm

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tasks", indices = [Index("date")])
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    // Дата хранится в днях от 01.01.1970, время — в минутах от местной полуночи.
    val date: Long,
    val time: Int? = null,
    val isDone: Boolean = false
)
