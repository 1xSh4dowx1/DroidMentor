package com.example.droidmentor.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun dataStoreFile() = File(temporaryFolder.root, "settings.preferences_pb")

    private fun repository(cipher: KeyCipher = ReversingCipher()) =
        DataStoreSettingsRepository(
            dataStore = PreferenceDataStoreFactory.create(scope = scope) { dataStoreFile() },
            cipher = cipher,
        )

    @Test
    fun `starts without a key`() = runBlocking {
        assertNull(repository().getApiKey())
    }

    @Test
    fun `returns the key that was saved`() = runBlocking {
        val repository = repository()
        repository.saveApiKey("AIzaSyExample123")
        assertEquals("AIzaSyExample123", repository.getApiKey())
    }

    @Test
    fun `saving normalizes the key`() = runBlocking {
        val repository = repository()
        repository.saveApiKey("  AIzaSyExample123\n")
        assertEquals("AIzaSyExample123", repository.getApiKey())
    }

    @Test
    fun `the key is not written to disk in plain text`() = runBlocking {
        val repository = repository()
        repository.saveApiKey("AIzaSyExample123")
        val fileContent = dataStoreFile().readText(Charsets.ISO_8859_1)
        assertFalse(fileContent.contains("AIzaSyExample123"))
    }

    @Test
    fun `a token that cannot be decrypted reads as no key`() = runBlocking {
        val cipher = ReversingCipher()
        val repository = repository(cipher)
        repository.saveApiKey("AIzaSyExample123")
        cipher.canDecrypt = false
        assertNull(repository.getApiKey())
    }

    @Test
    fun `a failing keystore is reported as IOException and nothing is saved`() = runBlocking {
        val repository = repository(FailingCipher())
        assertThrows(IOException::class.java) {
            runBlocking { repository.saveApiKey("AIzaSyExample123") }
        }
        assertNull(repository.getApiKey())
    }

    @Test
    fun `saving a blank key is rejected and keeps the previous key`() = runBlocking {
        val repository = repository()
        repository.saveApiKey("keep-me")
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.saveApiKey("   ") }
        }
        assertEquals("keep-me", repository.getApiKey())
    }

    @Test
    fun `clear forgets the key`() = runBlocking {
        val repository = repository()
        repository.saveApiKey("some-key")
        repository.clearApiKey()
        assertNull(repository.getApiKey())
    }

    /** Reversible stand-in for the Keystore, so these tests run on the plain JVM. */
    private class ReversingCipher : KeyCipher {
        var canDecrypt = true
        override fun encrypt(plain: String) = plain.reversed()
        override fun decrypt(token: String) = if (canDecrypt) token.reversed() else null
    }

    private class FailingCipher : KeyCipher {
        override fun encrypt(plain: String): String = throw IOException("keystore unavailable")
        override fun decrypt(token: String): String? = null
    }
}
