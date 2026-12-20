package ru.viktor.ritm

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView

fun attachSwipe(list: RecyclerView, adapter: TaskAdapter, confirm: (Task) -> Unit) {
    val gesture = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.START or ItemTouchHelper.END) {
        override fun onMove(list: RecyclerView, from: RecyclerView.ViewHolder, to: RecyclerView.ViewHolder) = false

        override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) {
            val position = holder.adapterPosition
            val row = adapter.currentList.getOrNull(position) ?: return
            // Возвращаем строку сразу. Удаление после подтверждения придёт из Room.
            adapter.notifyItemChanged(position)
            confirm(row)
        }
    }
    ItemTouchHelper(gesture).attachToRecyclerView(list)
}
