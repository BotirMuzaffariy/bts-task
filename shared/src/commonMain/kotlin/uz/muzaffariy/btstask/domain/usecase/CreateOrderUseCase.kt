package uz.muzaffariy.btstask.domain.usecase

import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainNewOrderM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.repository.InsertOrderResult
import uz.muzaffariy.btstask.domain.repository.OrderRepository
import uz.muzaffariy.btstask.domain.service.OrderNumberGenerator
import kotlin.time.Clock

/** Validates the create-order form input and stores a new order with a unique number. */
class CreateOrderUseCase(
    private val orderRepository: OrderRepository,
    private val orderNumberGenerator: OrderNumberGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        pickup: DomainAddressM?,
        dropoff: DomainAddressM?,
        route: DomainRouteM?,
    ): CreateOrderResult {
        if (pickup == null || dropoff == null) {
            return CreateOrderResult.MissingAddresses(
                isPickupMissing = pickup == null,
                isDropoffMissing = dropoff == null,
            )
        }
        return if (route == null) {
            CreateOrderResult.MissingRoute
        } else {
            insertWithUniqueNumber(pickup, dropoff, route)
        }
    }

    private suspend fun insertWithUniqueNumber(
        pickup: DomainAddressM,
        dropoff: DomainAddressM,
        route: DomainRouteM,
    ): CreateOrderResult {
        // Fixed once so retries do not drift the stored time.
        val createdAt = clock.now()
        repeat(MAX_NUMBER_ATTEMPTS) {
            val order =
                DomainNewOrderM(
                    number = orderNumberGenerator.generate(),
                    pickup = pickup,
                    dropoff = dropoff,
                    distanceMeters = route.distanceMeters,
                    createdAt = createdAt,
                )
            val result = orderRepository.insertOrder(order)
            if (result is InsertOrderResult.Inserted) return CreateOrderResult.Created(result.orderId)
        }
        return CreateOrderResult.NumberGenerationFailed
    }

    companion object {
        const val MAX_NUMBER_ATTEMPTS = 5
    }
}

/** Outcome of [CreateOrderUseCase]. */
sealed interface CreateOrderResult {
    data class Created(
        val orderId: Long,
    ) : CreateOrderResult

    data class MissingAddresses(
        val isPickupMissing: Boolean,
        val isDropoffMissing: Boolean,
    ) : CreateOrderResult

    data object MissingRoute : CreateOrderResult

    data object NumberGenerationFailed : CreateOrderResult
}
