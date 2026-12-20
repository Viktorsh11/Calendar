package ru.viktor.ritm

import android.app.AlarmManager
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
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ->
                runInBackground(context) { it.restoreReminders() }
        }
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
