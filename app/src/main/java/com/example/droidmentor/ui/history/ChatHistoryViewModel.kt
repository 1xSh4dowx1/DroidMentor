package com.example.droidmentor.ui.history

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.Conversation
import com.example.core.ConversationRepository
import com.example.droidmentor.ui.common.BaseViewModel
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Holds the conversation list. The screen calls [refresh] every time it comes to the foreground,
 * so conversations created or changed in Active Chat show up when the user goes back.
 */
class ChatHistoryViewModel(
    private val repository: ConversationRepository,
) : BaseViewModel() {

    var state by mutableStateOf(ChatHistoryState())
        private set

    fun refresh() {
        viewModelScope.launch {
            state = try {
                state.copy(conversations = repository.getConversations(), isLoading = false, error = false)
            } catch (e: IOException) {
                state.copy(isLoading = false, error = true)
            }
        }
    }

    fun requestDelete(conversation: Conversation) {
        state = state.copy(pendingDelete = conversation)
    }

    fun cancelDelete() {
        state = state.copy(pendingDelete = null)
    }

    fun confirmDelete() {
        val target = state.pendingDelete ?: return
        viewModelScope.launch {
            state = try {
                repository.deleteConversation(target.id)
                state.copy(
                    conversations = state.conversations.filterNot { it.id == target.id },
                    pendingDelete = null,
                    error = false,
                )
            } catch (e: IOException) {
                state.copy(pendingDelete = null, error = true)
            }
        }
    }

    class Factory(private val repository: ConversationRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ChatHistoryViewModel(repository) as T
    }
}
