package com.example.droidmentor.ui.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.ChatMessage
import com.example.core.ChatService
import com.example.core.ConversationRepository
import com.example.core.LastChatStore
import com.example.core.buildPayload
import com.example.core.buildTitleRequest
import com.example.core.cleanModelTitle
import com.example.droidmentor.ui.common.BaseViewModel
import com.example.droidmentor.ui.common.log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Holds one conversation: [chatId] is the conversation to open, or null for a new one, which is
 * only created in the repository when the first message is sent (so empty chats are never saved).
 *
 * The user message is saved before the model is called, so it is not lost if the request fails.
 * A message that got no reply stays in the conversation, and [buildPayload] joins it with the next
 * prompt. After the first reply, the model is also asked for a short title for Chat History.
 */
class ActiveChatViewModel(
    private val service: ChatService,
    private val conversations: ConversationRepository,
    private val lastChats: LastChatStore,
    chatId: Long?,
) : BaseViewModel() {

    var state by mutableStateOf<ActiveChatState>(ActiveChatState.Idle(emptyList()))
        private set

    /** The conversation in the repository; null until a new conversation gets its first message. */
    private var conversationId: Long? = chatId

    private var inFlight: Job? = null

    init {
        // Done here and not in the Activity: the ViewModel survives rotation, so this runs only once
        viewModelScope.launch {
            lastChats.setLastChatId(chatId)
            if (chatId != null) {
                state = try {
                    ActiveChatState.Idle(conversations.getMessages(chatId))
                } catch (e: IOException) {
                    ActiveChatState.Error(messages = emptyList(), error = e)
                }
            }
        }
    }

    fun send(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        if (state is ActiveChatState.Sending) return

        val previousMessages = state.messages
        val userMessage = ChatMessage(trimmed, isUser = true)
        val messagesWithUser = previousMessages + userMessage
        state = ActiveChatState.Sending(messagesWithUser)

        // Inside launch, `this` is the coroutine, so log() is called on the ViewModel explicitly
        // (otherwise the Logcat tag would be StandaloneCoroutine)
        inFlight = viewModelScope.launch {
            try {
                val id = conversationId ?: conversations.createConversation().also {
                    conversationId = it
                    lastChats.setLastChatId(it)
                }
                conversations.addMessage(id, userMessage)
                val payload = buildPayload(previousMessages, trimmed)
                this@ActiveChatViewModel.log("Transitioning to Sending (${payload.size} messages in the payload)")
                val reply = service.send(payload)
                conversations.addMessage(id, reply)
                this@ActiveChatViewModel.log("Transitioning to Idle (reply received)")
                state = ActiveChatState.Idle(messagesWithUser + reply)
                if (previousMessages.isEmpty()) summarizeTitle(id, trimmed)
            } catch (t: Throwable) {
                this@ActiveChatViewModel.log("Transitioning to Error ($t, caused by ${t.cause})")
                state = ActiveChatState.Error(messages = messagesWithUser, error = t)
            }
        }
    }

    /**
     * Asks the model for a short title for the history. Best effort: if it fails, the conversation
     * keeps the title the repository derived from [firstMessage], and the chat shows no error.
     */
    private suspend fun summarizeTitle(conversationId: Long, firstMessage: String) {
        try {
            val title = cleanModelTitle(service.send(buildTitleRequest(firstMessage)).text) ?: return
            conversations.setTitle(conversationId, title)
            log("Conversation title summarized")
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            log("Could not summarize the title ($e), keeping the first message as title")
        }
    }

    fun dismissError() {
        val current = state
        if (current is ActiveChatState.Error) {
            state = ActiveChatState.Idle(current.messages)
        }
    }

    class Factory(
        private val service: ChatService,
        private val conversations: ConversationRepository,
        private val lastChats: LastChatStore,
        private val chatId: Long?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ActiveChatViewModel(service, conversations, lastChats, chatId) as T
    }
}
