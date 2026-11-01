package com.example.droidmentor.data.settings

import java.io.IOException

/**
 * Turns the API key into an opaque text token that is safe to write to disk, and back.
 * Kept as an interface so [DataStoreSettingsRepository] can be tested on the JVM without the
 * Android Keystore.
 */
interface KeyCipher {
    /** Encrypts [plain]; throws [IOException] if the key store cannot do it. */
    fun encrypt(plain: String): String

    /** Decrypts a token made by [encrypt]; null when it cannot be read (corrupted, key lost). */
    fun decrypt(token: String): String?
}
