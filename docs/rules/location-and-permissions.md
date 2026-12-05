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
