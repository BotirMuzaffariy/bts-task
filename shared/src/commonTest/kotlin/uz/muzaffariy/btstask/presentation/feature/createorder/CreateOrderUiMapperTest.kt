package uz.muzaffariy.btstask.presentation.feature.createorder

import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CreateOrderUiMapperTest {
    private val mapper = CreateOrderUiMapper()
    private val point = DomainGeoPointM(41.31, 69.28)

    @Test
    fun `field with point and text becomes a trimmed address`() {
        val field = AddressFieldState(text = "  Amir Temur 1 ", subtitle = "Tashkent", point = point)

        assertEquals(DomainAddressM("Amir Temur 1", "Tashkent", point), mapper.toDomainAddress(field))
    }

    @Test
    fun `field without point has no address`() {
        assertNull(mapper.toDomainAddress(AddressFieldState(text = "Amir Temur 1")))
    }

    @Test
    fun `field with blank text has no address`() {
        assertNull(mapper.toDomainAddress(AddressFieldState(text = "   ", point = point)))
    }

    @Test
    fun `route distance is formatted for display`() {
        assertEquals("1.2 KM", mapper.mapDistance(DomainRouteM(listOf(point), distanceMeters = 1_234.5)))
    }
}
