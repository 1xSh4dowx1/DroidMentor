package com.example.droidmentor.data.conversations

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreLastChatStoreTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun store() = DataStoreLastChatStore(
        PreferenceDataStoreFactory.create(scope = scope) {
            File(temporaryFolder.root, "settings.preferences_pb")
        },
    )

    @Test
    fun `starts with nothing remembered`() = runBlocking {
        assertNull(store().getLastChatId())
    }

    @Test
    fun `remembers the conversation id`() = runBlocking {
        val store = store()
        store.setLastChatId(7L)
        assertEquals(7L, store.getLastChatId())
    }

    @Test
    fun `forgets the conversation id when set to null`() = runBlocking {
        val store = store()
        store.setLastChatId(7L)
        store.setLastChatId(null)
        assertNull(store.getLastChatId())
    }
}
