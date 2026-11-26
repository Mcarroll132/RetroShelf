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
