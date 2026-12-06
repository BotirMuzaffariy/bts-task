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
    private static let searchArea = YMKGeometry(
        boundingBox: YMKBoundingBox(
            southWest: YMKPoint(latitude: 37.1, longitude: 55.9),
            northEast: YMKPoint(latitude: 45.6, longitude: 73.2)
        )
    )
    private static let reverseGeocodeZoom: NSNumber = 18

    private lazy var searchManager = YMKSearchFactory.instance().createSearchManager(with: .combined)

    private var searchOptions: YMKSearchOptions {
        let options = YMKSearchOptions()
        options.searchTypes = .geo
        options.resultPageSize = 1
        return options
    }

    func reverseGeocode(latitude: Double, longitude: Double, callback: GeocodingCallback) -> CancellableRequest {
        let session = searchManager.submit(
            with: YMKPoint(latitude: latitude, longitude: longitude),
            zoom: Self.reverseGeocodeZoom,
            searchOptions: searchOptions,
            responseHandler: Self.responseHandler(callback)
        )
        return SessionRequest { session.cancel() }
    }

    func geocode(query: String, callback: GeocodingCallback) -> CancellableRequest {
        let session = searchManager.submit(
            withText: query,
            geometry: Self.searchArea,
            searchOptions: searchOptions,
            responseHandler: Self.responseHandler(callback)
        )
        return SessionRequest { session.cancel() }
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
