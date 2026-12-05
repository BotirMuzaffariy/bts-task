# CI (GitHub Actions)

Repo is **private**
(GitHub Free: 2000 min/month, macOS minutes count ×10, 500 MB artifact storage).

## `.github/workflows/ci.yml` — automatic checks

- Trigger: `push` to `main` only; `paths-ignore: ['**.md', 'docs/**']`.
- `concurrency: ci-${{ github.ref }}` with `cancel-in-progress: true`.
- Jobs run in parallel:

| Job | Runner | Steps |
|---|---|---|
| `static-analysis` | ubuntu | `./gradlew ktlintCheck detekt` |
| `android-tests` | ubuntu | `./gradlew :shared:testAndroidHostTest` (no APK build) |
| `ios-tests` | macos | `./gradlew :shared:iosSimulatorArm64Test` (Kotlin/Native compile + tests) |

- Each job: checkout → setup JDK → `gradle/actions/setup-gradle` (cache) → command.
- Reports (test results, detekt) uploaded **only on failure** (`if: failure()`).
- No Yandex key needed: the build uses an empty key placeholder.
- README shows a CI status badge.

## `.github/workflows/build-apk.yml` — manual APK

- Trigger: `workflow_dispatch` only ("Run workflow" button, choose branch).
- `permissions: actions: write` (to delete old artifacts), `contents: read`.
- Steps: checkout → JDK → Gradle cache → delete previous artifacts named `app-debug-apk`
  (`actions/github-script`, GitHub REST API) → `./gradlew :androidApp:assembleDebug` →
  `actions/upload-artifact` name `app-debug-apk`, **default retention (90 days)**.
- Result: only the latest debug APK exists in the repo's artifacts.

## Not covered by CI

Full iOS app build (Xcode + CocoaPods + Yandex) and on-device behaviour — verified manually on devices.

## Implementation log

_Append entries as work lands._
