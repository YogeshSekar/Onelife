package com.onelife.tasks.app

import android.content.Context
import com.onelife.tasks.core.database.OneLifeDatabase
import com.onelife.tasks.core.database.migration.legacyTaskSource
import com.onelife.tasks.feature.tasks.TaskRepository

class AppContainer(context: Context) {
    private val database = OneLifeDatabase.get(context.applicationContext)
    val taskRepository = TaskRepository(database, legacyTaskSource(context.applicationContext))
}
