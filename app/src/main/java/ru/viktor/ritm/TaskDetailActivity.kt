package ru.viktor.ritm

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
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
        val dao = AppDatabase.get(this).taskDao()
        ui.completed.setOnClickListener {
            lifecycleScope.launch { dao.setDone(id, ui.completed.isChecked) }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observe(id).collect(::display)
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
