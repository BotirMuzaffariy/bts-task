package uz.muzaffariy.btstask.domain.usecase

import kotlinx.coroutines.test.runTest
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainNewOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.repository.InsertOrderResult
import uz.muzaffariy.btstask.fake.FakeOrderNumberGenerator
import uz.muzaffariy.btstask.fake.FakeOrderRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Clock
import kotlin.time.Instant

class CreateOrderUseCaseTest {
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val fixedClock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val pickup = DomainAddressM("Amir Temur 1", "Tashkent", DomainGeoPointM(41.31, 69.28))
    private val dropoff = DomainAddressM("Navoi 5", "Tashkent", DomainGeoPointM(41.32, 69.29))
    private val route = DomainRouteM(listOf(pickup.point, dropoff.point), distanceMeters = 1_234.5)
    private val firstNumber = DomainOrderNumberM("F00001")
    private val secondNumber = DomainOrderNumberM("F00002")

    private fun useCase(
        repository: FakeOrderRepository,
        numbers: List<DomainOrderNumberM> = listOf(firstNumber),
    ) = CreateOrderUseCase(repository, FakeOrderNumberGenerator(numbers), fixedClock)

    @Test
    fun `missing pickup is reported and nothing is stored`() =
        runTest {
            val repository = FakeOrderRepository()

            val result = useCase(repository)(pickup = null, dropoff = dropoff, route = route)

            assertEquals(CreateOrderResult.MissingAddresses(isPickupMissing = true, isDropoffMissing = false), result)
            assertEquals(emptyList(), repository.insertedOrders)
        }

    @Test
    fun `missing dropoff is reported and nothing is stored`() =
        runTest {
            val repository = FakeOrderRepository()

            val result = useCase(repository)(pickup = pickup, dropoff = null, route = route)

            assertEquals(CreateOrderResult.MissingAddresses(isPickupMissing = false, isDropoffMissing = true), result)
            assertEquals(emptyList(), repository.insertedOrders)
        }

    @Test
    fun `both addresses missing sets both flags`() =
        runTest {
            val repository = FakeOrderRepository()

            val result = useCase(repository)(pickup = null, dropoff = null, route = null)

            assertEquals(CreateOrderResult.MissingAddresses(isPickupMissing = true, isDropoffMissing = true), result)
            assertEquals(emptyList(), repository.insertedOrders)
        }

    @Test
    fun `missing route is reported and nothing is stored`() =
        runTest {
            val repository = FakeOrderRepository()

            val result = useCase(repository)(pickup = pickup, dropoff = dropoff, route = null)

            assertEquals(CreateOrderResult.MissingRoute, result)
            assertEquals(emptyList(), repository.insertedOrders)
        }

    @Test
    fun `valid input creates the order with the repository id`() =
        runTest {
            val repository = FakeOrderRepository(defaultResult = InsertOrderResult.Inserted(42))

            val result = useCase(repository)(pickup, dropoff, route)

            assertEquals(CreateOrderResult.Created(42), result)
        }

    @Test
    fun `stored order carries number route distance addresses and clock time`() =
        runTest {
            val repository = FakeOrderRepository()

            useCase(repository)(pickup, dropoff, route)

            assertEquals(
                listOf(DomainNewOrderM(firstNumber, pickup, dropoff, route.distanceMeters, now)),
                repository.insertedOrders,
            )
        }

    @Test
    fun `duplicate number is regenerated and second attempt succeeds`() =
        runTest {
            val repository =
                FakeOrderRepository(
                    scriptedResults = mutableListOf(InsertOrderResult.DuplicateNumber, InsertOrderResult.Inserted(9)),
                )

            val result = useCase(repository, listOf(firstNumber, secondNumber))(pickup, dropoff, route)

            assertEquals(CreateOrderResult.Created(9), result)
            assertEquals(2, repository.insertedOrders.size)
        }

    @Test
    fun `retry uses a different number and the same creation time`() =
        runTest {
            val repository = FakeOrderRepository(scriptedResults = mutableListOf(InsertOrderResult.DuplicateNumber))

            useCase(repository, listOf(firstNumber, secondNumber))(pickup, dropoff, route)

            val (first, second) = repository.insertedOrders
            assertNotEquals(first.number, second.number)
            assertEquals(first.createdAt, second.createdAt)
        }

    @Test
    fun `always duplicate number fails after the maximum attempts`() =
        runTest {
            val repository = FakeOrderRepository(defaultResult = InsertOrderResult.DuplicateNumber)

            val result = useCase(repository)(pickup, dropoff, route)

            assertEquals(CreateOrderResult.NumberGenerationFailed, result)
            assertEquals(CreateOrderUseCase.MAX_NUMBER_ATTEMPTS, repository.insertedOrders.size)
        }
}
