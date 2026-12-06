import Shared
import YandexMapsMobile

/// Driving-route requests for the shared `IosRouteProvider`.
final class YandexRoutingBridge: RoutingBridge {
    private lazy var router = YMKDirectionsFactory.instance().createDrivingRouter(withType: .combined)

    func buildRoute(
        fromLatitude: Double,
        fromLongitude: Double,
        toLatitude: Double,
        toLongitude: Double,
        callback: RoutingCallback
    ) -> CancellableRequest {
        let points = [
            YMKRequestPoint(point: YMKPoint(latitude: fromLatitude, longitude: fromLongitude), type: .waypoint, pointContext: nil, drivingArrivalPointId: nil, indoorLevelId: nil),
            YMKRequestPoint(point: YMKPoint(latitude: toLatitude, longitude: toLongitude), type: .waypoint, pointContext: nil, drivingArrivalPointId: nil, indoorLevelId: nil),
        ]
        let options = YMKDrivingOptions()
        options.routesCount = 1
        let session = router.requestRoutes(
            with: points,
            drivingOptions: options,
            vehicleOptions: YMKDrivingVehicleOptions(),
            routeHandler: { routes, error in
                if let error = error {
                    callback.onError(message: "Yandex routing failed: \(error.localizedDescription)")
                    return
                }
                guard let route = routes?.first else {
                    callback.onSuccess(route: nil)
                    return
                }
                callback.onSuccess(route: BridgeRoute(
                    points: route.geometry.points.map { BridgePoint(latitude: $0.latitude, longitude: $0.longitude) },
                    distanceMeters: route.metadata.weight.distance.value
                ))
            }
        )
        return SessionRequest { session.cancel() }
    }
}
