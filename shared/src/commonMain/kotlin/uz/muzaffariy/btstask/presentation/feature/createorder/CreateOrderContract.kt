package uz.muzaffariy.btstask.presentation.feature.createorder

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

/** The two address fields of the form; each one is linked to a map marker. */
internal enum class OrderPointField { Pickup, Dropoff }

/** Texts the screen can show, kept as types so the ViewModel never holds raw strings. */
internal enum class CreateOrderMessage {
    LocationTimeout,
    AddressNotFound,
    GeocodingFailed,
    RouteNotFound,
    RouteFailed,
    FillBothFields,
    RouteMissing,
    SaveFailed,
}

/** What the screen may do with the device location right now. */
internal enum class LocationAccess {
    Checking,
    PermissionDenied,
    LocationDisabled,
    Available,
}

/**
 * One address field and its marker.
 *
 * @property text what the field shows; typed by the user or filled by reverse geocoding.
 * @property subtitle locality of the resolved address, stored with the order.
 * @property point marker position; null until the address is known.
 * @property isLoading locating, reverse or forward geocoding is in progress.
 */
internal data class AddressFieldState(
    val text: String = "",
    val subtitle: String = "",
    val point: DomainGeoPointM? = null,
    val isLoading: Boolean = false,
    val message: CreateOrderMessage? = null,
)

internal data class CreateOrderState(
    val locationAccess: LocationAccess = LocationAccess.Checking,
    val pickup: AddressFieldState = AddressFieldState(),
    val dropoff: AddressFieldState = AddressFieldState(),
    val route: DomainRouteM? = null,
    val distanceText: String? = null,
    val isRouteLoading: Boolean = false,
    val routeMessage: CreateOrderMessage? = null,
    val camera: MapCameraRequest? = null,
    val isSaving: Boolean = false,
) : BaseState {
    /** Map content derived from the fields and the route. */
    val mapState: MapState
        get() =
            MapState(
                markers =
                    listOfNotNull(
                        pickup.point?.let { MapMarker(MarkerId.Pickup, it, isDraggable = true) },
                        dropoff.point?.let { MapMarker(MarkerId.Dropoff, it, isDraggable = true) },
                    ),
                polylines =
                    listOfNotNull(
                        route?.let { MapPolyline(PolylineId.Route, it.points, PolylineStyle.Primary) },
                    ),
                camera = camera,
            )

    val isLocationBlocked: Boolean
        get() =
            locationAccess == LocationAccess.PermissionDenied || locationAccess == LocationAccess.LocationDisabled
}

internal sealed interface CreateOrderIntent : BaseIntent {
    /** The screen started or returned to the foreground: re-check permission and GPS. */
    data object ScreenResumed : CreateOrderIntent

    data class LocationPermissionResult(
        val status: LocationPermissionStatus,
    ) : CreateOrderIntent

    data object OpenSettingsClicked : CreateOrderIntent

    data class AddressTextChanged(
        val field: OrderPointField,
        val text: String,
    ) : CreateOrderIntent

    data class MarkerDragged(
        val markerId: MarkerId,
        val point: DomainGeoPointM,
    ) : CreateOrderIntent

    data object RetryRouteClicked : CreateOrderIntent

    data object ConfirmClicked : CreateOrderIntent

    data object BackClicked : CreateOrderIntent
}

internal sealed interface CreateOrderEvent : BaseEvent {
    data object RequestLocationPermission : CreateOrderEvent

    data object OpenAppSettings : CreateOrderEvent

    data object NavigateToOrderList : CreateOrderEvent

    data object OrderCreated : CreateOrderEvent

    data class ShowMessage(
        val message: CreateOrderMessage,
    ) : CreateOrderEvent
}
