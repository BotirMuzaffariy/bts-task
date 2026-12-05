package uz.muzaffariy.btstask.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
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

    override fun observeOrders(numberQuery: String): Flow<List<DomainOrderM>> = emptyFlow()

    override fun observeOrder(orderId: Long): Flow<DomainOrderM?> = emptyFlow()

    override suspend fun insertOrder(order: DomainNewOrderM): InsertOrderResult {
        insertedOrders += order
        return if (scriptedResults.isEmpty()) defaultResult else scriptedResults.removeAt(0)
    }

    companion object {
        const val DEFAULT_ORDER_ID = 1L
    }
}
