package ru.viktor.ritm

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TaskApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val reminders by lazy { ReminderScheduler(this) }
    val repository by lazy { TaskRepository(AppDatabase.get(this).taskDao(), reminders) }

    override fun onCreate() {
        super.onCreate()
        reminders.createChannel()
        applicationScope.launch { repository.restoreReminders() }
    }
}
