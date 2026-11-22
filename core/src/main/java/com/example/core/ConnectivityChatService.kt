package com.example.core

import java.io.IOException

/** Thrown instead of calling the model when the device is offline. The message is shown to the user. */
class OfflineException(message: String) : IOException(message)

/**
 * Wraps another [ChatService] and checks the connection before every request, so the app tells
 * the user that new messages are unavailable instead of waiting for a network timeout.
 * [offlineMessage] is a function (not a String) so it follows the language the user has now.
 */
class ConnectivityChatService(
    private val delegate: ChatService,
    private val connectivity: ConnectivityChecker,
    private val offlineMessage: () -> String,
) : ChatService {

    override suspend fun send(contents: List<ChatMessage>): ChatMessage {
        if (!connectivity.isOnline()) throw OfflineException(offlineMessage())
        return delegate.send(contents)
    }
}
