package com.onelife.tasks.core.database.migration

import androidx.room.withTransaction
import com.onelife.tasks.core.database.OneLifeDatabase
import com.onelife.tasks.core.database.entity.ImportStateEntity
import com.onelife.tasks.core.database.entity.TaskEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.time.Clock

class LegacyTaskImporter(
    private val database: OneLifeDatabase,
    private val source: LegacyTaskSource,
    private val clock: Clock = Clock.systemUTC()
) {
    private val mutex = Mutex()

    suspend fun ensureImported() = mutex.withLock {
        if (database.importStateDao().get(SOURCE) != null) return@withLock
        val raw = source.readJson()
        val legacyTasks = LegacyTaskParser.parse(raw)
        val checksum = raw?.let { value ->
            MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
                .joinToString("") { byte -> "%02x".format(byte) }
        }
        database.withTransaction {
            // A second repository may have completed the import while this one read DataStore.
            if (database.importStateDao().get(SOURCE) == null) {
                legacyTasks.forEachIndexed { index, task ->
                    database.taskDao().insertIgnoringConflict(
                        TaskEntity(task.id, task.title, task.notes, task.done, sortOrder = index.toLong())
                    )
                }
                database.importStateDao().insert(
                    ImportStateEntity(SOURCE, clock.millis(), checksum, legacyTasks.size)
                )
            }
        }
    }

    companion object { const val SOURCE = "datastore_tasks_v1" }
}
