package com.example.droidmentor.navigation

import com.example.core.ConversationRepository
import com.example.core.LastChatStore
import java.io.IOException

/**
 * Where the app opens: straight into the conversation the user was in when it was closed, or the
 * Title screen. A remembered conversation that no longer exists is ignored.
 */
suspend fun resolveStartRoute(
    lastChats: LastChatStore,
    conversations: ConversationRepository,
): String =
    try {
        val lastId = lastChats.getLastChatId()
        if (lastId != null && conversations.getConversations().any { it.id == lastId }) {
            Routes.activeChat(lastId)
        } else {
            Routes.TITLE
        }
    } catch (e: IOException) {
        Routes.TITLE
    }
