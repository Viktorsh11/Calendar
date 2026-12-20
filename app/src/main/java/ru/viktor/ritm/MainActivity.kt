package ru.viktor.ritm

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import ru.viktor.ritm.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui = ActivityMainBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.fitWindow()
        val adapter = TaskAdapter(::details, ::details)
        ui.list.adapter = adapter
        adapter.submitList(samples())
        ui.create.setOnClickListener { startActivity(Intent(this, AddTaskActivity::class.java)) }
    }

    private fun details(task: Task) {
        startActivity(Intent(this, TaskDetailActivity::class.java).putExtra(TASK_ID, task.id))
    }
}
