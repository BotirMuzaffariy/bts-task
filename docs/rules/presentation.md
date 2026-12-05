# Presentation: screens, navigation, design system

## Navigation

JetBrains `navigation-compose`, type-safe `@Serializable` routes:

| Route | Screen | Bottom bar |
|---|---|---|
| `OrderListRoute` | Order list ("Asosiy" tab) | visible |
| `CreateOrderRoute` | Create order ("Yangi buyurtma" tab) | visible |
| `OrderDetailsRoute(orderId: Long)` | Order map | hidden (full screen) |

- Back on create order returns to the list tab. After a successful save the ViewModel sends
  `NavigateBack`-style event → navigate to the list tab; the new order appears because the list observes the DB Flow.
- Tab switching uses `launchSingleTop` + `restoreState` so tabs do not stack.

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
