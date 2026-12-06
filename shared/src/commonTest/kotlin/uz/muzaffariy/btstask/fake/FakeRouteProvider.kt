package uz.muzaffariy.btstask.fake

import kotlinx.coroutines.CancellationException
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.service.RouteProvider

/** Behaviour of every call is set through [onBuildRoute]; it may return, throw or suspend. */
class FakeRouteProvider : RouteProvider {
    var onBuildRoute: suspend (DomainGeoPointM, DomainGeoPointM) -> DomainRouteM? = { _, _ -> null }

    val requestedOrigins = mutableListOf<DomainGeoPointM>()
    val requestedDestinations = mutableListOf<DomainGeoPointM>()
    var cancelledCallCount = 0
        private set

    override suspend fun buildRoute(
        from: DomainGeoPointM,
        to: DomainGeoPointM,
    ): DomainRouteM? {
        requestedOrigins += from
        requestedDestinations += to
        try {
            return onBuildRoute(from, to)
        } catch (cancellation: CancellationException) {
            cancelledCallCount++
            throw cancellation
        }
    }
}
