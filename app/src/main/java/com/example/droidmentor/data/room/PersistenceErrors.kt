package com.example.droidmentor.data.room

import android.database.sqlite.SQLiteException
import java.io.IOException

// The translation of the errors of the Room repository, as required by the contract of
// ConversationRepository: storage failures are reported as IOExceptions, so the screens show an
// error instead of crashing. Other errors (e.g. an IllegalArgumentException for an unknown
// conversation, which the contract also defines) are propagated as they are.

/**
 * Translates the given error into an [IOException] if it is a database error. Errors that are not
 * related to persistence are returned as is, so that they are rethrown.
 */
internal fun translate(error: Throwable, errorMessage: String): Throwable = when (error) {
    is SQLiteException -> IOException(errorMessage, error)
    else -> error
}

/**
 * Executes the given block, translating its database errors into [IOException]s (see [translate]).
 */
internal suspend fun <T> translatingErrors(errorMessage: String, block: suspend () -> T): T =
    try {
        block()
    } catch (e: Exception) {
        throw translate(e, errorMessage)
    }
