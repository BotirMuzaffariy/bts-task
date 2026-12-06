package uz.muzaffariy.btstask.presentation.feature.createorder

import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.presentation.map.MarkerId
import uz.muzaffariy.btstask.presentation.map.PolylineId
import uz.muzaffariy.btstask.presentation.model.LocationAccess
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CreateOrderContractTest {
    private val from = DomainGeoPointM(41.31, 69.28)
    private val to = DomainGeoPointM(41.32, 69.29)

    @Test
    fun `empty state has no markers or polylines`() {
        val map = CreateOrderState().mapState

        assertEquals(emptyList(), map.markers)
        assertEquals(emptyList(), map.polylines)
    }

    @Test
    fun `map shows a draggable marker for each known point`() {
        val state = CreateOrderState(pickup = AddressFieldState(point = from), dropoff = AddressFieldState(point = to))

        val markers = state.mapState.markers

        assertEquals(listOf(MarkerId.Pickup, MarkerId.Dropoff), markers.map { it.id })
        assertTrue(markers.all { it.isDraggable })
    }

    @Test
    fun `map shows the route polyline when a route exists`() {
        val state = CreateOrderState(route = DomainRouteM(listOf(from, to), 10.0))

        assertEquals(listOf(PolylineId.Route), state.mapState.polylines.map { it.id })
    }

    @Test
    fun `denied permission and disabled gps block location`() {
        assertTrue(CreateOrderState(locationAccess = LocationAccess.PermissionDenied).isLocationBlocked)
        assertTrue(CreateOrderState(locationAccess = LocationAccess.LocationDisabled).isLocationBlocked)
    }

    @Test
    fun `available and checking access do not block location`() {
        assertFalse(CreateOrderState(locationAccess = LocationAccess.Available).isLocationBlocked)
        assertFalse(CreateOrderState(locationAccess = LocationAccess.Checking).isLocationBlocked)
    }
}
