package uz.muzaffariy.btstask.di

import org.koin.dsl.module
import uz.muzaffariy.btstask.bridge.GeocodingBridge
import uz.muzaffariy.btstask.bridge.MapViewFactory
import uz.muzaffariy.btstask.bridge.RoutingBridge

/** iOS entry point; call once from the SwiftUI `App` initializer, passing the Swift Yandex implementations. */
object KoinInitializer {
    fun start(
        geocodingBridge: GeocodingBridge,
        routingBridge: RoutingBridge,
        mapViewFactory: MapViewFactory,
    ) {
        initKoin {
            modules(
                module {
                    single<GeocodingBridge> { geocodingBridge }
                    single<RoutingBridge> { routingBridge }
                    single<MapViewFactory> { mapViewFactory }
                },
            )
        }
    }
}
