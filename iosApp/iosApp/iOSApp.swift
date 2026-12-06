import SwiftUI
import Shared
import YandexMapsMobile

@main
struct iOSApp: App {
    init() {
        // A missing key must not crash the app; the map then shows blank tiles.
        let apiKey = Bundle.main.object(forInfoDictionaryKey: "YandexMapKitApiKey") as? String ?? ""
        YMKMapKit.setApiKey(apiKey)
        _ = YMKMapKit.sharedInstance()

        KoinInitializer.shared.start(
            geocodingBridge: YandexGeocodingBridge(),
            routingBridge: YandexRoutingBridge(),
            mapViewFactory: YandexMapViewFactory()
        )
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
