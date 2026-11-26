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
     * category (an empty [category] means all categories), in the order given by [sort]
     * (a SortOrder key).
     */
    @Query(
        "SELECT * FROM items WHERE isWishlist = 0 " +
            "AND (:category = '' OR category = :category) " +
            "AND title LIKE '%' || :query || '%' " +
            ORDER_BY
    )
    fun search(query: String, category: String, sort: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE isWishlist = 1 " + ORDER_BY)
    fun observeWishlist(sort: String): Flow<List<ItemEntity>>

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

    companion object {
        /**
         * Shared ORDER BY for the lists. Each CASE only applies to its own sort key, so one
         * query covers every SortOrder:
         *  1. when sorting by value, items with no value go last (in both directions);
         *  2. value high to low, or low to high;
         *  3. title Z to A;
         *  4. title A to Z, which is the default and also breaks ties for the others.
         */
        const val ORDER_BY = "ORDER BY " +
            "CASE WHEN :sort IN ('VALUE_DESC', 'VALUE_ASC') AND estimatedValue IS NULL THEN 1 ELSE 0 END, " +
            "CASE WHEN :sort = 'VALUE_DESC' THEN estimatedValue END DESC, " +
            "CASE WHEN :sort = 'VALUE_ASC' THEN estimatedValue END ASC, " +
            "CASE WHEN :sort = 'TITLE_DESC' THEN title END COLLATE NOCASE DESC, " +
            "title COLLATE NOCASE ASC"
    }
}
