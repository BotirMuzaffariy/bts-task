# Data layer (Room KMP)

## Design

- **Room KMP** with KSP, `androidx.sqlite:sqlite-bundled` (`BundledSQLiteDriver`) and
  `setQueryCoroutineContext(Dispatchers.IO)` so queries never run on the main thread.
- `AppDatabase` is annotated with `@ConstructedBy(AppDatabaseConstructor::class)` (Room generates the
  `actual`s). The platform-specific part is only the builder / file path:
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
| `distance_meters` | Double | taken from the A→B route |
| `created_at` | Long (epoch millis) | ordering: newest first |

The A→B polyline is **not** stored; it is recalculated on the details screen (always current road data,
smaller DB). Distance is stored because the list shows it without a map.

## DAO

- `observeOrders(query: String): Flow<List<OrderEntity>>` — `WHERE number LIKE '%' || :query || '%'
  ORDER BY created_at DESC`. SQLite `LIKE` is case-insensitive for ASCII, which covers `F` + digits;
  the query is trimmed and upper-cased before use.
- `observeOrder(id)` / `getOrder(id)`
- `insert(order)` with `OnConflictStrategy.ABORT` → a duplicate `number` throws, which the repository
  turns into a typed "number taken" result.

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

- 2026-12-05 — Build setup: Room 2.8.5 + `androidx.room` Gradle plugin (schemas in `shared/schemas/`),
  KSP 2.3.15 with `room-compiler` added to `kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64`,
  `sqlite-bundled` 2.7.1. No database code yet.
