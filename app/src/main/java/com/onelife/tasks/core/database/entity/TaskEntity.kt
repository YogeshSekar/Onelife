package com.onelife.tasks.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.onelife.tasks.feature.tasks.Task

@Entity(tableName = "task", indices = [Index(value = ["done"])])
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val done: Boolean,
    val sortOrder: Long,
    val createdAt: Long? = null,
    val completedAt: Long? = null
) {
    fun toTask() = Task(id, title, notes, done)
}
