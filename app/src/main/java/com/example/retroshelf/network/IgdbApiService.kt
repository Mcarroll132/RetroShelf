package com.example.retroshelf.network

// Reference: GenAI (Claude, Anthropic) helped write the IGDB / Twitch network code in this file.

import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * IGDB video game database, version 4 (https://api-docs.igdb.com).
 * Unlike the GET requests in the Retrofit lab, every IGDB request is a POST whose body is a
 * query written as plain text (see IgdbQuery), sent with the Client ID and the Twitch token.
 */
interface IgdbApiService {
    @POST("v4/games")
    suspend fun getGames(
        @Header("Client-ID") clientId: String,
        /** "Bearer <access token>" from TwitchApiService. */
        @Header("Authorization") authorization: String,
        @Body query: RequestBody
    ): List<IgdbGame>
}
