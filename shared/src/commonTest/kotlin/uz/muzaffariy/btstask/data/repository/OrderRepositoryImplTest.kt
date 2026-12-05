package uz.muzaffariy.btstask.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import uz.muzaffariy.btstask.data.local.OrderDao
import uz.muzaffariy.btstask.data.local.OrderEntity
import uz.muzaffariy.btstask.data.mapper.toDomain
import uz.muzaffariy.btstask.data.mapper.toEntity
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainNewOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import uz.muzaffariy.btstask.domain.repository.InsertOrderResult
import uz.muzaffariy.btstask.fake.FakeOrderDao
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class OrderRepositoryImplTest {
    private val dao = FakeOrderDao()
    private val repository = OrderRepositoryImpl(dao)

    @Test
    fun `observeOrders passes a trimmed upper-cased query to the dao`() =
        runTest {
            repository.observeOrders("  f153 ").first()

            assertEquals(listOf("F153"), dao.receivedNumberQueries)
        }

    @Test
    fun `observeOrders keeps a blank query empty`() =
        runTest {
            repository.observeOrders("   ").first()

            assertEquals(listOf(""), dao.receivedNumberQueries)
        }

    @Test
    fun `observeOrders escapes percent in the query`() =
        runTest {
            repository.observeOrders("F%1").first()

            assertEquals(listOf("F\\%1"), dao.receivedNumberQueries)
        }

    @Test
    fun `observeOrders escapes underscore in the query`() =
        runTest {
            repository.observeOrders("F_1").first()

            assertEquals(listOf("F\\_1"), dao.receivedNumberQueries)
        }

    @Test
    fun `observeOrders escapes backslash in the query`() =
        runTest {
            repository.observeOrders("F\\1").first()

            assertEquals(listOf("F\\\\1"), dao.receivedNumberQueries)
        }

    @Test
    fun `observeOrders maps dao entities to domain models in the same order`() =
        runTest {
            val newest = entity(id = 2, number = "F00002", createdAt = 2_000)
            val oldest = entity(id = 1, number = "F00001", createdAt = 1_000)
            dao.orders.value = listOf(newest, oldest)

            val orders = repository.observeOrders("").first()

            assertEquals(listOf(newest.toDomain(), oldest.toDomain()), orders)
        }

    @Test
    fun `observeOrder maps the dao entity to a domain model`() =
        runTest {
            val stored = entity(id = 5, number = "F00005", createdAt = 5_000)
            dao.order.value = stored

            val order = repository.observeOrder(5).first()

            assertEquals(stored.toDomain(), order)
            assertEquals(listOf(5L), dao.receivedOrderIds)
        }

    @Test
    fun `observeOrder emits null when the dao emits null`() =
        runTest {
            dao.order.value = null

            val order = repository.observeOrder(99).first()

            assertNull(order)
        }

    @Test
    fun `insertOrder returns Inserted with the row id for a positive row id`() =
        runTest {
            dao.insertRowId = 12

            val result = repository.insertOrder(newOrder())

            assertEquals(InsertOrderResult.Inserted(12), result)
        }

    @Test
    fun `insertOrder returns DuplicateNumber when the dao ignored the insert`() =
        runTest {
            dao.insertRowId = OrderDao.DUPLICATE_ROW_ID

            val result = repository.insertOrder(newOrder())

            assertEquals(InsertOrderResult.DuplicateNumber, result)
        }

    @Test
    fun `insertOrder hands the dao an entity matching the new order`() =
        runTest {
            val order = newOrder()

            repository.insertOrder(order)

            assertEquals(listOf(order.toEntity()), dao.insertedEntities)
        }

    private fun entity(
        id: Long,
        number: String,
        createdAt: Long,
    ) = OrderEntity(
        id = id,
        number = number,
        pickupTitle = "Pickup",
        pickupSubtitle = "City A",
        pickupLatitude = 41.0,
        pickupLongitude = 69.0,
        dropoffTitle = "Dropoff",
        dropoffSubtitle = "City B",
        dropoffLatitude = 40.0,
        dropoffLongitude = 68.0,
        distanceMeters = 1_000.0,
        createdAtEpochMillis = createdAt,
    )

    private fun newOrder() =
        DomainNewOrderM(
            number = DomainOrderNumberM("F15306"),
            pickup = DomainAddressM("Pickup", "City A", DomainGeoPointM(41.0, 69.0)),
            dropoff = DomainAddressM("Dropoff", "City B", DomainGeoPointM(40.0, 68.0)),
            distanceMeters = 1_000.0,
            createdAt = Instant.fromEpochMilliseconds(1_700_000_000_000),
        )
}
