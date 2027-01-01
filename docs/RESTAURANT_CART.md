# Phase 1 — Restaurant, search and cart

Branch: `feature/restaurant-cart`. Scope: project specification §2.3 and the corresponding tests in §2.7. Other phase-one features remain the responsibility of their respective branches.

## Run independently (Windows / Android Studio)

1. From a clean, working main foundation, create the feature branch (`git switch -c feature/restaurant-cart`) and copy the overlay into the repository root. Do not replace the entire repository or local.properties.
2. Sync Gradle in Android Studio. The project uses the existing Kotlin/Compose/AGP versions and uses **KAPT** for Room's annotation processor, rather than reintroducing the previously failing KSP Gradle plugin. Internet access to the existing Gradle repositories is needed for any new dependencies.
3. Install Node.js 22.13 or newer. Node 22.13+ provides the built-in SQLite module. From the Android project root, open a terminal:
   ```powershell
   cd backend/restaurant
   node --version
   npm ci
   npm test
   npm run demo
   ```
   Keep the last process running. It listens on 127.0.0.1:8787 and seeds a persistent SQLite database at backend/restaurant/.local/demo.sqlite (ignored by Git).
4. Connect a USB-debugging-enabled Android phone or start an emulator. In a second terminal run:
   ```powershell
   adb devices
   adb reverse tcp:8787 tcp:8787
   ```
   If there are multiple devices use `adb -s DEVICE_SERIAL reverse tcp:8787 tcp:8787`. Use your SDK's platform-tools directory if adb is not on PATH. Run the **debug** variant from Android Studio. On the foundation screen, open **Food feature demo**, then choose Customer A/B or Restaurant A/B. The test credentials exist only in debug app sources and the local demo server. They do not replace actual login or the four application roles. The demo is not a publicly available server.
5. To reset fixtures, stop the server, delete backend/restaurant/.local/demo.sqlite and any SQLite -wal/-shm files, restart, and clear the app's test database via Android Settings > Apps > SANWay > Storage > Clear data (only for a test install; this deletes all local state). Never reset shared production data.

## Verification checklist

- [ ] Restaurant A: edit name/address/active status; add a dish, edit price, mark unavailable without removing, delete a test dish.
- [ ] Customer A: choose a restaurant; see its menu. Add an available dish, open cart, change quantity, remove. Verify total = sum(price × quantity); no delivery fee or checkout.
- [ ] Two-account scenario: change price with Restaurant A, return to Customer A, refresh menu and cart; verify new price and total. Mark item unavailable and verify add / increase disabled. Existing unavailable items can be reduced or removed.
- [ ] Restaurant B can see/manage its own restaurant, but cannot edit Restaurant A through the API. Customer cannot use owner mutation endpoints (tested by HTTP tests).
- [ ] Customer A: search for Pizza, immediately replace with Kebab. Only the new query should show. Scroll to load multiple pages; fixtures contain 32 restaurants and 256 foods (initial page 12).
- [ ] No results, server stopped / error, Retry, loading and empty cart/menu. Stop demo server to simulate unavailable API; search history remains accessible from the history button (Room); previously loaded visible menu is cached. Start server again and press Retry. For actual connectivity-reconnect verification use the integrated network server: switching airplane mode may not interrupt the USB ADB tunnel. Menu sync is triggered by Android network reconnect and a refresh; version guard prevents overwriting a newer cache entry.
- [ ] Separate accounts: search for a unique query in Customer A, switch to B and check history + cart isolation; relaunch and confirm history persists.
- [ ] Verify EN/FA and light/dark through system configuration now; after settings integration, verify app language/theme toggles as specified.
- [ ] Android Unit Tests: from repository root `.\gradlew.bat :app:testDebugUnitTest`.
- [ ] With local demo running and adb reverse active, run `.\gradlew.bat :app:connectedDebugAndroidTest`. The written Room test checks stale versions/history isolation; the written Compose tests exercise customer search/cart and owner-create -> customer search via HTTP. Start from fresh demo data for reliable UI tests. The owner test creates a distinctly named test dish; delete it manually or reset the demo after testing.
- [ ] Install on a physical device, capture a short video of the two roles working. Save the APK/video for final team submission only after integration, including the other roles.

## Production integration — share with the auth/backend teammate

The feature is independent of OTP, profile, notifications, settings, wallet and ride UI. It does not implement them. The test chooser is only a development entry point, not the final app navigation.

- Add `foodModule` alongside the other modules (already added in SANWayApplication.kt). Preserve that line when combining application initialization.
- The real auth/navigation module should create `FoodSession(accountId, FoodRole.CUSTOMER or FoodRole.RESTAURANT, accessToken, apiBaseUrl)` from verified login information, and route to `FoodFeatureScreen(session, onExit = ...)` only for these roles. `baseUrl` must have a trailing slash and include `/api/v1/`. Do not pass driver/courier roles. Clear food destinations/back stack when account changes. Release builds contain no demo entry. Use HTTPS in integrated deployments.
- The Express router can be mounted at `/api/v1` in the shared server using `createRestaurantRouter({ store, authenticate })`. The authentication callback must verify the real access token, return a trusted account ID and role, and reject invalid/expired tokens. See backend/restaurant/README.md.
- The server schema needs existing restaurant records associated with genuine registered restaurant-role accounts. The demo uses its own seeded accounts, not shared users. Agree on IDs and optionally add foreign keys to the final common users table during integration. The PostgreSQL adapter and SQL schema are provided but the PostgreSQL database itself has not been deployed or tested here. The tested server uses the same route/store logic with local SQLite.
- Design tokens and both locale resources are already in the foundation. Resolve conflicts in SANWayNavHost.kt, SANWayApplication.kt and app/build.gradle.kts carefully; don't overwrite other members' later work.
- Money is integer toman, menuVersion is a server-side integer incremented on each edit, cart is persisted by account and food ID/quantity. No payment/financial request IDs are needed in this feature. Use the shared middleware for request tracing/time metadata if the team adds it.

## Verification status at delivery

The four backend HTTP integration tests passed on the local demo store. Pure Kotlin domain smoke checks (validation / amount / availability) passed. Android JUnit, Room and Compose tests are included. Full Android Gradle verification was attempted, but dependency resolution failed (HTTP 502 from the Maven mirror before Kotlin compilation). Their execution and the Android build require a working Gradle dependency connection and a connected device. Do not mark those tests as passed until they actually run.

## Approved visual redesign — 1 January 2027

All four food screens use the scoped `FoodTheme` and centralized `FoodDesign`
tokens. This preserves the shared SANWay theme, locale selection, navigation
entry point, Koin, repository contracts, Room and Paging 3 implementation.
Search uses compact thumbnail rows, a segmented switch, and history; the
customer menu uses compact rows and the actual cart summary; the manager has
a direct activity switch (the existing authorized restaurant update API),
availability switches and Edit/Delete menus; cart quantities and totals remain
server-backed. Each icon action has a localized accessibility label.
The visual mockup is a design reference rather than a source of factual prices,
counts or availability. Real data, the existing approved logo, and server
ordering are used. The bundled photos illustrate fictional demo restaurants
and known fixture dishes; a new dish with no HTTPS photo has a placeholder.

The optional fresh demo fixtures retain the same 32 restaurant IDs, 256 food
IDs and account IDs. Their names/addresses/descriptions are more varied, with
both open and closed restaurants. Existing SQLite databases are **not**
overwritten. The app localizes bilingual demo data at display time; user-entered
non-demo data is preserved. To see the new fixtures, stop the demo server and
back up/rename `.local` before restarting. A clean *test-only* app data store
may be needed because existing cached menu versions are intentionally protected.
Do not reset a shared/test account database without checking with your team.

The real server tests now include verification of distinct fixtures and
non-destructive initialization, as well as previous pagination, permission,
menu and cart tests. The UI tests match accessible icon buttons and verify
the restaurant activity switch against the server; paging counts are retained
as test semantics, not printed on the screen. Run the tests on the physical
device with ADB reverse and the local server. Confirm both system themes and
English/Persian layout, all error/retry/empty/loading states, and owner vs
customer operations before merging.

Verification for this redesign: five backend HTTP tests passed. Android
Gradle execution was attempted but the Gradle distribution could not be
downloaded (network unreachable) in the delivery environment. Android build,
instrumented tests, rendering fidelity on a device and integration with team
branches still require confirmation on your workstation.
