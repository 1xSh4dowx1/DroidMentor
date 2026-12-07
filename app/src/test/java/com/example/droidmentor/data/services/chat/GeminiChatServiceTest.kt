package com.example.droidmentor.data.services.chat

import com.example.core.ChatMessage
import com.example.core.NoConnectivityException
import com.example.core.RateLimitExceededException
import com.example.core.ServiceUnavailableException
import com.example.core.UnauthenticatedException
import com.example.core.UnexpectedServiceException
import com.example.droidmentor.preferences.InMemorySettingsRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GeminiChatServiceTest {

    private val conversation = listOf(
        ChatMessage("What is a ViewModel?", isUser = true),
        ChatMessage("It keeps UI state across configuration changes.", isUser = false),
        ChatMessage("And StateFlow?", isUser = true),
    )

    private val okReply = """
        {"candidates": [{"content": {"role": "model", "parts": [{"text": "A hot "}, {"text": "flow."}]},
                         "finishReason": "STOP"}],
         "usageMetadata": {"totalTokenCount": 42}}
    """

    /** The requests that reached the (fake) network. */
    private val requests = mutableListOf<HttpRequestData>()

    /** A service whose requests are all answered by [reply], with the API key [apiKey]. */
    private fun newSut(
        apiKey: String? = "test-key",
        reply: MockRequestHandleScope.() -> HttpResponseData = { json(okReply) },
    ): GeminiChatService {
        val engine = MockEngine { request ->
            requests += request
            reply()
        }
        return GeminiChatService(createGeminiHttpClient(engine), InMemorySettingsRepository(apiKey))
    }

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))

    @Test
    fun `returns the text of the first candidate as a model message`() = runBlocking {
        val reply = newSut().send(conversation)

        assertEquals(ChatMessage("A hot flow.", isUser = false), reply)
    }

    @Test
    fun `sends the key in a header and the whole conversation with the persona`() = runBlocking {
        newSut().send(conversation)

        val request = requests.single()
        assertEquals(GEMINI_URL, request.url.toString())
        assertEquals("test-key", request.headers["x-goog-api-key"])
        val sent = geminiJson.decodeFromString<GenerateContentRequest>(request.body.toByteArray().decodeToString())
        assertEquals(MENTOR_PERSONA, sent.systemInstruction.parts.single().text)
        assertEquals(listOf("user", "model", "user"), sent.contents.map { it.role })
        assertEquals(conversation.map { it.text }, sent.contents.map { it.parts.single().text })
    }

    @Test
    fun `the persona goes in system_instruction, outside the conversation`() = runBlocking {
        newSut().send(conversation)

        val body = requests.single().body.toByteArray().decodeToString()
        assertTrue(body.startsWith("""{"system_instruction":{"parts":[{"text":"""))
    }

    @Test
    fun `without an API key nothing is sent`() {
        val sut = newSut(apiKey = null)

        assertThrows(UnauthenticatedException::class.java) { runBlocking { sut.send(conversation) } }
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `an invalid key is an authentication error`() {
        val sut = newSut {
            json("""{"error": {"code": 400, "status": "INVALID_ARGUMENT",
                     "details": [{"reason": "API_KEY_INVALID"}]}}""", HttpStatusCode.BadRequest)
        }

        assertThrows(UnauthenticatedException::class.java) { runBlocking { sut.send(conversation) } }
    }

    @Test
    fun `any other 400 is unexpected`() {
        val sut = newSut { json("""{"error": {"code": 400}}""", HttpStatusCode.BadRequest) }

        assertThrows(UnexpectedServiceException::class.java) { runBlocking { sut.send(conversation) } }
    }

    @Test
    fun `429 is a rate limit error`() {
        val sut = newSut { json("{}", HttpStatusCode.TooManyRequests) }

        assertThrows(RateLimitExceededException::class.java) { runBlocking { sut.send(conversation) } }
    }

    @Test
    fun `5xx means the service is unavailable`() {
        for (status in listOf(HttpStatusCode.InternalServerError, HttpStatusCode.ServiceUnavailable)) {
            val sut = newSut { json("{}", status) }

            assertThrows(ServiceUnavailableException::class.java) { runBlocking { sut.send(conversation) } }
        }
    }

    @Test
    fun `a network failure is a connectivity error`() {
        val sut = newSut { throw IOException("connection reset") }

        assertThrows(NoConnectivityException::class.java) { runBlocking { sut.send(conversation) } }
    }

    @Test
    fun `a response without text is unexpected`() {
        val sut = newSut { json("""{"promptFeedback": {"blockReason": "SAFETY"}}""") }

        assertThrows(UnexpectedServiceException::class.java) { runBlocking { sut.send(conversation) } }
    }

    @Test
    fun `a body that is not JSON is unexpected`() {
        val sut = newSut { json("<html>oops</html>") }

        assertThrows(UnexpectedServiceException::class.java) { runBlocking { sut.send(conversation) } }
    }
}
