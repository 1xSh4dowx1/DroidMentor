package com.example.core

/** Tells whether the device currently has an internet connection. */
fun interface ConnectivityChecker {
    fun isOnline(): Boolean
}
