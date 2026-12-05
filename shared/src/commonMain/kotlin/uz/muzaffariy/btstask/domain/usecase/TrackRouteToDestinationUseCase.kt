package uz.muzaffariy.btstask.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapLatest
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.model.distanceMetersTo
import uz.muzaffariy.btstask.domain.service.MapServiceException
import uz.muzaffariy.btstask.domain.service.RouteProvider

/**
 * Keeps the route from the user's position to a destination up to date without rebuilding it on every GPS
 * tick: a new route is requested for the first location and then only after the user moved at least
 * [RECALCULATION_DISTANCE_METERS] from where the previous calculation started.
 */
class TrackRouteToDestinationUseCase(
    private val routeProvider: RouteProvider,
) {
    /**
     * Takes [locations] as a parameter because the caller shares one location flow between the user marker
     * and this use case.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(
        locations: Flow<DomainGeoPointM>,
        destination: DomainGeoPointM,
    ): Flow<RouteToDestinationResult> =
        flow {
            // Kept inside the builder so every collection starts with a fresh "first location".
            var lastCalculationPoint: DomainGeoPointM? = null
            emitAll(
                locations.filter { location ->
                    val previous = lastCalculationPoint
                    val shouldRecalculate =
                        previous == null || previous.distanceMetersTo(location) >= RECALCULATION_DISTANCE_METERS
                    if (shouldRecalculate) lastCalculationPoint = location
                    shouldRecalculate
                },
            )
        }.mapLatest { location -> calculate(location, destination) }

    private suspend fun calculate(
        origin: DomainGeoPointM,
        destination: DomainGeoPointM,
    ): RouteToDestinationResult =
        try {
            routeProvider.buildRoute(origin, destination)?.let(RouteToDestinationResult::Built)
                ?: RouteToDestinationResult.NotFound
        } catch (_: MapServiceException) {
            RouteToDestinationResult.Failed
        }

    companion object {
        const val RECALCULATION_DISTANCE_METERS = 50.0
    }
}

/** Outcome of one route calculation emitted by [TrackRouteToDestinationUseCase]. */
sealed interface RouteToDestinationResult {
    data class Built(
        val route: DomainRouteM,
    ) : RouteToDestinationResult

    data object NotFound : RouteToDestinationResult

    data object Failed : RouteToDestinationResult
}
