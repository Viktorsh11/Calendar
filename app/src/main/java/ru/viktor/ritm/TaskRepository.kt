package ru.viktor.ritm

class TaskRepository(private val dao: TaskDao) {
    fun all() = dao.all()
    fun task(id: Long) = dao.observe(id)

    suspend fun add(task: Task) = dao.insert(task)
    suspend fun update(task: Task) = dao.update(task) == 1
    suspend fun delete(task: Task) = dao.delete(task) == 1
    suspend fun setDone(id: Long, done: Boolean) = dao.setDone(id, done) == 1
    suspend fun addSamples(tasks: List<Task>) = dao.insertAll(tasks)
}
