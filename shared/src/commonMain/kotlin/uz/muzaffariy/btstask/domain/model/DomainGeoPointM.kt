package uz.muzaffariy.btstask.domain.model

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_METERS = 6_371_000.0
private const val DEGREES_IN_HALF_TURN = 180.0

/** A WGS-84 coordinate. */
data class DomainGeoPointM(
    val latitude: Double,
    val longitude: Double,
)

/** Great-circle distance to [other] in meters (haversine formula). */
fun DomainGeoPointM.distanceMetersTo(other: DomainGeoPointM): Double {
    val fromLatitude = latitude.toRadians()
    val toLatitude = other.latitude.toRadians()
    val deltaLatitude = toLatitude - fromLatitude
    val deltaLongitude = (other.longitude - longitude).toRadians()
    val haversine =
        sin(deltaLatitude / 2).pow(2) +
            cos(fromLatitude) * cos(toLatitude) * sin(deltaLongitude / 2).pow(2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(haversine.coerceIn(0.0, 1.0)))
}

private fun Double.toRadians(): Double = this * PI / DEGREES_IN_HALF_TURN
