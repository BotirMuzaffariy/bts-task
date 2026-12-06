# Presentation: screens, navigation, design system

## Navigation

JetBrains `navigation-compose`, type-safe `@Serializable` navigation keys. They are named `*Destination`
because `XxxRoute` is the screen composable that wires the ViewModel (see [mvi.md](mvi.md)):

| Destination | Screen | Bottom bar |
|---|---|---|
| `OrderListDestination` | Order list ("Asosiy" tab, start destination) | visible |
| `CreateOrderDestination` | Create order ("Yangi buyurtma" tab) | visible |
| `OrderDetailsDestination(orderId: Long)` | Order map | hidden (full screen) |

- Back on create order returns to the list tab. After a successful save the ViewModel sends
  `NavigateBack`-style event → navigate to the list tab; the new order appears because the list observes the DB Flow.
- Tab switching uses `launchSingleTop` + `restoreState` so tabs do not stack.
- Insets: the root `Scaffold` reserves space only for the bottom bar (`contentWindowInsets = WindowInsets(0)`);
  each screen handles the status/navigation bar insets itself (its own top bar or a full-screen map).

## Design system (from the provided UI designs)

- Light theme; background light grey, cards white with rounded corners, no heavy elevation.
- Primary green (≈ `#4CAF50`) for the confirm button, selected tab, route line, delivery marker.
- Address block: pickup = small circle icon, delivery = green pin; title line + grey subtitle line.
- Card: distance ("20 KM") left, "No. F15306" right (grey), divider, address block.
- Details sheet: distance centered, divider, address block.
- Exact tokens live in `presentation/designsystem/` (`BtsColors`, `BtsTypography`, spacing constants).

## UI states (every screen must render them explicitly)

| State | Where |
|---|---|
| Loading | list initial load; location/reverse geocoding in the "Qayerdan" field; route building |
| Empty | list with no orders; search with no matches ("Topilmadi") |
| Error | geocoding/route failure (with retry), save failure, validation ("Ikkala maydonni to'ldiring") |
| Permission denied | create order + order details: message + "Sozlamalarni ochish" button |
| GPS disabled | create order + order details: message asking to turn on location |

## Strings

All user-visible text in Uzbek, in `composeResources/values/strings.xml`, accessed via
`stringResource(Res.string.xxx)`. ViewModels expose message **keys/types** (e.g. a sealed `UiMessage`),
not raw strings, so they stay testable and resource-free.

## Implementation log

_Append entries as work lands._

- 2026-12-05 — App shell. `presentation/designsystem/`: `BtsColors` (primary `#4CAF50`, light grey
  background, white surface, secondary grey text), `BtsTypography`, `BtsSpacing`/`BtsCorners` (numeric names: `Space16`, `Radius12`), `BtsTheme`
  (light only), components `BtsLoadingView` and `BtsMessageView` (title, optional message and action) for
  loading/empty/error states. `presentation/navigation/`: destinations, `TopLevelDestination` enum (tab →
  destination, label, icon), `BtsBottomBar` (selection via `hasRoute` on the destination hierarchy;
  `isTopLevel` hides the bar on order details), `AppNavHost` with title-only placeholder screens until the
  real screens land, `navigateToTopLevel`. `App()` = `BtsTheme` + `Scaffold` + nav host. Strings in
  `composeResources/values/strings.xml`; the generated `Res` class is internal, package
  `uz.muzaffariy.btstask.resources`. Tab icons are vector drawables in `composeResources/drawable/`
  (no material-icons dependency).
- 2026-12-05 — Order list screen (`feature/orderlist/`): `OrderListContract` (query, search open, loading,
  error, orders; derived `isEmptyList` / `isNothingFound`), `OrderListViewModel` (query derived from state →
  debounce 300 ms, 0 ms when cleared → `flatMapLatest` repository → `OrderListUiMapper`; error → retry
  relaunches the pipeline), `OrderListRoute` / `OrderListScreen` with `OrderListTopBar` (title ↔ search
  field) and `OrderCard`. Shared: `UiAddressM`, `DomainAddressM.toUi()`, `formatDistance` (`850 M`,
  `2.4 KM`, `20 KM`), `BtsAddressBlock` (pickup/dropoff icons joined by a line; reused by order details).
  Bottom bar uses outline icons without the indicator pill, as in the mockup. Gotcha: CMP's common
  `BackHandler` does not resolve for the Android target in CMP 1.13, so system back does not close the
  search field (the "×" button does).
- 2026-12-06 — Create order screen (`feature/createorder/`): one `AddressFieldState` per field (text,
  subtitle, point, loading, message); map content derived from state. Permission/GPS checked on every
  resume; first GPS fix (15 s timeout) becomes the pickup and is reverse-geocoded; typing → 600 ms debounce →
  forward geocoding (text set by reverse geocoding never triggers it); marker drag → reverse geocoding; both
  points → route (previous request cancelled) with distance; confirm → `CreateOrderUseCase`, success returns to
  the list tab and resets the form. Dropoff has no marker until an address is entered. Permission denied /
  GPS off cover only the map area, the form stays usable.
- 2026-12-06 — Order details (`feature/orderdetails/`): `OrderDetailsViewModel` gets `orderId` as a Koin
  parameter (`toRoute<OrderDetailsDestination>()` in the nav host). Order observed from the DB (not found
  state); A→B road route built once (retry on failure); camera fits A and B once. Live tracking is one job
  started on `ScreenStarted` (permission granted + GPS on) and cancelled on `ScreenStopped`: the shared
  location flow moves the user marker on every fix and feeds `TrackRouteToDestinationUseCase` (user→B,
  Secondary polyline, rebuilt after ≥ 50 m). Permission/GPS problems are a compact banner over the map, the
  order info stays visible. User marker is blue (pickup uses the green location marker). `LocationAccess`
  moved to `presentation/model/` (shared by both map screens).
- 2026-12-06 — UI models hold values with display getters: `UiAddressM` carries its `point`; `UiOrderM` (one model
  and one `OrderUiMapper` in `presentation/model` and `presentation/mapper`, shared by list and details) holds `number`/`distanceMeters` with `@Composable` `numberText`/`distanceText` getters
  that read `order_number`, `distance_meters`, `distance_kilometers` from `strings.xml` (`orderNumberText`,
  `distanceText`; `formatDistance` only rounds and picks the unit). Order details state reads points from
  `order.pickup/dropoff`; create order shows `distanceText(route.distanceMeters)`. `AddressFieldState` stays separate: it is editable
  form state with a nullable point.
