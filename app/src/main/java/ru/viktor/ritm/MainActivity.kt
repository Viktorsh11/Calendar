package ru.viktor.ritm

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.viktor.ritm.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui = ActivityMainBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitWindow()
        val adapter = TaskAdapter(::details, ::details)
        ui.list.adapter = adapter
        val dao = AppDatabase.get(this).taskDao()
        ui.examples.setOnClickListener {
            ui.examples.isEnabled = false
            lifecycleScope.launch {
                val keys = dao.insertAll(samples().map { it.copy(id = 0) })
                android.util.Log.i("RitmDB", "Добавлены записи $keys")
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.all().collect { rows ->
                    android.util.Log.i("RitmDB", "Из Room: " + rows.joinToString { "${it.id}:${it.isDone}" })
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
