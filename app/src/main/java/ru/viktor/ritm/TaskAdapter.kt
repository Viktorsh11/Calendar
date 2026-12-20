package ru.viktor.ritm

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.viktor.ritm.databinding.RowTaskBinding

class TaskAdapter(
    private val open: (Task) -> Unit,
    private val details: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.Holder>(Changes) {

    class Holder(val row: RowTaskBinding) : RecyclerView.ViewHolder(row.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        return Holder(RowTaskBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val task = getItem(position)
        with(holder.row) {
            val context = root.context
            taskName.text = task.title
            taskName.paintFlags = if (task.isDone) {
                taskName.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                taskName.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            hour.text = task.timeLabel(context)
            caption.text = listOf(task.dateLabel(), task.status(context)).joinToString("  ·  ")
            info.contentDescription = context.getString(R.string.show_details, task.title)
            root.setOnClickListener { open(task) }
            info.setOnClickListener { details(task) }
        }
    }

    private object Changes : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task) = oldItem == newItem
    }
}
