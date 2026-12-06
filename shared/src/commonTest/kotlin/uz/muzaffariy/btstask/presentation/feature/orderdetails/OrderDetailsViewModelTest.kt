package uz.muzaffariy.btstask.presentation.feature.orderdetails

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus
import uz.muzaffariy.btstask.domain.service.MapServiceException
import uz.muzaffariy.btstask.domain.usecase.TrackRouteToDestinationUseCase
import uz.muzaffariy.btstask.fake.FakeLocationAvailability
import uz.muzaffariy.btstask.fake.FakeLocationTracker
import uz.muzaffariy.btstask.fake.FakeOrderRepository
import uz.muzaffariy.btstask.fake.FakeRouteProvider
import uz.muzaffariy.btstask.presentation.map.MapCameraRequest
import uz.muzaffariy.btstask.presentation.map.MarkerId
import uz.muzaffariy.btstask.presentation.map.PolylineStyle
import uz.muzaffariy.btstask.presentation.mapper.OrderUiMapper
import uz.muzaffariy.btstask.presentation.mapper.domainOrder
import uz.muzaffariy.btstask.presentation.model.LocationAccess
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OrderDetailsViewModelTest {
    private val repository = FakeOrderRepository()
    private val routeProvider = FakeRouteProvider()
    private val tracker = FakeLocationTracker()
    private val availability = FakeLocationAvailability()

    private val order = domainOrder(id = ORDER_ID)
    private val pickup = order.pickup.point
    private val dropoff = order.dropoff.point
    private val orderRoute = DomainRouteM(listOf(pickup, dropoff), 1000.0)
    private val userRoute = DomainRouteM(listOf(USER_NEAR, dropoff), 500.0)
    private val toPickupRoute = DomainRouteM(listOf(USER_NEAR, pickup), 300.0)
    private val toDropoffRoute = DomainRouteM(listOf(AT_PICKUP, dropoff), 900.0)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        routeProvider.onBuildRoute = { from, _ -> if (from == pickup) orderRoute else userRoute }
        repository.setOrder(ORDER_ID, order)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        OrderDetailsViewModel(
            orderId = ORDER_ID,
            orderRepository = repository,
            routeProvider = routeProvider,
            locationTracker = tracker,
            locationAvailability = availability,
            trackRouteToDestination = TrackRouteToDestinationUseCase(routeProvider),
            uiMapper = OrderUiMapper(),
        )

    @Test
    fun `initial state is loading`() =
        runTest {
            val state = viewModel().state.value

            assertTrue(state.isLoading)
            assertNull(state.order)
        }

    @Test
    fun `loaded order is mapped to ui model`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isLoading)
            assertFalse(state.isNotFound)
            assertEquals(OrderUiMapper().map(order), state.order)
            assertEquals(pickup, state.order?.pickup?.point)
            assertEquals(dropoff, state.order?.dropoff?.point)
        }

    @Test
    fun `missing order shows not found`() =
        runTest {
            repository.setOrder(ORDER_ID, null)
            val viewModel = viewModel()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.isNotFound)
            assertFalse(state.isLoading)
            assertNull(state.order)
        }

    @Test
    fun `failing order stream shows not found`() =
        runTest {
            repository.observeFailure = IllegalStateException("db")
            val viewModel = viewModel()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isNotFound)
        }

    @Test
    fun `order route is built once from pickup to dropoff as primary polyline`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()

            val mapState = viewModel.state.value.mapState
            val polyline = mapState.polylines.single()
            assertEquals(PolylineStyle.Primary, polyline.style)
            assertEquals(orderRoute.points, polyline.points)
            assertEquals(listOf(pickup), routeProvider.requestedOrigins)
        }

    @Test
    fun `camera fits pickup and dropoff and is not reset when the order is re-emitted`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            val expected = MapCameraRequest(id = 1L, points = listOf(pickup, dropoff))
            assertEquals(expected, viewModel.state.value.camera)

            repository.setOrder(ORDER_ID, order.copy(distanceMeters = 5.0))
            advanceUntilIdle()

            assertEquals(expected, viewModel.state.value.camera)
            assertEquals(1, routeProvider.requestedOrigins.size)
        }

    @Test
    fun `missing order route shows route not found message`() =
        runTest {
            routeProvider.onBuildRoute = { _, _ -> null }
            val viewModel = viewModel()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(OrderDetailsMessage.RouteNotFound, state.routeMessage)
            assertFalse(state.isRouteLoading)
            assertNull(state.route)
        }

    @Test
    fun `route failure shows error and retry rebuilds the route`() =
        runTest {
            routeProvider.onBuildRoute = { _, _ -> throw MapServiceException("offline") }
            val viewModel = viewModel()
            advanceUntilIdle()
            assertEquals(OrderDetailsMessage.RouteFailed, viewModel.state.value.routeMessage)

            routeProvider.onBuildRoute = { _, _ -> orderRoute }
            viewModel.onIntent(OrderDetailsIntent.RetryRouteClicked)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertNull(state.routeMessage)
            assertEquals(orderRoute, state.route)
            assertEquals(2, routeProvider.requestedOrigins.size)
        }

    @Test
    fun `retry before the order is loaded does nothing`() =
        runTest {
            repository.setOrder(ORDER_ID, null)
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderDetailsIntent.RetryRouteClicked)
            advanceUntilIdle()

            assertTrue(routeProvider.requestedOrigins.isEmpty())
        }

    @Test
    fun `undetermined permission requests it once`() =
        runTest {
            availability.status = LocationPermissionStatus.NotDetermined
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            advanceUntilIdle()

            assertEquals(OrderDetailsEvent.RequestLocationPermission, viewModel.events.first())
            assertEquals(LocationAccess.Checking, viewModel.state.value.locationAccess)
        }

    @Test
    fun `denied permission blocks location and does not track`() =
        runTest {
            availability.status = LocationPermissionStatus.Denied
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            advanceUntilIdle()

            assertEquals(LocationAccess.PermissionDenied, viewModel.state.value.locationAccess)
            assertTrue(viewModel.state.value.isLocationBlocked)
            assertEquals(0, tracker.observeCallCount)
        }

    @Test
    fun `disabled gps blocks location and does not track`() =
        runTest {
            availability.isServiceEnabled = false
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            advanceUntilIdle()

            assertEquals(LocationAccess.LocationDisabled, viewModel.state.value.locationAccess)
            assertEquals(0, tracker.observeCallCount)
        }

    @Test
    fun `gps turned on while started clears the banner and starts tracking`() =
        runTest {
            availability.isServiceEnabled = false
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            advanceUntilIdle()

            availability.isServiceEnabled = true
            tracker.emit(USER_NEAR)
            advanceUntilIdle()

            assertEquals(LocationAccess.Available, viewModel.state.value.locationAccess)
            assertEquals(USER_NEAR, viewModel.state.value.userLocation)
        }

    @Test
    fun `permission granted from dialog starts tracking`() =
        runTest {
            availability.status = LocationPermissionStatus.NotDetermined
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            advanceUntilIdle()

            viewModel.onIntent(OrderDetailsIntent.LocationPermissionResult(LocationPermissionStatus.Granted))
            tracker.emit(USER_NEAR)
            advanceUntilIdle()

            assertEquals(LocationAccess.Available, viewModel.state.value.locationAccess)
            assertEquals(USER_NEAR, viewModel.state.value.userLocation)
        }

    @Test
    fun `tracking does not start before the screen is started`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderDetailsIntent.LocationPermissionResult(LocationPermissionStatus.Granted))
            advanceUntilIdle()

            assertEquals(0, tracker.observeCallCount)
        }

    @Test
    fun `user marker follows location fixes`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()
            tracker.emit(USER_FAR)
            advanceUntilIdle()

            val mapState = viewModel.state.value.mapState
            val marker = mapState.markers.single { it.id == MarkerId.User }
            assertEquals(USER_FAR, marker.point)
        }

    @Test
    fun `live route is a secondary polyline built from the user position`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()

            val polylines = viewModel.state.value.mapState.polylines
            assertEquals(listOf(PolylineStyle.Primary, PolylineStyle.Secondary), polylines.map { it.style })
            assertEquals(userRoute.points, polylines.last().points)
            assertEquals(listOf(pickup, USER_NEAR), routeProvider.requestedOrigins)
        }

    @Test
    fun `live route is not rebuilt for a move under 50 meters`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()

            tracker.emit(USER_NEAR_BY_20M)
            advanceUntilIdle()

            assertEquals(listOf(pickup, USER_NEAR), routeProvider.requestedOrigins)
            assertEquals(USER_NEAR_BY_20M, viewModel.state.value.userLocation)
        }

    @Test
    fun `live route is rebuilt after moving 50 meters or more`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()

            tracker.emit(USER_NEAR_BY_100M)
            advanceUntilIdle()

            assertEquals(listOf(pickup, USER_NEAR, USER_NEAR_BY_100M), routeProvider.requestedOrigins)
        }

    @Test
    fun `screen stopped releases the location provider and ignores later fixes`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()
            assertEquals(1, tracker.activeCollectorCount)

            viewModel.onIntent(OrderDetailsIntent.ScreenStopped)
            advanceUntilIdle()
            tracker.emit(USER_FAR)
            advanceUntilIdle()

            assertEquals(0, tracker.activeCollectorCount)
            assertEquals(USER_NEAR, viewModel.state.value.userLocation)
        }

    @Test
    fun `restarting the screen resumes tracking with a single collector`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStopped)
            advanceUntilIdle()

            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_FAR)
            advanceUntilIdle()

            assertEquals(1, tracker.activeCollectorCount)
            assertEquals(USER_FAR, viewModel.state.value.userLocation)
        }

    @Test
    fun `losing permission clears the user marker and live route and stops tracking`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()

            availability.status = LocationPermissionStatus.Denied
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertNull(state.userLocation)
            assertNull(state.userRoute)
            assertEquals(0, tracker.activeCollectorCount)
        }

    @Test
    fun `location stream failure keeps the screen alive`() =
        runTest {
            tracker.failure = IllegalStateException("gps")
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            advanceUntilIdle()

            assertNull(viewModel.state.value.userLocation)
            assertNotNull(viewModel.state.value.order)
        }

    @Test
    fun `live route is first built to the pickup`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()

            assertEquals(listOf(dropoff, pickup), routeProvider.requestedDestinations)
            assertFalse(viewModel.state.value.isPickupReached)
        }

    @Test
    fun `fix within 30 meters of pickup switches the live route to the dropoff`() =
        runTest {
            routeProvider.onBuildRoute = { _, to -> if (to == pickup) toPickupRoute else toDropoffRoute }
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()

            tracker.emit(AT_PICKUP)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.isPickupReached)
            assertEquals(pickup, routeProvider.requestedDestinations[routeProvider.requestedDestinations.size - 2])
            assertEquals(dropoff, routeProvider.requestedDestinations.last())
            assertEquals(toDropoffRoute, state.userRoute)
        }

    @Test
    fun `live route to the pickup is cleared when the pickup is reached`() =
        runTest {
            routeProvider.onBuildRoute = { _, to ->
                if (to == pickup) toPickupRoute else toDropoffRoute
            }
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(USER_NEAR)
            advanceUntilIdle()
            assertEquals(toPickupRoute, viewModel.state.value.userRoute)

            routeProvider.onBuildRoute = { _, to -> if (to == pickup) toPickupRoute else null }
            tracker.emit(AT_PICKUP)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isPickupReached)
            assertNull(viewModel.state.value.userRoute)
        }

    @Test
    fun `pickup reached stays true after moving away`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)
            tracker.emit(AT_PICKUP)
            advanceUntilIdle()

            tracker.emit(USER_FAR)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isPickupReached)
            assertEquals(dropoff, routeProvider.requestedDestinations.last())
        }

    @Test
    fun `fix 31 meters from pickup does not switch to the dropoff`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(OrderDetailsIntent.ScreenStarted)

            tracker.emit(NEAR_PICKUP_33M)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isPickupReached)
            assertEquals(pickup, routeProvider.requestedDestinations.last())
        }

    @Test
    fun `open settings click emits open app settings event`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(OrderDetailsIntent.OpenSettingsClicked)
            advanceUntilIdle()

            assertEquals(OrderDetailsEvent.OpenAppSettings, viewModel.events.first())
        }

    @Test
    fun `back click emits navigate back event`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(OrderDetailsIntent.BackClicked)
            advanceUntilIdle()

            assertEquals(OrderDetailsEvent.NavigateBack, viewModel.events.first())
        }

    private companion object {
        const val ORDER_ID = 7L
        val USER_NEAR = DomainGeoPointM(40.0, 68.0)

        // 0.0002 deg latitude is about 22 m, 0.001 deg about 111 m.
        val USER_NEAR_BY_20M = DomainGeoPointM(40.0002, 68.0)
        val USER_NEAR_BY_100M = DomainGeoPointM(40.001, 68.0)
        val USER_FAR = DomainGeoPointM(40.5, 68.5)

        // Pickup is (41.0, 69.0); 0.0001 deg latitude is about 11 m.
        val AT_PICKUP = DomainGeoPointM(41.0001, 69.0)
        val NEAR_PICKUP_33M = DomainGeoPointM(41.0003, 69.0)
    }
}
