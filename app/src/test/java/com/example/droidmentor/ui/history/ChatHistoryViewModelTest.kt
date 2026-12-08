package com.example.droidmentor.ui.history

import com.example.core.ChatMessage
import com.example.droidmentor.MainDispatcherRule
import com.example.droidmentor.data.repository.InMemoryConversationRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChatHistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = InMemoryConversationRepository()

    @Test
    fun `starts with the saved conversations`() = runBlocking {
        val id = repository.createConversation()

        val vm = ChatHistoryViewModel(repository)

        assertEquals(listOf(id), vm.state.value.conversations.map { it.id })
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `stays up to date with changes made elsewhere`() = runBlocking {
        val vm = ChatHistoryViewModel(repository)

        // As if made in Active Chat, while Chat History is in the back stack
        val id = repository.createConversation()
        repository.addMessage(id, ChatMessage("hello", isUser = true))

        assertEquals(listOf("hello"), vm.state.value.conversations.map { it.title })
    }

    @Test
    fun `confirming a delete removes the conversation from the list`() = runBlocking {
        val id = repository.createConversation()
        val vm = ChatHistoryViewModel(repository)

        vm.requestDelete(vm.state.value.conversations.single())
        vm.confirmDelete()

        assertTrue(vm.state.value.conversations.isEmpty())
        assertNull(vm.state.value.pendingDelete)
        assertTrue(repository.getMessages(id).isEmpty())
    }
}
