package uz.muzaffariy.btstask.data.mapper

import uz.muzaffariy.btstask.data.local.OrderEntity
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainNewOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import kotlin.time.Instant

private const val NEW_ENTITY_ID = 0L

internal fun OrderEntity.toDomain(): DomainOrderM =
    DomainOrderM(
        id = id,
        number = DomainOrderNumberM(number),
        pickup =
            DomainAddressM(
                title = pickupTitle,
                subtitle = pickupSubtitle,
                point = DomainGeoPointM(pickupLatitude, pickupLongitude),
            ),
        dropoff =
            DomainAddressM(
                title = dropoffTitle,
                subtitle = dropoffSubtitle,
                point = DomainGeoPointM(dropoffLatitude, dropoffLongitude),
            ),
        distanceMeters = distanceMeters,
        createdAt = Instant.fromEpochMilliseconds(createdAtEpochMillis),
    )

/** Uses id 0 so Room auto-generates the primary key. */
internal fun DomainNewOrderM.toEntity(): OrderEntity =
    OrderEntity(
        id = NEW_ENTITY_ID,
        number = number.value,
        pickupTitle = pickup.title,
        pickupSubtitle = pickup.subtitle,
        pickupLatitude = pickup.point.latitude,
        pickupLongitude = pickup.point.longitude,
        dropoffTitle = dropoff.title,
        dropoffSubtitle = dropoff.subtitle,
        dropoffLatitude = dropoff.point.latitude,
        dropoffLongitude = dropoff.point.longitude,
        distanceMeters = distanceMeters,
        createdAtEpochMillis = createdAt.toEpochMilliseconds(),
    )
