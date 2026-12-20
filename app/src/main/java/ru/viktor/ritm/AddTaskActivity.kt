package ru.viktor.ritm

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import ru.viktor.ritm.databinding.ActivityAddTaskBinding

class AddTaskActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui = ActivityAddTaskBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitWindow()
        ui.back.setOnClickListener { finish() }
    }
}
