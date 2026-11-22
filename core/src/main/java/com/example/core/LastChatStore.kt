package com.example.core

/**
 * Remembers which conversation the user was in when the app was closed, so it can be reopened.
 * The id is set when a conversation is opened and cleared when the user leaves it.
 * Saving is best effort: a failure to write is ignored, because it only costs a convenience.
 */
interface LastChatStore {
    /** The conversation the user was in, or null if they had left it (or never opened one). */
    suspend fun getLastChatId(): Long?

    /** Remembers [id], or forgets it when null. */
    suspend fun setLastChatId(id: Long?)
}
