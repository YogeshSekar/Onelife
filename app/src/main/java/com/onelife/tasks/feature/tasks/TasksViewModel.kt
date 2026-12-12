package com.onelife.tasks.feature.tasks

import androidx.lifecycle.ViewModel

class TasksViewModel(private val repository: TaskRepository) : ViewModel() {
    val tasks = repository.tasks
    suspend fun save(task: Task) = repository.save(task)
    suspend fun delete(id: String) = repository.delete(id)
    suspend fun setDone(id: String, done: Boolean) = repository.setDone(id, done)
}
