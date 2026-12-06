# Location & permissions

Both implementations use native APIs only — no third-party location libraries.

## Domain API (`domain/service`)

```kotlin
interface LocationTracker {
    /** Continuous updates while collected; stops the native provider when collection is cancelled. */
    fun observeLocation(): Flow<DomainGeoPointM>
}

interface LocationAvailability {
    fun permissionStatus(): LocationPermissionStatus   // Granted, Denied, NotDetermined
    fun isLocationServiceEnabled(): Boolean            // GPS on/off
}
```

## Android (`androidMain/location`, `androidMain/permission`)

- `FusedLocationTracker`: `FusedLocationProviderClient.requestLocationUpdates` inside `callbackFlow`,
  `Priority.PRIORITY_HIGH_ACCURACY`, interval ~2 s; `awaitClose { removeLocationUpdates(callback) }`.
  Emits the last known location first for a fast initial fix.
- GPS on/off: `LocationManagerCompat.isLocationEnabled`.
- Manifest: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`.

## iOS (`iosMain/location`, `iosMain/permission`) — Kotlin, CoreLocation

- `IosLocationTracker`: `CLLocationManager` + a Kotlin `NSObject` subclass implementing
  `CLLocationManagerDelegateProtocol`, inside `callbackFlow`. **The delegate is retained by the tracker**
  (`CLLocationManager.delegate` is weak). `awaitClose { stopUpdatingLocation(); delegate = null }`.
- GPS on/off: `CLLocationManager.locationServicesEnabled()`.
- Info.plist: `NSLocationWhenInUseUsageDescription` (Uzbek text).

## Permission request flow (MVI)

Requesting a permission needs an Activity / UI context, so it is **not** a ViewModel call:

1. Screen starts → ViewModel checks `LocationAvailability.permissionStatus()`.
2. `NotDetermined` → ViewModel sends `Event.RequestLocationPermission`.
3. `XxxRoute` launches the platform requester (`rememberLocationPermissionRequester()`, `expect`/`actual`
   composable: Android `RequestMultiplePermissions` launcher; iOS `requestWhenInUseAuthorization` +
   delegate callback) and reports back with `Intent.LocationPermissionResult(status)`.
4. `Denied` → state shows a "permission needed" block with a button → `Event.OpenAppSettings`
   (Android: `ACTION_APPLICATION_DETAILS_SETTINGS`; iOS: `UIApplicationOpenSettingsURLString`).
5. On return to foreground (lifecycle `ON_RESUME`) the screen re-checks status and GPS state.
6. GPS disabled → separate state with its own message.

## Implementation log

_Append entries as work lands._

- 2026-12-06 — Android: `FusedLocationTracker` (play-services-location 21.4.0; cached `lastLocation` is
  sent only if no fresh fix arrived yet; a `SecurityException` closes the flow, so callers check permission
  first), `AndroidLocationAvailability` (FINE or COARSE = granted; "never requested" vs "denied" comes from a
  SharedPreferences flag, `LocationPermissionRequestFlag`, set by the requester). iOS: `IosLocationTracker`
  (`flowOn(Dispatchers.Main)`; the delegate is referenced inside `awaitClose` so the coroutine frame keeps it
  alive — an unused local could be collected and the weak `CLLocationManager.delegate` would go nil),
  `IosLocationAvailability`. Common `expect` composables in `presentation/permission/`:
  `rememberLocationPermissionRequester(onResult)` (iOS ignores the authorization callback fired on delegate
  assignment) and `rememberAppSettingsOpener()`. Design system: `BtsPermissionDeniedView`,
  `BtsLocationDisabledView`. Both platform modules register the tracker and availability. Runtime behaviour
  is checked together with the create order screen.
- 2026-12-06 — `LocationAvailability.observeLocationServiceEnabled()`: Android listens to
  `PROVIDERS_CHANGED_ACTION`, so turning GPS on/off from Quick Settings (no ON_STOP) updates both map screens
  while they are visible. iOS emits the current value once: location services can only be toggled in the
  Settings app, which already stops and restarts the screen. Create order sends `ScreenPaused` to stop
  observing.
