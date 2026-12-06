package uz.muzaffariy.btstask.presentation.feature.createorder

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus
import uz.muzaffariy.btstask.domain.service.MapServiceException
import uz.muzaffariy.btstask.domain.usecase.CreateOrderUseCase
import uz.muzaffariy.btstask.fake.FakeGeocoder
import uz.muzaffariy.btstask.fake.FakeLocationAvailability
import uz.muzaffariy.btstask.fake.FakeLocationTracker
import uz.muzaffariy.btstask.fake.FakeOrderNumberGenerator
import uz.muzaffariy.btstask.fake.FakeOrderRepository
import uz.muzaffariy.btstask.fake.FakeRouteProvider
import uz.muzaffariy.btstask.presentation.map.MarkerId
import uz.muzaffariy.btstask.presentation.model.LocationAccess
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CreateOrderViewModelTest {
    private val availability = FakeLocationAvailability()
    private val tracker = FakeLocationTracker()
    private val geocoder = FakeGeocoder()
    private val routes = FakeRouteProvider()
    private val repository = FakeOrderRepository()
    private val numberGenerator = FakeOrderNumberGenerator(listOf(DomainOrderNumberM("F00001")))
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_700_000_000_000)
        }

    private val gps = DomainGeoPointM(41.30, 69.27)
    private val pickupPoint = DomainGeoPointM(41.31, 69.28)
    private val dropoffPoint = DomainGeoPointM(41.32, 69.29)
    private val pickupAddress = DomainAddressM("Amir Temur 1", "Tashkent", pickupPoint)
    private val dropoffAddress = DomainAddressM("Navoi 5", "Tashkent", dropoffPoint)
    private val route = DomainRouteM(listOf(pickupPoint, dropoffPoint), distanceMeters = 1_234.5)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        geocoder.onReverse = { point -> if (point == dropoffPoint) dropoffAddress else pickupAddress }
        routes.onBuildRoute = { _, _ -> route }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        CreateOrderViewModel(
            locationAvailability = availability,
            locationTracker = tracker,
            geocoder = geocoder,
            routeProvider = routes,
            createOrder = CreateOrderUseCase(repository, numberGenerator, clock),
            uiMapper = CreateOrderUiMapper(),
        )

    private fun TestScope.collectEvents(viewModel: CreateOrderViewModel): List<CreateOrderEvent> {
        val events = mutableListOf<CreateOrderEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        return events
    }

    /** Resumes with granted permission and lets the GPS fix resolve into the pickup. */
    private fun TestScope.locatePickup(viewModel: CreateOrderViewModel) {
        tracker.emit(gps)
        viewModel.onIntent(CreateOrderIntent.ScreenResumed)
        runCurrent()
    }

    /** Pickup from GPS, dropoff by dragging; route is built. */
    private fun TestScope.fillBothPoints(viewModel: CreateOrderViewModel) {
        locatePickup(viewModel)
        viewModel.onIntent(CreateOrderIntent.MarkerDragged(MarkerId.Dropoff, dropoffPoint))
        runCurrent()
    }

    @Test
    fun `undetermined permission requests it once`() =
        runTest {
            availability.status = LocationPermissionStatus.NotDetermined
            val viewModel = viewModel()
            val events = collectEvents(viewModel)

            viewModel.onIntent(CreateOrderIntent.ScreenResumed)
            viewModel.onIntent(CreateOrderIntent.ScreenResumed)
            runCurrent()

            assertEquals(listOf<CreateOrderEvent>(CreateOrderEvent.RequestLocationPermission), events)
        }

    @Test
    fun `denied permission result blocks location`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.LocationPermissionResult(LocationPermissionStatus.Denied))

            assertEquals(LocationAccess.PermissionDenied, viewModel.state.value.locationAccess)
        }

    @Test
    fun `disabled gps shows the disabled state and does not locate`() =
        runTest {
            availability.isServiceEnabled = false
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.ScreenResumed)
            runCurrent()

            assertEquals(LocationAccess.LocationDisabled, viewModel.state.value.locationAccess)
            assertEquals(0, tracker.observeCallCount)
        }

    @Test
    fun `gps turned on while resumed makes location available`() =
        runTest {
            availability.isServiceEnabled = false
            val viewModel = viewModel()
            viewModel.onIntent(CreateOrderIntent.ScreenResumed)
            runCurrent()

            availability.isServiceEnabled = true
            runCurrent()

            assertEquals(LocationAccess.Available, viewModel.state.value.locationAccess)
        }

    @Test
    fun `open settings click emits the settings event`() =
        runTest {
            val viewModel = viewModel()
            val events = collectEvents(viewModel)

            viewModel.onIntent(CreateOrderIntent.OpenSettingsClicked)
            runCurrent()

            assertEquals(listOf<CreateOrderEvent>(CreateOrderEvent.OpenAppSettings), events)
        }

    @Test
    fun `back click emits navigate to list`() =
        runTest {
            val viewModel = viewModel()
            val events = collectEvents(viewModel)

            viewModel.onIntent(CreateOrderIntent.BackClicked)
            runCurrent()

            assertEquals(listOf<CreateOrderEvent>(CreateOrderEvent.NavigateToOrderList), events)
        }

    @Test
    fun `pickup shows loading while waiting for the first fix`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.ScreenResumed)
            runCurrent()

            assertEquals(LocationAccess.Available, viewModel.state.value.locationAccess)
            assertTrue(viewModel.state.value.pickup.isLoading)
        }

    @Test
    fun `first fix becomes pickup with reverse geocoded text`() =
        runTest {
            val viewModel = viewModel()

            locatePickup(viewModel)

            val pickup = viewModel.state.value.pickup
            assertEquals(gps, geocoder.reverseCalls.single())
            assertEquals("Amir Temur 1", pickup.text)
            assertEquals("Tashkent", pickup.subtitle)
            assertFalse(pickup.isLoading)
        }

    @Test
    fun `pickup stays loading while reverse geocoding is pending`() =
        runTest {
            geocoder.onReverse = { awaitCancellation() }
            val viewModel = viewModel()

            locatePickup(viewModel)

            assertEquals(gps, viewModel.state.value.pickup.point)
            assertTrue(viewModel.state.value.pickup.isLoading)
        }

    @Test
    fun `missing first fix times out with a message`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onIntent(CreateOrderIntent.ScreenResumed)

            advanceTimeBy(15_001)
            runCurrent()

            val pickup = viewModel.state.value.pickup
            assertEquals(CreateOrderMessage.LocationTimeout, pickup.message)
            assertFalse(pickup.isLoading)
        }

    @Test
    fun `failing location flow ends with a timeout style message`() =
        runTest {
            tracker.failure = IllegalStateException("boom")
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.ScreenResumed)
            runCurrent()

            assertEquals(CreateOrderMessage.LocationTimeout, viewModel.state.value.pickup.message)
        }

    @Test
    fun `typing forward geocodes only after the debounce`() =
        runTest {
            geocoder.onForward = { dropoffAddress }
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, "Navoi"))
            advanceTimeBy(599)
            runCurrent()
            assertEquals(emptyList(), geocoder.forwardCalls)

            advanceTimeBy(1)
            runCurrent()
            assertEquals(listOf("Navoi"), geocoder.forwardCalls)
        }

    @Test
    fun `dropoff text is geocoded near the pickup point`() =
        runTest {
            geocoder.onForward = { dropoffAddress }
            val viewModel = viewModel()
            locatePickup(viewModel)

            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, "Chorsu"))
            advanceTimeBy(600)
            runCurrent()

            assertEquals(listOf<DomainGeoPointM?>(gps), geocoder.forwardNearCalls)
        }

    @Test
    fun `geocoding without another point passes no near hint`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, "Chorsu"))
            advanceTimeBy(600)
            runCurrent()

            assertEquals(listOf<DomainGeoPointM?>(null), geocoder.forwardNearCalls)
        }

    @Test
    fun `new keystroke restarts the debounce`() =
        runTest {
            geocoder.onForward = { dropoffAddress }
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, "Nav"))
            advanceTimeBy(400)
            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, "Navoi"))
            advanceTimeBy(1_000)
            runCurrent()

            assertEquals(listOf("Navoi"), geocoder.forwardCalls)
        }

    @Test
    fun `forward geocode moves the point and keeps the typed text`() =
        runTest {
            geocoder.onForward = { dropoffAddress }
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, "navoi"))
            advanceTimeBy(600)
            runCurrent()

            val dropoff = viewModel.state.value.dropoff
            assertEquals(dropoffPoint, dropoff.point)
            assertEquals("navoi", dropoff.text)
        }

    @Test
    fun `forward geocode without match shows address not found`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, "zzz"))
            advanceTimeBy(600)
            runCurrent()

            assertEquals(CreateOrderMessage.AddressNotFound, viewModel.state.value.dropoff.message)
            assertNull(viewModel.state.value.dropoff.point)
        }

    @Test
    fun `geocoder failure shows a field error`() =
        runTest {
            geocoder.onForward = { throw MapServiceException("offline") }
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, "Navoi"))
            advanceTimeBy(600)
            runCurrent()

            val dropoff = viewModel.state.value.dropoff
            assertEquals(CreateOrderMessage.GeocodingFailed, dropoff.message)
            assertFalse(dropoff.isLoading)
        }

    @Test
    fun `reverse geocoded text does not trigger forward geocoding`() =
        runTest {
            val viewModel = viewModel()

            locatePickup(viewModel)
            advanceTimeBy(2_000)
            runCurrent()

            assertEquals(emptyList(), geocoder.forwardCalls)
        }

    @Test
    fun `dragging a marker reverse geocodes and updates the text`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.MarkerDragged(MarkerId.Dropoff, dropoffPoint))
            runCurrent()

            val dropoff = viewModel.state.value.dropoff
            assertEquals(dropoffPoint, dropoff.point)
            assertEquals("Navoi 5", dropoff.text)
        }

    @Test
    fun `dragging the user marker is ignored`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(CreateOrderIntent.MarkerDragged(MarkerId.User, dropoffPoint))
            runCurrent()

            assertEquals(emptyList(), geocoder.reverseCalls)
        }

    @Test
    fun `both points build a route`() =
        runTest {
            val viewModel = viewModel()

            fillBothPoints(viewModel)

            assertEquals(route, viewModel.state.value.route)
            assertFalse(viewModel.state.value.isRouteLoading)
        }

    @Test
    fun `only one point builds no route`() =
        runTest {
            val viewModel = viewModel()

            locatePickup(viewModel)

            assertNull(viewModel.state.value.route)
            assertEquals(emptyList(), routes.requestedOrigins)
        }

    @Test
    fun `route not found shows a message`() =
        runTest {
            routes.onBuildRoute = { _, _ -> null }
            val viewModel = viewModel()

            fillBothPoints(viewModel)

            assertEquals(CreateOrderMessage.RouteNotFound, viewModel.state.value.routeMessage)
            assertNull(viewModel.state.value.route)
        }

    @Test
    fun `route service failure shows error and retry rebuilds the route`() =
        runTest {
            routes.onBuildRoute = { _, _ -> throw MapServiceException("offline") }
            val viewModel = viewModel()
            fillBothPoints(viewModel)
            assertEquals(CreateOrderMessage.RouteFailed, viewModel.state.value.routeMessage)

            routes.onBuildRoute = { _, _ -> route }
            viewModel.onIntent(CreateOrderIntent.RetryRouteClicked)
            runCurrent()

            assertNull(viewModel.state.value.routeMessage)
            assertEquals(route, viewModel.state.value.route)
        }

    @Test
    fun `clearing a field removes its point and the route`() =
        runTest {
            val viewModel = viewModel()
            fillBothPoints(viewModel)

            viewModel.onIntent(CreateOrderIntent.AddressTextChanged(OrderPointField.Dropoff, ""))

            assertNull(viewModel.state.value.dropoff.point)
            assertNull(viewModel.state.value.route)
        }

    @Test
    fun `confirm with empty form reports missing fields`() =
        runTest {
            val viewModel = viewModel()
            val events = collectEvents(viewModel)

            viewModel.onIntent(CreateOrderIntent.ConfirmClicked)
            runCurrent()

            assertEquals(
                listOf<CreateOrderEvent>(CreateOrderEvent.ShowMessage(CreateOrderMessage.FillBothFields)),
                events,
            )
            assertEquals(CreateOrderMessage.FillBothFields, viewModel.state.value.pickup.message)
            assertEquals(CreateOrderMessage.FillBothFields, viewModel.state.value.dropoff.message)
            assertEquals(emptyList(), repository.insertedOrders)
            assertFalse(viewModel.state.value.isSaving)
        }

    @Test
    fun `confirm without a route reports route missing`() =
        runTest {
            routes.onBuildRoute = { _, _ -> null }
            val viewModel = viewModel()
            val events = collectEvents(viewModel)
            fillBothPoints(viewModel)

            viewModel.onIntent(CreateOrderIntent.ConfirmClicked)
            runCurrent()

            assertEquals(
                listOf<CreateOrderEvent>(CreateOrderEvent.ShowMessage(CreateOrderMessage.RouteMissing)),
                events,
            )
        }

    @Test
    fun `confirm saves the order emits created and resets the form`() =
        runTest {
            val viewModel = viewModel()
            val events = collectEvents(viewModel)
            fillBothPoints(viewModel)

            viewModel.onIntent(CreateOrderIntent.ConfirmClicked)
            runCurrent()

            val order = repository.insertedOrders.single()
            assertEquals("Amir Temur 1", order.pickup.title)
            assertEquals("Navoi 5", order.dropoff.title)
            assertEquals(1_234.5, order.distanceMeters)
            assertEquals(listOf<CreateOrderEvent>(CreateOrderEvent.OrderCreated), events)
            assertEquals(CreateOrderState(locationAccess = LocationAccess.Available), viewModel.state.value)
        }
}
