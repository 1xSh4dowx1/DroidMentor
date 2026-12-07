package com.example.droidmentor.ui.title

import com.example.core.ConversationRepository
import com.example.core.LastChatStore
import com.example.droidmentor.data.repository.InMemoryConversationRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

class LastChatTest {

    private class FakeLastChatStore(var id: Long? = null) : LastChatStore {
        override suspend fun getLastChatId(): Long? = id
        override suspend fun setLastChatId(id: Long?) {
            this.id = id
        }
    }

    @Test
    fun `nothing to reopen when no conversation was open`() = runBlocking {
        assertNull(resolveLastChat(FakeLastChatStore(null), InMemoryConversationRepository()))
    }

    @Test
    fun `reopens the conversation that was open`() = runBlocking {
        val conversations = InMemoryConversationRepository()
        val id = conversations.createConversation()

        assertEquals(id, resolveLastChat(FakeLastChatStore(id), conversations))
    }

    @Test
    fun `nothing to reopen when the remembered conversation no longer exists`() = runBlocking {
        assertNull(resolveLastChat(FakeLastChatStore(42L), InMemoryConversationRepository()))
    }

    @Test
    fun `nothing to reopen when the conversations cannot be read`() = runBlocking {
        val failing = object : ConversationRepository by InMemoryConversationRepository() {
            override suspend fun getConversations() = throw IOException("storage unavailable")
        }

        assertNull(resolveLastChat(FakeLastChatStore(1L), failing))
    }
}
