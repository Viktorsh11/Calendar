package ru.viktor.ritm

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.viktor.ritm.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private val model: TaskViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui = ActivityMainBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitWindow()
        val adapter = TaskAdapter(::details, ::details)
        ui.list.adapter = adapter
        ui.examples.setOnClickListener {
            model.addSamples(samples().map { it.copy(id = 0) })
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.tasks.collect { rows ->
                    ui.empty.isVisible = rows.isEmpty()
                    ui.examples.isVisible = rows.isEmpty()
                    adapter.submitList(rows)
                }
            }
        }
        ui.create.setOnClickListener { startActivity(Intent(this, AddTaskActivity::class.java)) }
    }

    private fun details(task: Task) {
        startActivity(Intent(this, TaskDetailActivity::class.java).putExtra(TASK_ID, task.id))
    }
}
