package uz.muzaffariy.btstask.presentation.feature.orderdetails

import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.presentation.map.MapCameraRequest
import uz.muzaffariy.btstask.presentation.map.MarkerId
import uz.muzaffariy.btstask.presentation.map.PolylineId
import uz.muzaffariy.btstask.presentation.map.PolylineStyle
import uz.muzaffariy.btstask.presentation.model.LocationAccess
import uz.muzaffariy.btstask.presentation.model.UiAddressM
import uz.muzaffariy.btstask.presentation.model.UiOrderM
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OrderDetailsContractTest {
    private val pickup = DomainGeoPointM(41.0, 69.0)
    private val dropoff = DomainGeoPointM(39.6, 66.9)
    private val user = DomainGeoPointM(40.0, 68.0)
    private val orderRoute = DomainRouteM(listOf(pickup, dropoff), 1000.0)
    private val userRoute = DomainRouteM(listOf(user, dropoff), 500.0)

    private fun uiOrder() =
        UiOrderM(
            id = 1L,
            number = "F1",
            distanceMeters = 1000.0,
            pickup = UiAddressM("A", "a", pickup),
            dropoff = UiAddressM("B", "b", dropoff),
        )

    @Test
    fun `empty state has an empty map`() {
        val map = OrderDetailsState().mapState

        assertTrue(map.markers.isEmpty())
        assertTrue(map.polylines.isEmpty())
        assertNull(map.camera)
    }

    @Test
    fun `points produce pickup and dropoff markers`() {
        val map = OrderDetailsState(order = uiOrder()).mapState

        assertEquals(listOf(MarkerId.Pickup, MarkerId.Dropoff), map.markers.map { it.id })
    }

    @Test
    fun `user location adds a user marker`() {
        val map = OrderDetailsState(order = uiOrder(), userLocation = user).mapState

        assertEquals(user, map.markers.single { it.id == MarkerId.User }.point)
    }

    @Test
    fun `order route is a primary polyline`() {
        val polyline = OrderDetailsState(route = orderRoute).mapState.polylines.single()

        assertEquals(PolylineId.Route, polyline.id)
        assertEquals(PolylineStyle.Primary, polyline.style)
        assertEquals(orderRoute.points, polyline.points)
    }

    @Test
    fun `user route is a secondary polyline`() {
        val polyline = OrderDetailsState(userRoute = userRoute).mapState.polylines.single()

        assertEquals(PolylineId.LiveRoute, polyline.id)
        assertEquals(PolylineStyle.Secondary, polyline.style)
    }

    @Test
    fun `before pickup the order route is primary and the live route secondary`() {
        val polylines = OrderDetailsState(route = orderRoute, userRoute = userRoute).mapState.polylines

        assertEquals(listOf(PolylineId.Route, PolylineId.LiveRoute), polylines.map { it.id })
        assertEquals(listOf(PolylineStyle.Primary, PolylineStyle.Secondary), polylines.map { it.style })
    }

    @Test
    fun `after pickup only the live route is shown as primary`() {
        val state = OrderDetailsState(route = orderRoute, userRoute = userRoute, isPickupReached = true)
        val polyline = state.mapState.polylines.single()

        assertEquals(PolylineId.LiveRoute, polyline.id)
        assertEquals(PolylineStyle.Primary, polyline.style)
        assertEquals(userRoute.points, polyline.points)
    }

    @Test
    fun `after pickup without a live route the order route is the primary fallback`() {
        val polyline = OrderDetailsState(route = orderRoute, isPickupReached = true).mapState.polylines.single()

        assertEquals(PolylineId.Route, polyline.id)
        assertEquals(PolylineStyle.Primary, polyline.style)
    }

    @Test
    fun `camera request is passed through`() {
        val camera = MapCameraRequest(1L, listOf(pickup, dropoff))

        assertEquals(camera, OrderDetailsState(camera = camera).mapState.camera)
    }

    @Test
    fun `location is blocked when permission is denied or location is disabled`() {
        assertTrue(OrderDetailsState(locationAccess = LocationAccess.PermissionDenied).isLocationBlocked)
        assertTrue(OrderDetailsState(locationAccess = LocationAccess.LocationDisabled).isLocationBlocked)
    }

    @Test
    fun `location is not blocked while checking or available`() {
        assertFalse(OrderDetailsState(locationAccess = LocationAccess.Checking).isLocationBlocked)
        assertFalse(OrderDetailsState(locationAccess = LocationAccess.Available).isLocationBlocked)
    }
}
