package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationTest {

    @Test
    fun `short text becomes the title unchanged`() {
        assertEquals("How do I use Room?", deriveConversationTitle("How do I use Room?"))
    }

    @Test
    fun `surrounding whitespace is trimmed and inner whitespace collapsed to one line`() {
        assertEquals("What is a ViewModel?", deriveConversationTitle("  What is\n  a   ViewModel?  \n"))
    }

    @Test
    fun `long text is cut at the maximum length with an ellipsis`() {
        val title = deriveConversationTitle("a".repeat(100), maxLength = 40)
        assertEquals(40, title.length)
        assertTrue(title.endsWith("…"))
    }

    @Test
    fun `text exactly at the maximum length is not cut`() {
        val text = "b".repeat(40)
        assertEquals(text, deriveConversationTitle(text, maxLength = 40))
    }

    @Test
    fun `no space is left before the ellipsis`() {
        // The cut would fall right after the space, leaving "hello …" without trimming.
        assertEquals("hello…", deriveConversationTitle("hello world this is long", maxLength = 7))
    }

    @Test
    fun `blank text gives an empty title`() {
        assertEquals("", deriveConversationTitle("   \n\t"))
    }

    @Test
    fun `the title request carries the first message`() {
        val request = buildTitleRequest("What is a ViewModel?").single()
        assertTrue(request.isUser)
        assertTrue(request.text.endsWith("What is a ViewModel?"))
    }

    @Test
    fun `a clean model title is kept as is`() {
        assertEquals("ViewModel basics", cleanModelTitle("ViewModel basics"))
    }

    @Test
    fun `quotes, markdown and the final period are removed from the model title`() {
        assertEquals("ViewModel basics", cleanModelTitle("**\"ViewModel basics.\"**"))
        assertEquals("Ciclo de vida de uma Activity", cleanModelTitle("Title: Ciclo de vida de uma Activity\n"))
    }

    @Test
    fun `a model title that ignores the length limit is cut to fit two lines`() {
        val title = cleanModelTitle("Entendimento básico de transições de estado entre ecrãs")!!
        assertEquals(30, title.length)
        assertTrue(title.endsWith("…"))
    }

    @Test
    fun `only the first line of the model title is kept`() {
        assertEquals("Room basics", cleanModelTitle("\nRoom basics\nHere is why I chose this title"))
    }

    @Test
    fun `a blank model title is not usable`() {
        assertNull(cleanModelTitle(" \n \"\" "))
    }
}
