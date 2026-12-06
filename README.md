# BTS Task — order delivery app (Android + iOS)

[![CI](https://github.com/BotirMuzaffariy/bts-task/actions/workflows/ci.yml/badge.svg)](https://github.com/BotirMuzaffariy/bts-task/actions/workflows/ci.yml)

A **Kotlin Multiplatform + Compose Multiplatform** app with three screens on top of **Yandex MapKit**:

| Screen | What it does |
|---|---|
| **Asosiy** (order list) | All orders from the local database, nearest (shortest distance) first; search by order number |
| **Buyurtma** (order details) | Full-screen map: A→B route, live user marker, live route that follows the user, details panel |
| **Yangi buyurtma** (create order) | Map with two draggable markers + "Qayerdan" / "Qayerga" fields, GPS prefill, reverse and forward geocoding, route, save |

All orders are stored in and read from the device's local database (Room KMP).

## Screenshots

| Order list | Order details | Create order |
|:---:|:---:|:---:|
| <img src="docs/screenshots/list.png" width="250" alt="Order list"/> | <img src="docs/screenshots/details.png" width="250" alt="Order details"/> | <img src="docs/screenshots/create.png" width="250" alt="Create order"/> |

## Requirements

- Android 8.0+ (`minSdk 26`), iOS 15.0+
- JDK 17+, Android Studio (AGP 9.x), Android SDK 37
- Xcode 16+, CocoaPods (`brew install cocoapods`)
- A Yandex MapKit API key (MapKit **full** SDK, 4.45) — get one in the
  [Yandex developer console](https://developer.tech.yandex.ru/)

## API key

The key is never committed. Each platform reads it from a git-ignored file:

| Platform | File | Content |
|---|---|---|
| Android | `local.properties` (project root) | `YANDEX_MAPKIT_API_KEY=your_key` |
| iOS | `iosApp/Configuration/Secrets.xcconfig` (copy of `Secrets.xcconfig.example`) | `YANDEX_MAPKIT_API_KEY = your_key` |

- **Android:** `androidApp/build.gradle.kts` exposes it as `BuildConfig.YANDEX_MAPKIT_API_KEY`;
  `BtsApplication.onCreate()` passes it to `MapKitFactory.setApiKey` (via `YandexMapKitInitializer`).
- **iOS:** `Config.xcconfig` includes `Secrets.xcconfig` optionally (`#include?`), `Info.plist` maps it to
  `YandexMapKitApiKey`, and the SwiftUI app passes it to `YMKMapKit.setApiKey` at startup.
- Without a key the project still builds (empty value); the map then shows no tiles.

## Running

**Android**

```bash
./gradlew :androidApp:installDebug      # or run "androidApp" from Android Studio
```

**iOS**

```bash
cd iosApp && pod install
open iosApp.xcworkspace                 # the workspace, not the .xcodeproj
```

Select the `iosApp` scheme and a simulator or device, then Run. The shared Kotlin framework is built by
a Gradle build phase inside Xcode.

**Checks**

```bash
./gradlew ktlintCheck detekt                # static analysis
./gradlew :shared:testAndroidHostTest       # commonTest on the JVM
./gradlew :shared:iosSimulatorArm64Test     # commonTest on the iOS simulator
```

## Architecture

Clean Architecture (domain / data / presentation) with an **MVI** presentation layer, in one `shared`
module split by packages.

```
androidApp/   Android entry point: Application (MapKit key, Koin), MainActivity
iosApp/       iOS entry point: SwiftUI App (MapKit key), Swift Yandex bridges, CocoaPods
shared/
  commonMain/   domain, data (Room), presentation (Compose UI, ViewModels), DI — platform-free
  androidMain/  location, permissions, Yandex (Kotlin), map view, DB builder
  iosMain/      location (CoreLocation), permissions, bridge interfaces + adapters, DB builder
  commonTest/   unit tests (fakes, no mocks)
```

- **Domain** is pure Kotlin: models (`DomainOrderM`…), service interfaces (`LocationTracker`,
  `LocationAvailability`, `Geocoder`, `RouteProvider`), the repository interface and use cases where there is
  a business rule (`CreateOrderUseCase` — unique order number with retries).
- **Data:** Room KMP with the bundled SQLite driver; the repository returns domain models.
- **Presentation:** per screen a `Contract` (State / Intent / Event), a `ViewModel`, a `Route` (wiring,
  lifecycle) and a stateless `Screen`. Domain → UI mapping lives in `XxxUiMapper` classes.
- **DI:** Koin; **navigation:** type-safe `navigation-compose`.

### What is shared and what is platform-specific — and why

| Concern | Where | Why |
|---|---|---|
| Domain, use cases, ViewModels, UI mappers | `commonMain` | Pure logic, identical on both platforms, covered by `commonTest` |
| Database, DAO, repository | `commonMain` (+ small DB builder per platform) | Room is multiplatform; only the file path differs |
| All screens | `commonMain` (Compose Multiplatform) | One UI codebase; SwiftUI only hosts it on iOS |
| Map view | `expect` composable, native `MapView` / `YMKMapView` per platform | Native map views must be embedded natively |
| GPS tracking | `FusedLocationProviderClient` (Android), `CLLocationManager` in Kotlin (iOS) | Native APIs, no third-party location libraries |
| Location permission | Activity Result API (Android), `CLLocationManager` (iOS) | Permission systems differ; own small implementation |
| Geocoding, routing | Android: Kotlin + MapKit; iOS: **Swift** + MapKit behind Kotlin callback bridges | The iOS SDK is an Objective-C pod; Swift avoids fragile cinterop and cannot implement Kotlin `suspend` functions directly |
| SDK init, API key | `androidApp`, `iosApp` | Platform lifecycle and secrets configuration |

Maps, location updates and Yandex sessions start and stop with the screen lifecycle. Every state is
explicit: loading, error, empty list, permission denied, GPS off.

Detailed design per area: [`docs/rules/`](docs/rules) (architecture, MVI, data, maps, location, testing, code
style).

## Tech stack

Kotlin 2.4 · Compose Multiplatform 1.13 · Room KMP · Koin · navigation-compose · Coroutines / Flow ·
Yandex MapKit 4.45 full · kotlin.test + coroutines-test · ktlint + detekt

## CI (GitHub Actions)

- **`ci.yml`** — on push to `main` (Markdown/docs changes ignored), parallel jobs: `ktlintCheck detekt`,
  `:shared:testAndroidHostTest` (Ubuntu) and `:shared:iosSimulatorArm64Test` (macOS). Gradle cache via
  `gradle/actions/setup-gradle`; reports are uploaded only when a job fails. No API key is needed.
- **`build-apk.yml`** — manual (`workflow_dispatch`): builds the debug APK and uploads it as the
  `app-debug-apk` artifact, deleting the previous one so only the latest APK is kept.

The full iOS app build (Xcode + CocoaPods + Yandex) runs locally.
