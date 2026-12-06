# MVI (presentation pattern)

## Flow

```
 View ──Intent──▶ ViewModel ──▶ use case / repository
  ▲                 │   │
  └──── State ──────┘   └──── Event (one-off) ────▶ View
```

- **State** — the complete, immutable screen state (`data class`). The UI renders only from it.
- **Intent** — something the user did or the screen reported (`sealed interface`). The only input to a ViewModel.
- **Event** — one-off command from ViewModel to UI that must not be replayed (navigation, open settings,
  request permission, transient message). Sent through a `Channel`.

Rules:
1. Single source of truth: everything visible is in `State`. `remember` only for purely visual state
   (e.g. scroll position, focus).
2. State changes only via `updateState { copy(...) }` (atomic `MutableStateFlow.update`).
3. No duplicated state: derive flows from `state` (`state.map { it.query }.distinctUntilChanged()`),
   never keep a parallel private `MutableStateFlow` of the same value.
4. Persistent facts (permission denied, error message on screen) are **state**; things that happen once
   (navigate, open settings) are **events**.
5. ViewModels contain no mapping code — they call `XxxUiMapper`.

## Base types (`core/base/`)

```kotlin
interface BaseState
interface BaseIntent
interface BaseEvent

abstract class BaseViewModel<State : BaseState, Intent : BaseIntent, Event : BaseEvent>(
    initialState: State,
) : ViewModel() {
    val state: StateFlow<State>          // collected with collectAsStateWithLifecycle
    val events: Flow<Event>              // Channel(BUFFERED).receiveAsFlow()
    protected val currentState: State
    abstract fun onIntent(intent: Intent)
    protected fun updateState(reduce: State.() -> State)
    protected fun sendEvent(event: Event)
}
```

`CollectEvents(events) { … }` composable collects events with the lifecycle (STARTED) so they are not
lost while the screen is in the background and not handled twice.

## Contract file

One `XxxContract.kt` per screen, top-level declarations:

```kotlin
data class OrderListState(...) : BaseState
sealed interface OrderListIntent : BaseIntent { ... }
sealed interface OrderListEvent : BaseEvent { ... }
```

Reading the contract tells you everything the screen can show, receive and emit. Adding a feature
follows: contract → ViewModel `when` (compiler forces it) → UI.

## Screen split

- `XxxRoute(...)` — gets the ViewModel (`koinViewModel()`), collects `state` and `events`, translates
  events into navigation callbacks / platform actions.
- `XxxScreen(state, onIntent)` — stateless, previewable, no ViewModel or Koin references.

## Naming

| Thing | Name |
|---|---|
| Contract file | `OrderListContract.kt` |
| State / Intent / Event | `OrderListState`, `OrderListIntent`, `OrderListEvent` |
| Intent cases | past-tense user actions or reports: `SearchQueryChanged`, `OrderClicked`, `PermissionResultReceived` |
| Event cases | imperative commands: `NavigateToOrderDetails`, `OpenAppSettings`, `RequestLocationPermission` |
| ViewModel | `OrderListViewModel` |
| UI model / mapper | `UiOrderM`, `OrderUiMapper` (see [code-style.md](code-style.md) for model naming) |

## UI models

- Live only in presentation: `presentation/model/` when used by several screens (e.g. `UiAddressM`),
  otherwise `presentation/feature/<feature>/model/` (e.g. a model only one screen uses).
- One model per concept: screens that show the same object share its model and mapper (`UiOrderM` +
  `OrderUiMapper` serve both the list and the details screen) instead of near-identical copies.
- Hold the values the screen needs (`number`, `distanceMeters`, address title/subtitle and `point`), so
  everything that belongs to one object stays in that model instead of separate state fields.
- Display text is a `@Composable` getter on the model that reads string resources
  (`val numberText: String @Composable get() = orderNumberText(number)`). No UI text is hard-coded: labels,
  prefixes and units (`No. %1$s`, `%1$s KM`) live in `strings.xml`. Pure rounding logic stays testable outside
  Compose (`formatDistance` returns the amount and the unit).
- No business logic, no Room/Yandex types. Immutable `data class`.
- Produced by `XxxUiMapper` from domain models (`DomainXxxM`); domain and data never reference them.

## Implementation log

_Append entries as work lands._

- 2026-12-05 — `core/base/`: `BaseState`/`BaseIntent`/`BaseEvent` markers (`BaseContract.kt`),
  `BaseViewModel` (StateFlow state, buffered `Channel` events, `updateState` via `MutableStateFlow.update`),
  `CollectEvents` composable (`repeatOnLifecycle(STARTED)` + `rememberUpdatedState`).
