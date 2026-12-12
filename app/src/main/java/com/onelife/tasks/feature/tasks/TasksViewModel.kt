package com.onelife.tasks.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onelife.tasks.core.database.migration.LegacyDataException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

sealed interface TasksUiState {
    data object Loading : TasksUiState
    data class Ready(val tasks: List<Task>) : TasksUiState
    data class Error(val message: String) : TasksUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModel(private val repository: TaskRepository) : ViewModel() {
    private val retrySignal = MutableStateFlow(0)
    val uiState: StateFlow<TasksUiState> = retrySignal.flatMapLatest {
        repository.tasks
            .map<List<Task>, TasksUiState> { TasksUiState.Ready(it) }
            .onStart { emit(TasksUiState.Loading) }
            .catch { error ->
                val message = if (error is LegacyDataException) {
                    "Saved task data needs repair. Your original data is unchanged."
                } else {
                    "Saved tasks could not be loaded. Your original data is unchanged."
                }
                emit(TasksUiState.Error(message))
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState.Loading)

    fun retry() { retrySignal.value += 1 }
    suspend fun save(task: Task) = repository.save(task)
    suspend fun delete(id: String) = repository.delete(id)
    suspend fun setDone(id: String, done: Boolean) = repository.setDone(id, done)
}
