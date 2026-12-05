package uz.muzaffariy.btstask.domain.model

/** A driving route as a polyline with its total length. */
data class DomainRouteM(
    val points: List<DomainGeoPointM>,
    val distanceMeters: Double,
)
