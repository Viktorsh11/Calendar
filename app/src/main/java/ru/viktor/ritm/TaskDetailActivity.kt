package ru.viktor.ritm

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import ru.viktor.ritm.databinding.ActivityTaskDetailBinding

class TaskDetailActivity : AppCompatActivity() {
    private lateinit var ui: ActivityTaskDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityTaskDetailBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitWindow()
        ui.back.setOnClickListener { finish() }
        val id = intent.getLongExtra(TASK_ID, -1)
        display(samples().find { it.id == id })
    }

    private fun display(task: Task?) {
        if (task == null) {
            finish()
            return
        }
        ui.heading.text = task.title
        ui.whenDue.text = listOf(task.dateLabel(), task.timeLabel(this), task.status(this)).joinToString("  ·  ")
        ui.note.text = task.description.ifBlank { getString(R.string.no_notes) }
    }
}
