package com.example.retroshelf.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    // INSERT
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ItemEntity): Long

    @Insert
    suspend fun insertAll(items: List<ItemEntity>)

    // UPDATE
    @Update
    suspend fun update(item: ItemEntity)

    // DELETE
    @Delete
    suspend fun delete(item: ItemEntity)

    // SELECT
    /**
     * Collection list: owned items whose title contains [query], optionally limited to one
     * category (an empty [category] means all categories).
     */
    @Query(
        "SELECT * FROM items WHERE isWishlist = 0 " +
            "AND (:category = '' OR category = :category) " +
            "AND title LIKE '%' || :query || '%' " +
            "ORDER BY title COLLATE NOCASE"
    )
    fun search(query: String, category: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE isWishlist = 1 ORDER BY title COLLATE NOCASE")
    fun observeWishlist(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE itemId = :id")
    fun observeById(id: Long): Flow<ItemEntity?>

    @Query("SELECT * FROM items WHERE itemId = :id")
    suspend fun getById(id: Long): ItemEntity?

    @Query(
        "SELECT COUNT(*) AS itemCount, COALESCE(SUM(pricePaid), 0) AS totalSpent, " +
            "COALESCE(SUM(estimatedValue), 0) AS totalValue FROM items WHERE isWishlist = 0"
    )
    fun observeTotals(): Flow<CollectionTotals>

    @Query(
        "SELECT platform, COUNT(*) AS count FROM items WHERE isWishlist = 0 " +
            "GROUP BY platform ORDER BY count DESC, platform"
    )
    fun observeCountByPlatform(): Flow<List<PlatformCount>>

    /** A random owned game, skipping [excludeId] so "shake again" shows a different one. */
    @Query(
        "SELECT * FROM items WHERE isWishlist = 0 AND category = 'GAME' AND itemId != :excludeId " +
            "ORDER BY RANDOM() LIMIT 1"
    )
    suspend fun getRandomOwnedGame(excludeId: Long): ItemEntity?
}
