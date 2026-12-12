package com.onelife.tasks.core.database.migration

import android.util.JsonReader
import android.util.JsonToken
import com.onelife.tasks.feature.tasks.Task
import java.io.StringReader

class LegacyDataException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Strictly validates the old JSON array before any database row is written. */
object LegacyTaskParser {
    fun parse(json: String?): List<Task> {
        if (json == null) return emptyList()
        try {
            JsonReader(StringReader(json)).use { reader ->
                val result = mutableListOf<Task>()
                val ids = mutableSetOf<String>()
                reader.beginArray()
                while (reader.hasNext()) {
                    var id: String? = null
                    var title: String? = null
                    var notes = ""
                    var done = false
                    val fields = mutableSetOf<String>()
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val field = reader.nextName()
                        if (!fields.add(field)) throw LegacyDataException("Duplicate task field: $field")
                        when (field) {
                            "id" -> id = reader.requireString("id")
                            "title" -> title = reader.requireString("title")
                            "notes" -> notes = reader.requireString("notes")
                            "done" -> {
                                if (reader.peek() != JsonToken.BOOLEAN) throw LegacyDataException("Invalid task done value")
                                done = reader.nextBoolean()
                            }
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    val taskId = id ?: throw LegacyDataException("Task ID is missing")
                    val taskTitle = title ?: throw LegacyDataException("Task title is missing")
                    if (!ids.add(taskId)) throw LegacyDataException("Duplicate task ID")
                    result.add(Task(taskId, taskTitle, notes, done))
                }
                reader.endArray()
                if (reader.peek() != JsonToken.END_DOCUMENT) throw LegacyDataException("Unexpected content after tasks")
                return result
            }
        } catch (error: LegacyDataException) {
            throw error
        } catch (error: Exception) {
            throw LegacyDataException("The saved task data could not be read. Your original data is unchanged.", error)
        }
    }

    private fun JsonReader.requireString(field: String): String {
        if (peek() != JsonToken.STRING) throw LegacyDataException("Invalid task $field value")
        return nextString()
    }
}
