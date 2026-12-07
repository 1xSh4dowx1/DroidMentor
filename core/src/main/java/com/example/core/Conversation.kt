package com.example.core

private const val MAX_TITLE_LENGTH = 40

/** The model's titles are kept within two lines of Chat History, even when it ignores the limit it is asked for. */
private const val MAX_MODEL_TITLE_LENGTH = 30
private const val ELLIPSIS = '…'

/**
 * A saved conversation as shown in Chat History. [title] is empty until the first user message
 * is stored (the UI shows a "New conversation" label for an empty title). [updatedAt] is epoch
 * milliseconds of the last change.
 */
data class Conversation(
    val id: Long,
    val title: String,
    val updatedAt: Long,
)

/**
 * Builds a conversation title from the first user message: whitespace is collapsed and long
 * text is cut at [maxLength] with an ellipsis. Returns an empty string for blank input.
 */
fun deriveConversationTitle(firstMessage: String, maxLength: Int = MAX_TITLE_LENGTH): String {
    val singleLine = firstMessage.trim().replace(Regex("\\s+"), " ")
    return if (singleLine.length <= maxLength) {
        singleLine
    } else {
        singleLine.take(maxLength - 1).trimEnd() + ELLIPSIS
    }
}

/** The request that asks the model for a short title summarizing the [firstMessage] of a conversation. */
fun buildTitleRequest(firstMessage: String): List<ChatMessage> = listOf(
    ChatMessage(
        "Write a short title, at most 4 words and $MAX_MODEL_TITLE_LENGTH characters, for a " +
            "conversation that starts with the question below. Use the same language as the " +
            "question; when it is Portuguese, use European Portuguese (Portugal), never Brazilian " +
            "Portuguese. Reply with the title only, without quotes or a final period.\n\n" +
            "Question: $firstMessage",
        isUser = true,
    )
)

/**
 * Cleans the title the model answered to [buildTitleRequest]: keeps the first line, drops the
 * quotes, markdown and final period models sometimes add anyway, and cuts it at
 * [MAX_MODEL_TITLE_LENGTH] like [deriveConversationTitle] does. Returns null when nothing usable is left.
 */
fun cleanModelTitle(reply: String): String? {
    val firstLine = reply.lineSequence().firstOrNull { it.isNotBlank() } ?: return null
    val cleaned = firstLine.trim().removePrefix("Title:").trim(' ', '"', '\'', '*', '#', '`', '“', '”', '.')
    return deriveConversationTitle(cleaned, MAX_MODEL_TITLE_LENGTH).ifEmpty { null }
}
