package uz.muzaffariy.btstask.bridge

class BridgeRoute(
    val points: List<BridgePoint>,
    val distanceMeters: Double,
)

/** Receives exactly one outcome; [onSuccess] gets null when no route exists. */
interface RoutingCallback {
    fun onSuccess(route: BridgeRoute?)

    fun onError(message: String)
}

/** Implemented in Swift on top of `YMKDrivingRouter`. */
interface RoutingBridge {
    fun buildRoute(
        fromLatitude: Double,
        fromLongitude: Double,
        toLatitude: Double,
        toLongitude: Double,
        callback: RoutingCallback,
    ): CancellableRequest
}
