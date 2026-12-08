package com.example.droidmentor.data.repository

import com.example.core.ChatMessage
import com.example.core.Conversation
import com.example.core.ConversationRepository
import com.example.core.deriveConversationTitle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory [ConversationRepository]: conversations survive rotation and navigation but not a
 * process restart. The app uses the Room implementation; this one is used by the unit tests.
 */
class InMemoryConversationRepository(
    private val clock: () -> Long = System::currentTimeMillis,
) : ConversationRepository {

    private class Entry(var conversation: Conversation, val messages: MutableList<ChatMessage> = mutableListOf())

    // Guards entries and nextId. A Mutex (like the professor's) suspends instead of blocking the
    // thread; it is not reentrant, so the helpers called inside withLock never lock it again.
    private val mutex = Mutex()
    private val entries = LinkedHashMap<Long, Entry>()
    private var nextId = 1L

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    override val conversations: Flow<List<Conversation>> = _conversations.asStateFlow()

    override suspend fun getConversations(): List<Conversation> = _conversations.value

    /** Publishes the current list to [conversations]; called (with the mutex held) after every change. */
    private fun publish() {
        _conversations.value = entries.values
            .map { it.conversation }
            .sortedWith(compareByDescending<Conversation> { it.updatedAt }.thenByDescending { it.id })
    }

    override suspend fun createConversation(): Long = mutex.withLock {
        val id = nextId++
        entries[id] = Entry(Conversation(id = id, title = "", updatedAt = clock()))
        publish()
        id
    }

    override suspend fun deleteConversation(id: Long) {
        mutex.withLock {
            entries.remove(id)
            publish()
        }
    }

    override suspend fun getMessages(conversationId: Long): List<ChatMessage> = mutex.withLock {
        entries[conversationId]?.messages?.toList().orEmpty()
    }

    override suspend fun addMessage(conversationId: Long, message: ChatMessage) {
        mutex.withLock {
            val entry = requireEntry(conversationId)
            entry.messages += message
            val title = if (entry.conversation.title.isBlank() && message.isUser) {
                deriveConversationTitle(message.text)
            } else {
                entry.conversation.title
            }
            entry.conversation = entry.conversation.copy(title = title, updatedAt = clock())
            publish()
        }
    }

    override suspend fun setTitle(conversationId: Long, title: String) {
        mutex.withLock {
            entries[conversationId]?.let { it.conversation = it.conversation.copy(title = title) }
            publish()
        }
    }

    override suspend fun deleteMessagesFrom(conversationId: Long, position: Int) {
        mutex.withLock {
            require(position >= 0) { "position must not be negative" }
            val entry = requireEntry(conversationId)
            if (position < entry.messages.size) {
                entry.messages.subList(position, entry.messages.size).clear()
                // Editing the very first message restarts the conversation: the title is derived again.
                val title = if (position == 0) "" else entry.conversation.title
                entry.conversation = entry.conversation.copy(title = title, updatedAt = clock())
                publish()
            }
        }
    }

    private fun requireEntry(conversationId: Long): Entry =
        requireNotNull(entries[conversationId]) { "Conversation $conversationId does not exist" }
}
