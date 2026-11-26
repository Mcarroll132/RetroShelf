package com.example.retroshelf.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One row of the items table: a game, console, controller or accessory.
 * Owned items and wishlist items share the table and are told apart by [isWishlist].
 */
@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val itemId: Long = 0,
    val title: String,
    /** GAME, CONSOLE, CONTROLLER or ACCESSORY (see ItemCategory). */
    val category: String,
    val platform: String,
    /** LOOSE, BOXED, COMPLETE or SEALED (see ItemCondition). */
    val itemCondition: String,
    val pricePaid: Double? = null,
    val estimatedValue: Double? = null,
    /** Epoch milliseconds; null for wishlist items that have not been bought yet. */
    val dateAcquired: Long? = null,
    /** Filled in by the online lookup. */
    val releaseYear: Int? = null,
    /** Cover image URL, filled in by the online lookup. */
    val coverUrl: String? = null,
    val isWishlist: Boolean = false,
    val notes: String? = null
)

/** Result row for the "items per platform" chart. */
data class PlatformCount(val platform: String, val count: Int)

/** Result row for the statistics tiles. */
data class CollectionTotals(
    val itemCount: Int = 0,
    val totalSpent: Double = 0.0,
    val totalValue: Double = 0.0
)
