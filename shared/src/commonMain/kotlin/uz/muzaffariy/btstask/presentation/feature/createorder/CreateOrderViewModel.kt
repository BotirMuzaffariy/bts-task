package uz.muzaffariy.btstask.presentation.feature.createorder

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import uz.muzaffariy.btstask.core.base.BaseViewModel
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.service.Geocoder
import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus
import uz.muzaffariy.btstask.domain.service.LocationTracker
import uz.muzaffariy.btstask.domain.service.MapServiceException
import uz.muzaffariy.btstask.domain.service.RouteProvider
import uz.muzaffariy.btstask.domain.usecase.CreateOrderResult
import uz.muzaffariy.btstask.domain.usecase.CreateOrderUseCase
import uz.muzaffariy.btstask.presentation.map.MapCameraRequest
import uz.muzaffariy.btstask.presentation.map.MarkerId
import uz.muzaffariy.btstask.presentation.model.LocationAccess

private const val ADDRESS_DEBOUNCE_MILLIS = 600L
private const val FIRST_FIX_TIMEOUT_MILLIS = 15_000L
private const val POINT_ZOOM = 16f

/** Many small handlers, one per intent or async step; splitting them would only scatter the shared job state. */
@Suppress("TooManyFunctions")
internal class CreateOrderViewModel(
    private val locationAvailability: LocationAvailability,
    private val locationTracker: LocationTracker,
    private val geocoder: Geocoder,
    private val routeProvider: RouteProvider,
    private val createOrder: CreateOrderUseCase,
    private val uiMapper: CreateOrderUiMapper,
) : BaseViewModel<CreateOrderState, CreateOrderIntent, CreateOrderEvent>(CreateOrderState()) {
    private val addressJobs = mutableMapOf<OrderPointField, Job>()
    private var locateJob: Job? = null
    private var routeJob: Job? = null
    private var serviceWatchJob: Job? = null
    private var nextCameraId = 0L
    private var isPermissionRequestPending = false

    override fun onIntent(intent: CreateOrderIntent) {
        when (intent) {
            CreateOrderIntent.ScreenResumed -> {
                applyPermissionStatus(locationAvailability.permissionStatus())
                watchLocationService()
            }
            CreateOrderIntent.ScreenPaused -> {
                serviceWatchJob?.cancel()
                serviceWatchJob = null
            }
            is CreateOrderIntent.LocationPermissionResult -> {
                isPermissionRequestPending = false
                applyPermissionStatus(intent.status)
            }
            CreateOrderIntent.OpenSettingsClicked -> sendEvent(CreateOrderEvent.OpenAppSettings)
            is CreateOrderIntent.AddressTextChanged -> onAddressTextChanged(intent.field, intent.text)
            is CreateOrderIntent.MarkerDragged -> onMarkerDragged(intent.markerId, intent.point)
            CreateOrderIntent.RetryRouteClicked -> requestRoute()
            CreateOrderIntent.ConfirmClicked -> confirm()
            CreateOrderIntent.BackClicked -> sendEvent(CreateOrderEvent.NavigateToOrderList)
        }
    }

    private fun applyPermissionStatus(status: LocationPermissionStatus) {
        when (status) {
            LocationPermissionStatus.NotDetermined -> requestPermissionOnce()
            LocationPermissionStatus.Denied -> {
                stopLocating()
                updateState { copy(locationAccess = LocationAccess.PermissionDenied) }
            }
            LocationPermissionStatus.Granted ->
                if (locationAvailability.isLocationServiceEnabled()) {
                    updateState { copy(locationAccess = LocationAccess.Available) }
                    locatePickupIfNeeded()
                } else {
                    stopLocating()
                    updateState { copy(locationAccess = LocationAccess.LocationDisabled) }
                }
        }
    }

    /** The system location switch can flip without the screen pausing (Quick Settings), so re-check on change. */
    private fun watchLocationService() {
        serviceWatchJob?.cancel()
        serviceWatchJob =
            locationAvailability
                .observeLocationServiceEnabled()
                .distinctUntilChanged()
                .drop(1)
                .onEach { applyPermissionStatus(locationAvailability.permissionStatus()) }
                .launchIn(viewModelScope)
    }

    /** Guards against re-asking on every resume while the system dialog is still open. */
    private fun requestPermissionOnce() {
        if (isPermissionRequestPending) return
        isPermissionRequestPending = true
        sendEvent(CreateOrderEvent.RequestLocationPermission)
    }

    private fun stopLocating() {
        locateJob?.cancel()
        locateJob = null
        updateField(OrderPointField.Pickup) { if (point == null && text.isBlank()) copy(isLoading = false) else this }
    }

    private fun locatePickupIfNeeded() {
        val pickup = currentState.pickup
        if (pickup.point != null || pickup.text.isNotBlank() || locateJob?.isActive == true) return
        updateField(OrderPointField.Pickup) { copy(isLoading = true, message = null) }
        locateJob =
            viewModelScope.launch {
                val fix =
                    withTimeoutOrNull(FIRST_FIX_TIMEOUT_MILLIS) {
                        locationTracker.observeLocation().catch { }.firstOrNull()
                    }
                val pickupNow = currentState.pickup
                when {
                    fix == null ->
                        updateField(OrderPointField.Pickup) {
                            copy(isLoading = false, message = CreateOrderMessage.LocationTimeout)
                        }
                    // The user chose a pickup while waiting for GPS; theirs wins.
                    pickupNow.point != null || pickupNow.text.isNotBlank() ->
                        updateField(OrderPointField.Pickup) { copy(isLoading = false) }
                    else -> resolvePoint(OrderPointField.Pickup, fix, moveCamera = true)
                }
            }
    }

    private fun onAddressTextChanged(
        field: OrderPointField,
        text: String,
    ) {
        addressJobs[field]?.cancel()
        if (field == OrderPointField.Pickup) stopLocating()
        if (text.isBlank()) {
            updateField(field) { AddressFieldState(text = text) }
            requestRoute()
            return
        }
        updateField(field) { copy(text = text, isLoading = false, message = null) }
        addressJobs[field] =
            viewModelScope.launch {
                delay(ADDRESS_DEBOUNCE_MILLIS)
                forwardGeocode(field, text)
            }
    }

    private suspend fun forwardGeocode(
        field: OrderPointField,
        query: String,
    ) {
        updateField(field) { copy(isLoading = true) }
        try {
            // The other field's point is the best hint for which city the user means.
            val near = if (field == OrderPointField.Pickup) currentState.dropoff.point else currentState.pickup.point
            val address = geocoder.geocode(query.trim(), near)
            if (address == null) {
                updateField(field) { copy(isLoading = false, message = CreateOrderMessage.AddressNotFound) }
                return
            }
            // The user's text stays as typed; only the marker follows the match.
            updateField(field) { copy(point = address.point, subtitle = address.subtitle, isLoading = false) }
            moveCameraTo(address.point)
            requestRoute()
        } catch (_: MapServiceException) {
            updateField(field) { copy(isLoading = false, message = CreateOrderMessage.GeocodingFailed) }
        }
    }

    private fun onMarkerDragged(
        markerId: MarkerId,
        point: DomainGeoPointM,
    ) {
        val field =
            when (markerId) {
                MarkerId.Pickup -> OrderPointField.Pickup
                MarkerId.Dropoff -> OrderPointField.Dropoff
                MarkerId.User -> return
            }
        addressJobs[field]?.cancel()
        addressJobs[field] = viewModelScope.launch { resolvePoint(field, point, moveCamera = false) }
    }

    /** Places the marker immediately, then fills the field with the reverse-geocoded address. */
    private suspend fun resolvePoint(
        field: OrderPointField,
        point: DomainGeoPointM,
        moveCamera: Boolean,
    ) {
        updateField(field) { copy(point = point, isLoading = true, message = null) }
        if (moveCamera) moveCameraTo(point)
        requestRoute()
        try {
            val address = geocoder.reverseGeocode(point)
            if (address == null) {
                updateField(field) {
                    copy(text = "", subtitle = "", isLoading = false, message = CreateOrderMessage.AddressNotFound)
                }
            } else {
                updateField(field) {
                    copy(text = address.title, subtitle = address.subtitle, isLoading = false)
                }
            }
        } catch (_: MapServiceException) {
            updateField(field) { copy(isLoading = false, message = CreateOrderMessage.GeocodingFailed) }
        }
    }

    /** Rebuilds the route when both points exist; a newer request supersedes the previous one. */
    private fun requestRoute() {
        routeJob?.cancel()
        val from = currentState.pickup.point
        val to = currentState.dropoff.point
        if (from == null || to == null) {
            updateState { copy(route = null, isRouteLoading = false, routeMessage = null) }
            return
        }
        updateState { copy(route = null, isRouteLoading = true, routeMessage = null) }
        routeJob =
            viewModelScope.launch {
                try {
                    val route = routeProvider.buildRoute(from, to)
                    if (route == null) {
                        updateState { copy(isRouteLoading = false, routeMessage = CreateOrderMessage.RouteNotFound) }
                    } else {
                        updateState {
                            copy(
                                route = route,
                                isRouteLoading = false,
                                camera = nextCamera(listOf(from, to)),
                            )
                        }
                    }
                } catch (_: MapServiceException) {
                    updateState { copy(isRouteLoading = false, routeMessage = CreateOrderMessage.RouteFailed) }
                }
            }
    }

    private fun confirm() {
        if (currentState.isSaving) return
        updateState { copy(isSaving = true) }
        viewModelScope.launch {
            val state = currentState
            val result =
                createOrder(
                    pickup = uiMapper.toDomainAddress(state.pickup),
                    dropoff = uiMapper.toDomainAddress(state.dropoff),
                    route = state.route,
                )
            updateState { copy(isSaving = false) }
            handleCreateResult(result)
        }
    }

    private fun handleCreateResult(result: CreateOrderResult) {
        when (result) {
            is CreateOrderResult.Created -> {
                sendEvent(CreateOrderEvent.OrderCreated)
                resetForm()
            }
            is CreateOrderResult.MissingAddresses -> {
                if (result.isPickupMissing) markFieldMissing(OrderPointField.Pickup)
                if (result.isDropoffMissing) markFieldMissing(OrderPointField.Dropoff)
                sendEvent(CreateOrderEvent.ShowMessage(CreateOrderMessage.FillBothFields))
            }
            CreateOrderResult.MissingRoute -> sendEvent(CreateOrderEvent.ShowMessage(CreateOrderMessage.RouteMissing))
            CreateOrderResult.NumberGenerationFailed ->
                sendEvent(CreateOrderEvent.ShowMessage(CreateOrderMessage.SaveFailed))
        }
    }

    private fun markFieldMissing(field: OrderPointField) {
        updateField(field) { copy(message = CreateOrderMessage.FillBothFields) }
    }

    /** The tab keeps its ViewModel, so a saved order must not leave its points on the next visit. */
    private fun resetForm() {
        addressJobs.values.forEach(Job::cancel)
        addressJobs.clear()
        locateJob?.cancel()
        locateJob = null
        routeJob?.cancel()
        updateState { CreateOrderState(locationAccess = locationAccess) }
    }

    private fun moveCameraTo(point: DomainGeoPointM) {
        updateState { copy(camera = nextCamera(listOf(point), POINT_ZOOM)) }
    }

    private fun nextCamera(
        points: List<DomainGeoPointM>,
        zoom: Float? = null,
    ): MapCameraRequest = MapCameraRequest(id = ++nextCameraId, points = points, zoom = zoom)

    private fun updateField(
        field: OrderPointField,
        transform: AddressFieldState.() -> AddressFieldState,
    ) {
        updateState {
            when (field) {
                OrderPointField.Pickup -> copy(pickup = pickup.transform())
                OrderPointField.Dropoff -> copy(dropoff = dropoff.transform())
            }
        }
    }
}
