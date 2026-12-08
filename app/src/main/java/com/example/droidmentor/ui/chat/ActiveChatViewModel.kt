package com.example.droidmentor.ui.chat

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _state = MutableStateFlow<ActiveChatState>(ActiveChatState.Idle(emptyList()))

    /** The state of the screen. */
    val state: StateFlow<ActiveChatState> = _state.asStateFlow()

    /** The conversation in the repository; null until a new conversation gets its first message. */
    private var conversationId: Long? = chatId

    /** Whether the user message of the last request was saved, so [retry] does not save it twice. */
    private var userMessageSaved = false

    init {
        // Done here and not in the Activity: the ViewModel survives rotation, so this runs only once
        viewModelScope.launch {
            lastChats.setLastChatId(chatId)
            if (chatId != null) {
                _state.value = try {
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
        if (_state.value is ActiveChatState.Sending) return
        request(_state.value.messages, ChatMessage(trimmed, isUser = true))
    }

    /**
     * Sends the unanswered message again after an error. It is usually already saved (it is saved
     * before calling the model), in which case it is not saved again.
     */
    fun retry() {
        val current = _state.value as? ActiveChatState.Error ?: return
        val userMessage = current.messages.lastOrNull()?.takeIf { it.isUser } ?: return
        request(current.messages.dropLast(1), userMessage, saveUserMessage = !userMessageSaved)
    }

    /**
     * Rewrites the conversation from the user message at [position]: that message and everything
     * after it are replaced by [newText] and the model's new reply.
     */
    fun edit(position: Int, newText: String) {
        val trimmed = newText.trim()
        val messages = _state.value.messages
        if (trimmed.isEmpty() || _state.value is ActiveChatState.Sending) return
        if (messages.getOrNull(position)?.isUser != true) return
        request(messages.take(position), ChatMessage(trimmed, isUser = true), deleteFrom = position)
    }

    /**
     * Sends [userMessage] after [previousMessages] and waits for the reply.
     * @param saveUserMessage false when the message is already saved (see [retry]).
     * @param deleteFrom the position from which the saved messages are deleted first (see [edit]).
     */
    private fun request(
        previousMessages: List<ChatMessage>,
        userMessage: ChatMessage,
        saveUserMessage: Boolean = true,
        deleteFrom: Int? = null,
    ) {
        val messagesWithUser = previousMessages + userMessage
        _state.value = ActiveChatState.Sending(messagesWithUser)

        // Inside launch, `this` is the coroutine, so log() is called on the ViewModel explicitly
        // (otherwise the Logcat tag would be StandaloneCoroutine)
        viewModelScope.launch {
            try {
                val id = conversationId ?: conversations.createConversation().also {
                    conversationId = it
                    lastChats.setLastChatId(it)
                }
                if (deleteFrom != null) conversations.deleteMessagesFrom(id, deleteFrom)
                if (saveUserMessage) {
                    userMessageSaved = false
                    conversations.addMessage(id, userMessage)
                    userMessageSaved = true
                }
                val payload = buildPayload(previousMessages, userMessage.text)
                this@ActiveChatViewModel.log("Transitioning to Sending (${payload.size} messages in the payload)")
                val reply = service.send(payload)
                conversations.addMessage(id, reply)
                this@ActiveChatViewModel.log("Transitioning to Idle (reply received)")
                _state.value = ActiveChatState.Idle(messagesWithUser + reply)
                if (previousMessages.isEmpty()) summarizeTitle(id, userMessage.text)
            } catch (t: Throwable) {
                this@ActiveChatViewModel.log("Transitioning to Error ($t, caused by ${t.cause})")
                _state.value = ActiveChatState.Error(messages = messagesWithUser, error = t)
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
        val current = _state.value
        if (current is ActiveChatState.Error) {
            _state.value = ActiveChatState.Idle(current.messages)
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
