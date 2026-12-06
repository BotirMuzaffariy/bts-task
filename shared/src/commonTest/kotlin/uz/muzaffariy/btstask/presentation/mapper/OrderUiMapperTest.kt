package uz.muzaffariy.btstask.presentation.mapper

import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainOrderM
import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import uz.muzaffariy.btstask.presentation.model.UiAddressM
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

internal fun domainOrder(
    id: Long = 1L,
    number: String = "F15306",
    distanceMeters: Double = 2400.0,
) = DomainOrderM(
    id = id,
    number = DomainOrderNumberM(number),
    pickup = DomainAddressM("Pickup street 1", "Toshkent", DomainGeoPointM(41.0, 69.0)),
    dropoff = DomainAddressM("Dropoff street 2", "Samarqand", DomainGeoPointM(39.6, 66.9)),
    distanceMeters = distanceMeters,
    createdAt = Instant.fromEpochSeconds(id),
)

class OrderUiMapperTest {
    private val mapper = OrderUiMapper()

    @Test
    fun `number and distance are mapped`() {
        val ui = mapper.map(domainOrder(distanceMeters = 2400.0))

        assertEquals("F15306", ui.number)
        assertEquals(2400.0, ui.distanceMeters)
    }

    @Test
    fun `addresses are mapped with their points`() {
        val ui = mapper.map(domainOrder())

        assertEquals(UiAddressM("Pickup street 1", "Toshkent", DomainGeoPointM(41.0, 69.0)), ui.pickup)
        assertEquals(UiAddressM("Dropoff street 2", "Samarqand", DomainGeoPointM(39.6, 66.9)), ui.dropoff)
    }

    @Test
    fun `list mapping keeps order and ids`() {
        val ids = mapper.map(listOf(domainOrder(id = 3), domainOrder(id = 2))).map { it.id }

        assertEquals(listOf(3L, 2L), ids)
    }
}
