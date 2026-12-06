# Yandex MapKit (map, geocoding, routing)

**Full** MapKit SDK on both platforms (routing and search are not in the lite variant).

## Integration

- **Android**: `com.yandex.android:maps.mobile:<version>-full` in `androidMain` of `shared`.
  `MapKitFactory.setApiKey(BuildConfig.YANDEX_MAPKIT_API_KEY)` + `MapKitFactory.initialize(context)` in
  `BtsApplication.onCreate()` (key read from `local.properties`, see the API key section of the [README](../../README.md)).
- **iOS**: CocoaPods, `pod 'YandexMapsMobile', '<version>-full'` in `iosApp/Podfile`.
  `YMKMapKit.setApiKey(...)` + `YMKMapKit.sharedInstance()` in the SwiftUI `App` init (key from
  `Info.plist` ← `Secrets.xcconfig`). Open `iosApp.xcworkspace` after `pod install`.
- Pin the exact SDK version in both places and keep them equal.

## Map composable (state-driven)

```kotlin
@Composable
expect fun YandexMap(
    state: MapState,                                   // camera target, markers, polylines
    onMarkerDragged: (MarkerId, DomainGeoPointM) -> Unit,
    modifier: Modifier = Modifier,
)
```

- `MapState` is plain data built by the screen from its MVI state (no Yandex types in common code).
- The `actual` diffs `MapState` into map objects (`MapObjectCollection` / `YMKMapObjectCollection`):
  markers (pickup, dropoff, user), polylines (A→B green, user→B secondary style).
- Android `actual`: `AndroidView { MapView }`; `mapView.onStart()/onStop()` and
  `MapKitFactory.getInstance().onStart()/onStop()` driven by `LifecycleEventObserver` in a
  `DisposableEffect`; listeners removed on dispose.
- iOS `actual`: `UIKitViewController(factory = { mapViewFactory.create(...) })`; the Swift controller owns
  the `YMKMapView` and receives `MapState` updates through the `MapViewFactory` bridge.

### MapKit gotchas (must handle)

- MapKit keeps **weak references** to listeners (`MapObjectDragListener`, `CameraListener`,
  `Session.SearchListener`, `DrivingSession.DrivingRouteListener`) — hold them in fields or they are GC'd
  and callbacks silently stop.
- A search/driving `Session` must be retained until it finishes, and **cancelled** when superseded or the
  owner is disposed (otherwise stale results overwrite newer ones).
- Placemark icons need an `ImageProvider`; create once and reuse.

## Geocoding (`Geocoder`)

```kotlin
interface Geocoder {
    suspend fun reverseGeocode(point: DomainGeoPointM): DomainAddressM? // coordinates -> address
    suspend fun geocode(query: String): DomainAddressM? // address text -> first match with coordinates
}
```

- Android: `SearchFactory.getInstance().createSearchManager(SearchManagerType.COMBINED)`;
  reverse via `submit(Point, zoom, SearchOptions, listener)`, forward via `submit(text, Geometry, SearchOptions, listener)`.
- iOS: `YMKSearchManager` in Swift `YandexGeocodingBridge`.
- Both services return `null` when nothing is found and throw `MapServiceException` on network/service failure.
- Address title = street + house; subtitle = locality/region (matches the card's two lines).

## Routing (`RouteProvider`)

```kotlin
interface RouteProvider {
    suspend fun buildRoute(from: DomainGeoPointM, to: DomainGeoPointM): DomainRouteM? // null = no route
}
```

- Android: `DirectionsFactory.getInstance().createDrivingRouter(DrivingRouterType.COMBINED)`.
- iOS: `YMKDirections.sharedInstance().createDrivingRouter(withType: .combined)` in Swift `YandexRoutingBridge`.
- First (best) route is used; distance from route metadata.

## Live route on order details

`TrackRouteToDestinationUseCase` collects `LocationTracker.observeLocation()` and rebuilds user→B only when
the user moved ≥ `ROUTE_RECALCULATION_DISTANCE_METERS` (50) from the last calculation point; in-flight
requests are cancelled by `mapLatest`/`flatMapLatest`. The user marker itself updates on every fix.

## Implementation log

_Append entries as work lands._
- 2026-12-06 — MapKit `4.45.0-full` on both platforms (Android Maven, iOS pod). Android: `YandexMapKitInitializer`
  (key from `BuildConfig`), `YandexMap` actual (`AndroidView { MapView }`, lifecycle-driven start/stop,
  `MapStateRenderer` diffs `MapState` into placemarks/polylines), `YandexGeocoder`, `YandexRouteProvider`
  (sessions retained and cancelled with the coroutine). iOS: callback bridges in `iosMain/bridge/`, Kotlin
  adapters `IosGeocoder` / `IosRouteProvider`, Swift `YandexGeocodingBridge`, `YandexRoutingBridge`,
  `YandexMapViewFactory`; bridges are passed to `KoinInitializer.start(...)` from Swift. Common `MapState`
  (markers, polylines, one-shot `MapCameraRequest` applied once per id). Gotchas in 4.45: drag listeners are
  set as `WeakReference` (keep the listener in a field), `cameraPosition(geometry, focusRect, azimuth, tilt)`,
  `RequestPoint` has five arguments.
  iOS 4.45 API: `YMKSearchFactory.instance()` / `YMKDirectionsFactory.instance()` (not `sharedInstance()`),
  `setDragListenerWith(_:)` (weak — keep the listener in a property; pass `nil` to remove),
  `cameraPosition(with:focus:azimuth:tilt:)`, `YMKRequestPoint(..., indoorLevelId:)`.
- 2026-12-06 — Fix: fast tab switching crashed in `dispose` ("weak_ptr for MapObject has expired") — the native
  map had already destroyed its objects. Every native map object is checked with `isValid` before use
  (render, removal, dispose) on both platforms; the Android size listener keeps one `WeakReference` instance
  so `remove` matches `add`.
- 2026-12-06 — Fix: re-selecting the create order tab removed the markers and route. The tab's back stack
  entry was restored with a new lifecycle owner, which restarted the lifecycle `DisposableEffect` and disposed
  the renderer while the composition (and the remembered renderer) stayed. Renderer disposal now has its own
  `DisposableEffect(renderer)`; the lifecycle effect only starts/stops the map. The bottom bar also ignores
  taps on the already selected tab.
- 2026-12-06 — Order details live route works in two phases, like a courier: until the user is within 30 m
  of the pickup (`PICKUP_REACHED_DISTANCE_METERS`), the green line is the order route A→B and a grey dashed
  line shows user→pickup; once reached (latched for the screen's life), the grey line disappears and the green
  line becomes the live user→dropoff route (A→B is shown until the first one arrives). One tracking job switches
  the destination with `flatMapLatest` on `isPickupReached`. Pickup marker has no halo on order details
  (`MapMarker.hasHalo`); create order keeps it.
- 2026-12-06 — Camera: `MapState.bottomInsetDp` is null until the overlay panel is measured and camera moves
  wait for it and for a usable map size (MapKit asserts on an empty focus rect; this crashed iOS on order
  details). `topInsetDp` keeps the fit clear of the permission/GPS banner. When the free area changes the last
  camera request is re-fitted unless the user has moved the map (camera listener, gesture reason). Android camera
  handling lives in `MapCameraController`; iOS uses a map size listener for the same retry.
- 2026-12-06 — Geocoding: free-text search is biased to ±0.3° (~30 km) around the other field's point and
  searches businesses as well as toponyms (`GEO | BIZ`), so places like bazaars resolve in the user's city.
