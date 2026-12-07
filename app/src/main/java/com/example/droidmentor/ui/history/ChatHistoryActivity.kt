package com.example.droidmentor.ui.history

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.droidmentor.ui.common.BaseActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.droidmentor.preferences.appContainer
import com.example.droidmentor.ui.chat.ActiveChatActivity
import com.example.droidmentor.ui.theme.DroidMentorTheme

/**
 * Activity responsible for displaying the list of saved conversations.
 */
class ChatHistoryActivity : BaseActivity() {

    private val viewModel by viewModels<ChatHistoryViewModel> {
        ChatHistoryViewModel.Factory(appContainer.conversationRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidMentorTheme {
                ChatHistoryScreen(
                    viewModel = viewModel,
                    onBack = { finish() },
                    onNewChat = { ActiveChatActivity.navigate(this) },
                    onOpenChat = { chatId -> ActiveChatActivity.navigate(this, chatId) },
                )
            }
        }
    }

    companion object {
        fun intent(from: Context) = Intent(from, ChatHistoryActivity::class.java)

        fun navigate(from: Context) {
            from.startActivity(intent(from))
        }
    }
}
