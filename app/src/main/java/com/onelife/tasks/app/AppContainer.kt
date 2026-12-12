package com.onelife.tasks.app

import android.content.Context
import com.onelife.tasks.feature.tasks.TaskRepository

/** Keeps the current DataStore repository for the lifetime of the application. */
class AppContainer(context: Context) {
    val taskRepository = TaskRepository(context.applicationContext)
}
