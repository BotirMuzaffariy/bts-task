package uz.muzaffariy.btstask.domain.service

import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM

/** Builds driving routes. */
interface RouteProvider {
    /**
     * Route from [from] to [to], or null when no route exists.
     *
     * @throws MapServiceException on network or service failure.
     */
    suspend fun buildRoute(
        from: DomainGeoPointM,
        to: DomainGeoPointM,
    ): DomainRouteM?
}
