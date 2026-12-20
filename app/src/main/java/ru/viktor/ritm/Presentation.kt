package ru.viktor.ritm

import android.content.Context
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

const val TASK_ID = "task_id"
const val DAY = "day"
val russian = Locale.forLanguageTag("ru")
private val shortDate = DateTimeFormatter.ofPattern("d MMMM", russian)
private val clock = DateTimeFormatter.ofPattern("HH:mm")

fun Task.dateLabel(): String = LocalDate.ofEpochDay(date).format(shortDate)
fun Task.timeLabel(context: Context): String =
    time?.let { LocalTime.ofSecondOfDay(it * 60L).format(clock) } ?: context.getString(R.string.all_day)

fun Task.status(context: Context): String =
    context.getString(if (isDone) R.string.done_state else R.string.open_state)

fun View.fitWindow(onKeyboard: (Boolean) -> Unit = {}) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, window ->
        val edges = window.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        onKeyboard(window.isVisible(WindowInsetsCompat.Type.ime()))
        view.setPadding(edges.left, edges.top, edges.right, edges.bottom)
        window
    }
}
