package com.example.core

import kotlinx.coroutines.flow.Flow

/**
 * Contract between the chat features and wherever conversations are stored.
 * Implemented with Room in the app, and in memory for the unit tests.
 *
 * Messages of a conversation are ordered; the position of a message is its index in that order,
 * which is what the "edit a message" feature uses to drop everything after it.
 *
 * Storage failures must be reported as [java.io.IOException] (a Room implementation wraps
 * SQLite errors), so the UI can show an error instead of crashing.
 */
interface ConversationRepository {
    /** All conversations, most recently updated first. */
    suspend fun getConversations(): List<Conversation>

    /**
     * The conversations, most recently updated first, emitted again every time they change (so
     * Chat History stays up to date with changes made in Active Chat). Storage failures end the
     * flow with an [java.io.IOException].
     */
    val conversations: Flow<List<Conversation>>

    /** Creates an empty conversation and returns its id. */
    suspend fun createConversation(): Long

    /** Deletes a conversation and all of its messages. Unknown ids are ignored. */
    suspend fun deleteConversation(id: Long)

    /** The messages of a conversation in order; empty if the conversation does not exist. */
    suspend fun getMessages(conversationId: Long): List<ChatMessage>

    /**
     * Appends [message] to the conversation and marks it as updated. The first user message also
     * becomes the title (see [deriveConversationTitle]).
     * Throws [IllegalArgumentException] if the conversation does not exist.
     */
    suspend fun addMessage(conversationId: Long, message: ChatMessage)

    /**
     * Replaces the title of a conversation (used for the short title summarized by the model).
     * Does not count as an update, so the conversation keeps its place in the list. Unknown ids are ignored.
     */
    suspend fun setTitle(conversationId: Long, title: String)

    /**
     * Deletes the message at [position] and every message after it (used when the user edits a
     * message: the new exchange is then added with [addMessage]). Deleting from position 0 also clears
     * the title so it is derived again. A [position] past the end does nothing.
     * Throws [IllegalArgumentException] if the conversation does not exist or [position] is negative.
     */
    suspend fun deleteMessagesFrom(conversationId: Long, position: Int)
}
