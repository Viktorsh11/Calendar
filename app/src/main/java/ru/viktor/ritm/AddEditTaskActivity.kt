package ru.viktor.ritm

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.viktor.ritm.databinding.ActivityTaskEditorBinding

class AddEditTaskActivity : AppCompatActivity() {
    private lateinit var ui: ActivityTaskEditorBinding
    private val model: TaskViewModel by viewModels()
    private val taskId by lazy { intent.getLongExtra(TASK_ID, 0L) }
    private val dayFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru"))
    private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")
    private var day = LocalDate.now()
    private var clock: LocalTime? = null
    private var loaded = false
    private var originalTitle = ""
    private var originalStatus = false
    private var deleting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityTaskEditorBinding.inflate(layoutInflater)
        setContentView(ui.root)
        fitSystemBars()
        ui.editorToolbar.setTitle(if (taskId == 0L) R.string.editor_new else R.string.editor_edit)
        ui.editorToolbar.setNavigationOnClickListener { finish() }
        ui.taskTitle.doAfterTextChanged { ui.titleBox.error = null }
        ui.pickDay.setOnClickListener { selectDay() }
        ui.pickTime.setOnClickListener { selectTime() }
        ui.clearTime.setOnClickListener {
            clock = null
            showSchedule()
        }
        ui.deleteTask.isVisible = taskId != 0L
        ui.deleteTask.setOnClickListener { confirmDelete() }
        ui.saveTask.setOnClickListener { save() }
        ui.doneCheck.setOnCheckedChangeListener { _, _ -> showReminderAccess() }
        loadDraft(savedInstanceState)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.saveState.collect(::onSaveState)
            }
        }
    }

    private fun fitSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(ui.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, 0)
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            ui.editorScroll.setPadding(0, 0, 0, maxOf(keyboard.bottom, bars.bottom))
            insets
        }
    }

    private fun loadDraft(state: Bundle?) {
        if (state?.getBoolean("loaded") == true) {
            // EditText и CheckBox восстанавливают свои значения из состояния представлений.
            originalTitle = state.getString("original_title").orEmpty()
            originalStatus = state.getBoolean("original_status")
            deleting = state.getBoolean("deleting")
            day = LocalDate.ofEpochDay(state.getLong("day"))
            clock = state.getInt("minute").takeIf { it >= 0 }?.let(::atMinute)
        } else if (taskId == 0L) {
            day = LocalDate.ofEpochDay(intent.getLongExtra(DAY, day.toEpochDay()))
        } else {
            ui.editorForm.visibility = View.INVISIBLE
            lifecycleScope.launch {
                val task = model.task(taskId).first()
                if (task == null) {
                    Toast.makeText(this@AddEditTaskActivity, R.string.editor_missing, Toast.LENGTH_SHORT).show()
                    finish()
                    return@launch
                }
                originalTitle = task.title
                originalStatus = task.isDone
                ui.taskTitle.setText(task.title)
                ui.taskNotes.setText(task.description)
                ui.doneCheck.isChecked = task.isDone
                day = LocalDate.ofEpochDay(task.date)
                clock = task.time?.let(::atMinute)
                showSchedule()
                loaded = true
                ui.editorForm.visibility = View.VISIBLE
            }
            return
        }
        loaded = true
        showSchedule()
    }

    private fun atMinute(minute: Int): LocalTime = LocalTime.of(minute / 60, minute % 60)

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("original_title", originalTitle)
        outState.putBoolean("original_status", originalStatus)
        outState.putBoolean("deleting", deleting)
        outState.putBoolean("loaded", loaded)
        outState.putLong("day", day.toEpochDay())
        outState.putInt("minute", clock?.toSecondOfDay()?.div(60) ?: -1)
        super.onSaveInstanceState(outState)
    }

    private fun selectDay() {
        DatePickerDialog(this, { _, year, month, date ->
            day = LocalDate.of(year, month + 1, date)
            showSchedule()
        }, day.year, day.monthValue - 1, day.dayOfMonth).show()
    }

    private fun selectTime() {
        val initial = clock ?: LocalTime.now()
        TimePickerDialog(this, { _, hour, minute ->
            clock = LocalTime.of(hour, minute)
            showSchedule()
        }, initial.hour, initial.minute, true).show()
    }

    private fun showSchedule() {
        ui.pickDay.text = day.format(dayFormat)
        ui.pickTime.text = clock?.format(clockFormat) ?: getString(R.string.editor_no_time)
        ui.clearTime.isVisible = clock != null
        showReminderAccess()
    }

    override fun onResume() {
        super.onResume()
        showReminderAccess()
    }

    private fun showReminderAccess() {
        ui.reminderAccess.isVisible = false
        val time = clock ?: return
        if (ui.doneCheck.isChecked || !day.atTime(time).isAfter(java.time.LocalDateTime.now())) return
        val notifications = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val alarms = getSystemService(ALARM_SERVICE) as AlarmManager
        val channel = notifications.getNotificationChannel(ReminderScheduler.CHANNEL)
        val destination = when {
            !notifications.areNotificationsEnabled() -> {
                ui.reminderAccess.setText(R.string.reminder_no_access)
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            channel?.importance == NotificationManager.IMPORTANCE_NONE -> {
                ui.reminderAccess.setText(R.string.reminder_no_access)
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, ReminderScheduler.CHANNEL)
            }
            Build.VERSION.SDK_INT >= 31 && !alarms.canScheduleExactAlarms() -> {
                ui.reminderAccess.setText(R.string.reminder_no_exact)
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:$packageName".toUri())
            }
            else -> return
        }
        ui.reminderAccess.isVisible = true
        ui.reminderAccess.setOnClickListener {
            try {
                startActivity(destination)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, R.string.reminder_no_settings, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun draft() = Task(
        id = taskId,
        title = ui.taskTitle.text.toString().trim(),
        description = ui.taskNotes.text.toString().trim(),
        date = day.toEpochDay(),
        time = clock?.toSecondOfDay()?.div(60),
        isDone = ui.doneCheck.isChecked
    )

    private fun save() {
        val task = draft()
        if (task.title.isBlank()) {
            ui.titleBox.error = getString(R.string.editor_required)
            ui.taskTitle.requestFocus()
            return
        }
        if (taskId == 0L) {
            model.addTask(task)
        } else {
            model.updateTask(task, keepStatus = task.isDone == originalStatus)
        }
    }

    private fun confirmDelete() {
        val task = draft()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.editor_delete)
            .setMessage(getString(R.string.editor_delete_question, originalTitle))
            .setNegativeButton(R.string.editor_cancel, null)
            .setPositiveButton(R.string.editor_confirm) { _, _ ->
                deleting = true
                model.deleteTask(task)
            }
            .show()
    }

    private fun onSaveState(state: SaveState) {
        ui.saveTask.isEnabled = state == SaveState.IDLE
        ui.deleteTask.isEnabled = state == SaveState.IDLE
        when (state) {
            SaveState.SAVED -> {
                if (!deleting) setResult(RESULT_OK, Intent().putExtra(DAY, day.toEpochDay()))
                finish()
            }
            SaveState.ERROR -> {
                deleting = false
                Toast.makeText(this, R.string.editor_error, Toast.LENGTH_LONG).show()
                model.resetSaveState()
            }
            else -> Unit
        }
    }
}
