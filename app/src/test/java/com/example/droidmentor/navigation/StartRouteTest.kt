package com.example.droidmentor.navigation

import com.example.core.ConversationRepository
import com.example.core.LastChatStore
import com.example.droidmentor.data.conversations.InMemoryConversationRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class StartRouteTest {

    private class FakeLastChatStore(var id: Long? = null) : LastChatStore {
        override suspend fun getLastChatId(): Long? = id
        override suspend fun setLastChatId(id: Long?) {
            this.id = id
        }
    }

    @Test
    fun `opens the title screen when no conversation was open`() = runBlocking {
        val route = resolveStartRoute(FakeLastChatStore(null), InMemoryConversationRepository())
        assertEquals(Routes.TITLE, route)
    }

    @Test
    fun `reopens the conversation that was open`() = runBlocking {
        val conversations = InMemoryConversationRepository()
        val id = conversations.createConversation()

        val route = resolveStartRoute(FakeLastChatStore(id), conversations)

        assertEquals(Routes.activeChat(id), route)
    }

    @Test
    fun `opens the title screen when the remembered conversation no longer exists`() = runBlocking {
        val route = resolveStartRoute(FakeLastChatStore(42L), InMemoryConversationRepository())
        assertEquals(Routes.TITLE, route)
    }

    @Test
    fun `opens the title screen when the conversations cannot be read`() = runBlocking {
        val failing = object : ConversationRepository by InMemoryConversationRepository() {
            override suspend fun getConversations() = throw IOException("storage unavailable")
        }

        val route = resolveStartRoute(FakeLastChatStore(1L), failing)

        assertEquals(Routes.TITLE, route)
    }
}
