package ru.viktor.ritm

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.viktor.ritm.databinding.ActivityTaskDetailBinding

class TaskDetailActivity : AppCompatActivity() {
    private val model: TaskViewModel by viewModels()

    private lateinit var ui: ActivityTaskDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityTaskDetailBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitWindow()
        ui.back.setOnClickListener { finish() }
        val id = intent.getLongExtra(TASK_ID, -1)
        ui.completed.setOnClickListener {
            model.setDone(id, ui.completed.isChecked)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.task(id).collect(::display)
            }
        }
    }

    private fun display(task: Task?) {
        if (task == null) {
            finish()
            return
        }
        ui.completed.isChecked = task.isDone
        ui.heading.text = task.title
        ui.whenDue.text = listOf(task.dateLabel(), task.timeLabel(this), task.status(this)).joinToString("  ·  ")
        ui.note.text = task.description.ifBlank { getString(R.string.no_notes) }
    }
}
