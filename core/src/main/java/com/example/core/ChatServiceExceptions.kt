package com.example.core

/**
 * Failures of a [ChatService]. Each subtype is a different reason, so the screen can show the
 * user a message in their language instead of the technical [message].
 */
sealed class ChatServiceException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** The API key is missing or the model rejected it. */
class UnauthenticatedException(message: String, cause: Throwable? = null) : ChatServiceException(message, cause)

/** The request failed on the way (no route, timeout, connection dropped). */
class NoConnectivityException(message: String, cause: Throwable? = null) : ChatServiceException(message, cause)

/** Too many requests (HTTP 429): the user has to wait before trying again. */
class RateLimitExceededException(message: String, cause: Throwable? = null) : ChatServiceException(message, cause)

/** The model is down or overloaded (HTTP 5xx). */
class ServiceUnavailableException(message: String, cause: Throwable? = null) : ChatServiceException(message, cause)

/** Anything else: an unexpected status or a response that cannot be read. */
class UnexpectedServiceException(message: String, cause: Throwable? = null) : ChatServiceException(message, cause)
