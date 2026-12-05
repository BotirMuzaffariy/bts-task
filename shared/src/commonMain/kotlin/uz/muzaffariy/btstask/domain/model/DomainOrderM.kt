package uz.muzaffariy.btstask.domain.model

import kotlin.time.Instant

/** A stored order. */
data class DomainOrderM(
    val id: Long,
    val number: DomainOrderNumberM,
    val pickup: DomainAddressM,
    val dropoff: DomainAddressM,
    val distanceMeters: Double,
    val createdAt: Instant,
)
