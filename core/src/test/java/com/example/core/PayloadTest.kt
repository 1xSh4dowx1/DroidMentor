package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadTest {

    @Test
    fun `buildPayload appends the prompt as a user message`() {
        val history = listOf(user("hi"), model("hello"))
        val payload = buildPayload(history, prompt = "how do I use Compose?")
        assertEquals(history + user("how do I use Compose?"), payload)
    }

    @Test
    fun `buildPayload sends the whole history, however long`() {
        val history = (1..100).flatMap { listOf(user("question $it"), model("answer $it")) }
        val payload = buildPayload(history, prompt = "next")
        assertEquals(history.size + 1, payload.size)
        assertEquals(history.first(), payload.first())
        assertEquals(user("next"), payload.last())
    }

    @Test
    fun `buildPayload works with empty history`() {
        val payload = buildPayload(emptyList(), prompt = "first message")
        assertEquals(listOf(user("first message")), payload)
    }

    @Test
    fun `buildPayload joins an unanswered user message with the new prompt`() {
        val history = listOf(user("a"), model("b"), user("c, which got no reply"))
        val payload = buildPayload(history, prompt = "d")
        assertEquals(listOf(user("a"), model("b"), user("c, which got no reply\n\nd")), payload)
    }

    @Test
    fun `buildPayload always alternates user and model`() {
        val history = listOf(user("a"), user("b"), model("c"), model("d"), user("e"))
        val payload = buildPayload(history, prompt = "f")
        assertTrue(payload.zipWithNext().all { (first, second) -> first.isUser != second.isUser })
        assertEquals(user("e\n\nf"), payload.last())
    }

    @Test
    fun `buildPayload rejects blank prompt`() {
        assertThrows(IllegalArgumentException::class.java) {
            buildPayload(emptyList(), prompt = "   ")
        }
    }

    private fun user(text: String) = ChatMessage(text, isUser = true)
    private fun model(text: String) = ChatMessage(text, isUser = false)
}
