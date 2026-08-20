package com.example.nexdue.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(private val dao: TaskDao) {

    fun observeAll(): Flow<List<Task>> = dao.observeAll()

    fun observeTags(): Flow<List<String>> = dao.observeTags()

    suspend fun getById(id: Long): Task? = dao.getById(id)

    suspend fun upsert(task: Task): Long {
        return if (task.id == 0L) {
            dao.insert(task)
        } else {
            dao.update(task)
            task.id
        }
    }

    suspend fun setCompleted(id: Long, completed: Boolean) = dao.setCompleted(id, completed)

    suspend fun delete(task: Task) = dao.delete(task)

    /** Re-inserts a previously deleted task (Undo), preserving its id. */
    suspend fun reinsert(task: Task) = dao.insert(task)
}