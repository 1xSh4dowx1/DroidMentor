package com.example.droidmentor.ui.chat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.droidmentor.ui.common.BaseActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.droidmentor.preferences.appContainer
import com.example.droidmentor.ui.theme.DroidMentorTheme
import kotlinx.coroutines.launch

/**
 * Activity responsible for displaying a conversation with the mentor.
 */
class ActiveChatActivity : BaseActivity() {

    private val container by lazy { appContainer }

    private val viewModel by viewModels<ActiveChatViewModel> {
        ActiveChatViewModel.Factory(container.chatService)
    }

    /** The conversation to display, or null for a new one. */
    private val chatId: Long? by lazy {
        if (intent.hasExtra(EXTRA_CHAT_ID)) intent.getLongExtra(EXTRA_CHAT_ID, 0) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Remember which conversation is open, so the app can reopen it after being closed.
        // (A new conversation has no id yet: the chat code saves it once it creates it.)
        lifecycleScope.launch { container.lastChatStore.setLastChatId(chatId) }
        setContent {
            DroidMentorTheme {
                // Leaving the conversation, with the back arrow or the system back, forgets it
                BackHandler(onBack = ::leaveChat)
                ActiveChatScreen(viewModel = viewModel, onBack = ::leaveChat)
            }
        }
    }

    private fun leaveChat() {
        lifecycleScope.launch {
            container.lastChatStore.setLastChatId(null)
            finish()
        }
    }

    companion object {
        private const val EXTRA_CHAT_ID = "chatId"

        /** The intent to open the conversation [chatId], or a new one when it is null. */
        fun intent(from: Context, chatId: Long? = null) =
            Intent(from, ActiveChatActivity::class.java).apply {
                if (chatId != null) putExtra(EXTRA_CHAT_ID, chatId)
            }

        fun navigate(from: Context, chatId: Long? = null) {
            from.startActivity(intent(from, chatId))
        }
    }
}
