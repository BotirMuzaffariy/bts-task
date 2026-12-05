package uz.muzaffariy.btstask.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import uz.muzaffariy.btstask.data.local.OrderDao
import uz.muzaffariy.btstask.data.local.OrderEntity

/**
 * Controllable [OrderDao]: tests push entities into [orders] / [order], and [insert] answers with [insertRowId].
 * It does not interpret the query, so SQL behaviour (LIKE, ordering, UNIQUE) is not simulated here.
 */
internal class FakeOrderDao : OrderDao {
    val orders = MutableStateFlow<List<OrderEntity>>(emptyList())
    val order = MutableStateFlow<OrderEntity?>(null)

    var insertRowId: Long = DEFAULT_ROW_ID

    val receivedNumberQueries = mutableListOf<String>()
    val receivedOrderIds = mutableListOf<Long>()
    val insertedEntities = mutableListOf<OrderEntity>()

    override fun observeOrders(numberQuery: String): Flow<List<OrderEntity>> {
        receivedNumberQueries += numberQuery
        return orders
    }

    override fun observeOrder(orderId: Long): Flow<OrderEntity?> {
        receivedOrderIds += orderId
        return order
    }

    override suspend fun insert(order: OrderEntity): Long {
        insertedEntities += order
        return insertRowId
    }

    companion object {
        const val DEFAULT_ROW_ID = 1L
    }
}
