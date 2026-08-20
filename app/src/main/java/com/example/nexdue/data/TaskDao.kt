package com.example.nexdue.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY dueAtEpochMillis ASC")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE completed = 0")
    fun observeActive(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE completed = 1")
    fun observeCompleted(): Flow<List<Task>>

    @Query("SELECT DISTINCT tag FROM tasks ORDER BY tag COLLATE NOCASE ASC")
    fun observeTags(): Flow<List<String>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): Task?

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Query("UPDATE tasks SET completed = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Delete
    suspend fun delete(task: Task)
}