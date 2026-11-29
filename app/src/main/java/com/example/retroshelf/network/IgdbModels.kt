package com.example.retroshelf.network

// Reference: GenAI (Claude, Anthropic) helped write the IGDB / Twitch network code in this file.

import com.example.retroshelf.util.BrowseSort
import com.google.gson.annotations.SerializedName
import java.time.Instant
import java.time.ZoneOffset

/** A game from POST /v4/games on IGDB (only the fields the app asks for). */
data class IgdbGame(
    val id: Long = 0,
    val name: String? = null,
    /** First release date as a Unix timestamp in seconds, or null when unknown. */
    @SerializedName("first_release_date") val firstReleaseDate: Long? = null,
    val cover: IgdbCover? = null,
    val platforms: List<IgdbPlatform>? = null,
    /** One entry per platform release; used to find the platform the game first came out on. */
    @SerializedName("release_dates") val releaseDates: List<IgdbReleaseDate>? = null,
    /** How many ratings the game has on IGDB; used to put well-known games first. */
    @SerializedName("total_rating_count") val totalRatingCount: Int? = null
)

data class IgdbCover(
    /** IGDB image id, turned into a URL by [IgdbImages.coverUrl]. */
    @SerializedName("image_id") val imageId: String? = null
)

data class IgdbPlatform(val name: String? = null)

data class IgdbReleaseDate(
    /** Unix timestamp in seconds, or null when IGDB only knows the year roughly. */
    val date: Long? = null,
    val platform: IgdbPlatform? = null
)

/** A lookup result in the shape the rest of the app uses. */
data class GameLookupResult(
    val id: Long,
    val title: String,
    val releaseYear: Int?,
    val coverUrl: String?,
    val platforms: List<String>
)

fun IgdbGame.toLookupResult(): GameLookupResult = GameLookupResult(
    id = id,
    title = name.orEmpty(),
    releaseYear = firstReleaseDate?.let { Instant.ofEpochSecond(it).atZone(ZoneOffset.UTC).year },
    coverUrl = cover?.imageId?.let(IgdbImages::coverUrl),
    platforms = platformsOldestFirst()
)

/**
 * Platform names with the ones the game was released on first at the front, so a retro game
 * is matched to its original console (Sonic: Mega Drive) rather than a later re-release (Wii).
 */
private fun IgdbGame.platformsOldestFirst(): List<String> {
    val byRelease = releaseDates.orEmpty()
        .filter { it.date != null }
        .sortedBy { it.date }
        .mapNotNull { it.platform?.name }
    return (byRelease + platforms.orEmpty().mapNotNull { it.name }).distinct()
}

/**
 * Look up results, best known first. IGDB's own search order often puts obscure versions first
 * (the original Sonic is not in its top 10), so the app asks for more results and puts the most
 * rated games first. sortedByDescending is stable, so games with equal counts keep IGDB's order.
 */
fun rankByPopularity(games: List<IgdbGame>, limit: Int): List<GameLookupResult> = games
    .sortedByDescending { it.totalRatingCount ?: 0 }
    .map { it.toLookupResult() }
    .filter { it.title.isNotBlank() }
    .take(limit)

/** Builds IGDB image URLs (https://api-docs.igdb.com/#images). */
object IgdbImages {
    fun coverUrl(imageId: String): String =
        "https://images.igdb.com/igdb/image/upload/t_cover_big/$imageId.jpg"
}

/** IGDB queries are plain text ("Apicalypse"), e.g. `search "zelda"; fields name; limit 10;`. */
object IgdbQuery {
    /**
     * Full games only (main games, remakes, remasters, expansions and ports), not DLC, bundles
     * or special editions (those have a version_parent).
     */
    private const val GAME_TYPES = "(0,8,9,10,11)"

    private const val GAME_FIELDS = "fields name, first_release_date, cover.image_id, platforms.name, " +
        "total_rating_count, release_dates.date, release_dates.platform.name;"

    /** Rating sorts skip games with only a few ratings, so one 100% vote does not top the list. */
    private const val MIN_RATINGS = 10

    /** Searches by title. */
    fun searchGames(title: String, limit: Int): String {
        // Quotes and backslashes would end the search string early, so escape them.
        val safeTitle = title.trim().replace("\\", "\\\\").replace("\"", "\\\"")
        return "search \"$safeTitle\"; $GAME_FIELDS " +
            "where version_parent = null & game_type = $GAME_TYPES; " +
            "limit $limit;"
    }

    /**
     * One page of games on the given IGDB platforms, for the Browse screen. Only games with a
     * cover and at least one rating are listed, which keeps out most empty placeholder entries.
     */
    fun browseGames(platformIds: List<Int>, sort: BrowseSort, limit: Int, offset: Int): String {
        val (filter, order) = when (sort) {
            BrowseSort.POPULAR -> "total_rating_count != null" to "total_rating_count desc"
            BrowseSort.TITLE_ASC -> "total_rating_count != null" to "name asc"
            BrowseSort.TITLE_DESC -> "total_rating_count != null" to "name desc"
            BrowseSort.RATING_DESC -> "total_rating_count >= $MIN_RATINGS" to "total_rating desc"
            BrowseSort.RATING_ASC -> "total_rating_count >= $MIN_RATINGS" to "total_rating asc"
            BrowseSort.NEWEST ->
                "total_rating_count != null & first_release_date != null" to "first_release_date desc"
            BrowseSort.OLDEST ->
                "total_rating_count != null & first_release_date != null" to "first_release_date asc"
        }
        return "$GAME_FIELDS " +
            "where version_parent = null & game_type = $GAME_TYPES & cover != null " +
            "& platforms = (${platformIds.joinToString(",")}) & $filter; " +
            "sort $order; limit $limit; offset $offset;"
    }
}
