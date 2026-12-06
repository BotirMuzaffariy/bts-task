# Product spec — what the app does

An order-delivery app for **Android and iOS**. Orders are created on a map, stored on the device and
shown on a map with a live route. Three screens; the first two are reachable from a bottom bar
("Asosiy", "Yangi buyurtma").

## 1. Order list (home, "Asosiy" tab)

Shows every order stored on the device.

- Top bar: title "Buyurtmalar" and a search button.
- Each order is a card: distance ("20 KM"), order number ("No. F15306"), pickup address and delivery
  address, each with its icon.
- Nearest order (shortest distance) on top.
- Tapping a card opens the order map.
- Search filters orders by order number (partial, case-insensitive); "Topilmadi" when nothing matches.
- Empty state when there are no orders yet.

## 2. Order map ("Buyurtma")

Shows the selected order's route on a Yandex map and follows the user while they move.

- Top: back button and the order number. The map fills the screen (no bottom bar).
- Pickup and delivery markers with a green route line between them (road route from Yandex routing).
- The user's current location is a separate marker, updated in real time from GPS.
- A second route from the user's location to the delivery point, rebuilt as the user moves (≥ ~50 m).
- Bottom sheet with order details: distance, pickup and delivery addresses.
- Location permission is requested and handled (denied → explain + open settings; GPS off → message).
- Map and location updates start and stop with the screen lifecycle; nothing keeps running or leaks
  after leaving the screen.

## 3. Create order ("Yangi buyurtma" tab)

- Top: back button and title "Yangi buyurtma yaratish".
- Interactive Yandex map in the upper part with two markers: pickup and delivery.
- Form below: "Qayerdan" and "Qayerga" text fields and a "Tasdiqlash" button.
- On open, the device location is determined via GPS, the pickup marker is placed there and the
  "Qayerdan" field is filled with the address (reverse geocoding). The field shows a loading state
  while this happens.
- Map and fields are linked both ways:
  - dragging a marker updates its field with the new address;
  - typing an address moves the marker to it (600 ms debounce, first match).
- Once both points are set, the route between them is drawn and its distance shown.
- Both fields are required, and an order cannot be saved without a route; otherwise an error is shown.
- If location permission is denied, the user is asked to enable it in system settings (Android and iOS).
- After confirming, the order is saved with a unique number (`F` + 5 digits), the app returns to the
  order list and the new order appears there.

## Technical requirements

- Kotlin Multiplatform; business logic, data layer and ViewModels in the shared module.
- UI: Compose Multiplatform.
- Storage: Room (KMP). All orders are stored in and read from the local database only.
- Map: native Yandex MapKit SDKs (full variant: routing + search/geocoding).
- Location: a common API in shared code with native implementations per platform
  (`FusedLocationProviderClient` / `CLLocationManager`); no third-party location libraries.
- Permissions: own implementation.
- Coroutines/Flow, Koin.
- Every screen handles its states explicitly: loading, error, empty, permission denied, GPS disabled.
- Unit tests in `commonTest`; CI on GitHub Actions.
- API keys are never committed; the README explains where to put them.
- README: how to run, architecture, what is shared vs platform-specific and why.
