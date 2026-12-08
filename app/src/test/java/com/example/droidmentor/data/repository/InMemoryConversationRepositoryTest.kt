package com.example.droidmentor.data.repository

import com.example.core.ChatMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryConversationRepositoryTest {

    private var now = 1_000L
    private val repository = InMemoryConversationRepository(clock = { now })

    private fun user(text: String) = ChatMessage(text, isUser = true)
    private fun model(text: String) = ChatMessage(text, isUser = false)

    @Test
    fun `starts empty`() = runBlocking {
        assertTrue(repository.getConversations().isEmpty())
    }

    @Test
    fun `the conversations flow emits the list again after every change`() = runBlocking {
        val id = repository.createConversation()
        assertEquals(listOf(""), repository.conversations.first().map { it.title })

        repository.addMessage(id, user("hello"))
        assertEquals(listOf("hello"), repository.conversations.first().map { it.title })

        repository.deleteConversation(id)
        assertTrue(repository.conversations.first().isEmpty())
    }

    @Test
    fun `creates conversations with increasing ids and an empty title`() = runBlocking {
        val first = repository.createConversation()
        val second = repository.createConversation()
        assertTrue(second > first)
        assertEquals("", repository.getConversations().first { it.id == first }.title)
    }

    @Test
    fun `lists the most recently updated conversation first`() = runBlocking {
        val older = repository.createConversation()
        now = 2_000L
        val newer = repository.createConversation()
        assertEquals(listOf(newer, older), repository.getConversations().map { it.id })

        now = 3_000L
        repository.addMessage(older, user("bump"))
        assertEquals(listOf(older, newer), repository.getConversations().map { it.id })
    }

    @Test
    fun `keeps messages in the order they were added`() = runBlocking {
        val id = repository.createConversation()
        repository.addMessage(id, user("question"))
        repository.addMessage(id, model("answer"))
        assertEquals(listOf(user("question"), model("answer")), repository.getMessages(id))
    }

    @Test
    fun `the first user message becomes the title and later ones do not change it`() = runBlocking {
        val id = repository.createConversation()
        repository.addMessage(id, user("First question"))
        repository.addMessage(id, model("An answer"))
        repository.addMessage(id, user("Second question"))
        assertEquals("First question", repository.getConversations().single().title)
    }

    @Test
    fun `a model message does not set the title`() = runBlocking {
        val id = repository.createConversation()
        repository.addMessage(id, model("Hello, I am your mentor"))
        assertEquals("", repository.getConversations().single().title)
    }

    @Test
    fun `adding a message updates the timestamp`() = runBlocking {
        val id = repository.createConversation()
        now = 5_000L
        repository.addMessage(id, user("hi"))
        assertEquals(5_000L, repository.getConversations().single().updatedAt)
    }

    @Test
    fun `setTitle replaces the title without changing the timestamp`() = runBlocking {
        val id = repository.createConversation()
        repository.addMessage(id, user("What is a ViewModel?"))
        val before = repository.getConversations().single()
        now = 5_000L

        repository.setTitle(id, "ViewModel basics")

        assertEquals(before.copy(title = "ViewModel basics"), repository.getConversations().single())
    }

    @Test
    fun `setTitle on an unknown conversation is ignored`() = runBlocking {
        repository.setTitle(42L, "nothing")
        assertTrue(repository.getConversations().isEmpty())
    }

    @Test
    fun `deleteMessagesFrom removes that message and everything after it`() = runBlocking {
        val id = repository.createConversation()
        repository.addMessage(id, user("q1"))
        repository.addMessage(id, model("a1"))
        repository.addMessage(id, user("q2"))
        repository.addMessage(id, model("a2"))

        repository.deleteMessagesFrom(id, position = 2)

        assertEquals(listOf(user("q1"), model("a1")), repository.getMessages(id))
    }

    @Test
    fun `deleteMessagesFrom the first position empties the chat and derives a new title`() = runBlocking {
        val id = repository.createConversation()
        repository.addMessage(id, user("old question"))
        repository.addMessage(id, model("old answer"))

        repository.deleteMessagesFrom(id, position = 0)
        assertTrue(repository.getMessages(id).isEmpty())
        assertEquals("", repository.getConversations().single().title)

        repository.addMessage(id, user("edited question"))
        assertEquals("edited question", repository.getConversations().single().title)
    }

    @Test
    fun `deleteMessagesFrom past the end changes nothing`() = runBlocking {
        val id = repository.createConversation()
        repository.addMessage(id, user("q1"))
        now = 9_000L
        repository.deleteMessagesFrom(id, position = 5)
        assertEquals(listOf(user("q1")), repository.getMessages(id))
        assertEquals(1_000L, repository.getConversations().single().updatedAt)
    }

    @Test
    fun `deleteMessagesFrom rejects a negative position`() {
        val id = runBlocking { repository.createConversation() }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.deleteMessagesFrom(id, position = -1) }
        }
    }

    @Test
    fun `adding a message to an unknown conversation is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addMessage(conversationId = 99L, message = user("hi")) }
        }
    }

    @Test
    fun `deleting a conversation removes it and its messages`() = runBlocking {
        val keep = repository.createConversation()
        val drop = repository.createConversation()
        repository.addMessage(drop, user("bye"))

        repository.deleteConversation(drop)

        assertEquals(listOf(keep), repository.getConversations().map { it.id })
        assertTrue(repository.getMessages(drop).isEmpty())
    }

    @Test
    fun `deleting an unknown conversation is ignored`() = runBlocking {
        repository.deleteConversation(42L)
        assertTrue(repository.getConversations().isEmpty())
    }
}
