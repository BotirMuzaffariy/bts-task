# Secrets (Yandex MapKit API key)

The key is **never** hard-coded, committed, or logged.

## Android

- `local.properties` (already git-ignored): `YANDEX_MAPKIT_API_KEY=your_key`
- `androidApp/build.gradle.kts` reads it and exposes `BuildConfig.YANDEX_MAPKIT_API_KEY`
  (empty string if missing, so the project still builds — e.g. in CI).
- Used once in `BtsApplication.onCreate()` → `MapKitFactory.setApiKey(...)`.

## iOS

- `iosApp/Configuration/Secrets.xcconfig` (git-ignored): `YANDEX_MAPKIT_API_KEY = your_key`
- `Secrets.xcconfig.example` is committed as the template.
- `Config.xcconfig` includes it optionally: `#include? "Secrets.xcconfig"`.
- `Info.plist`: `YandexMapKitApiKey = $(YANDEX_MAPKIT_API_KEY)`; Swift reads it from `Bundle.main` at startup.

## Rules

- A missing key must not crash the build; at runtime the map shows an error/blank tile state.
- Before every commit, check the diff for the key (`git diff --cached | grep -i -E "api.?key"`).
- README documents where to put the key.

## Implementation log

_Append entries as work lands._
- 2026-12-06 — Android key: `androidApp/build.gradle.kts` → `BuildConfig.YANDEX_MAPKIT_API_KEY` (empty if
  missing). iOS: `Config.xcconfig` includes `Secrets.xcconfig` (git-ignored, template `.example`) →
  Info.plist `YandexMapKitApiKey` → Swift `YMKMapKit.setApiKey`.
