package com.onelife.tasks.feature.tasks

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

// These names are part of the installed app's data format. Keep them until V1-03 migration.
private val Context.taskStore by preferencesDataStore(name = "tasks")
private val tasksKey = stringPreferencesKey("tasks_json")

class TaskRepository(private val context: Context) {
    val tasks: Flow<List<Task>> = context.taskStore.data.map { prefs ->
        runCatching {
            val array = JSONArray(prefs[tasksKey] ?: "[]")
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                Task(item.getString("id"), item.getString("title"), item.optString("notes"), item.optBoolean("done"))
            }
        }.getOrDefault(emptyList())
    }

    suspend fun save(task: Task) = mutate { current ->
        val index = current.indexOfFirst { it.id == task.id }
        if (index < 0) current.add(0, task) else current[index] = task
    }

    suspend fun delete(id: String) = mutate { it.removeAll { task -> task.id == id } }

    suspend fun setDone(id: String, done: Boolean) = mutate { current ->
        val index = current.indexOfFirst { it.id == id }
        if (index >= 0) current[index] = current[index].copy(done = done)
    }

    private suspend fun mutate(change: (MutableList<Task>) -> Unit) {
        context.taskStore.edit { prefs ->
            val current = runCatching {
                val array = JSONArray(prefs[tasksKey] ?: "[]")
                (0 until array.length()).map { index ->
                    val item = array.getJSONObject(index)
                    Task(item.getString("id"), item.getString("title"), item.optString("notes"), item.optBoolean("done"))
                }.toMutableList()
            }.getOrDefault(mutableListOf())
            change(current)
            prefs[tasksKey] = JSONArray().apply {
                current.forEach { task ->
                    put(JSONObject().put("id", task.id).put("title", task.title)
                        .put("notes", task.notes).put("done", task.done))
                }
            }.toString()
        }
    }
}
