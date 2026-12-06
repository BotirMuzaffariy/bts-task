package uz.muzaffariy.btstask.domain.repository

import kotlinx.coroutines.flow.Flow
import uz.muzaffariy.btstask.domain.model.DomainNewOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderM

/** The single source of orders. */
interface OrderRepository {
    /** Orders whose number contains [numberQuery] (blank = all), nearest (shortest distance) first. */
    fun observeOrders(numberQuery: String): Flow<List<DomainOrderM>>

    /** Emits the order with [orderId], or null when it does not exist. */
    fun observeOrder(orderId: Long): Flow<DomainOrderM?>

    /** Stores [order]; reports [InsertOrderResult.DuplicateNumber] instead of throwing when the number is taken. */
    suspend fun insertOrder(order: DomainNewOrderM): InsertOrderResult
}

/** Outcome of [OrderRepository.insertOrder]. */
sealed interface InsertOrderResult {
    data class Inserted(
        val orderId: Long,
    ) : InsertOrderResult

    data object DuplicateNumber : InsertOrderResult
}
