package uz.muzaffariy.btstask.presentation.feature.orderlist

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

class OrderListUiMapperTest {
    private val mapper = OrderListUiMapper()

    @Test
    fun `number text is prefixed with No dot`() {
        assertEquals("No. F15306", mapper.map(domainOrder()).numberText)
    }

    @Test
    fun `distance text is formatted`() {
        assertEquals("2.4 KM", mapper.map(domainOrder(distanceMeters = 2400.0)).distanceText)
    }

    @Test
    fun `addresses are mapped without coordinates`() {
        val ui = mapper.map(domainOrder())

        assertEquals(UiAddressM("Pickup street 1", "Toshkent"), ui.pickup)
        assertEquals(UiAddressM("Dropoff street 2", "Samarqand"), ui.dropoff)
    }

    @Test
    fun `list mapping keeps order and ids`() {
        val ids = mapper.map(listOf(domainOrder(id = 3), domainOrder(id = 2))).map { it.id }

        assertEquals(listOf(3L, 2L), ids)
    }
}
