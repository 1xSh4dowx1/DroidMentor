package com.example.droidmentor.container

import android.content.Context
import com.example.core.ChatService
import com.example.core.ConversationRepository
import com.example.core.SettingsRepository
import com.example.droidmentor.DroidMentorApp
import com.example.droidmentor.data.chat.FakeChatService
import com.example.droidmentor.data.conversations.InMemoryConversationRepository
import com.example.droidmentor.data.settings.AndroidKeystoreCipher
import com.example.droidmentor.data.settings.DataStoreSettingsRepository
import com.example.droidmentor.data.settings.settingsDataStore

/**
 * Service locator for the app-wide dependencies.
 *
 * Each feature owner adds its own dependency here (one property per feature):
 *  - A: ChatService (Milestone 2: fake, Milestone 3: Ktor/Gemini client)
 *  - B: ConversationRepository (Milestone 3: in-memory, next: Room)
 *  - C: SettingsRepository (Milestone 3: DataStore + Android Keystore)
 */
interface AppContainer {
    val chatService: ChatService
    val conversationRepository: ConversationRepository
    val settingsRepository: SettingsRepository
}

class DefaultAppContainer(
    private val appContext: Context,
) : AppContainer {
    override val chatService: ChatService = FakeChatService()
    override val conversationRepository: ConversationRepository = InMemoryConversationRepository()
    override val settingsRepository: SettingsRepository = DataStoreSettingsRepository(
        dataStore = appContext.settingsDataStore,
        cipher = AndroidKeystoreCipher(),
    )
}

/** Shortcut to reach the container from any Context, e.g. inside a ViewModel factory. */
val Context.appContainer: AppContainer
    get() = (applicationContext as DroidMentorApp).container
