package com.onelife.tasks.feature.tasks

import androidx.room.withTransaction
import com.onelife.tasks.core.database.OneLifeDatabase
import com.onelife.tasks.core.database.entity.TaskEntity
import com.onelife.tasks.core.database.migration.LegacyTaskImporter
import com.onelife.tasks.core.database.migration.LegacyTaskSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Clock

class TaskRepository(
    private val database: OneLifeDatabase,
    legacySource: LegacyTaskSource,
    clock: Clock = Clock.systemUTC()
) {
    private val importer = LegacyTaskImporter(database, legacySource, clock)
    private val dao = database.taskDao()

    val tasks: Flow<List<Task>> = flow {
        importer.ensureImported()
        emitAll(dao.observeAll().map { rows -> rows.map(TaskEntity::toTask) })
    }

    suspend fun ensureReady() = importer.ensureImported()

    suspend fun save(task: Task) {
        importer.ensureImported()
        database.withTransaction {
            if (dao.updateTask(task.id, task.title, task.notes, task.done) == 0) {
                val nextOrder = (dao.minSortOrder() ?: 1L) - 1L
                dao.insertIgnoringConflict(TaskEntity(task.id, task.title, task.notes, task.done, nextOrder))
            }
        }
    }

    suspend fun delete(id: String) {
        importer.ensureImported()
        dao.delete(id)
    }

    suspend fun setDone(id: String, done: Boolean) {
        importer.ensureImported()
        dao.setDone(id, done)
    }
}
