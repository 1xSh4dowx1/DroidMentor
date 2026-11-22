package com.example.droidmentor.data.connectivity

import com.example.core.ChatMessage
import com.example.core.ChatService
import com.example.core.ConnectivityChatService
import com.example.core.OfflineException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ConnectivityChatServiceTest {

    private class RecordingService : ChatService {
        var calls = 0
        override suspend fun send(contents: List<ChatMessage>): ChatMessage {
            calls++
            return ChatMessage("reply", isUser = false)
        }
    }

    private val prompt = listOf(ChatMessage("hello", isUser = true))

    @Test
    fun `online requests go through to the real service`() = runBlocking {
        val delegate = RecordingService()
        val service = ConnectivityChatService(delegate, { true }) { "offline" }

        assertEquals(ChatMessage("reply", isUser = false), service.send(prompt))
        assertEquals(1, delegate.calls)
    }

    @Test
    fun `offline requests fail with the offline message and never reach the real service`() {
        val delegate = RecordingService()
        val service = ConnectivityChatService(delegate, { false }) { "No internet" }

        val error = assertThrowsOffline { runBlocking { service.send(prompt) } }

        assertEquals("No internet", error.message)
        assertEquals(0, delegate.calls)
    }

    @Test
    fun `the connection is checked again on every request`() = runBlocking {
        var online = true
        val delegate = RecordingService()
        val service = ConnectivityChatService(delegate, { online }) { "offline" }

        service.send(prompt)
        online = false
        val failed = try {
            service.send(prompt)
            false
        } catch (e: OfflineException) {
            true
        }
        online = true
        service.send(prompt)

        assertEquals(true, failed)
        assertEquals(2, delegate.calls)
    }

    @Test
    fun `the offline message is read when the error happens`() {
        var message = "first"
        val service = ConnectivityChatService(RecordingService(), { false }) { message }
        message = "second"

        val error = assertThrowsOffline { runBlocking { service.send(prompt) } }

        assertEquals("second", error.message)
    }

    private fun assertThrowsOffline(block: () -> Unit): OfflineException =
        assertThrows(OfflineException::class.java) { block() }
}
