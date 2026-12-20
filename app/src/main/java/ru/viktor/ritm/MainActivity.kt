package ru.viktor.ritm

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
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
        val adapter = TaskAdapter(::edit, ::details)
        ui.list.adapter = adapter
        ui.create.setOnClickListener { edit(null) }
        attachSwipe(ui.list, adapter) { task ->
            MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.remove_title, task.title))
                .setPositiveButton(R.string.remove) { _, _ -> model.deleteTask(task) }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    model.tasks.collect { rows ->
                        ui.empty.isVisible = rows.isEmpty()
                        adapter.submitList(rows)
                    }
                }
                launch {
                    model.saveState.collect { state ->
                        if (state == SaveState.ERROR) {
                            Toast.makeText(this@MainActivity, R.string.save_error, Toast.LENGTH_SHORT).show()
                            model.resetSaveState()
                        }
                    }
                }
            }
        }
    }

    private fun edit(task: Task?) {
        val intent = Intent(this, AddEditTaskActivity::class.java)
        if (task != null) intent.putExtra(TASK_ID, task.id)
        startActivity(intent)
    }

    private fun details(task: Task) {
        startActivity(Intent(this, TaskDetailActivity::class.java).putExtra(TASK_ID, task.id))
    }
}
