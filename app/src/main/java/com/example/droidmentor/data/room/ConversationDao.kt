package com.example.droidmentor.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.core.ChatMessage
import com.example.core.deriveConversationTitle
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for the conversations and their messages.
 *
 * It offers one query per kind of read, and the writes that must be atomic in themselves: adding a
 * message (its position, the title and the timestamp are updated together) and deleting the
 * messages from a position on. The rules are those of
 * [com.example.core.ConversationRepository], which [RoomConversationRepository] implements.
 */
@Dao
abstract class ConversationDao {

    // Reading

    /**
     * All conversations, most recently updated first. Conversations updated in the same
     * millisecond are sorted by creation, the most recent first.
     */
    @Query("SELECT * FROM conversations ORDER BY updated_at DESC, id DESC")
    abstract suspend fun getConversations(): List<ConversationEntity>

    @Query("SELECT * FROM conversations ORDER BY updated_at DESC, id DESC")
    abstract fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    protected abstract suspend fun getConversation(id: Long): ConversationEntity?

    @Query("SELECT * FROM messages WHERE conversation_id = :conversationId ORDER BY position")
    abstract suspend fun getMessages(conversationId: Long): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM messages WHERE conversation_id = :conversationId")
    protected abstract suspend fun countMessages(conversationId: Long): Int

    // Writing

    @Insert
    abstract suspend fun insertConversation(conversation: ConversationEntity): Long

    @Insert
    protected abstract suspend fun insertMessage(message: MessageEntity)

    @Query("UPDATE conversations SET title = :title, updated_at = :updatedAt WHERE id = :id")
    protected abstract suspend fun updateConversation(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE conversations SET title = :title WHERE id = :id")
    abstract suspend fun updateTitle(id: Long, title: String)

    @Query("DELETE FROM messages WHERE conversation_id = :conversationId AND position >= :position")
    protected abstract suspend fun deleteMessagesFromRow(conversationId: Long, position: Int)

    /**
     * Deletes the given conversation, along with its messages (CASCADE). Unknown ids are ignored.
     */
    @Query("DELETE FROM conversations WHERE id = :id")
    abstract suspend fun deleteConversation(id: Long)

    /**
     * Appends the given message to the conversation, atomically: the message takes the next
     * position, the conversation is marked as updated and, if it has no title yet, the first user
     * message becomes its title.
     * @throws IllegalArgumentException if the conversation does not exist.
     */
    @Transaction
    open suspend fun addMessage(conversationId: Long, message: ChatMessage, now: Long) {
        val conversation = requireConversation(conversationId)
        insertMessage(message.toEntity(conversationId, position = countMessages(conversationId)))
        val title = if (conversation.title.isBlank() && message.isUser) {
            deriveConversationTitle(message.text)
        } else {
            conversation.title
        }
        updateConversation(conversationId, title, updatedAt = now)
    }

    /**
     * Deletes the message at the given position and every message after it, atomically. Deleting
     * from position 0 also clears the title, so it is derived again. A position past the end does
     * nothing.
     * @throws IllegalArgumentException if the conversation does not exist.
     */
    @Transaction
    open suspend fun deleteMessagesFrom(conversationId: Long, position: Int, now: Long) {
        val conversation = requireConversation(conversationId)
        if (position >= countMessages(conversationId)) return
        deleteMessagesFromRow(conversationId, position)
        val title = if (position == 0) "" else conversation.title
        updateConversation(conversationId, title, updatedAt = now)
    }

    private suspend fun requireConversation(id: Long): ConversationEntity =
        requireNotNull(getConversation(id)) { "Conversation $id does not exist" }
}
