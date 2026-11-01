package com.example.droidmentor.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.SettingsRepository
import com.example.core.normalizeApiKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Single DataStore for the whole app, stored in `files/datastore/settings.preferences_pb`.
 * That exact path is excluded from backups in `backup_rules.xml` and `data_extraction_rules.xml`:
 * if you rename the file, update both.
 */
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * [SettingsRepository] that keeps the API key in a Preferences DataStore, encrypted with [cipher].
 * Reading never fails: an unreadable file or token is treated as "no key saved".
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val cipher: KeyCipher,
) : SettingsRepository {

    override suspend fun getApiKey(): String? {
        val token = dataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .first()[API_KEY] ?: return null
        return withContext(Dispatchers.IO) { cipher.decrypt(token) }
    }

    override suspend fun saveApiKey(apiKey: String) {
        val key = requireNotNull(normalizeApiKey(apiKey)) { "API key must not be blank" }
        val token = withContext(Dispatchers.IO) { cipher.encrypt(key) }
        dataStore.edit { it[API_KEY] = token }
    }

    override suspend fun clearApiKey() {
        dataStore.edit { it.remove(API_KEY) }
    }

    private companion object {
        val API_KEY = stringPreferencesKey("api_key_encrypted")
    }
}
