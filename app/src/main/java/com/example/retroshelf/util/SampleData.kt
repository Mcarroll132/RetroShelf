package com.example.retroshelf.util

import com.example.retroshelf.data.ItemEntity
import java.time.LocalDate

/** Example items for trying the app out (offered on the empty Collection screen). */
object SampleData {

    fun items(): List<ItemEntity> {
        fun daysAgo(days: Long): Long = Formatters.localDateToMillis(LocalDate.now().minusDays(days))

        fun owned(
            title: String, category: ItemCategory, platform: String, condition: ItemCondition,
            paid: Double, value: Double, daysAgo: Long, year: Int? = null, notes: String? = null
        ) = ItemEntity(
            title = title, category = category.key, platform = platform, itemCondition = condition.key,
            pricePaid = paid, estimatedValue = value, dateAcquired = daysAgo(daysAgo),
            releaseYear = year, notes = notes
        )

        fun wanted(title: String, category: ItemCategory, platform: String, value: Double? = null) =
            ItemEntity(
                title = title, category = category.key, platform = platform,
                itemCondition = ItemCondition.LOOSE.key, estimatedValue = value, isWishlist = true
            )

        return listOf(
            owned("Super Mario World", ItemCategory.GAME, "SNES", ItemCondition.BOXED, 30.0, 45.0, 12, 1990, "Manual missing"),
            owned("The Legend of Zelda: A Link to the Past", ItemCategory.GAME, "SNES", ItemCondition.LOOSE, 25.0, 35.0, 40, 1991),
            owned("Crash Bandicoot", ItemCategory.GAME, "PlayStation", ItemCondition.COMPLETE, 15.0, 25.0, 75, 1996),
            owned("Tekken 3", ItemCategory.GAME, "PlayStation", ItemCondition.COMPLETE, 8.0, 15.0, 90, 1998),
            owned("GoldenEye 007", ItemCategory.GAME, "Nintendo 64", ItemCondition.LOOSE, 20.0, 28.0, 130, 1997),
            owned("Pokémon Red", ItemCategory.GAME, "Game Boy", ItemCondition.LOOSE, 35.0, 50.0, 200, 1996, "Save battery replaced"),
            owned("Sonic the Hedgehog 2", ItemCategory.GAME, "Mega Drive", ItemCondition.BOXED, 12.0, 18.0, 260, 1992),
            owned("Game Boy Color (Teal)", ItemCategory.CONSOLE, "Game Boy Color", ItemCondition.LOOSE, 45.0, 60.0, 30),
            owned("PlayStation (SCPH-7502)", ItemCategory.CONSOLE, "PlayStation", ItemCondition.BOXED, 40.0, 55.0, 310),
            owned("N64 Controller (Grey)", ItemCategory.CONTROLLER, "Nintendo 64", ItemCondition.LOOSE, 14.0, 18.0, 130),
            owned("PS1 Memory Card", ItemCategory.ACCESSORY, "PlayStation", ItemCondition.LOOSE, 5.0, 8.0, 310),
            wanted("EarthBound", ItemCategory.GAME, "SNES", 300.0),
            wanted("SEGA Saturn", ItemCategory.CONSOLE, "SEGA Saturn", 120.0),
            wanted("WaveBird Wireless Controller", ItemCategory.CONTROLLER, "GameCube", 45.0)
        )
    }
}
