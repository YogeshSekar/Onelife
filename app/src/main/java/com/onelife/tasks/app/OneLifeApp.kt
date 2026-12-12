package com.onelife.tasks.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.onelife.tasks.core.designsystem.OneLifeTheme
import com.onelife.tasks.feature.tasks.TaskScreen
import com.onelife.tasks.feature.tasks.TasksViewModel

@Composable
fun OneLifeApp() {
    val context = LocalContext.current
    val container = remember(context.applicationContext) { AppContainer(context.applicationContext) }
    val model: TasksViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TasksViewModel(container.taskRepository) as T
    })
    OneLifeTheme { TaskScreen(model) }
}
