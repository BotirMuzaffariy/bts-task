package uz.muzaffariy.btstask.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uz.muzaffariy.btstask.data.local.OrderDao
import uz.muzaffariy.btstask.data.mapper.toDomain
import uz.muzaffariy.btstask.data.mapper.toEntity
import uz.muzaffariy.btstask.domain.model.DomainNewOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderM
import uz.muzaffariy.btstask.domain.repository.InsertOrderResult
import uz.muzaffariy.btstask.domain.repository.OrderRepository

private const val LIKE_ESCAPE = '\\'
private val LIKE_WILDCARDS = setOf(LIKE_ESCAPE, '%', '_')

/** Room-backed [OrderRepository]. */
internal class OrderRepositoryImpl(
    private val orderDao: OrderDao,
) : OrderRepository {

    override fun observeOrders(numberQuery: String): Flow<List<DomainOrderM>> =
        orderDao
            .observeOrders(normalizeNumberQuery(numberQuery))
            .map { entities -> entities.map { it.toDomain() } }

    override fun observeOrder(orderId: Long): Flow<DomainOrderM?> =
        orderDao.observeOrder(orderId).map { it?.toDomain() }

    override suspend fun insertOrder(order: DomainNewOrderM): InsertOrderResult {
        val rowId = orderDao.insert(order.toEntity())
        return if (rowId == OrderDao.DUPLICATE_ROW_ID) {
            InsertOrderResult.DuplicateNumber
        } else {
            InsertOrderResult.Inserted(rowId)
        }
    }

    /** Trims, upper-cases and escapes LIKE wildcards so user input is matched literally. */
    private fun normalizeNumberQuery(numberQuery: String): String =
        buildString {
            numberQuery.trim().uppercase().forEach { character ->
                if (character in LIKE_WILDCARDS) append(LIKE_ESCAPE)
                append(character)
            }
        }
}
