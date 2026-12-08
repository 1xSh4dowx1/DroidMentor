package com.example.droidmentor.data.room

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.core.ChatMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The same contract as InMemoryConversationRepositoryTest (unit tests), checked against a real
 * SQLite database, which only exists on a device: hence an instrumented test.
 */
@RunWith(AndroidJUnit4::class)
class RoomConversationRepositoryTest {

    private lateinit var database: DroidMentorDatabase
    private lateinit var sut: RoomConversationRepository

    private var now = 1_000L

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            DroidMentorDatabase::class.java
        ).build()
        sut = RoomConversationRepository(database.conversationDao(), clock = { now })
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun user(text: String) = ChatMessage(text, isUser = true)
    private fun model(text: String) = ChatMessage(text, isUser = false)

    // Conversations

    @Test
    fun starts_empty() = runTest {
        assertTrue(sut.getConversations().isEmpty())
    }

    @Test
    fun creates_conversations_with_increasing_ids_and_an_empty_title() = runTest {
        val first = sut.createConversation()
        val second = sut.createConversation()
        assertTrue(second > first)
        assertEquals("", sut.getConversations().first { it.id == first }.title)
    }

    @Test
    fun lists_the_most_recently_updated_conversation_first() = runTest {
        val older = sut.createConversation()
        now = 2_000L
        val newer = sut.createConversation()
        assertEquals(listOf(newer, older), sut.getConversations().map { it.id })

        now = 3_000L
        sut.addMessage(older, user("bump"))
        assertEquals(listOf(older, newer), sut.getConversations().map { it.id })
    }

    @Test
    fun deleting_a_conversation_removes_it_and_its_messages() = runTest {
        val keep = sut.createConversation()
        val drop = sut.createConversation()
        sut.addMessage(drop, user("bye"))

        sut.deleteConversation(drop)

        assertEquals(listOf(keep), sut.getConversations().map { it.id })
        assertTrue(sut.getMessages(drop).isEmpty())
    }

    @Test
    fun the_conversations_flow_emits_the_list_again_after_every_change() = runTest {
        val id = sut.createConversation()
        assertEquals(listOf(""), sut.conversations.first().map { it.title })

        sut.addMessage(id, user("hello"))
        assertEquals(listOf("hello"), sut.conversations.first().map { it.title })

        sut.deleteConversation(id)
        assertTrue(sut.conversations.first().isEmpty())
    }

    @Test
    fun deleting_an_unknown_conversation_is_ignored() = runTest {
        sut.deleteConversation(42L)
        assertTrue(sut.getConversations().isEmpty())
    }

    // Messages and title

    @Test
    fun keeps_messages_in_the_order_they_were_added() = runTest {
        val id = sut.createConversation()
        sut.addMessage(id, user("question"))
        sut.addMessage(id, model("answer"))
        assertEquals(listOf(user("question"), model("answer")), sut.getMessages(id))
    }

    @Test
    fun the_first_user_message_becomes_the_title_and_later_ones_do_not_change_it() = runTest {
        val id = sut.createConversation()
        sut.addMessage(id, user("First question"))
        sut.addMessage(id, model("An answer"))
        sut.addMessage(id, user("Second question"))
        assertEquals("First question", sut.getConversations().single().title)
    }

    @Test
    fun a_model_message_does_not_set_the_title() = runTest {
        val id = sut.createConversation()
        sut.addMessage(id, model("Hello, I am your mentor"))
        assertEquals("", sut.getConversations().single().title)
    }

    @Test
    fun adding_a_message_updates_the_timestamp() = runTest {
        val id = sut.createConversation()
        now = 5_000L
        sut.addMessage(id, user("hi"))
        assertEquals(5_000L, sut.getConversations().single().updatedAt)
    }

    @Test
    fun adding_a_message_to_an_unknown_conversation_is_rejected() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { sut.addMessage(conversationId = 99L, message = user("hi")) }
        }
    }

    @Test
    fun setTitle_replaces_the_title_without_changing_the_timestamp() = runTest {
        val id = sut.createConversation()
        sut.addMessage(id, user("What is a ViewModel?"))
        val before = sut.getConversations().single()
        now = 5_000L

        sut.setTitle(id, "ViewModel basics")

        assertEquals(before.copy(title = "ViewModel basics"), sut.getConversations().single())
    }

    @Test
    fun setTitle_on_an_unknown_conversation_is_ignored() = runTest {
        sut.setTitle(42L, "nothing")
        assertTrue(sut.getConversations().isEmpty())
    }

    // Editing a message (deleting from a position on)

    @Test
    fun deleteMessagesFrom_removes_that_message_and_everything_after_it() = runTest {
        val id = sut.createConversation()
        sut.addMessage(id, user("q1"))
        sut.addMessage(id, model("a1"))
        sut.addMessage(id, user("q2"))
        sut.addMessage(id, model("a2"))

        sut.deleteMessagesFrom(id, position = 2)

        assertEquals(listOf(user("q1"), model("a1")), sut.getMessages(id))
    }

    @Test
    fun messages_added_after_deleteMessagesFrom_take_the_freed_positions() = runTest {
        val id = sut.createConversation()
        sut.addMessage(id, user("q1"))
        sut.addMessage(id, model("a1"))
        sut.deleteMessagesFrom(id, position = 0)

        // The positions are unique per conversation: reusing them must not violate the index
        sut.addMessage(id, user("edited q1"))
        sut.addMessage(id, model("new a1"))

        assertEquals(listOf(user("edited q1"), model("new a1")), sut.getMessages(id))
    }

    @Test
    fun deleteMessagesFrom_the_first_position_empties_the_chat_and_derives_a_new_title() = runTest {
        val id = sut.createConversation()
        sut.addMessage(id, user("old question"))
        sut.addMessage(id, model("old answer"))

        sut.deleteMessagesFrom(id, position = 0)
        assertTrue(sut.getMessages(id).isEmpty())
        assertEquals("", sut.getConversations().single().title)

        sut.addMessage(id, user("edited question"))
        assertEquals("edited question", sut.getConversations().single().title)
    }

    @Test
    fun deleteMessagesFrom_past_the_end_changes_nothing() = runTest {
        val id = sut.createConversation()
        sut.addMessage(id, user("q1"))
        now = 9_000L
        sut.deleteMessagesFrom(id, position = 5)
        assertEquals(listOf(user("q1")), sut.getMessages(id))
        assertEquals(1_000L, sut.getConversations().single().updatedAt)
    }

    @Test
    fun deleteMessagesFrom_rejects_a_negative_position() {
        val id = runBlocking { sut.createConversation() }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { sut.deleteMessagesFrom(id, position = -1) }
        }
    }
}
