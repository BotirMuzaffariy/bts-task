# Data layer (Room KMP)

## Design

- **Room KMP** with KSP, `androidx.sqlite:sqlite-bundled` (`BundledSQLiteDriver`) and
  `setQueryCoroutineContext(Dispatchers.IO)` so queries never run on the main thread.
- `AppDatabase` is annotated with `@ConstructedBy(AppDatabaseConstructor::class)` (Room generates the
  `actual`s). The platform-specific part is only the builder / file path (plain platform functions
  `createAppDatabaseBuilder(...)`, finished by the common `buildAppDatabase(builder)`):
  - Android: `context.getDatabasePath("bts_task.db")`
  - iOS: `NSDocumentDirectory` + `/bts_task.db`
- Schema exported to `shared/schemas/` (`room { schemaDirectory(...) }`) for future migrations.

## Entity

`OrderEntity` (table `orders`):

| Column | Type | Notes |
|---|---|---|
| `id` | Long, PK autoGenerate | |
| `number` | String | **UNIQUE index** — e.g. `F15306` |
| `pickup_title`, `pickup_subtitle` | String | address lines as shown on the card |
| `pickup_latitude`, `pickup_longitude` | Double | |
| `dropoff_title`, `dropoff_subtitle` | String | |
| `dropoff_latitude`, `dropoff_longitude` | Double | |
| `distance_meters` | Double | taken from the A→B route; ordering: nearest first |
| `created_at` | Long (epoch millis) | tie-break ordering: newer first |

The A→B polyline is **not** stored; it is recalculated on the details screen (always current road data,
smaller DB). Distance is stored because the list shows it without a map.

## DAO

- `observeOrders(numberQuery: String): Flow<List<OrderEntity>>` — `WHERE number LIKE '%' || :numberQuery || '%'
  ESCAPE '\' ORDER BY distance_meters ASC, created_at DESC`. The repository trims and upper-cases the query and escapes the LIKE
  wildcards (`\`, `%`, `_`), so user input is matched literally.
- `observeOrder(orderId): Flow<OrderEntity?>`
- `insert(order): Long` with `OnConflictStrategy.IGNORE` → returns `-1` when the UNIQUE `number` already exists;
  the repository maps it to `InsertOrderResult.DuplicateNumber` (no exception handling needed).

## Repository

`OrderRepository` (domain) ← `OrderRepositoryImpl` (data). Returns `DomainOrderM`; entity ↔ domain mapping
in `data/mapper/OrderEntityMapper.kt`. No UI models here.

## Unique order number

`CreateOrderUseCase` generates `F` + 5 random digits through an injected `OrderNumberGenerator`
(deterministic in tests) and inserts. On UNIQUE violation it regenerates, up to a bounded number of
attempts (constant), then returns an error. The DB index is the real guarantee; the retry loop only
handles the collision gracefully.

## Implementation log

_Append entries as work lands._

- 2026-12-05 — Data layer: `OrderEntity` (flat columns, UNIQUE index on `number`), `OrderDao`
  (`observeOrders` with LIKE + `ESCAPE '\'`, `observeOrder`, `insert` with `IGNORE` → `-1` on duplicate),
  `AppDatabase` + Room-generated `AppDatabaseConstructor`, `buildAppDatabase` (bundled driver, `Dispatchers.IO`),
  platform builders `createAppDatabaseBuilder(context)` / `createAppDatabaseBuilder()` (iOS Documents dir),
  `OrderEntityMapper`, `OrderRepositoryImpl` (query trimmed, upper-cased, wildcards escaped). All `internal`.
  Schema v1 exported to `shared/schemas/`. `-Xexpect-actual-classes` added to silence the Beta warning for
  Room's expect/actual constructor. The repository is unit-tested against a fake DAO; the SQL itself
  (search, ordering, UNIQUE) is checked on a device.

- 2026-12-05 — Build setup: Room 2.8.5 + `androidx.room` Gradle plugin (schemas in `shared/schemas/`),
  KSP 2.3.15 with `room-compiler` added to `kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64`,
  `sqlite-bundled` 2.7.1. No database code yet.
- 2026-12-06 — Checked on the iOS simulator against the real database file: orders newest first, partial
  number search, `\`-escaped `_` matches literally, a duplicate number insert is ignored (0 rows changed).
- 2026-12-06 — List ordering is nearest first: `ORDER BY distance_meters ASC, created_at DESC` (shortest A→B
  distance on top, newer first on equal distance).
