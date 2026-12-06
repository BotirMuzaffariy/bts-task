import Shared
import YandexMapsMobile

/// Wraps a started MapKit session so Kotlin can cancel it.
final class SessionRequest: CancellableRequest {
    private var onCancel: (() -> Void)?

    init(onCancel: @escaping () -> Void) {
        self.onCancel = onCancel
    }

    func cancel() {
        onCancel?()
        onCancel = nil
    }
}

/// Search-based geocoding for the shared `IosGeocoder`.
final class YandexGeocodingBridge: GeocodingBridge {
    // Rough bounds of Uzbekistan: biases free-text search without restricting it.
    private static let countryArea = YMKGeometry(
        boundingBox: YMKBoundingBox(
            southWest: YMKPoint(latitude: 37.1, longitude: 55.9),
            northEast: YMKPoint(latitude: 45.6, longitude: 73.2)
        )
    )
    // About 30 km: wide enough for a whole city, narrow enough to prefer it over namesakes elsewhere.
    private static let nearRadiusDegrees = 0.3
    private static let reverseGeocodeZoom: NSNumber = 18

    private lazy var searchManager = YMKSearchFactory.instance().createSearchManager(with: .combined)

    private func searchOptions(types: YMKSearchType) -> YMKSearchOptions {
        let options = YMKSearchOptions()
        options.searchTypes = types
        options.resultPageSize = 1
        return options
    }

    func reverseGeocode(latitude: Double, longitude: Double, callback: GeocodingCallback) -> CancellableRequest {
        let session = searchManager.submit(
            with: YMKPoint(latitude: latitude, longitude: longitude),
            zoom: Self.reverseGeocodeZoom,
            searchOptions: searchOptions(types: .geo),
            responseHandler: Self.responseHandler(callback)
        )
        return SessionRequest { session.cancel() }
    }

    func geocode(query: String, near: BridgePoint?, callback: GeocodingCallback) -> CancellableRequest {
        let session = searchManager.submit(
            withText: query,
            geometry: Self.searchArea(near: near),
            // Places such as bazaars are businesses, not toponyms, so both kinds are searched.
            searchOptions: searchOptions(types: [.geo, .biz]),
            responseHandler: Self.responseHandler(callback)
        )
        return SessionRequest { session.cancel() }
    }

    private static func searchArea(near: BridgePoint?) -> YMKGeometry {
        guard let near = near else { return countryArea }
        return YMKGeometry(
            boundingBox: YMKBoundingBox(
                southWest: YMKPoint(
                    latitude: near.latitude - nearRadiusDegrees,
                    longitude: near.longitude - nearRadiusDegrees
                ),
                northEast: YMKPoint(
                    latitude: near.latitude + nearRadiusDegrees,
                    longitude: near.longitude + nearRadiusDegrees
                )
            )
        )
    }

    private static func responseHandler(_ callback: GeocodingCallback) -> YMKSearchSessionResponseHandler {
        return { response, error in
            if let error = error {
                callback.onError(message: "Yandex search failed: \(error.localizedDescription)")
                return
            }
            let address = response?.collection.children.lazy.compactMap { $0.obj }.compactMap(toBridgeAddress).first
            callback.onSuccess(address: address)
        }
    }

    private static func toBridgeAddress(_ object: YMKGeoObject) -> BridgeAddress? {
        guard let point = object.geometry.compactMap({ $0.point }).first else { return nil }
        let components = object.metadataContainer
            .getItemOf(YMKSearchToponymObjectMetadata.self)
            .flatMap { ($0 as? YMKSearchToponymObjectMetadata)?.address.components } ?? []

        func name(of kind: YMKSearchComponentKind) -> String? {
            let match = components.first { $0.kinds.contains(NSNumber(value: kind.rawValue)) }
            guard let value = match?.name, !value.isEmpty else { return nil }
            return value
        }

        var title = [name(of: .street), name(of: .house)].compactMap { $0 }.joined(separator: " ")
        if title.isEmpty { title = object.name ?? "" }
        var subtitle = [name(of: .locality), name(of: .province)].compactMap { $0 }
        subtitle = subtitle.enumerated().filter { subtitle.firstIndex(of: $0.element) == $0.offset }.map { $0.element }
        var subtitleText = subtitle.joined(separator: ", ")
        if subtitleText.isEmpty { subtitleText = object.descriptionText ?? "" }

        return BridgeAddress(
            title: title,
            subtitle: subtitleText,
            point: BridgePoint(latitude: point.latitude, longitude: point.longitude)
        )
    }
}
