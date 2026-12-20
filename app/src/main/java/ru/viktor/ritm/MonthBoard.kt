package ru.viktor.ritm

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.Space
import android.widget.TextView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import ru.viktor.ritm.databinding.MonthBoardBinding

class MonthBoard(
    private val binding: MonthBoardBinding,
    private val onSelect: (Long) -> Unit,
    onShift: (Long) -> Unit
) {
    private val context = binding.root.context
    private val locale = Locale.forLanguageTag("ru-RU")
    private val monthFormat = DateTimeFormatter.ofPattern("LLLL yyyy", locale)
    private val dayFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
    private val labels = mutableMapOf<LocalDate, DayNumber>()
    private var displayed: YearMonth? = null

    init {
        ViewCompat.setAccessibilityHeading(binding.monthTitle, true)
        binding.monthPrev.setOnClickListener { onShift(-1L) }
        binding.monthNext.setOnClickListener { onShift(1L) }
        binding.monthToday.setOnClickListener { onSelect(LocalDate.now().toEpochDay()) }
    }

    fun render(epochDay: Long, marked: Set<Long>) {
        val selected = LocalDate.ofEpochDay(epochDay)
        val month = YearMonth.from(selected)
        if (month != displayed) buildMonth(month)
        val today = LocalDate.now()
        for ((date, label) in labels) {
            val occupied = date.toEpochDay() in marked
            label.show(date == selected, date == today, occupied)
            label.contentDescription = buildString {
                append(date.format(dayFormat))
                if (date == today) append(", ").append(context.getString(R.string.month_today))
                if (occupied) append(", ").append(context.getString(R.string.month_has_tasks))
            }
        }
    }

    private fun buildMonth(month: YearMonth) {
        displayed = month
        binding.monthTitle.text = month.format(monthFormat).replaceFirstChar { it.titlecase(locale) }
        binding.monthGrid.removeAllViews()
        labels.clear()
        for (day in DayOfWeek.values()) {
            val label = TextView(context).apply {
                text = day.getDisplayName(TextStyle.SHORT, locale).removeSuffix(".").uppercase(locale)
                gravity = Gravity.CENTER
                textSize = 11f
                val color = if (day.value > 5) R.color.month_weekend else R.color.month_weekday
                setTextColor(context.getColor(color))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            place(label, 0, day.value - 1, R.dimen.month_weekday_height)
        }

        val grid = MonthGrid(month)
        for (cell in 0 until grid.weeks * 7) {
            val date = grid.dateAt(cell)
            val view = if (date == null) {
                Space(context)
            } else {
                DayNumber(context).apply {
                    text = String.format(locale, "%d", date.dayOfMonth)
                    setOnClickListener { onSelect(date.toEpochDay()) }
                    labels[date] = this
                }
            }
            place(view, cell / 7 + 1, cell % 7, R.dimen.month_cell_height)
        }
    }

    private fun place(view: View, row: Int, column: Int, heightRes: Int) {
        val params = GridLayout.LayoutParams(
            GridLayout.spec(row, GridLayout.FILL),
            GridLayout.spec(column, GridLayout.FILL, 1f)
        )
        params.width = 0
        params.height = context.resources.getDimensionPixelSize(heightRes)
        binding.monthGrid.addView(view, params)
    }
}

private class DayNumber(context: Context) : AppCompatTextView(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val marker = resources.getDimension(R.dimen.month_marker_size)
    private val gap = resources.getDimensionPixelSize(R.dimen.month_marker_space)
    private var today = false
    private var occupied = false

    init {
        gravity = Gravity.CENTER
        textSize = 16f
        includeFontPadding = false
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, Color.WHITE.toDrawable())
        setPadding(0, 0, 0, gap)
    }

    fun show(selected: Boolean, current: Boolean, hasTasks: Boolean) {
        isSelected = selected
        today = current
        occupied = hasTasks
        setTextColor(if (selected) context.getColor(R.color.mast) else Color.WHITE)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val x = width / 2f
        val y = (height - gap) / 2f
        if (isSelected || today) {
            paint.color = context.getColor(R.color.month_active)
            paint.style = if (isSelected) Paint.Style.FILL else Paint.Style.STROKE
            paint.strokeWidth = resources.displayMetrics.density
            canvas.drawCircle(x, y, minOf(x, y) - paint.strokeWidth, paint)
        }
        if (occupied) {
            paint.color = context.getColor(R.color.month_marker)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(x, height - gap / 2f, marker / 2f, paint)
        }
        super.onDraw(canvas)
    }
}
