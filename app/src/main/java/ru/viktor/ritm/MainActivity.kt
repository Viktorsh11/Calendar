package ru.viktor.ritm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.viktor.ritm.databinding.ActivityMainBinding
import ru.viktor.ritm.databinding.DayPanelBinding

class MainActivity : AppCompatActivity() {
    private val model: TaskViewModel by viewModels()

    private val notifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val dateFormat = DateTimeFormatter.ofPattern("EEE, d MMMM", russian)
    private val editor = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null && data.hasExtra(DAY)) {
            model.selectDay(data.getLongExtra(DAY, model.selectedDay.value))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val screen = ActivityMainBinding.inflate(layoutInflater)
        setContentView(screen.root)
        screen.root.fitWindow { typing ->
            screen.calendarArea.isVisible = !typing
            screen.panel.create.isVisible = !typing
        }
        requestNotificationsOnce()
        val ui = screen.panel
        setUpFilters(ui)
        val board = MonthBoard(screen.monthBoard, model::selectDay, model::changeMonth)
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
                    combine(model.selectedDay, model.markedDays) { day, marked -> day to marked }
                        .collect { (day, marked) ->
                            board.render(day, marked)
                            ui.selectedDate.text = LocalDate.ofEpochDay(day).format(dateFormat)
                                .replaceFirstChar { it.titlecase(russian) }
                        }
                }
                launch {
                    combine(model.tasks, model.hasTasks) { rows, occupied -> rows to occupied }
                        .collect { (rows, occupied) ->
                            ui.empty.setText(if (occupied) R.string.no_match else R.string.no_plans)
                            ui.empty.isVisible = rows.isEmpty()
                            ui.count.isVisible = rows.isNotEmpty()
                            ui.count.text = getString(R.string.progress_count, rows.count { it.isDone }, rows.size)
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

    private fun setUpFilters(ui: DayPanelBinding) {
        ui.search.imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        ui.search.setQuery(model.query.value, false)
        ui.search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextChange(value: String): Boolean {
                model.setQuery(value)
                return true
            }

            override fun onQueryTextSubmit(value: String): Boolean {
                ui.search.clearFocus()
                return true
            }
        })
        val modes = TaskOrder.entries
        val names = arrayOf(
            getString(R.string.sort_time), getString(R.string.sort_name), getString(R.string.sort_open)
        )
        ViewCompat.setStateDescription(ui.sort, names[model.order.value.ordinal])
        ui.sort.setOnClickListener {
            ui.search.clearFocus()
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sort_button)
                .setSingleChoiceItems(names, model.order.value.ordinal) { dialog, index ->
                    model.setOrder(modes[index])
                    ViewCompat.setStateDescription(ui.sort, names[index])
                    dialog.dismiss()
                }.show()
        }
        val app = application as TaskApplication
        ui.theme.setOnClickListener {
            ui.search.clearFocus()
            val choices = arrayOf(getString(R.string.light), getString(R.string.dark))
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings)
                .setSingleChoiceItems(choices, if (app.darkMode) 1 else 0) { dialog, index ->
                    dialog.dismiss()
                    app.setDarkMode(index == 1)
                }.show()
        }
    }

    private fun requestNotificationsOnce() {
        if (Build.VERSION.SDK_INT < 33) return
        val preferences = getSharedPreferences("ritm", MODE_PRIVATE)
        if (preferences.getBoolean("asked_notifications", false)) return
        preferences.edit { putBoolean("asked_notifications", true) }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun edit(task: Task?) {
        val intent = Intent(this, AddEditTaskActivity::class.java)
        if (task != null) intent.putExtra(TASK_ID, task.id)
        intent.putExtra(DAY, model.selectedDay.value)
        editor.launch(intent)
    }

    private fun details(task: Task) {
        startActivity(Intent(this, TaskDetailActivity::class.java).putExtra(TASK_ID, task.id))
    }
}
