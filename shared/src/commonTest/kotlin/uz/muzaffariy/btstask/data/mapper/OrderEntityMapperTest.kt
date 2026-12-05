package uz.muzaffariy.btstask.data.mapper

import uz.muzaffariy.btstask.data.local.OrderEntity
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainNewOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class OrderEntityMapperTest {
    private val entity =
        OrderEntity(
            id = 7,
            number = "F15306",
            pickupTitle = "Amir Temur 1",
            pickupSubtitle = "Tashkent",
            pickupLatitude = 41.31,
            pickupLongitude = 69.24,
            dropoffTitle = "Navoi 5",
            dropoffSubtitle = "Samarkand",
            dropoffLatitude = 39.65,
            dropoffLongitude = 66.96,
            distanceMeters = 20_500.5,
            createdAtEpochMillis = 1_700_000_000_123,
        )

    private val newOrder =
        DomainNewOrderM(
            number = DomainOrderNumberM("F15306"),
            pickup = DomainAddressM("Amir Temur 1", "Tashkent", DomainGeoPointM(41.31, 69.24)),
            dropoff = DomainAddressM("Navoi 5", "Samarkand", DomainGeoPointM(39.65, 66.96)),
            distanceMeters = 20_500.5,
            createdAt = Instant.fromEpochMilliseconds(1_700_000_000_123),
        )

    @Test
    fun `entity maps every column into the domain order`() {
        val expected =
            DomainOrderM(
                id = 7,
                number = DomainOrderNumberM("F15306"),
                pickup = DomainAddressM("Amir Temur 1", "Tashkent", DomainGeoPointM(41.31, 69.24)),
                dropoff = DomainAddressM("Navoi 5", "Samarkand", DomainGeoPointM(39.65, 66.96)),
                distanceMeters = 20_500.5,
                createdAt = Instant.fromEpochMilliseconds(1_700_000_000_123),
            )

        assertEquals(expected, entity.toDomain())
    }

    @Test
    fun `new order maps every field into an entity with id zero`() {
        val expected = entity.copy(id = 0)

        assertEquals(expected, newOrder.toEntity())
    }

    @Test
    fun `new order keeps all values after a round trip through an entity`() {
        val stored = newOrder.toEntity().copy(id = 42)

        val domain = stored.toDomain()

        assertEquals(
            DomainOrderM(
                id = 42,
                number = newOrder.number,
                pickup = newOrder.pickup,
                dropoff = newOrder.dropoff,
                distanceMeters = newOrder.distanceMeters,
                createdAt = newOrder.createdAt,
            ),
            domain,
        )
    }
}
