# Architecture

## Layers

```
 presentation  (MVI ViewModels, UiMappers, CMP screens, map composable)
       │ depends on
       ▼
 domain        (models, repository/service interfaces, use cases)  ← pure Kotlin, depends on nothing
       ▲ implemented by
       │
 data + platform  (Room, Yandex geocoder/router, GPS, permissions)
```

- **domain** declares what the app needs (`OrderRepository`, `LocationTracker`, `Geocoder`, `RouteProvider`);
  it never knows about Room, Yandex, Android or iOS.
- **data** implements persistence (Room) and returns domain models.
- **platform** code (androidMain / iosMain / Swift) implements domain services.
- **presentation** depends on domain only; it gets implementations via Koin.

## What is shared and what is platform-specific

| Concern | Where | Why |
|---|---|---|
| Domain models, rules, use cases | `commonMain` | Pure logic, identical on both platforms |
| Room DB, DAO, repository | `commonMain` (+ tiny DB builder `actual`s) | Room KMP is multiplatform; only file path / builder differs |
| ViewModels, contracts, UI mappers | `commonMain` | Platform-independent logic; testable in `commonTest` |
| All screens (CMP) | `commonMain` | One UI codebase |
| Map composable | `expect` in common, `actual` per platform | Native `MapView` (Android) / `YMKMapView` (iOS) must be embedded natively |
| GPS tracking | `androidMain` (Fused), `iosMain` (CoreLocation in Kotlin) | Native APIs required; no location libraries allowed |
| Location permission | `androidMain` (Activity Result API), `iosMain` (CLLocationManager) | Permission systems are platform-specific |
| Geocoding / routing | Android: Kotlin + MapKit; iOS: **Swift** + MapKit via bridge | Yandex iOS SDK is an ObjC framework from CocoaPods; Swift avoids fragile cinterop |
| App entry, SDK init, API key | `androidApp`, `iosApp` | Platform lifecycle and secrets config |

## Platform services

| Domain interface | Android | iOS |
|---|---|---|
| `OrderRepository` | `OrderRepositoryImpl` (Room, common) | same |
| `LocationTracker` — `Flow<DomainGeoPointM>` | `FusedLocationTracker` | `IosLocationTracker` (`CLLocationManager`, Kotlin) |
| `LocationAvailability` — permission + GPS status | `AndroidLocationAvailability` | `IosLocationAvailability` |
| `Geocoder` — reverse + forward | `YandexGeocoder` (Kotlin MapKit) | `IosGeocoder` ← `GeocodingBridge` (Swift) |
| `RouteProvider` | `YandexRouteProvider` (Kotlin MapKit) | `IosRouteProvider` ← `RoutingBridge` (Swift) |
| `YandexMap` composable | `AndroidView { MapView }` | `UIKitViewController` from `MapViewFactory` (Swift) |

### iOS bridge pattern

Swift cannot implement Kotlin `suspend` functions, so `iosMain/bridge/` declares **callback** interfaces:

```kotlin
interface GeocodingBridge {
    fun reverseGeocode(latitude: Double, longitude: Double, callback: GeocodingCallback): CancellableRequest
    fun geocode(query: String, callback: GeocodingCallback): CancellableRequest
}
```

Swift classes in `iosApp/iosApp/Yandex/` implement them with `YMKSearchManager` / `YMKDrivingRouter`.
Kotlin adapters (`IosGeocoder`, `IosRouteProvider`) wrap them with `suspendCancellableCoroutine` and call
`cancel()` on coroutine cancellation. Swift passes the bridge instances to Kotlin at startup
(`KoinInitializer.start(bridges)`), so Koin can inject them into the adapters.

## Package tree

```
shared/src/commonMain/kotlin/uz/muzaffariy/btstask/
├── App.kt                          # theme + navigation host
├── core/
│   └── base/                       # BaseViewModel, BaseState, BaseIntent, BaseEvent, CollectEvents
├── domain/
│   ├── model/                      # DomainOrderM, DomainOrderNumberM, DomainAddressM, DomainGeoPointM, DomainRouteM
│   ├── repository/                 # OrderRepository
│   ├── service/                    # LocationTracker, LocationAvailability, Geocoder, RouteProvider, OrderNumberGenerator
│   └── usecase/                    # CreateOrderUseCase, TrackRouteToDestinationUseCase, …
├── data/
│   ├── local/                      # AppDatabase, OrderDao, OrderEntity, database builder (expect)
│   ├── mapper/                     # OrderEntity <-> DomainOrderM
│   └── repository/                 # OrderRepositoryImpl
├── presentation/
│   ├── designsystem/               # theme, colors, typography, shared components, state views
│   ├── map/                        # YandexMap (expect), MapState, MapMarker, MapPolyline
│   ├── navigation/                 # routes, AppNavHost, bottom bar
│   ├── model/                      # UI models shared by several screens: UiAddressM, UiOrderM, LocationAccess
│   ├── mapper/                     # OrderUiMapper, address mapping, distance and order number text
│   └── feature/
│       ├── orderlist/              # OrderListContract, OrderListViewModel, OrderListRoute/Screen, components
│       ├── orderdetails/           # OrderDetailsContract, OrderDetailsViewModel, OrderDetailsRoute/Screen, components
│       └── createorder/
└── di/                             # Koin modules (+ expect platformModule)

shared/src/androidMain/…            # location/, permission/, yandex/, presentation/map/, data/local/, di/
shared/src/iosMain/…                # location/, permission/, bridge/, presentation/map/, data/local/, di/, MainViewController.kt
iosApp/iosApp/Yandex/               # Swift: YandexMapViewFactory, YandexGeocodingBridge, YandexRoutingBridge
```

## Key decisions and why

| Decision | Why |
|---|---|
| One `shared` module split by packages, not Gradle feature modules | Three screens; feature modules would add build time and wiring without benefit. Packages are layered, so they can be extracted into modules later |
| Compose Multiplatform UI on both platforms | One UI codebase; SwiftUI is used only as the iOS host |
| MVI written in-house (no MVI library) | The pattern is ~50 lines of base code; a library adds API surface without solving a real problem here |
| Room KMP | Multiplatform, Flow-based queries, familiar to Android developers |
| Koin + `navigation-compose` | Both are multiplatform and lightweight; type-safe routes avoid string navigation |
| Yandex iOS SDK via CocoaPods | It is Yandex's official distribution channel |
| iOS Yandex code in Swift + callback bridges | Swift cannot implement Kotlin `suspend` functions; cinterop of the large ObjC SDK is fragile and slows builds |
| No SKIE | It targets calling Kotlin from Swift (the opposite direction), and lags new Kotlin releases |
| Own permission handling (no moko-permissions) | Small amount of code, no Kotlin-version coupling, full control over denied / GPS-off states |
| Android `minSdk 26`, iOS deployment target 15.0 | Android: covers practically all devices. iOS 15.0 is the minimum of Yandex MapKit 4.45 (its podspec) |

## Implementation log

_Append entries as work lands: date, what was built, key files, gotchas._

- 2026-12-05 — Domain layer (`domain/`): models `DomainGeoPointM` (+ haversine `distanceMetersTo`),
  `DomainAddressM`, `DomainRouteM`, `DomainOrderNumberM` (value class, validated `F` + 5 digits),
  `DomainOrderM`, `DomainNewOrderM` (order before insert, no id); `OrderRepository` with `InsertOrderResult`
  (`Inserted` / `DuplicateNumber`); services `LocationTracker`, `LocationAvailability`, `Geocoder`,
  `RouteProvider`, `MapServiceException`, `OrderNumberGenerator` + `RandomOrderNumberGenerator`.
  Use cases: `CreateOrderUseCase` (validation → `MissingAddresses` / `MissingRoute`, unique number with up to
  5 attempts, `createdAt` fixed once before retries) and `TrackRouteToDestinationUseCase` (takes the shared
  location flow as a parameter; recalculates on the first fix and then only after ≥ 50 m from the last
  calculation point; `mapLatest` cancels stale calculations; `MapServiceException` → `Failed` without ending
  the flow). Time uses `kotlin.time.Instant`/`Clock` — no opt-in needed on Kotlin 2.4.
- 2026-12-05 — Koin DI (`di/`): `dataModule` (Room `AppDatabase` from the platform builder, `OrderDao`,
  `OrderRepository`), `domainModule` (`Clock.System`, `RandomOrderNumberGenerator`, `CreateOrderUseCase` as a
  factory), `internal expect val platformModule` (Room builder: Android with `androidContext()`, iOS
  Documents path). `sharedModules` excludes the platform module so tests can build the graph with fakes.
  Entry points are symmetric `KoinInitializer` objects: Android `KoinInitializer.start(context)` from
  `BtsApplication.onCreate`, iOS `KoinInitializer.shared.start()` from the SwiftUI `App` initializer. The
  app modules need no Koin dependency of their own. `TrackRouteToDestinationUseCase` is registered once a
  `RouteProvider` implementation exists.
