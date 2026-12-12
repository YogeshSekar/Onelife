package com.onelife.tasks.core.database.migration

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

// The old installed app used this exact DataStore file and key.
private val Context.legacyTaskStore by preferencesDataStore(name = "tasks")
private val legacyTasksKey = stringPreferencesKey("tasks_json")

fun interface LegacyTaskSource {
    suspend fun readJson(): String?
}

class DataStoreLegacyTaskSource(private val store: DataStore<Preferences>) : LegacyTaskSource {
    override suspend fun readJson(): String? = store.data.first()[legacyTasksKey]
}

fun legacyTaskSource(context: Context): LegacyTaskSource =
    DataStoreLegacyTaskSource(context.applicationContext.legacyTaskStore)
