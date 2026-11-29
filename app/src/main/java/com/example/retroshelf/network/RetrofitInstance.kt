package com.example.retroshelf.network

// Reference: GenAI (Claude, Anthropic) helped write the IGDB / Twitch network code in this file.

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** The two Retrofit clients, built the same way as in the Retrofit lab and created only once. */
object RetrofitInstance {

    val twitchApi: TwitchApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://id.twitch.tv/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TwitchApiService::class.java)
    }

    val igdbApi: IgdbApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.igdb.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IgdbApiService::class.java)
    }
}
