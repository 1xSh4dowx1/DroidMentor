package com.example.droidmentor.preferences

import android.content.Context
import com.example.core.ChatService
import com.example.core.ConnectivityChatService
import com.example.core.ConnectivityChecker
import com.example.core.ConversationRepository
import com.example.core.LastChatStore
import com.example.core.SettingsRepository
import com.example.droidmentor.DroidMentorApp
import com.example.droidmentor.R
import com.example.droidmentor.data.repository.InMemoryConversationRepository
import com.example.droidmentor.data.services.chat.GeminiChatService
import com.example.droidmentor.data.services.chat.createGeminiHttpClient
import com.example.droidmentor.networking.AndroidConnectivityChecker
import io.ktor.client.engine.okhttp.OkHttp

/**
 * Service locator for the app-wide dependencies.
 *
 * Each feature owner adds its own dependency here (one property per feature):
 *  - A: ChatService (Ktor client for Gemini; the fake is in data/services/chat/fakes)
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

    // Declared before chatService, which reads the API key from it (properties start in order)
    override val settingsRepository: SettingsRepository = DataStoreSettingsRepository(
        dataStore = appContext.settingsDataStore,
        cipher = AndroidKeystoreCipher(),
    )

    // The ConnectivityChatService wrapper checks the network before every request to Gemini.
    override val chatService: ChatService = ConnectivityChatService(
        delegate = GeminiChatService(createGeminiHttpClient(OkHttp.create()), settingsRepository),
        connectivity = connectivityChecker,
        offlineMessage = { appContext.getString(R.string.error_offline) },
    )
    override val conversationRepository: ConversationRepository = InMemoryConversationRepository()
    override val lastChatStore: LastChatStore = DataStoreLastChatStore(appContext.settingsDataStore)
}

/** Shortcut to reach the container from any Context, e.g. inside a ViewModel factory. */
val Context.appContainer: AppContainer
    get() = (applicationContext as DroidMentorApp).container
