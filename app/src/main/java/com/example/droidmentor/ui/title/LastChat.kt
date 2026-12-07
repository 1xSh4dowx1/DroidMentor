package com.example.droidmentor.ui.title

import com.example.core.ConversationRepository
import com.example.core.LastChatStore
import java.io.IOException

/**
 * The conversation to reopen when the app starts: the one the user was in when it was closed.
 * Null when they had left it, when it no longer exists, or when the conversations cannot be read.
 */
suspend fun resolveLastChat(
    lastChats: LastChatStore,
    conversations: ConversationRepository,
): Long? =
    try {
        lastChats.getLastChatId()?.takeIf { id -> conversations.getConversations().any { it.id == id } }
    } catch (e: IOException) {
        null
    }
