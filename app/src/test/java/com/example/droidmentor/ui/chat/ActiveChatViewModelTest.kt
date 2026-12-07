package com.example.droidmentor.ui.chat

import com.example.core.ChatMessage
import com.example.core.ChatService
import com.example.core.LastChatStore
import com.example.core.ServiceUnavailableException
import com.example.core.buildTitleRequest
import com.example.droidmentor.MainDispatcherRule
import com.example.droidmentor.data.repository.InMemoryConversationRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ActiveChatViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeLastChatStore(var id: Long? = null) : LastChatStore {
        override suspend fun getLastChatId(): Long? = id
        override suspend fun setLastChatId(id: Long?) {
            this.id = id
        }
    }

    private val conversations = InMemoryConversationRepository()
    private val lastChats = FakeLastChatStore()
    private fun isTitleRequest(contents: List<ChatMessage>) = contents == buildTitleRequest(TITLE_QUESTION)

    /** Echoes the prompt, and answers the title request like the model does (with quotes and a period). */
    private val echo = object : ChatService {
        override suspend fun send(contents: List<ChatMessage>) =
            if (isTitleRequest(contents)) ChatMessage("\"ViewModel basics.\"", isUser = false)
            else ChatMessage("echo: ${contents.last().text}", isUser = false)
    }
    private val titleFails = object : ChatService {
        override suspend fun send(contents: List<ChatMessage>) =
            if (isTitleRequest(contents)) throw ServiceUnavailableException("overloaded")
            else ChatMessage("echo: ${contents.last().text}", isUser = false)
    }
    private val failing = object : ChatService {
        override suspend fun send(contents: List<ChatMessage>): ChatMessage = throw ServiceUnavailableException("overloaded")
    }

    private fun viewModel(service: ChatService = echo, chatId: Long? = null) =
        ActiveChatViewModel(service, conversations, lastChats, chatId)

    @Test
    fun `a new chat is not saved until the first message`() = runBlocking {
        viewModel()

        assertTrue(conversations.getConversations().isEmpty())
        assertNull(lastChats.id)
    }

    @Test
    fun `the first message creates the conversation and saves the exchange`() = runBlocking {
        val vm = viewModel()

        vm.send(TITLE_QUESTION)

        val saved = conversations.getConversations().single()
        assertEquals(
            listOf(ChatMessage(TITLE_QUESTION, isUser = true), ChatMessage("echo: $TITLE_QUESTION", isUser = false)),
            conversations.getMessages(saved.id),
        )
        assertEquals(saved.id, lastChats.id)
    }

    @Test
    fun `the title is summarized by the model after the first reply`() = runBlocking {
        viewModel().send(TITLE_QUESTION)

        assertEquals("ViewModel basics", conversations.getConversations().single().title)
    }

    @Test
    fun `the first message stays as title when the summary fails`() = runBlocking {
        val vm = viewModel(service = titleFails)

        vm.send(TITLE_QUESTION)

        assertEquals(TITLE_QUESTION, conversations.getConversations().single().title)
        assertTrue(vm.state is ActiveChatState.Idle)
    }

    @Test
    fun `later messages go to the same conversation`() = runBlocking {
        val vm = viewModel()

        vm.send("first")
        vm.send("second")

        val saved = conversations.getConversations().single()
        assertEquals(4, conversations.getMessages(saved.id).size)
    }

    @Test
    fun `the user message is saved even when the model fails`() = runBlocking {
        val vm = viewModel(service = failing)

        vm.send("Are you there?")

        val saved = conversations.getConversations().single()
        assertEquals(listOf(ChatMessage("Are you there?", isUser = true)), conversations.getMessages(saved.id))
        assertTrue(vm.state is ActiveChatState.Error)
    }

    @Test
    fun `opening a saved conversation loads its messages and remembers it`() = runBlocking {
        val id = conversations.createConversation()
        conversations.addMessage(id, ChatMessage("hello", isUser = true))
        conversations.addMessage(id, ChatMessage("hi!", isUser = false))

        val vm = viewModel(chatId = id)

        assertEquals(conversations.getMessages(id), vm.state.messages)
        assertEquals(id, lastChats.id)
    }

    private companion object {
        const val TITLE_QUESTION = "What is a ViewModel?"
    }
}
