package com.example.core

/**
 * Builds the messages sent to the model: the whole [history] followed by the new user [prompt].
 *
 * The API is stateless, so every request carries the entire conversation. Gemini expects the
 * turns to alternate between user and model, so consecutive messages from the same side are
 * joined into one. That happens, for example, when a request failed: the user message that got
 * no reply is followed by the next prompt.
 */
fun buildPayload(history: List<ChatMessage>, prompt: String): List<ChatMessage> {
    require(prompt.isNotBlank()) { "prompt must not be blank" }
    return (history + ChatMessage(prompt, isUser = true)).fold(emptyList()) { payload, message ->
        val last = payload.lastOrNull()
        if (last != null && last.isUser == message.isUser) {
            payload.dropLast(1) + ChatMessage("${last.text}\n\n${message.text}", message.isUser)
        } else {
            payload + message
        }
    }
}
