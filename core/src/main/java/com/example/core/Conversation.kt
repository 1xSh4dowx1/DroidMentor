package com.example.core

private const val MAX_TITLE_LENGTH = 40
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
