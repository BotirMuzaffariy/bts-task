package uz.muzaffariy.btstask.domain.usecase

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.service.MapServiceException
import uz.muzaffariy.btstask.fake.FakeRouteProvider
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class TrackRouteToDestinationUseCaseTest {
    private val destination = DomainGeoPointM(41.35, 69.30)
    private val start = DomainGeoPointM(41.30, 69.25)
    private val routeProvider = FakeRouteProvider()
    private val locations = MutableSharedFlow<DomainGeoPointM>(extraBufferCapacity = BUFFER_CAPACITY)
    private val results = mutableListOf<RouteToDestinationResult>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun routeFrom(origin: DomainGeoPointM) = DomainRouteM(listOf(origin, destination), distanceMeters = 100.0)

    /** Latitude offset of 0.0001 degrees is about 11 meters. */
    private fun northOf(
        point: DomainGeoPointM,
        latitudeDegrees: Double,
    ) = point.copy(latitude = point.latitude + latitudeDegrees)

    private fun TestScope.startTracking() {
        routeProvider.onBuildRoute = { from, _ -> routeFrom(from) }
        backgroundScope.launch {
            TrackRouteToDestinationUseCase(routeProvider)(locations, destination).collect { results += it }
        }
        runCurrent()
    }

    private fun TestScope.send(location: DomainGeoPointM) {
        locations.tryEmit(location)
        runCurrent()
    }

    @Test
    fun `first location triggers a calculation and emits the built route`() =
        runTest {
            startTracking()

            send(start)

            assertEquals(listOf<RouteToDestinationResult>(RouteToDestinationResult.Built(routeFrom(start))), results)
        }

    @Test
    fun `location closer than the threshold does not trigger a new calculation`() =
        runTest {
            startTracking()
            send(start)

            send(northOf(start, SMALL_STEP_DEGREES))

            assertEquals(listOf(start), routeProvider.requestedOrigins)
        }

    @Test
    fun `location beyond the threshold triggers a new calculation`() =
        runTest {
            startTracking()
            send(start)
            val farLocation = northOf(start, LARGE_STEP_DEGREES)

            send(farLocation)

            assertEquals(listOf(start, farLocation), routeProvider.requestedOrigins)
            assertEquals(RouteToDestinationResult.Built(routeFrom(farLocation)), results.last())
        }

    @Test
    fun `small moves accumulate relative to the last calculation point`() =
        runTest {
            startTracking()
            send(start)
            val steps = (1..STEPS_TO_RECALCULATE).map { northOf(start, it * MEDIUM_STEP_DEGREES) }

            steps.forEach { send(it) }

            assertEquals(listOf(start, steps.last()), routeProvider.requestedOrigins)
        }

    @Test
    fun `missing route emits not found`() =
        runTest {
            startTracking()
            routeProvider.onBuildRoute = { _, _ -> null }

            send(start)

            assertEquals(listOf<RouteToDestinationResult>(RouteToDestinationResult.NotFound), results)
        }

    @Test
    fun `map service failure emits failed and the next qualifying location still works`() =
        runTest {
            startTracking()
            routeProvider.onBuildRoute = { _, _ -> throw MapServiceException("offline") }
            send(start)
            routeProvider.onBuildRoute = { from, _ -> routeFrom(from) }
            val nextLocation = northOf(start, LARGE_STEP_DEGREES)

            send(nextLocation)

            assertEquals(
                listOf(RouteToDestinationResult.Failed, RouteToDestinationResult.Built(routeFrom(nextLocation))),
                results,
            )
        }

    @Test
    fun `slow calculation is cancelled when a newer qualifying location arrives`() =
        runTest {
            startTracking()
            val release = CompletableDeferred<Unit>()
            routeProvider.onBuildRoute = { from, _ ->
                if (from == start) release.await()
                routeFrom(from)
            }
            send(start)
            val newerLocation = northOf(start, LARGE_STEP_DEGREES)

            send(newerLocation)

            assertEquals(
                listOf<RouteToDestinationResult>(RouteToDestinationResult.Built(routeFrom(newerLocation))),
                results,
            )
            assertEquals(1, routeProvider.cancelledCallCount)
        }

    private companion object {
        const val BUFFER_CAPACITY = 64
        const val SMALL_STEP_DEGREES = 0.0001
        const val MEDIUM_STEP_DEGREES = 0.00018
        const val LARGE_STEP_DEGREES = 0.001
        const val STEPS_TO_RECALCULATE = 3
    }
}
