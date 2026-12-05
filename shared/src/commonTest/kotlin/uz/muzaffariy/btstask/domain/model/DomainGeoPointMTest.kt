package uz.muzaffariy.btstask.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DomainGeoPointMTest {
    private val tashkent = DomainGeoPointM(latitude = 41.3111, longitude = 69.2797)

    @Test
    fun `distance between identical points is zero`() {
        assertEquals(0.0, tashkent.distanceMetersTo(tashkent), absoluteTolerance = 1e-6)
    }

    @Test
    fun `one degree of latitude is about 111 kilometers`() {
        val north = DomainGeoPointM(latitude = tashkent.latitude + 1.0, longitude = tashkent.longitude)

        assertEquals(111_195.0, tashkent.distanceMetersTo(north), absoluteTolerance = 100.0)
    }

    @Test
    fun `distance is symmetric`() {
        val other = DomainGeoPointM(latitude = 39.6542, longitude = 66.9597)

        assertEquals(tashkent.distanceMetersTo(other), other.distanceMetersTo(tashkent), absoluteTolerance = 1e-6)
    }
}
