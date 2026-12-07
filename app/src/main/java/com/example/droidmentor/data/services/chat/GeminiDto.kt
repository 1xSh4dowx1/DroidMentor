package com.example.droidmentor.data.services.chat

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * The JSON of Gemini's generateContent endpoint (https://ai.google.dev/api/generate-content).
 * Only the fields the app uses are declared; the others are ignored when reading (see geminiJson).
 */

/**
 * The request: the mentor persona plus the whole conversation, since the API is stateless.
 * ```
 * {"system_instruction": {"parts": [{"text": "..."}]},
 *  "contents": [{"role": "user", "parts": [{"text": "..."}]}, {"role": "model", ...}, ...]}
 * ```
 */
@Serializable
data class GenerateContentRequest(
    @SerialName("system_instruction") val systemInstruction: GeminiContent,
    val contents: List<GeminiContent>,
)

/** One turn of the conversation. [role] is "user" or "model"; the system instruction has none. */
@Serializable
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>,
)

/** A piece of a turn. Only text for now; an image would be another kind of part. */
@Serializable
data class GeminiPart(
    val text: String = "",
)

/** The response: `{"candidates": [{"content": {"role": "model", "parts": [{"text": "..."}]}}]}` */
@Serializable
data class GenerateContentResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
)

/** One possible answer. [content] is missing when the answer was blocked (e.g. for safety). */
@Serializable
data class GeminiCandidate(
    val content: GeminiContent? = null,
)
