package com.example.droidmentor.container

import android.content.Context
import com.example.core.ChatService
import com.example.core.ConnectivityChatService
import com.example.core.ConnectivityChecker
import com.example.core.ConversationRepository
import com.example.core.LastChatStore
import com.example.core.SettingsRepository
import com.example.droidmentor.DroidMentorApp
import com.example.droidmentor.R
import com.example.droidmentor.data.chat.FakeChatService
import com.example.droidmentor.data.connectivity.AndroidConnectivityChecker
import com.example.droidmentor.data.conversations.DataStoreLastChatStore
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
    val lastChatStore: LastChatStore
    val connectivityChecker: ConnectivityChecker
    val settingsRepository: SettingsRepository
}

class DefaultAppContainer(
    private val appContext: Context,
) : AppContainer {
    override val connectivityChecker: ConnectivityChecker = AndroidConnectivityChecker(appContext)

    // Keep the ConnectivityChatService wrapper when the Fake is replaced by the real Gemini client:
    // it is what checks the network before every request.
    override val chatService: ChatService = ConnectivityChatService(
        delegate = FakeChatService(),
        connectivity = connectivityChecker,
        offlineMessage = { appContext.getString(R.string.error_offline) },
    )
    override val conversationRepository: ConversationRepository = InMemoryConversationRepository()
    override val lastChatStore: LastChatStore = DataStoreLastChatStore(appContext.settingsDataStore)
    override val settingsRepository: SettingsRepository = DataStoreSettingsRepository(
        dataStore = appContext.settingsDataStore,
        cipher = AndroidKeystoreCipher(),
    )
}

/** Shortcut to reach the container from any Context, e.g. inside a ViewModel factory. */
val Context.appContainer: AppContainer
    get() = (applicationContext as DroidMentorApp).container
