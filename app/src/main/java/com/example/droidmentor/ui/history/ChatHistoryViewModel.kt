package com.example.droidmentor.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.Conversation
import com.example.core.ConversationRepository
import com.example.droidmentor.ui.common.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Holds the conversation list. It is computed from the observable list of conversations, so the
 * screen stays up to date with changes made elsewhere (e.g. a conversation created or renamed in
 * Active Chat, or one deleted here).
 */
class ChatHistoryViewModel(
    private val repository: ConversationRepository,
) : BaseViewModel() {

    private val _state = MutableStateFlow(ChatHistoryState())

    /** The state of the screen. */
    val state: StateFlow<ChatHistoryState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.conversations.collect { conversations ->
                    _state.update { it.copy(conversations = conversations, isLoading = false) }
                }
            } catch (e: IOException) {
                _state.update { it.copy(isLoading = false, error = true) }
            }
        }
    }

    fun requestDelete(conversation: Conversation) {
        _state.update { it.copy(pendingDelete = conversation) }
    }

    fun cancelDelete() {
        _state.update { it.copy(pendingDelete = null) }
    }

    /** Deletes the conversation awaiting confirmation; the list is updated by the observation. */
    fun confirmDelete() {
        val target = _state.value.pendingDelete ?: return
        _state.update { it.copy(pendingDelete = null) }
        viewModelScope.launch {
            try {
                repository.deleteConversation(target.id)
            } catch (e: IOException) {
                _state.update { it.copy(error = true) }
            }
        }
    }

    class Factory(private val repository: ConversationRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ChatHistoryViewModel(repository) as T
    }
}
