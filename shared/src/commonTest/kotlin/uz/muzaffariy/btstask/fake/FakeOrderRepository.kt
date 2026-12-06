package uz.muzaffariy.btstask.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import uz.muzaffariy.btstask.domain.model.DomainNewOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderM
import uz.muzaffariy.btstask.domain.repository.InsertOrderResult
import uz.muzaffariy.btstask.domain.repository.OrderRepository

/** Records inserted orders; answers from a scripted queue, then keeps using [defaultResult]. */
class FakeOrderRepository(
    private val scriptedResults: MutableList<InsertOrderResult> = mutableListOf(),
    private val defaultResult: InsertOrderResult = InsertOrderResult.Inserted(DEFAULT_ORDER_ID),
) : OrderRepository {
    val insertedOrders = mutableListOf<DomainNewOrderM>()

    private val ordersByQuery = mutableMapOf<String, MutableStateFlow<List<DomainOrderM>>>()

    /** Queries passed to [observeOrders], in call order. */
    val observedQueries = mutableListOf<String>()

    /** When set, every [observeOrders] and [observeOrder] flow throws this on collection. */
    var observeFailure: Throwable? = null

    /** Sets (and emits) the orders returned for [query]; unconfigured queries return an empty flow. */
    fun setOrders(
        orders: List<DomainOrderM>,
        query: String = "",
    ) {
        ordersByQuery.getOrPut(query) { MutableStateFlow(orders) }.value = orders
    }

    override fun observeOrders(numberQuery: String): Flow<List<DomainOrderM>> {
        observedQueries += numberQuery
        val failure = observeFailure
        return when {
            failure != null -> flow { throw failure }
            else -> ordersByQuery[numberQuery] ?: emptyFlow()
        }
    }

    private val ordersById = mutableMapOf<Long, MutableStateFlow<DomainOrderM?>>()

    /** Sets (and emits) the order returned for [orderId]; null means "does not exist". Unconfigured ids never emit. */
    fun setOrder(
        orderId: Long,
        order: DomainOrderM?,
    ) {
        ordersById.getOrPut(orderId) { MutableStateFlow(order) }.value = order
    }

    override fun observeOrder(orderId: Long): Flow<DomainOrderM?> {
        val failure = observeFailure
        return when {
            failure != null -> flow { throw failure }
            else -> ordersById[orderId] ?: emptyFlow()
        }
    }

    override suspend fun insertOrder(order: DomainNewOrderM): InsertOrderResult {
        insertedOrders += order
        return if (scriptedResults.isEmpty()) defaultResult else scriptedResults.removeAt(0)
    }

    companion object {
        const val DEFAULT_ORDER_ID = 1L
    }
}
