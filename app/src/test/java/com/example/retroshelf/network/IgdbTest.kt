package com.example.retroshelf.network

// Reference: GenAI (Claude, Anthropic) helped write these IGDB unit tests.

import com.example.retroshelf.util.BrowseSort
import com.example.retroshelf.util.Platforms
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the IGDB helpers with a fake Twitch service, so no network or real keys are needed. */
class IgdbTest {

    /** Counts logins and hands out "token-1", "token-2", ... */
    private class FakeTwitch : TwitchApiService {
        var calls = 0
        override suspend fun getToken(clientId: String, clientSecret: String, grantType: String): TwitchToken {
            calls++
            return TwitchToken(accessToken = "token-$calls", expiresIn = 3600)
        }
    }

    @Test
    fun mostRatedGamesComeFirst() {
        val games = listOf(
            IgdbGame(id = 1, name = "Sonic (LCD)", totalRatingCount = null),
            IgdbGame(id = 2, name = "Sonic the Hedgehog", totalRatingCount = 644),
            IgdbGame(id = 3, name = "Sonic 2", totalRatingCount = 628)
        )
        val results = rankByPopularity(games, limit = 2)
        assertEquals(listOf("Sonic the Hedgehog", "Sonic 2"), results.map { it.title })
    }

    @Test
    fun tokenIsReusedUntilItExpires() = runBlocking {
        val twitch = FakeTwitch()
        val store = TwitchTokenStore(twitch, "id", "secret")
        assertEquals("token-1", store.token())
        assertEquals("token-1", store.token())
        assertEquals(1, twitch.calls)
    }

    @Test
    fun clearedTokenIsRenewed() = runBlocking {
        // What the app does after IGDB answers 401: clear the token and log in again.
        val twitch = FakeTwitch()
        val store = TwitchTokenStore(twitch, "id", "secret")
        store.token()
        store.clear()
        assertEquals("token-2", store.token())
        assertEquals(2, twitch.calls)
    }

    @Test
    fun gameIsMatchedToItsOriginalPlatform() {
        val sonic = IgdbGame(
            id = 1,
            name = "Sonic the Hedgehog",
            firstReleaseDate = 677_376_000, // 23 June 1991
            cover = IgdbCover(imageId = "abc123"),
            platforms = listOf(IgdbPlatform("Wii"), IgdbPlatform("Sega Mega Drive/Genesis")),
            releaseDates = listOf(
                IgdbReleaseDate(date = 1_163_030_400, platform = IgdbPlatform("Wii")),
                IgdbReleaseDate(date = 677_376_000, platform = IgdbPlatform("Sega Mega Drive/Genesis"))
            )
        ).toLookupResult()

        assertEquals(1991, sonic.releaseYear)
        assertEquals("https://images.igdb.com/igdb/image/upload/t_cover_big/abc123.jpg", sonic.coverUrl)
        assertEquals("Mega Drive", Platforms.firstKnown(sonic.platforms))
    }

    @Test
    fun browseQueryAsksForTheRightPage() {
        val query = IgdbQuery.browseGames(listOf(19), BrowseSort.RATING_DESC, limit = 30, offset = 60)
        assertTrue(query.contains("platforms = (19)"))
        assertTrue(query.contains("sort total_rating desc;"))
        assertTrue(query.contains("limit 30; offset 60;"))
    }

    @Test
    fun allRetroLeavesOutModernWindowsGames() {
        val all = Platforms.igdbIdsFor(null)
        assertTrue(19 in all && 29 in all && 13 in all) // SNES, Mega Drive, DOS
        assertFalse(6 in all) // Windows
        assertEquals(listOf(13, 6), Platforms.igdbIdsFor("PC"))
    }

    @Test
    fun quotesInTitleAreEscaped() {
        val query = IgdbQuery.searchGames("Say \"Hi\"", limit = 5)
        assertTrue(query.startsWith("search \"Say \\\"Hi\\\"\";"))
        assertTrue(query.trimEnd().endsWith("limit 5;"))
    }
}
