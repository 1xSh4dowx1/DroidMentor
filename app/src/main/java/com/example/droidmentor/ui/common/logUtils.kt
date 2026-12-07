package com.example.droidmentor.ui.common

import android.util.Log

/** Logcat tag prefix: filter Logcat with `tag:DroidMentorApp` to see only this app's messages. */
const val APP_TAG = "DroidMentorApp"

fun buildLogTag(className: String) = "$APP_TAG.$className"
fun buildLogMessage(className: String, message: String) = "$APP_TAG.$className: $message"

/** Logs [message] tagged with the caller's class name (never log the API key or message text). */
fun <T : Any> T.log(message: String) {
    this::class.java.simpleName.also {
        Log.v(buildLogTag(it), buildLogMessage(it, message))
    }
}
