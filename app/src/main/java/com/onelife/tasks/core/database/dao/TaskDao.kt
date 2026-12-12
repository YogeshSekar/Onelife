package com.onelife.tasks.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.onelife.tasks.core.database.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM task ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM task WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Query("SELECT MIN(sortOrder) FROM task")
    suspend fun minSortOrder(): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoringConflict(task: TaskEntity): Long

    @Query("UPDATE task SET title = :title, notes = :notes, done = :done WHERE id = :id")
    suspend fun updateTask(id: String, title: String, notes: String, done: Boolean): Int

    @Query("UPDATE task SET done = :done WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean): Int

    @Query("DELETE FROM task WHERE id = :id")
    suspend fun delete(id: String): Int
}
