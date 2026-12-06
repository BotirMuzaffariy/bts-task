# Testing

## Strategy

- Unit tests in `shared/src/commonTest` — they run on JVM (fast) and on the iOS simulator.
- Every feature ships together with its tests.
- Libraries: `kotlin.test`, `kotlinx-coroutines-test`. **No mocking library** (does not run on Kotlin/Native) — fakes.
- Platform code (map views, CoreLocation, Fused, Swift bridges) is verified manually on devices; note manual checks in the area's implementation log.

## What is covered

| Target | Examples |
|---|---|
| ViewModels | intents → state transitions; events emitted; loading/empty/error/permission/GPS states |
| Use cases | `CreateOrderUseCase`: validation, route required, number collision → regenerate, retry limit |
| Repository | ordering nearest first, search partial + case-insensitive (with an in-memory DB where feasible) |
| UI mappers | distance formatting ("20 KM"), address lines, order number display |

## Conventions

- Fakes in `commonTest/.../fake/`: `FakeOrderRepository`, `FakeLocationTracker`, `FakeLocationAvailability`,
  `FakeGeocoder`, `FakeRouteProvider`, `FakeOrderNumberGenerator`. Controllable + record calls.
- `Dispatchers.setMain(StandardTestDispatcher())` in `@BeforeTest`, `resetMain()` in `@AfterTest`.
- Debounce: `advanceTimeBy` / `advanceUntilIdle`, never real `delay`.
- Test names: backticked behaviour sentences.

## Commands

```bash
./gradlew :shared:testAndroidHostTest       # JVM
./gradlew :shared:iosSimulatorArm64Test     # iOS simulator
```

## Implementation log

_Append entries as work lands._

- 2026-12-05 — Fakes: `FakeOrderRepository` (scripted insert results, records orders), `FakeOrderNumberGenerator`
  (scripted sequence), `FakeRouteProvider` (suspend lambda: route / null / throw / suspend; counts cancellations).
  Tests for `BaseViewModel` (state, buffered and non-replayed events), `DomainGeoPointM` distance,
  `DomainOrderNumberM` validation, `RandomOrderNumberGenerator`, `CreateOrderUseCase` (validation, retries,
  attempt limit) and `TrackRouteToDestinationUseCase` (threshold from the last calculation point, NotFound/Failed,
  stale calculation cancelled). 33 tests, green on JVM and iOS simulator. `CollectEvents` is verified manually.
- 2026-12-05 — `FakeOrderDao` (pushable observe flows, scripted insert row id, records queries/entities).
  Tests for `OrderEntityMapper` (both directions, round trip) and `OrderRepositoryImpl` (query trim/upper-case,
  LIKE wildcard escaping, mapping and order preserved, null order, `Inserted` / `DuplicateNumber`). 47 JVM tests total.
- 2026-12-05 — `di/SharedModulesTest` (7 tests): builds an isolated graph with
  `koinApplication { modules(sharedModules + overrides) }` (no global `startKoin`), replacing `OrderDao` with
  `FakeOrderDao`; checks that the repository, use case, clock and number generator resolve and that scopes
  are right (repository singleton, use case factory). The platform module (real Room builder) is not covered
  by unit tests. 54 JVM tests in total.
- 2026-12-06 — `DistanceFormatterTest` (8), `OrderListUiMapperTest` (4), `OrderListViewModelTest` (13:
  loading/content/empty, debounce at 299/300 ms, immediate clear, nothing found, error + retry, search
  open/close, navigation event). `FakeOrderRepository` gained per-query flows, recorded queries and a
  failure switch. 79 JVM tests in total.
- 2026-12-06 — Create order: `CreateOrderViewModelTest` (27), `CreateOrderContractTest` (5),
  `CreateOrderUiMapperTest` (5); new fakes `FakeLocationTracker`, `FakeLocationAvailability`, `FakeGeocoder`.
  115 JVM tests in total.
- 2026-12-06 — Order details: `OrderDetailsViewModelTest` (24), `OrderDetailsContractTest` (8),
  `OrderDetailsUiMapperTest` (3). `FakeOrderRepository.setOrder`, `FakeLocationTracker.activeCollectorCount`
  (checks the location provider is released on stop).
- 2026-12-06 — Two-phase live route: 3 contract tests (polylines per phase) and 5 ViewModel tests (pickup first,
  switch within 30 m, route cleared on switch, latch, no switch at ~33 m). `FakeRouteProvider` records
  destinations.
- 2026-12-06 — CI (`.github/workflows/ci.yml`) runs `ktlintCheck detekt`, `:shared:testAndroidHostTest` and
  `:shared:iosSimulatorArm64Test` on every push to `main`; the full suite (156 tests) passes on the JVM and on
  the iOS simulator. The Gradle build needs no `local.properties`, so CI runs without the API key.
