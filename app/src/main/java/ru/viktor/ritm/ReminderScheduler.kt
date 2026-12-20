package ru.viktor.ritm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// В базе лежит местное время. После смены часового пояса момент вычисляется заново.
fun Task.reminderAt(zone: ZoneId = ZoneId.systemDefault()): Long? {
    val minute = time ?: return null
    if (isDone) return null
    return LocalDate.ofEpochDay(date)
        .atTime(minute / 60, minute % 60)
        .atZone(zone).toInstant().toEpochMilli()
}

class ReminderScheduler(private val context: Context) {
    private val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notifications = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val delivered = context.getSharedPreferences("posted_reminders", Context.MODE_PRIVATE)

    fun createChannel() {
        val name = context.getString(R.string.reminder_channel)
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_HIGH)
        )
    }

    // В отличие от extras, data входит в идентификатор PendingIntent.
    private fun alarmIntent(id: Long) = Intent(context, ReminderReceiver::class.java).apply {
        data = Uri.parse("ritm://reminder/$id")
    }

    fun sync(task: Task, restoring: Boolean = false) {
        if (!restoring) cancel(task.id)
        val due = task.reminderAt() ?: return
        if (due <= System.currentTimeMillis() || delivered.getLong(task.id.toString(), 0) == due) return
        val signal = PendingIntent.getBroadcast(
            context, 0, alarmIntent(task.id).putExtra(DUE, due),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        try {
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, signal)
                return
            }
        } catch (_: SecurityException) {
            // Между проверкой и вызовом доступ к точным сигналам мог измениться.
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, signal)
    }

    fun cancel(id: Long) {
        val existing = PendingIntent.getBroadcast(
            context, 0, alarmIntent(id), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) alarms.cancel(existing)
        notifications.cancel(id.toString(), 0)
        delivered.edit { remove(id.toString()) }
    }

    // Repository повторно читает задачу под той же блокировкой, что и при записи.
    fun deliver(task: Task, dueMillis: Long) {
        if (task.reminderAt() != dueMillis || System.currentTimeMillis() < dueMillis) return
        val key = task.id.toString()
        if (delivered.getLong(key, 0) == dueMillis) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (!notifications.areNotificationsEnabled()) return
        if (notifications.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return

        val details = Intent(context, TaskDetailActivity::class.java).apply {
            data = Uri.parse("ritm://task/${task.id}")
            putExtra("task_id", task.id)
        }
        val open = PendingIntent.getActivity(context, 0, details, PendingIntent.FLAG_IMMUTABLE)
        val timestamp = DateTimeFormatter.ofPattern("d MMMM, HH:mm", Locale.forLanguageTag("ru"))
            .withZone(ZoneId.systemDefault()).format(java.time.Instant.ofEpochMilli(dueMillis))
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_reminder_clock)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentTitle(task.title)
            .setContentText(timestamp)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        try {
            notifications.notify(key, 0, notification)
            delivered.edit { putLong(key, dueMillis) }
        } catch (_: SecurityException) {
            // Пользователь успел отключить уведомления.
        }
    }

    companion object {
        const val CHANNEL = "task_reminders"
        const val DUE = "due_millis"
    }
}
