# Code style

## Naming

- Names say what a thing **is** or **does** in domain language: `pickupAddress`, `dropoffAddress`,
  `observeOrders`, `buildRoute`, `isLocationLoading`. No abbreviations (`addr`, `loc`, `vm`, `ord`).
- **Model naming per layer** (owner's convention — mandatory):

  | Layer | Pattern | Examples | Location |
  |---|---|---|---|
  | Domain | `Domain<Name>M` | `DomainOrderM`, `DomainAddressM`, `DomainGeoPointM`, `DomainRouteM`, `DomainOrderNumberM` | `domain/model/` |
  | Data (Room) | `<Name>Entity` | `OrderEntity` | `data/local/` |
  | UI | `Ui<Name>M` | `UiOrderM`, `UiAddressM`, `UiOrderDetailsM` | `presentation/model/` (shared) or `presentation/feature/<x>/model/` |

  Applies to data-holding models only. Interfaces, services, enums of states, MVI contracts
  (`XxxState`/`XxxIntent`/`XxxEvent`) and map presentation types (`MapState`, `MapMarker`) keep their role names.
- Pickup/dropoff wording everywhere in code (UI shows "Qayerdan"/"Qayerga").
- Booleans as predicates: `isLoading`, `hasRoute`, `canSubmit`.
- Avoid dumping-ground names: `Utils`, `Helper`, `Manager`, `Data`, `Info`.
- Classes by role suffix: `…Repository`, `…RepositoryImpl`, `…UseCase`, `…ViewModel`, `…UiMapper`,
  `…Contract`, `…Bridge` (iOS callback interfaces), `…Dao`, `…Entity`.
- Constants: `UPPER_SNAKE_CASE` in `companion object` or top-level `private const val`.

## Functions & classes

- Small, single-purpose functions; early returns; no `!!`; no magic numbers.
- Prefer immutable data (`val`, `List`, `data class` `copy`).
- Visibility as narrow as possible (`internal`/`private` by default for implementations).

## KDoc & comments

- English. KDoc on public classes, interfaces and functions whose purpose is not obvious from the name,
  and on non-obvious logic (thresholds, lifecycle handling, platform quirks).
- Explain **why**, not **what**. No line-by-line comments, no commented-out code.

## Static analysis

- **ktlint** (formatting) and **detekt** (code smells), run locally with
  `./gradlew ktlintCheck detekt` and in CI.
- detekt config: `config/detekt/detekt.yml` (defaults + project tweaks, documented inline).
- Composable functions are PascalCase — the ktlint/detekt function-naming rule ignores `@Composable`.

## Implementation log

_Append entries as work lands._

- 2026-12-05 — ktlint (`org.jlleitschuh.gradle.ktlint` 14.2.0, `ktlint_official` style via `.editorconfig`,
  max line 120, Composable functions exempt from function naming) and detekt (`dev.detekt` 2.0.0-alpha.7 —
  the 1.23.x line is built for Kotlin 2.0 and does not target 2.4) applied to every module from the root
  `build.gradle.kts`. Gotcha: in a KMP module the plain `detekt` task reports NO-SOURCE, because its default
  source is `src/main`; it is pointed at `src/**/kotlin/**/*.kt` explicitly. Generated sources under `build/`
  are excluded from ktlint. Template sample code (Greeting/Platform) was removed; the iOS entry point was
  renamed `mainViewController()` to satisfy function naming.
