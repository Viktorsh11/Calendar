package ru.viktor.ritm

import android.os.Bundle
import android.widget.Toast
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
    private var storedStatus = false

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
                launch { model.task(id).collect(::display) }
                launch {
                    model.saveState.collect { state ->
                        ui.completed.isEnabled = state != SaveState.BUSY
                        if (state == SaveState.ERROR) {
                            ui.completed.isChecked = storedStatus
                            Toast.makeText(this@TaskDetailActivity, R.string.save_error, Toast.LENGTH_SHORT).show()
                            model.resetSaveState()
                        }
                    }
                }
            }
        }
    }

    private fun display(task: Task?) {
        if (task == null) {
            finish()
            return
        }
        storedStatus = task.isDone
        ui.completed.isChecked = storedStatus
        ui.heading.text = task.title
        ui.whenDue.text = listOf(task.dateLabel(), task.timeLabel(this), task.status(this)).joinToString("  ·  ")
        ui.note.text = task.description.ifBlank { getString(R.string.no_notes) }
    }
}
