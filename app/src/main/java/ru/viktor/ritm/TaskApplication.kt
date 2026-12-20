package ru.viktor.ritm

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TaskApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val reminders by lazy { ReminderScheduler(this) }
    val repository by lazy { TaskRepository(AppDatabase.get(this).taskDao(), reminders) }

    private val settings by lazy { getSharedPreferences("ritm", MODE_PRIVATE) }

    val darkMode: Boolean get() = settings.getBoolean("dark", false)

    var taskOrder: TaskOrder
        get() {
            val name = settings.getString("order", null)
            return TaskOrder.entries.firstOrNull { it.name == name } ?: TaskOrder.DATE
        }
        set(value) {
            settings.edit { putString("order", value.name) }
        }

    override fun onCreate() {
        super.onCreate()
        applyTheme(darkMode)
        reminders.createChannel()
        applicationScope.launch { repository.restoreReminders() }
    }

    fun setDarkMode(enabled: Boolean) {
        settings.edit { putBoolean("dark", enabled) }
        applyTheme(enabled)
    }

    private fun applyTheme(dark: Boolean) {
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }
}
