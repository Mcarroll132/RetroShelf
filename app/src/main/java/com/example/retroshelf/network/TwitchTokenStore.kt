package com.example.retroshelf.network

// Reference: GenAI (Claude, Anthropic) helped write the IGDB / Twitch network code in this file.

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the Twitch access token so the app only logs in again when the token is missing or
 * about to expire. The Mutex stops two requests at the same time from both logging in.
 */
class TwitchTokenStore(
    private val api: TwitchApiService,
    private val clientId: String,
    private val clientSecret: String,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val lock = Mutex()
    private var token: String? = null
    private var expiresAtMillis = 0L

    suspend fun token(): String = lock.withLock {
        val current = token
        if (current != null && clock() < expiresAtMillis - EXPIRY_MARGIN_MILLIS) return current

        val response = api.getToken(clientId, clientSecret)
        val newToken = response.accessToken ?: error("Twitch did not return an access token")
        token = newToken
        expiresAtMillis = clock() + response.expiresIn * 1000
        newToken
    }

    /** Forgets the token, e.g. after IGDB rejects it with HTTP 401. */
    suspend fun clear() = lock.withLock { token = null }

    private companion object {
        /** Renew a minute early so a token never runs out in the middle of a request. */
        const val EXPIRY_MARGIN_MILLIS = 60_000L
    }
}
