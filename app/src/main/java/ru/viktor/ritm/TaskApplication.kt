package ru.viktor.ritm

import android.app.Application

class TaskApplication : Application() {
    val repository by lazy { TaskRepository(AppDatabase.get(this).taskDao()) }
}
