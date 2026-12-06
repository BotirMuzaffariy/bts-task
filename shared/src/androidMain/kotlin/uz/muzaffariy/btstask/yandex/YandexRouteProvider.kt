package uz.muzaffariy.btstask.yandex

import com.yandex.mapkit.RequestPoint
import com.yandex.mapkit.RequestPointType
import com.yandex.mapkit.directions.DirectionsFactory
import com.yandex.mapkit.directions.driving.DrivingOptions
import com.yandex.mapkit.directions.driving.DrivingRoute
import com.yandex.mapkit.directions.driving.DrivingRouterType
import com.yandex.mapkit.directions.driving.DrivingSession
import com.yandex.mapkit.directions.driving.VehicleOptions
import com.yandex.mapkit.geometry.Point
import com.yandex.runtime.Error
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.service.MapServiceException
import uz.muzaffariy.btstask.domain.service.RouteProvider
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val ROUTES_COUNT = 1

/** [RouteProvider] backed by the MapKit driving router; the best (first) route is returned. */
internal class YandexRouteProvider : RouteProvider {
    private val router by lazy {
        DirectionsFactory.getInstance().createDrivingRouter(DrivingRouterType.COMBINED)
    }

    override suspend fun buildRoute(
        from: DomainGeoPointM,
        to: DomainGeoPointM,
    ): DomainRouteM? =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                // The cancellation handler keeps the listener and session strongly reachable (MapKit only
                // holds the listener weakly) and cancels the request when the coroutine is cancelled.
                val listener = FirstRouteListener(continuation)
                val session =
                    router.requestRoutes(
                        listOf(from.toRequestPoint(), to.toRequestPoint()),
                        DrivingOptions().setRoutesCount(ROUTES_COUNT),
                        VehicleOptions(),
                        listener,
                    )
                continuation.invokeOnCancellation { session.cancel() }
            }
        }

    private fun DomainGeoPointM.toRequestPoint() =
        RequestPoint(Point(latitude, longitude), RequestPointType.WAYPOINT, null, null, null)

    private class FirstRouteListener(
        private val continuation: CancellableContinuation<DomainRouteM?>,
    ) : DrivingSession.DrivingRouteListener {
        override fun onDrivingRoutes(routes: MutableList<DrivingRoute>) {
            continuation.resume(routes.firstOrNull()?.toDomainRoute())
        }

        override fun onDrivingRoutesError(error: Error) {
            continuation.resumeWithException(MapServiceException("Yandex routing failed: $error"))
        }
    }
}

private fun DrivingRoute.toDomainRoute() =
    DomainRouteM(
        points = geometry.points.map { DomainGeoPointM(it.latitude, it.longitude) },
        distanceMeters = metadata.weight.distance.value,
    )
