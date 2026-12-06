package uz.muzaffariy.btstask.bridge

/** Coordinate pair that crosses the Swift boundary without exposing domain types. */
class BridgePoint(
    val latitude: Double,
    val longitude: Double,
)

class BridgeAddress(
    val title: String,
    val subtitle: String,
    val point: BridgePoint,
)

/** Receives exactly one outcome; [onSuccess] gets null when nothing was found. */
interface GeocodingCallback {
    fun onSuccess(address: BridgeAddress?)

    fun onError(message: String)
}

/** Implemented in Swift on top of `YMKSearchManager`. */
interface GeocodingBridge {
    fun reverseGeocode(
        latitude: Double,
        longitude: Double,
        callback: GeocodingCallback,
    ): CancellableRequest

    fun geocode(
        query: String,
        callback: GeocodingCallback,
    ): CancellableRequest
}
