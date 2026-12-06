package uz.muzaffariy.btstask.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface OrderDao {
    /**
     * Orders whose number contains [numberQuery], nearest (shortest distance) first, newer first on a tie.
     * The caller must already have escaped the LIKE wildcards (`\\`, `%`, `_`) with a backslash, which is the
     * declared ESCAPE character.
     */
    @Query(
        "SELECT * FROM orders WHERE number LIKE '%' || :numberQuery || '%' ESCAPE '\\' " +
            "ORDER BY distance_meters ASC, created_at DESC",
    )
    fun observeOrders(numberQuery: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :orderId")
    fun observeOrder(orderId: Long): Flow<OrderEntity?>

    /**
     * Inserts [order]. Returns the new row id, or [DUPLICATE_ROW_ID] (-1) when the UNIQUE `number` already
     * exists (the conflict is ignored instead of throwing).
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(order: OrderEntity): Long

    companion object {
        /** Row id Room returns when an insert was ignored. */
        const val DUPLICATE_ROW_ID = -1L
    }
}
