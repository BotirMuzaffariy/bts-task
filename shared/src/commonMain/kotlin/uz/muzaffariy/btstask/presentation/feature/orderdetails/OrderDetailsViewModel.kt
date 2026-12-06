package uz.muzaffariy.btstask.presentation.feature.orderdetails

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import uz.muzaffariy.btstask.core.base.BaseViewModel
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainOrderM
import uz.muzaffariy.btstask.domain.model.distanceMetersTo
import uz.muzaffariy.btstask.domain.repository.OrderRepository
import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationPermissionStatus
import uz.muzaffariy.btstask.domain.service.LocationTracker
import uz.muzaffariy.btstask.domain.service.MapServiceException
import uz.muzaffariy.btstask.domain.service.RouteProvider
import uz.muzaffariy.btstask.domain.usecase.RouteToDestinationResult
import uz.muzaffariy.btstask.domain.usecase.TrackRouteToDestinationUseCase
import uz.muzaffariy.btstask.presentation.map.MapCameraRequest
import uz.muzaffariy.btstask.presentation.mapper.OrderUiMapper
import uz.muzaffariy.btstask.presentation.model.LocationAccess

private const val INITIAL_CAMERA_ID = 1L

/** A fix this close to the pickup counts as arrived. */
internal const val PICKUP_REACHED_DISTANCE_METERS = 30.0

/** Small handlers sharing the route, tracking and lifecycle job state; splitting them would only scatter it. */
@Suppress("TooManyFunctions")
internal class OrderDetailsViewModel(
    private val orderId: Long,
    private val orderRepository: OrderRepository,
    private val routeProvider: RouteProvider,
    private val locationTracker: LocationTracker,
    private val locationAvailability: LocationAvailability,
    private val trackRouteToDestination: TrackRouteToDestinationUseCase,
    private val uiMapper: OrderUiMapper,
) : BaseViewModel<OrderDetailsState, OrderDetailsIntent, OrderDetailsEvent>(OrderDetailsState()) {
    private var routeJob: Job? = null
    private var trackingJob: Job? = null
    private var serviceWatchJob: Job? = null
    private var isScreenStarted = false
    private var isPermissionRequestPending = false

    init {
        observeOrder()
    }

    override fun onIntent(intent: OrderDetailsIntent) {
        when (intent) {
            OrderDetailsIntent.ScreenStarted -> {
                isScreenStarted = true
                applyPermissionStatus(locationAvailability.permissionStatus())
                watchLocationService()
            }
            OrderDetailsIntent.ScreenStopped -> {
                isScreenStarted = false
                serviceWatchJob?.cancel()
                serviceWatchJob = null
                stopTracking()
            }
            is OrderDetailsIntent.LocationPermissionResult -> {
                isPermissionRequestPending = false
                applyPermissionStatus(intent.status)
            }
            OrderDetailsIntent.OpenSettingsClicked -> sendEvent(OrderDetailsEvent.OpenAppSettings)
            OrderDetailsIntent.RetryRouteClicked -> buildOrderRoute()
            OrderDetailsIntent.BackClicked -> sendEvent(OrderDetailsEvent.NavigateBack)
        }
    }

    private fun observeOrder() {
        orderRepository
            .observeOrder(orderId)
            .onEach { order -> if (order == null) showNotFound() else showOrder(order) }
            .catch { showNotFound() }
            .launchIn(viewModelScope)
    }

    private fun showNotFound() {
        updateState { copy(isLoading = false, isNotFound = true, order = null) }
    }

    /** Orders never change after creation, so the route and camera are set up only for the first emission. */
    private fun showOrder(order: DomainOrderM) {
        val isFirstEmission = currentState.order == null
        updateState {
            copy(
                isLoading = false,
                isNotFound = false,
                order = uiMapper.map(order),
                camera =
                    camera ?: MapCameraRequest(
                        id = INITIAL_CAMERA_ID,
                        points = listOf(order.pickup.point, order.dropoff.point),
                    ),
            )
        }
        if (isFirstEmission) {
            buildOrderRoute()
            startTrackingIfPossible()
        }
    }

    private fun buildOrderRoute() {
        val from = currentState.order?.pickup?.point ?: return
        val to = currentState.order?.dropoff?.point ?: return
        routeJob?.cancel()
        updateState { copy(isRouteLoading = true, routeMessage = null) }
        routeJob =
            viewModelScope.launch {
                try {
                    val route = routeProvider.buildRoute(from, to)
                    if (route == null) {
                        updateState { copy(isRouteLoading = false, routeMessage = OrderDetailsMessage.RouteNotFound) }
                    } else {
                        updateState { copy(route = route, isRouteLoading = false) }
                    }
                } catch (_: MapServiceException) {
                    updateState { copy(isRouteLoading = false, routeMessage = OrderDetailsMessage.RouteFailed) }
                }
            }
    }

    private fun applyPermissionStatus(status: LocationPermissionStatus) {
        when (status) {
            LocationPermissionStatus.NotDetermined -> requestPermissionOnce()
            LocationPermissionStatus.Denied -> blockLocation(LocationAccess.PermissionDenied)
            LocationPermissionStatus.Granted ->
                if (locationAvailability.isLocationServiceEnabled()) {
                    updateState { copy(locationAccess = LocationAccess.Available) }
                    startTrackingIfPossible()
                } else {
                    blockLocation(LocationAccess.LocationDisabled)
                }
        }
    }

    /** The system location switch can flip without the screen stopping (Quick Settings), so re-check on change. */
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

    private fun blockLocation(access: LocationAccess) {
        stopTracking()
        updateState { copy(locationAccess = access, userLocation = null, userRoute = null) }
    }

    /** Guards against re-asking on every start while the system dialog is still open. */
    private fun requestPermissionOnce() {
        if (isPermissionRequestPending) return
        isPermissionRequestPending = true
        sendEvent(OrderDetailsEvent.RequestLocationPermission)
    }

    /**
     * One job owns the GPS subscription: the location flow is shared so the user marker and the live route
     * read the same fixes, and cancelling the job releases the location provider.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startTrackingIfPossible() {
        val isReady = isScreenStarted && currentState.locationAccess == LocationAccess.Available
        val pickup = currentState.order?.pickup?.point
        val dropoff = currentState.order?.dropoff?.point
        if (!isReady || trackingJob?.isActive == true) return
        if (pickup == null || dropoff == null) return
        trackingJob =
            viewModelScope.launch {
                val locations =
                    locationTracker
                        .observeLocation()
                        .catch { }
                        .shareIn(this, SharingStarted.Eagerly, replay = 1)
                locations
                    .onEach { location ->
                        updateState {
                            copy(
                                userLocation = location,
                                isPickupReached =
                                    isPickupReached || location.isAtPickup(pickup),
                            )
                        }
                    }.launchIn(this)
                state
                    .map { it.isPickupReached }
                    .distinctUntilChanged()
                    .flatMapLatest { reached ->
                        // The pickup-bound route is meaningless once the courier moved on to the dropoff.
                        if (reached) updateState { copy(userRoute = null) }
                        trackRouteToDestination(locations, if (reached) dropoff else pickup)
                    }.onEach { result ->
                        // A failed or missing route keeps the previous line instead of blanking the map.
                        if (result is RouteToDestinationResult.Built) {
                            updateState { copy(userRoute = result.route) }
                        }
                    }.launchIn(this)
            }
    }

    private fun stopTracking() {
        trackingJob?.cancel()
        trackingJob = null
    }

    private fun DomainGeoPointM.isAtPickup(pickup: DomainGeoPointM) =
        distanceMetersTo(pickup) <= PICKUP_REACHED_DISTANCE_METERS
}
