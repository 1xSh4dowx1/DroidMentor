package com.example.droidmentor.ui.title

import android.os.Bundle
import com.example.droidmentor.ui.common.BaseActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.droidmentor.preferences.appContainer
import com.example.droidmentor.ui.about.AboutActivity
import com.example.droidmentor.ui.chat.ActiveChatActivity
import com.example.droidmentor.ui.history.ChatHistoryActivity
import com.example.droidmentor.ui.settings.SettingsActivity
import com.example.droidmentor.ui.theme.DroidMentorTheme
import kotlinx.coroutines.launch

/**
 * The app's entry point (see the manifest): displays the main menu.
 */
class TitleActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only when the app starts, not when the activity is recreated (e.g. after a rotation)
        if (savedInstanceState == null)
            reopenLastChat()
        setContent {
            DroidMentorTheme {
                TitleScreen(
                    onChatHistory = { ChatHistoryActivity.navigate(this) },
                    onSettings = { SettingsActivity.navigate(this) },
                    onAbout = { AboutActivity.navigate(this) },
                )
            }
        }
    }

    /**
     * If the user was in a conversation when the app was closed, opens it again, with Chat
     * History below it, so that "back" follows Figure 1: Active Chat -> Chat History -> Title.
     */
    private fun reopenLastChat() {
        val container = appContainer
        lifecycleScope.launch {
            val chatId = resolveLastChat(container.lastChatStore, container.conversationRepository)
                ?: return@launch
            startActivities(
                arrayOf(
                    ChatHistoryActivity.intent(this@TitleActivity),
                    ActiveChatActivity.intent(this@TitleActivity, chatId),
                )
            )
        }
    }
}
