package uz.muzaffariy.btstask.domain.model

import kotlin.time.Instant

/** An order that is not stored yet, so it has no id. Input to `OrderRepository.insertOrder`. */
data class DomainNewOrderM(
    val number: DomainOrderNumberM,
    val pickup: DomainAddressM,
    val dropoff: DomainAddressM,
    val distanceMeters: Double,
    val createdAt: Instant,
)
