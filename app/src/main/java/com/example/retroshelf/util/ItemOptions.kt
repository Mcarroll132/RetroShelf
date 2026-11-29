package com.example.retroshelf.util

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.retroshelf.R

/** What kind of thing an item is. The key is what gets stored in the database. */
enum class ItemCategory(
    val key: String,
    @param:StringRes val label: Int,
    @param:StringRes val pluralLabel: Int,
    val icon: ImageVector
) {
    GAME("GAME", R.string.category_game, R.string.category_games, Icons.Default.VideogameAsset),
    CONSOLE("CONSOLE", R.string.category_console, R.string.category_consoles, Icons.Default.Tv),
    CONTROLLER("CONTROLLER", R.string.category_controller, R.string.category_controllers, Icons.Default.SportsEsports),
    ACCESSORY("ACCESSORY", R.string.category_accessory, R.string.category_accessories, Icons.Default.Headset);

    companion object {
        fun fromKey(key: String?): ItemCategory = entries.firstOrNull { it.key == key } ?: GAME
    }
}

/** Physical condition of an item. The key is what gets stored in the database. */
enum class ItemCondition(val key: String, @param:StringRes val label: Int) {
    LOOSE("LOOSE", R.string.condition_loose),
    BOXED("BOXED", R.string.condition_boxed),
    COMPLETE("COMPLETE", R.string.condition_complete),
    SEALED("SEALED", R.string.condition_sealed);

    companion object {
        fun fromKey(key: String?): ItemCondition = entries.firstOrNull { it.key == key } ?: LOOSE
    }
}

/**
 * How a list is ordered. The key is passed to the SQL query (see ItemDao), so the database
 * does the sorting. Items with no estimated value always go last when sorting by value.
 */
enum class SortOrder(val key: String, @param:StringRes val label: Int) {
    TITLE_ASC("TITLE_ASC", R.string.sort_title_asc),
    TITLE_DESC("TITLE_DESC", R.string.sort_title_desc),
    VALUE_DESC("VALUE_DESC", R.string.sort_value_desc),
    VALUE_ASC("VALUE_ASC", R.string.sort_value_asc)
}

/** Fixed platform list for the dropdown, so the user never has to type a platform name. */
object Platforms {
    const val OTHER = "Other"

    val all: List<String> = listOf(
        "NES", "SNES", "Nintendo 64", "GameCube", "Wii",
        "Game Boy", "Game Boy Color", "Game Boy Advance", "Nintendo DS",
        "SEGA Master System", "Mega Drive", "SEGA Saturn", "Dreamcast", "Game Gear",
        "PlayStation", "PlayStation 2", "PSP", "Xbox",
        "Atari 2600", "Commodore / Amiga", "PC", OTHER
    )

    /** IGDB platform names that are spelled differently in our dropdown. */
    private val igdbAliases = mapOf(
        "Nintendo Entertainment System" to "NES",
        "Family Computer" to "NES",
        "Super Nintendo Entertainment System" to "SNES",
        "Super Famicom" to "SNES",
        "Nintendo GameCube" to "GameCube",
        "Sega Master System/Mark III" to "SEGA Master System",
        "Sega Mega Drive/Genesis" to "Mega Drive",
        "Sega Saturn" to "SEGA Saturn",
        "Sega Game Gear" to "Game Gear",
        "PlayStation Portable" to "PSP",
        "Amiga" to "Commodore / Amiga",
        "Commodore C64/128/MAX" to "Commodore / Amiga",
        "PC (Microsoft Windows)" to "PC",
        "DOS" to "PC"
    )

    /** Picks the first platform IGDB lists for a game that is also in our dropdown. */
    fun firstKnown(igdbNames: List<String>): String? =
        igdbNames.map { igdbAliases[it] ?: it }.firstOrNull { it in all && it != OTHER }

    /** IGDB platform ids behind each dropdown platform, used to filter the Browse screen. */
    private val igdbPlatformIds: Map<String, List<Int>> = mapOf(
        "NES" to listOf(18), "SNES" to listOf(19), "Nintendo 64" to listOf(4),
        "GameCube" to listOf(21), "Wii" to listOf(5), "Game Boy" to listOf(33),
        "Game Boy Color" to listOf(22), "Game Boy Advance" to listOf(24), "Nintendo DS" to listOf(20),
        "SEGA Master System" to listOf(64), "Mega Drive" to listOf(29), "SEGA Saturn" to listOf(32),
        "Dreamcast" to listOf(23), "Game Gear" to listOf(35), "PlayStation" to listOf(7),
        "PlayStation 2" to listOf(8), "PSP" to listOf(38), "Xbox" to listOf(11),
        "Atari 2600" to listOf(59), "Commodore / Amiga" to listOf(16, 15),
        // DOS plus Windows; "All" below leaves Windows out so modern PC games do not take over.
        "PC" to listOf(13, 6)
    )
    private const val IGDB_WINDOWS = 6

    /** Platforms offered as filter chips on the Browse screen (every dropdown platform except Other). */
    val browsable: List<String> get() = all.filter { it in igdbPlatformIds }

    /** IGDB platform ids for one platform, or for every retro platform when [platform] is null. */
    fun igdbIdsFor(platform: String?): List<Int> =
        if (platform == null) igdbPlatformIds.values.flatten().filter { it != IGDB_WINDOWS }
        else igdbPlatformIds[platform].orEmpty()

    private val shortNames = mapOf(
        "Nintendo 64" to "N64", "GameCube" to "GC", "Game Boy" to "GB", "Game Boy Color" to "GBC",
        "Game Boy Advance" to "GBA", "Nintendo DS" to "DS", "SEGA Master System" to "SMS",
        "Mega Drive" to "MD", "SEGA Saturn" to "Saturn", "Dreamcast" to "DC", "Game Gear" to "GG",
        "PlayStation" to "PS1", "PlayStation 2" to "PS2", "Atari 2600" to "2600",
        "Commodore / Amiga" to "Amiga"
    )

    /** Short label for the bar chart, e.g. "Nintendo 64" becomes "N64". */
    fun shortName(platform: String): String = shortNames[platform] ?: platform
}
