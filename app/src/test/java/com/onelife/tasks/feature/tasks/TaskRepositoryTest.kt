package com.onelife.tasks.feature.tasks

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import com.onelife.tasks.core.database.OneLifeDatabase
import com.onelife.tasks.core.database.migration.DataStoreLegacyTaskSource
import com.onelife.tasks.core.database.migration.LegacyDataException
import com.onelife.tasks.core.database.migration.LegacyTaskImporter
import com.onelife.tasks.core.database.migration.LegacyTaskParser
import com.onelife.tasks.core.database.migration.LegacyTaskSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class TaskRepositoryTest {
    @get:Rule val tempFolder = TemporaryFolder()
    private lateinit var database: OneLifeDatabase

    @Before fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(), OneLifeDatabase::class.java
        ).build()
    }

    @After fun tearDown() { database.close() }

    @Test fun createEditCompleteUndoDeleteAndReopen() = runBlocking {
        val source = LegacyTaskSource { null }
        val repository = TaskRepository(database, source)
        val id = UUID.randomUUID().toString()
        val created = Task(id, "Plan day", "First note", false)
        repository.save(created)
        assertEquals(created, repository.tasks.first().single())
        assertEquals(created, TaskRepository(database, source).tasks.first().single())

        val edited = created.copy(title = "Plan week", notes = "Updated note")
        repository.save(edited)
        assertEquals(edited, repository.tasks.first().single())
        assertEquals(1, repository.tasks.first().count { it.id == id })
        repository.setDone(id, true)
        assertTrue(repository.tasks.first().single().done)
        repository.setDone(id, false)
        assertFalse(repository.tasks.first().single().done)
        repository.delete(id)
        assertTrue(repository.tasks.first().isEmpty())
    }

    @Test fun importsRealLegacyDataStoreFormatAndPreservesFieldsAndOrder() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val legacyFile = File(tempFolder.newFolder("datastore"), "tasks.preferences_pb")
            val store = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { legacyFile }
            )
            val raw = """[{"id":"first","title":"  Keep spacing  ","notes":"é 😀","done":true},{"id":"second","title":"Open","notes":"","done":false}]"""
            store.edit { it[stringPreferencesKey("tasks_json")] = raw }
            val clock = Clock.fixed(Instant.parse("2026-12-12T00:00:00Z"), ZoneOffset.UTC)
            val repository = TaskRepository(database, DataStoreLegacyTaskSource(store), clock)
            assertEquals(
                listOf(Task("first", "  Keep spacing  ", "é 😀", true), Task("second", "Open", "", false)),
                repository.tasks.first()
            )
            val marker = database.importStateDao().get(LegacyTaskImporter.SOURCE)
            assertNotNull(marker)
            assertEquals(2, marker!!.legacyCount)
            assertEquals(clock.millis(), marker.importedAt)
            assertNotNull(marker.legacyChecksum)
            assertNull(database.taskDao().getById("first")!!.completedAt)
            assertEquals(raw, store.data.first()[stringPreferencesKey("tasks_json")])
        } finally { scope.cancel() }
    }

    @Test fun importIsIdempotentAcrossRepositoryInstances() = runBlocking {
        var reads = 0
        val source = LegacyTaskSource { reads++; """[{"id":"same","title":"Original","notes":"","done":false}]""" }
        TaskRepository(database, source).ensureReady()
        TaskRepository(database, source).ensureReady()
        assertEquals(1, reads)
        assertEquals(1, database.taskDao().getAll().size)
        assertEquals("Original", database.taskDao().getById("same")!!.title)
    }

    @Test fun importedTasksSurviveDatabaseReopenWithoutReadingLegacyAgain() = runBlocking {
        val context: Context = RuntimeEnvironment.getApplication()
        val databaseName = "test-${UUID.randomUUID()}.db"
        var reads = 0
        val source = LegacyTaskSource {
            reads++
            """[{"id":"kept","title":"From old app","notes":"saved","done":true}]"""
        }
        val firstDatabase = Room.databaseBuilder(context, OneLifeDatabase::class.java, databaseName).build()
        try {
            TaskRepository(firstDatabase, source).ensureReady()
        } finally { firstDatabase.close() }
        val reopenedDatabase = Room.databaseBuilder(context, OneLifeDatabase::class.java, databaseName).build()
        try {
            assertEquals(
                listOf(Task("kept", "From old app", "saved", true)),
                TaskRepository(reopenedDatabase, source).tasks.first()
            )
            assertEquals(1, reads)
        } finally {
            reopenedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test fun malformedDataDoesNotWriteMarkerOrTasksAndCanBeRetried() = runBlocking {
        var raw = "[{broken"
        val source = LegacyTaskSource { raw }
        val repository = TaskRepository(database, source)
        assertTrue(runCatching { repository.ensureReady() }.exceptionOrNull() is LegacyDataException)
        assertNull(database.importStateDao().get(LegacyTaskImporter.SOURCE))
        assertTrue(database.taskDao().getAll().isEmpty())
        assertEquals("[{broken", raw)
        raw = """[{"id":"recovered","title":"Saved","notes":"","done":false}]"""
        repository.ensureReady()
        assertEquals("Saved", repository.tasks.first().single().title)
    }

    @Test fun duplicateIdsAndFieldsAreRejectedWithoutPartialImport() = runBlocking {
        val inputs = listOf(
            """[{"id":"x","title":"One"},{"id":"x","title":"Two"}]""",
            """[{"id":"x","title":"One","title":"Two"}]"""
        )
        inputs.forEach { json ->
            assertTrue(runCatching { TaskRepository(database, LegacyTaskSource { json }).ensureReady() }
                .exceptionOrNull() is LegacyDataException)
            assertNull(database.importStateDao().get(LegacyTaskImporter.SOURCE))
            assertTrue(database.taskDao().getAll().isEmpty())
        }
    }

    @Test fun failedReadCanRetryAndEmptyInstallGetsDurableMarker() = runBlocking {
        var reads = 0
        val source = LegacyTaskSource {
            reads++
            if (reads == 1) error("temporary read failure")
            null
        }
        val repository = TaskRepository(database, source)
        assertNotNull(runCatching { repository.ensureReady() }.exceptionOrNull())
        assertNull(database.importStateDao().get(LegacyTaskImporter.SOURCE))
        repository.ensureReady()
        assertEquals(2, reads)
        assertEquals(0, database.importStateDao().get(LegacyTaskImporter.SOURCE)!!.legacyCount)
        assertTrue(repository.tasks.first().isEmpty())
    }

    @Test fun interruptedTransactionRollsBackAndRetriesWithoutDuplicates() = runBlocking {
        val raw = """[{"id":"good","title":"First"},{"id":"bad","title":"Second"}]"""
        val repository = TaskRepository(database, LegacyTaskSource { raw })
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_import BEFORE INSERT ON task WHEN NEW.id = 'bad' " +
                "BEGIN SELECT RAISE(ABORT, 'simulated interruption'); END"
        )
        assertNotNull(runCatching { repository.ensureReady() }.exceptionOrNull())
        assertTrue(database.taskDao().getAll().isEmpty())
        assertNull(database.importStateDao().get(LegacyTaskImporter.SOURCE))
        database.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_import")
        repository.ensureReady()
        repository.ensureReady()
        assertEquals(listOf("good", "bad"), database.taskDao().getAll().map { it.id })
    }

    @Test fun strictParserRejectsWrongTypesAndTrailingContent() {
        listOf("""[{"id":1,"title":"T"}]""", """[{"id":"x","title":"T","done":"yes"}]""", "[] true")
            .forEach { json -> assertTrue(runCatching { LegacyTaskParser.parse(json) }.exceptionOrNull() is LegacyDataException) }
    }
}
