package com.example.core

import org.junit.Assert.assertEquals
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
}
