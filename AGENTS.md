# AGENTS.md — project context for any AI assistant

This file is the entry point for any AI agent (Claude, Codex, Cursor, …) working in this repository.

## What this project is

A **Kotlin Multiplatform + Compose Multiplatform** order-delivery app for **Android and iOS** with three
screens backed by **Yandex MapKit**.

| Screen | Purpose |
|---|---|
| Order list (`orderlist`) | Home tab. All orders from the local DB, nearest (shortest distance) first, search by order number |
| Order details (`orderdetails`) | Full-screen Yandex map: A→B route, live user marker, live route user→B, details sheet |
| Create order (`createorder`) | Second tab. Map with two draggable markers + "Qayerdan"/"Qayerga" fields, GPS prefill, reverse geocoding, route, save |

## Documentation (`docs/rules/`)

Each file describes how one area is designed, the rules to follow, and an **Implementation log** of what
was built and how. Read the file of an area before touching it; append to its log afterwards.

| File | Area |
|---|---|
| [spec.md](docs/rules/spec.md) | What the app does: screens, behaviour, technical requirements |
| [architecture.md](docs/rules/architecture.md) | Layers, shared vs platform code, package tree, iOS bridges, key decisions |
| [mvi.md](docs/rules/mvi.md) | MVI base classes, contracts, ViewModel/Route/Screen rules, UI models |
| [data.md](docs/rules/data.md) | Room KMP database, repository, unique order numbers |
| [location-and-permissions.md](docs/rules/location-and-permissions.md) | GPS tracking and location permission on both platforms |
| [maps.md](docs/rules/maps.md) | Yandex MapKit: map composable, geocoding, routing |
| [presentation.md](docs/rules/presentation.md) | Navigation, design system, UI states, strings |
| [testing.md](docs/rules/testing.md) | Test strategy, fakes, commands |
| [code-style.md](docs/rules/code-style.md) | Naming (incl. model naming), KDoc, ktlint/detekt |
| [secrets.md](docs/rules/secrets.md) | Yandex API key handling |
| [ci.md](docs/rules/ci.md) | GitHub Actions design |

The designs in these files were agreed with the project owner. Do not change them on your own; if one
seems wrong, raise it with the owner.

## Tech stack

- Kotlin 2.4.x, Compose Multiplatform 1.13.x, AGP 9.x, Gradle version catalog (`gradle/libs.versions.toml`)
- Architecture: Clean Architecture (domain / data / presentation) + **MVI** presentation
- Room KMP (+ KSP, bundled SQLite driver) — the single source of orders
- Koin (DI), JetBrains `navigation-compose` (type-safe routes), Coroutines / Flow
- Yandex MapKit **full** SDK: Android via Gradle, iOS via **CocoaPods**; iOS Yandex code is written in Swift
  and reaches Kotlin through callback **bridges**
- Location: native implementations only — `FusedLocationProviderClient` (Android) and `CLLocationManager`
  (iOS, written in Kotlin). **No third-party location libraries.**
- Permissions: own implementation (no moko-permissions)
- Tests: `kotlin.test` + coroutines-test in `commonTest`, fakes instead of mocks
- Static analysis: ktlint + detekt. CI: GitHub Actions

## Module layout

```
androidApp/   Android entry point (Application: MapKit key + Koin start, MainActivity)
iosApp/       iOS entry point (SwiftUI App, MapKit key, Swift Yandex bridges), CocoaPods
shared/       All shared code: domain, data, presentation (CMP UI), DI
  commonMain/   platform-agnostic code ONLY — no android.*, platform.*, UIKit, Yandex types
  androidMain/  Android actuals: location, permissions, Yandex (Kotlin), map view, DB builder
  iosMain/      iOS actuals: location (CoreLocation), permissions, bridge interfaces + adapters, DB builder
  commonTest/   unit tests
docs/rules/   per-area design + implementation log
```

Package root: `uz.muzaffariy.btstask`. Full tree: [`architecture.md`](docs/rules/architecture.md).

## Non-negotiable rules

1. **`commonMain` stays platform-free.** Platform work goes behind a domain interface or `expect`/`actual`.
2. **Dependency direction:** presentation → domain ← data/platform. Domain is pure Kotlin and depends on nothing.
3. **MVI naming:** `BaseViewModel`, `BaseState`, `BaseIntent`, `BaseEvent`. Per screen one `XxxContract.kt`
   with `XxxState` / `XxxIntent` / `XxxEvent`. Intent = UI → VM, Event = one-off VM → UI. See [`mvi.md`](docs/rules/mvi.md).
4. **Repositories return domain models.** Domain → UI mapping lives in presentation `XxxUiMapper` classes
   injected into ViewModels — never inline mapping code in a ViewModel, never UI models in data.
   **Model naming:** domain `Domain<Name>M` (`DomainOrderM`), Room `<Name>Entity` (`OrderEntity`),
   UI `Ui<Name>M` (`UiOrderM`, lives only in presentation). See [`code-style.md`](docs/rules/code-style.md).
5. **Use cases only where there is a business rule** (e.g. `CreateOrderUseCase`). Simple reads call the repository directly.
6. **No secrets in the repo.** The Yandex API key comes from `local.properties` (Android) and a git-ignored
   `Secrets.xcconfig` (iOS). See [`secrets.md`](docs/rules/secrets.md).
7. **Lifecycle safety:** maps, location updates and Yandex sessions start/stop with the lifecycle; no leaks.
8. **Every UI state is explicit:** loading, error, empty, permission denied, GPS disabled.
9. **Strings & KDoc:** UI strings are Uzbek (match the design), kept in resources.
   KDoc and comments in English, on public types/functions and non-obvious logic — not on every line.
10. **Commits:** Conventional Commits (`feat(scope): subject`, types `feat`/`fix`/`refactor`/`test`/`docs`/`build`/`ci`/`chore`),
    one logical change per commit, body lists what was done and why.

## Commands

```bash
./gradlew :androidApp:assembleDebug                 # Android debug build
./gradlew :shared:testAndroidHostTest               # commonTest on JVM (fast)
./gradlew :shared:iosSimulatorArm64Test             # commonTest on iOS simulator
./gradlew :shared:compileKotlinIosSimulatorArm64    # iOS Kotlin compile check
./gradlew ktlintCheck detekt                        # static analysis
cd iosApp && pod install                            # then open iosApp.xcworkspace in Xcode
```
