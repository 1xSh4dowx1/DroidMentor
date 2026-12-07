package com.example.droidmentor.data.services.chat

import com.example.core.ChatMessage
import com.example.core.ChatService
import com.example.core.ChatServiceException
import com.example.core.NoConnectivityException
import com.example.core.RateLimitExceededException
import com.example.core.ServiceUnavailableException
import com.example.core.SettingsRepository
import com.example.core.UnauthenticatedException
import com.example.core.UnexpectedServiceException
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

/** "latest" follows Google's current Flash model, so the app keeps working when versions retire. */
// "-latest" aliases always point to the current model, so they never get retired (a fixed version
// like gemini-2.5-flash-lite does, and then answers 404). Lite is the least overloaded (fewer 503).
internal const val GEMINI_MODEL = "gemini-flash-lite-latest"
internal const val GEMINI_URL =
    "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_MODEL:generateContent"

/** The persona the assignment asks for, sent as system_instruction in every request. */
internal const val MENTOR_PERSONA =
    "You are DroidMentor, a senior Android engineer mentoring a developer. Give sound, " +
        "up-to-date advice on Android development best practices (Kotlin, Jetpack Compose, " +
        "architecture, testing, performance). Be concise, explain the why, and show short code " +
        "examples when they help. Answer in the language the user writes in; when it is " +
        "Portuguese, use European Portuguese (Portugal), never Brazilian Portuguese."

/** Gemini answers can take a while, so the request may take up to a minute. */
private const val CONNECT_TIMEOUT_MILLIS = 10_000L
private const val REQUEST_TIMEOUT_MILLIS = 60_000L

/** Responses carry many fields the app does not use; they are ignored instead of failing. */
internal val geminiJson = Json { ignoreUnknownKeys = true }

/**
 * Creates the HTTP client used to talk to Gemini.
 * @param engine OkHttp in the app, MockEngine in the tests.
 */
fun createGeminiHttpClient(engine: HttpClientEngine): HttpClient = HttpClient(engine) {
    // Unsuccessful responses are not turned into exceptions by Ktor: GeminiChatService translates them
    expectSuccess = false
    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
        requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
    }
}

/**
 * [ChatService] backed by Gemini's stateless generateContent endpoint: every request carries the
 * mentor persona and the whole conversation. Every failure becomes a [ChatServiceException].
 *
 * The API key is read from [settings] on every request, so a key changed in Settings is used
 * straight away.
 */
class GeminiChatService(
    private val client: HttpClient,
    private val settings: SettingsRepository,
) : ChatService {

    override suspend fun send(contents: List<ChatMessage>): ChatMessage {
        val apiKey = settings.getApiKey() ?: throw UnauthenticatedException("No API key configured")
        val request = GenerateContentRequest(
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(MENTOR_PERSONA))),
            contents = contents.map { it.toGeminiContent() },
        )
        val body = try {
            val response = client.post(GEMINI_URL) {
                // In a header, not in the URL, so the key does not end up in logs
                header("x-goog-api-key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(geminiJson.encodeToString(request))
            }
            if (!response.status.isSuccess()) throw response.toChatServiceException()
            response.bodyAsText()
        } catch (e: IOException) {
            // Includes the timeouts of HttpTimeout
            throw NoConnectivityException("Gemini could not be reached", e)
        }
        return ChatMessage(textOf(body), isUser = false)
    }
}

private fun ChatMessage.toGeminiContent() =
    GeminiContent(role = if (isUser) "user" else "model", parts = listOf(GeminiPart(text)))

/** The text of the first candidate, joining its parts. */
private fun textOf(body: String): String {
    val response = try {
        geminiJson.decodeFromString<GenerateContentResponse>(body)
    } catch (e: SerializationException) {
        throw UnexpectedServiceException("Unexpected response from Gemini", e)
    }
    val text = response.candidates.firstOrNull()?.content?.parts?.joinToString("") { it.text }
    if (text.isNullOrBlank()) throw UnexpectedServiceException("Gemini returned no text (blocked answer?)")
    return text
}

/**
 * Translates an unsuccessful response. Gemini answers an invalid key with 400 and the reason
 * API_KEY_INVALID in the body, so 400 is only an authentication error when the body says so.
 */
private suspend fun HttpResponse.toChatServiceException(): ChatServiceException {
    val message = "Gemini request failed ($status)"
    return when {
        status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden ->
            UnauthenticatedException(message)
        status == HttpStatusCode.BadRequest && "API_KEY_INVALID" in bodyAsText() ->
            UnauthenticatedException(message)
        status == HttpStatusCode.TooManyRequests -> RateLimitExceededException(message)
        status.value in 500..599 -> ServiceUnavailableException(message)
        else -> UnexpectedServiceException(message)
    }
}
