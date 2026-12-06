package uz.muzaffariy.btstask.presentation.feature.orderdetails

import uz.muzaffariy.btstask.core.base.BaseEvent
import uz.muzaffariy.btstask.core.base.BaseIntent
import uz.muzaffariy.btstask.core.base.BaseState
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus
import uz.muzaffariy.btstask.presentation.map.MapCameraRequest
import uz.muzaffariy.btstask.presentation.map.MapMarker
import uz.muzaffariy.btstask.presentation.map.MapPolyline
import uz.muzaffariy.btstask.presentation.map.MapState
import uz.muzaffariy.btstask.presentation.map.MarkerId
import uz.muzaffariy.btstask.presentation.map.PolylineId
import uz.muzaffariy.btstask.presentation.map.PolylineStyle
import uz.muzaffariy.btstask.presentation.model.LocationAccess
import uz.muzaffariy.btstask.presentation.model.UiOrderM

/** Failures of the order route, shown in the details panel. */
internal enum class OrderDetailsMessage { RouteNotFound, RouteFailed }

/**
 * @property order sheet content; null until the order is loaded.
 * @property isNotFound the order does not exist (any more).
 * @property route pickup to dropoff road route.
 * @property userLocation last known position of the user.
 * @property isPickupReached the user got within pickup range; latches so the live route targets the dropoff.
 * @property userRoute live route from the user to the pickup, or to the dropoff once the pickup is reached.
 */
internal data class OrderDetailsState(
    val isLoading: Boolean = true,
    val isNotFound: Boolean = false,
    val order: UiOrderM? = null,
    val locationAccess: LocationAccess = LocationAccess.Checking,
    val route: DomainRouteM? = null,
    val isRouteLoading: Boolean = false,
    val routeMessage: OrderDetailsMessage? = null,
    val userLocation: DomainGeoPointM? = null,
    val isPickupReached: Boolean = false,
    val userRoute: DomainRouteM? = null,
    val camera: MapCameraRequest? = null,
) : BaseState {
    /** Map content derived from the order points, the routes and the live user position. */
    val mapState: MapState
        get() =
            MapState(
                markers =
                    listOfNotNull(
                        order?.pickup?.point?.let { MapMarker(MarkerId.Pickup, it, hasHalo = false) },
                        order?.dropoff?.point?.let { MapMarker(MarkerId.Dropoff, it) },
                        userLocation?.let { MapMarker(MarkerId.User, it) },
                    ),
                polylines = polylines,
                camera = camera,
            )

    /**
     * Before the pickup: order route in green plus a grey live route to the pickup. After it: the live route
     * to the dropoff in green, with the order route as a fallback until that first route arrives.
     */
    private val polylines: List<MapPolyline>
        get() {
            val orderRoute = route?.let { MapPolyline(PolylineId.Route, it.points, PolylineStyle.Primary) }
            val style = if (isPickupReached) PolylineStyle.Primary else PolylineStyle.Secondary
            val liveRoute = userRoute?.let { MapPolyline(PolylineId.LiveRoute, it.points, style) }
            return if (isPickupReached) listOfNotNull(liveRoute ?: orderRoute) else listOfNotNull(orderRoute, liveRoute)
        }

    val isLocationBlocked: Boolean
        get() =
            locationAccess == LocationAccess.PermissionDenied || locationAccess == LocationAccess.LocationDisabled
}

internal sealed interface OrderDetailsIntent : BaseIntent {
    /** The screen became visible (ON_START): check permission and GPS, start live tracking. */
    data object ScreenStarted : OrderDetailsIntent

    /** The screen left the foreground (ON_STOP): stop live tracking so GPS is released. */
    data object ScreenStopped : OrderDetailsIntent

    data class LocationPermissionResult(
        val status: LocationPermissionStatus,
    ) : OrderDetailsIntent

    data object OpenSettingsClicked : OrderDetailsIntent

    data object RetryRouteClicked : OrderDetailsIntent

    data object BackClicked : OrderDetailsIntent
}

internal sealed interface OrderDetailsEvent : BaseEvent {
    data object RequestLocationPermission : OrderDetailsEvent

    data object OpenAppSettings : OrderDetailsEvent

    data object NavigateBack : OrderDetailsEvent
}
