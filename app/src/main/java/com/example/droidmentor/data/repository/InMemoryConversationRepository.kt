package com.example.droidmentor.data.repository

import com.example.core.ChatMessage
import com.example.core.Conversation
import com.example.core.ConversationRepository
import com.example.core.deriveConversationTitle

/**
 * In-memory [ConversationRepository]: conversations survive rotation and navigation (the
 * container lives as long as the process) but not a process restart. To be replaced by the Room
 * implementation without touching any screen.
 */
class InMemoryConversationRepository(
    private val clock: () -> Long = System::currentTimeMillis,
) : ConversationRepository {

    private class Entry(var conversation: Conversation, val messages: MutableList<ChatMessage> = mutableListOf())

    private val lock = Any()
    private val entries = LinkedHashMap<Long, Entry>()
    private var nextId = 1L

    override suspend fun getConversations(): List<Conversation> = synchronized(lock) {
        entries.values
            .map { it.conversation }
            .sortedWith(compareByDescending<Conversation> { it.updatedAt }.thenByDescending { it.id })
    }

    override suspend fun createConversation(): Long = synchronized(lock) {
        val id = nextId++
        entries[id] = Entry(Conversation(id = id, title = "", updatedAt = clock()))
        id
    }

    override suspend fun deleteConversation(id: Long) {
        synchronized(lock) { entries.remove(id) }
    }

    override suspend fun getMessages(conversationId: Long): List<ChatMessage> = synchronized(lock) {
        entries[conversationId]?.messages?.toList().orEmpty()
    }

    override suspend fun addMessage(conversationId: Long, message: ChatMessage) {
        synchronized(lock) {
            val entry = requireEntry(conversationId)
            entry.messages += message
            val title = if (entry.conversation.title.isBlank() && message.isUser) {
                deriveConversationTitle(message.text)
            } else {
                entry.conversation.title
            }
            entry.conversation = entry.conversation.copy(title = title, updatedAt = clock())
        }
    }

    override suspend fun setTitle(conversationId: Long, title: String) {
        synchronized(lock) {
            entries[conversationId]?.let { it.conversation = it.conversation.copy(title = title) }
        }
    }

    override suspend fun deleteMessagesFrom(conversationId: Long, position: Int) {
        synchronized(lock) {
            require(position >= 0) { "position must not be negative" }
            val entry = requireEntry(conversationId)
            if (position < entry.messages.size) {
                entry.messages.subList(position, entry.messages.size).clear()
                // Editing the very first message restarts the conversation: the title is derived again.
                val title = if (position == 0) "" else entry.conversation.title
                entry.conversation = entry.conversation.copy(title = title, updatedAt = clock())
            }
        }
    }

    private fun requireEntry(conversationId: Long): Entry =
        requireNotNull(entries[conversationId]) { "Conversation $conversationId does not exist" }
}
