package ir.sanway.app.feature.restaurant.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "restaurant_menu_cache", primaryKeys = ["accountId", "restaurantId"])
data class MenuCacheEntity(val accountId: String, val restaurantId: String, val ownerId: String, val version: Long, val json: String)
@Entity(tableName = "food_search_history", primaryKeys = ["accountId", "normalizedQuery", "kind"])
data class HistoryEntity(val accountId: String, val normalizedQuery: String, val kind: String, val query: String, val timestamp: Long)

@Dao
interface FoodDao {
    @Query("SELECT * FROM restaurant_menu_cache WHERE accountId=:accountId AND restaurantId=:restaurantId")
    suspend fun menu(accountId: String, restaurantId: String): MenuCacheEntity?
    @Query("SELECT restaurantId FROM restaurant_menu_cache WHERE accountId=:accountId")
    suspend fun cachedRestaurantIds(accountId: String): List<String>
    @Query("SELECT * FROM restaurant_menu_cache WHERE accountId=:accountId AND ownerId=:accountId LIMIT 1")
    suspend fun ownMenu(accountId: String): MenuCacheEntity?
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMenu(row: MenuCacheEntity): Long
    @Query("UPDATE restaurant_menu_cache SET ownerId=:ownerId, version=:version, json=:json WHERE accountId=:accountId AND restaurantId=:restaurantId AND version < :version")
    suspend fun updateNewer(accountId: String, restaurantId: String, ownerId: String, version: Long, json: String)

    @Transaction
    suspend fun saveIfNewer(row: MenuCacheEntity): MenuCacheEntity {
        insertMenu(row)
        updateNewer(row.accountId, row.restaurantId, row.ownerId, row.version, row.json)
        return checkNotNull(menu(row.accountId, row.restaurantId))
    }

    @Query("SELECT * FROM food_search_history WHERE accountId=:accountId ORDER BY timestamp DESC LIMIT 50")
    fun history(accountId: String): Flow<List<HistoryEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun remember(row: HistoryEntity)
    @Query("DELETE FROM food_search_history WHERE accountId=:accountId")
    suspend fun clearHistory(accountId: String)
}

@Database(entities = [MenuCacheEntity::class, HistoryEntity::class], version = 1, exportSchema = true)
abstract class FoodDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
}
