package com.example.droidmentor.data.conversations

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.example.core.LastChatStore
import kotlinx.coroutines.flow.first
import java.io.IOException

/** Keeps the last conversation id in a Preferences DataStore (the same file as the settings). */
class DataStoreLastChatStore(
    private val dataStore: DataStore<Preferences>,
) : LastChatStore {

    override suspend fun getLastChatId(): Long? =
        try {
            dataStore.data.first()[LAST_CHAT_ID]
        } catch (e: IOException) {
            null
        }

    override suspend fun setLastChatId(id: Long?) {
        try {
            dataStore.edit { preferences ->
                if (id == null) preferences.remove(LAST_CHAT_ID) else preferences[LAST_CHAT_ID] = id
            }
        } catch (e: IOException) {
            // Best effort: not being able to remember the last chat is not worth an error message.
        }
    }

    private companion object {
        val LAST_CHAT_ID = longPreferencesKey("last_chat_id")
    }
}
