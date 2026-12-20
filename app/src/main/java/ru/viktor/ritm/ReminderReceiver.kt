package ru.viktor.ritm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.util.Log
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.lastPathSegment?.toLongOrNull() ?: return
        val scheduled = intent.getLongExtra(ReminderScheduler.DUE, 0L)
        if (scheduled > 0) {
            runInBackground(context) { it.deliverReminder(id, scheduled) }
        }
    }
}

class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runInBackground(context) { it.restoreReminders() }
    }
}

private fun BroadcastReceiver.runInBackground(context: Context, work: suspend (TaskRepository) -> Unit) {
    val result = goAsync()
    val app = context.applicationContext as TaskApplication
    app.applicationScope.launch {
        try {
            work(app.repository)
        } catch (error: SQLiteException) {
            Log.e("Ritm", "Не удалось прочитать напоминания", error)
        } finally {
            result.finish()
        }
    }
}
