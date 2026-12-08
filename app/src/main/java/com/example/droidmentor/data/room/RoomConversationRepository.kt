package com.example.droidmentor.data.room

import com.example.core.ChatMessage
import com.example.core.Conversation
import com.example.core.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * A [ConversationRepository] that stores the conversations in a Room database, so they survive the
 * app being closed (and can be read offline).
 *
 * As required by the contract, database errors are translated into [java.io.IOException]s (see
 * [translate]).
 *
 * @param clock The current time in epoch milliseconds, for the conversations' timestamps.
 */
class RoomConversationRepository(
    private val dao: ConversationDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : ConversationRepository {

    override suspend fun getConversations(): List<Conversation> =
        translatingErrors(errorMessage = "Failed to read the conversations") {
            dao.getConversations().map { it.toConversation() }
        }

    override val conversations: Flow<List<Conversation>> = dao.observeConversations()
        .map { entities -> entities.map { it.toConversation() } }
        .catch { error -> throw translate(error, errorMessage = "Failed to read the conversations") }

    override suspend fun createConversation(): Long =
        translatingErrors(errorMessage = "Failed to create the conversation") {
            dao.insertConversation(ConversationEntity(title = "", updatedAt = clock()))
        }

    override suspend fun deleteConversation(id: Long) =
        translatingErrors(errorMessage = "Failed to delete the conversation") {
            dao.deleteConversation(id)
        }

    override suspend fun getMessages(conversationId: Long): List<ChatMessage> =
        translatingErrors(errorMessage = "Failed to read the messages") {
            dao.getMessages(conversationId).map { it.toChatMessage() }
        }

    override suspend fun addMessage(conversationId: Long, message: ChatMessage) =
        translatingErrors(errorMessage = "Failed to add the message") {
            dao.addMessage(conversationId, message, now = clock())
        }

    override suspend fun setTitle(conversationId: Long, title: String) =
        translatingErrors(errorMessage = "Failed to update the title") {
            dao.updateTitle(conversationId, title)
        }

    override suspend fun deleteMessagesFrom(conversationId: Long, position: Int) {
        require(position >= 0) { "position must not be negative" }
        translatingErrors(errorMessage = "Failed to delete the messages") {
            dao.deleteMessagesFrom(conversationId, position, now = clock())
        }
    }
}
