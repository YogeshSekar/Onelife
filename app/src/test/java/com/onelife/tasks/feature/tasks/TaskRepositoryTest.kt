package com.onelife.tasks.feature.tasks

import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class TaskRepositoryTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun createEditCompleteUndoDeleteAndPersistUsingExistingStore() = runBlocking {
        val id = UUID.randomUUID().toString()
        val repository = TaskRepository(context)
        try {
            val created = Task(id, "Plan day", "First note", false)
            repository.save(created)
            assertEquals(created, repository.tasks.first().single { it.id == id })
            assertTrue(File(context.filesDir, "datastore/tasks.preferences_pb").exists())

            val reopened = TaskRepository(context)
            assertEquals(created, reopened.tasks.first().single { it.id == id })

            val edited = created.copy(title = "Plan week", notes = "Updated note")
            reopened.save(edited)
            assertEquals(edited, repository.tasks.first().single { it.id == id })
            assertEquals(1, repository.tasks.first().count { it.id == id })

            reopened.setDone(id, true)
            assertTrue(repository.tasks.first().single { it.id == id }.done)
            reopened.setDone(id, false)
            assertFalse(repository.tasks.first().single { it.id == id }.done)

            reopened.delete(id)
            assertFalse(repository.tasks.first().any { it.id == id })
        } finally {
            repository.delete(id)
        }
    }
}
