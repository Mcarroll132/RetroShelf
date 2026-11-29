package com.example.retroshelf.network

// Reference: GenAI (Claude, Anthropic) helped write the IGDB / Twitch network code in this file.

import com.google.gson.annotations.SerializedName
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Twitch login used by IGDB (https://api-docs.igdb.com/#authentication).
 * IGDB is owned by Twitch, so the app signs in with its Twitch Client ID and Client Secret
 * ("client credentials") and gets back an access token to send with every IGDB request.
 */
interface TwitchApiService {
    @POST("oauth2/token")
    suspend fun getToken(
        @Query("client_id") clientId: String,
        @Query("client_secret") clientSecret: String,
        @Query("grant_type") grantType: String = "client_credentials"
    ): TwitchToken
}

/** JSON returned by POST https://id.twitch.tv/oauth2/token. */
data class TwitchToken(
    @SerializedName("access_token") val accessToken: String? = null,
    /** Seconds until the token stops working (about 60 days). */
    @SerializedName("expires_in") val expiresIn: Long = 0
)
