package com.example.droidmentor.ui.chatHistoryScreen

import com.example.core.Conversation

/** UI state of the Chat History screen. [pendingDelete] is the conversation awaiting confirmation. */
data class ChatHistoryState(
    val conversations: List<Conversation> = emptyList(),
    val isLoading: Boolean = true,
    val pendingDelete: Conversation? = null,
    val error: Boolean = false,
)
