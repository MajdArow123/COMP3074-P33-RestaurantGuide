# Functional Prototype — Implementation Plan for Claude Code

**Project:** Personal Restaurant Guide (COMP3074, Group P 33 — Mjd Arow, Sami, Amran Hawaga)
**Repo:** `MajdArow123/COMP3074-P33-RestaurantGuide` · package `ca.gbc.restaurantguide` · Kotlin · XML Views (NOT Compose) · Navigation Component · minSdk 26
**Milestone due:** Nov 8, 2026, 11:59 PM — submit GitHub link + video "explaining the progress and presenting the implemented functionalities"

---

## 0. Instructions for Claude Code (read first)

You are working in an existing Android Studio project. Before changing anything:

1. Read the whole project: `app/build.gradle.kts`, root `build.gradle.kts`, `settings.gradle.kts`, `AndroidManifest.xml`, every file under `app/src/main/java/ca/gbc/restaurantguide/`, `res/navigation/nav_graph.xml`, all layouts, `strings.xml`, and `README.md`.
2. Note what teammates already added on top of the original prototype. In particular:
   - `util/SafeNavigation.kt` (navigation helpers that prevent double-tap crashes) — **keep using it** for every new navigation call.
   - The sample restaurants in `data/RestaurantRepository.kt` (real Toronto places) — **these become the Room seed data**; copy them exactly.
   - Crash fixes in the List, Details, Add/Edit and Splash fragments — **do not undo them**.
3. Keep the existing architecture style: single `MainActivity` + Fragments + `nav_graph.xml`, `findViewById` (no ViewBinding/Compose migration), Material 3 green theme.
4. Do not rename the package, the app, or existing resource IDs unless a step says so.
5. Work **one phase at a time**. At the end of each phase:
   - run `./gradlew assembleDebug` and fix every error and warning you introduced,
   - list the manual test steps for that phase,
   - stop and let the human run the app and commit (`git add -A && git commit -m "<phase message>" && git push`).
6. Never put the Google Maps API key in a committed file (see Phase 2).
7. The app must **never crash**: a crash costs −30% of the milestone. Wrap all location, geocoder, network and intent calls in try/catch; null-check everything coming from the database.
8. Write short KDoc comments on each new class explaining what it does — each team member will be questioned on the whole code in the final presentation.

---

## 1. Requirements this milestone must meet

From the project spec (Option II) and our design document:

| # | Feature | Status before this milestone | This milestone |
|---|---|---|---|
| 1 | Splash screen with logo | Done | Keep |
| 2 | List of saved restaurants (home) | Done (in-memory) | Read from Room |
| 3 | Add restaurant | Done (in-memory) | Save to Room |
| 4 | Edit restaurant | Done (in-memory) | Update in Room |
| 5 | Delete restaurant (with confirmation) | Done (in-memory) | Delete from Room |
| 6 | Name, address, description | Done | Persist |
| 7 | Multiple phone numbers per restaurant | Done | Persist (separate table) |
| 8 | Tags (pick existing / create new) | Done | Persist (many-to-many) |
| 9 | Rating 1–5 stars, editable on Details | Done | Persist |
| 10 | Search by name or tag | Done | SQL query |
| 11 | Filter by tag chip | Done | SQL query |
| 12 | Format address | Text tidy only | **Geocoder** → formatted address + lat/lng |
| 13 | Map preview on Details | Placeholder image | **Google Map** with marker |
| 14 | Full-screen map | Placeholder image | **Google Map**, marker, my-location |
| 15 | Current location + distance | Toast only | **FusedLocationProvider**, distance on map card |
| 16 | Directions | Intent to Google Maps | Keep (uses lat/lng when available) |
| 17 | Share by email | Generic share sheet | **Dedicated email** (ACTION_SENDTO mailto) + share sheet |
| 18 | Share to Facebook / X (bonus) | Share sheet | Keep share sheet; optional direct buttons |
| 19 | About screen with team | Done | Keep, show version 0.2 |
| — | Data persists after app restart | No | **Yes** |

Milestone rule from our design doc timeline: *improved UI from feedback; logic for at least 80% of screens; data access layer complete; email sharing; video; repository link.*

---

## Phase 1 — Room database (data access layer)

**Suggested owner: Mjd** · commit message: `Add Room database for restaurants, phones and tags`

### 1.1 Gradle
In the root `build.gradle.kts` add the KSP plugin matching the project's Kotlin version (for Kotlin 1.9.24 use `id("com.google.devtools.ksp") version "1.9.24-1.0.20" apply false`; if the Kotlin version was changed, pick the matching KSP release).

In `app/build.gradle.kts`:
```kotlin
plugins { id("com.google.devtools.ksp") }

dependencies {
    val room = "2.6.1"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.4")
    implementation("androidx.fragment:fragment-ktx:1.8.2")
}
```

### 1.2 Entities — package `data.db`
- `RestaurantEntity` — table `restaurants`: `id: Long` (PK autoGenerate), `name: String`, `address: String`, `latitude: Double?`, `longitude: Double?`, `description: String`, `rating: Float`, `createdAt: Long`.
- `PhoneEntity` — table `phones`: `id: Long` PK, `restaurantId: Long` (FK → restaurants.id, `onDelete = CASCADE`, indexed), `number: String`.
- `TagEntity` — table `tags`: `id: Long` PK, `name: String` (unique index, stored as typed, compared case-insensitively).
- `RestaurantTagCrossRef` — table `restaurant_tags`: composite PK (`restaurantId`, `tagId`), both FKs with CASCADE, both indexed.
- `RestaurantWithDetails` — `@Embedded restaurant` + `@Relation phones: List<PhoneEntity>` + `@Relation(associateBy = Junction(RestaurantTagCrossRef::class)) tags: List<TagEntity>`.

### 1.3 DAOs
`RestaurantDao`:
- `@Transaction @Query` `observeAll(): Flow<List<RestaurantWithDetails>>` ordered by `name COLLATE NOCASE`.
- `observeById(id): Flow<RestaurantWithDetails?>` and `suspend getById(id)`.
- `search(query: String, tag: String?): Flow<List<RestaurantWithDetails>>` — one SQL query: name LIKE `%query%` OR any tag name LIKE `%query%`, AND (tag IS NULL OR restaurant has that tag). Use `DISTINCT` and `COLLATE NOCASE`.
- `insert`, `update`, `delete`, `updateRating(id, rating)`.

`TagDao`: `observeAll()` (only tags used by at least one restaurant, for the filter chips), `getAll()` (for the Add/Edit chips), `findByName(name)`, `insert` (IGNORE on conflict), cross-ref insert/delete.

`PhoneDao`: `insertAll`, `deleteForRestaurant(restaurantId)`.

### 1.4 Database
`AppDatabase` (version 1, `exportSchema = false`), singleton via `getInstance(context)`, name `restaurant_guide.db`.
**Seed data:** in a `RoomDatabase.Callback.onCreate`, insert the current sample restaurants from `RestaurantRepository.kt` (with their phones and tags) on `Dispatchers.IO`. The seed must run only on first install.

### 1.5 Repository + domain model
- Keep `model/Restaurant.kt` as the UI model (add `latitude: Double?` and `longitude: Double?`). Add mapper `RestaurantWithDetails.toModel()`.
- Rewrite `data/RestaurantRepository.kt` as a class wrapping the DAOs with the **same method names the UI already uses** where possible, but async:
  - `observeAll(): Flow<List<Restaurant>>`, `observeById(id)`, `search(query, tag)`, `observeTags()`, `getAllTags()`
  - `suspend save(restaurant): Long` — in one `withTransaction`: insert/update restaurant row, replace its phones, upsert tags by name, replace cross-refs. Returns the id.
  - `suspend updateRating(id, rating)`, `suspend delete(id)`
- Provide it through a small `ServiceLocator` (or `RestaurantGuideApp : Application` with a lazy repository). Register the Application class in the manifest.

### 1.6 ViewModels
One per screen, using `viewModels { factory }`:
- `RestaurantListViewModel` — holds `query` and `selectedTag` as `MutableStateFlow`; exposes `restaurants` (combine + flatMapLatest on `search`) and `tags`.
- `RestaurantDetailsViewModel(id)` — `restaurant` flow, `setRating()`, `delete()`.
- `AddEditViewModel(id)` — loads the restaurant once for editing, `allTags`, `save()` returning success / validation result.
- `FullMapViewModel(id)` — restaurant flow.

Collect flows in fragments with `viewLifecycleOwner.lifecycleScope.launch { repeatOnLifecycle(STARTED) { … } }`.

### 1.7 Update the fragments
- **List:** observe `restaurants` and `tags`; rebuild chips only when the tag list changes; keep the empty-state text; search input updates `query`.
- **Details:** observe the restaurant; if it becomes `null` (deleted), `popBackStack()` safely; rating change → `viewModel.setRating`; delete dialog → `viewModel.delete()` then navigate back.
- **Add/Edit:** prefill from the ViewModel when editing; Save → `viewModel.save()` on a coroutine, disable the Save button while saving, navigate up on success; keep all existing validation.
- Remove the old in-memory list entirely.

### 1.8 Test checklist (Phase 1)
- [ ] Fresh install shows the seed restaurants.
- [ ] Add a restaurant with 2 phones and a new tag → appears in list; new tag appears as a filter chip.
- [ ] Edit it (change name, remove a phone, change tags) → changes show on Details and List.
- [ ] Change rating on Details → list card shows the new rating.
- [ ] **Close the app completely (swipe away) and reopen → all changes are still there.**
- [ ] Delete → gone from list; its tag chip disappears if no other restaurant uses it.
- [ ] Search by name, search by tag text, tag chip filter, chip + search together.

---

## Phase 2 — Geocoder, Google Maps, current location

**Suggested owner: Sami** · commit message: `Add Google Maps, geocoding and current location`

### 2.1 API key (never committed)
- Add the Secrets Gradle Plugin: root `id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin") version "2.0.1" apply false`, app `plugins { id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin") }`.
- `secrets { propertiesFileName = "local.properties"; defaultPropertiesFileName = "local.defaults.properties" }`.
- Create **committed** `local.defaults.properties` containing `MAPS_API_KEY=DEFAULT_API_KEY` so the project builds for teammates without a key.
- Each developer puts the real key in their own `local.properties` (already git-ignored): `MAPS_API_KEY=AIza...`.
- Manifest, inside `<application>`: `<meta-data android:name="com.google.android.geo.API_KEY" android:value="${MAPS_API_KEY}" />`.
- Add to README: how to create the key (Google Cloud Console → enable "Maps SDK for Android" → Credentials → API key, restrict to Android app `ca.gbc.restaurantguide`) and where to paste it.

### 2.2 Dependencies + permissions
```kotlin
implementation("com.google.android.gms:play-services-maps:19.0.0")
implementation("com.google.android.gms:play-services-location:21.3.0")
```
Manifest: `INTERNET`, `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`.

### 2.3 Geocoding (Add/Edit "Format" button + on Save)
- `util/GeocodingHelper.kt`: `suspend fun geocode(context, address): GeocodeResult?` returning formatted address line + lat/lng.
  - API 33+: `Geocoder.getFromLocationName(address, 1, listener)` wrapped in `suspendCancellableCoroutine`.
  - API 26–32: deprecated blocking call on `Dispatchers.IO`.
  - Check `Geocoder.isPresent()`; catch `IOException`/`IllegalArgumentException`; return `null` on failure.
- **Format** button: show a small progress indicator, replace the address field with the formatted address, store lat/lng in the ViewModel. On failure show "Address not found — you can still save it" (no crash).
- **Save:** if lat/lng are still empty, try geocoding once; save anyway if it fails (lat/lng null).
- If the user edits the address text after formatting, clear the stored lat/lng.

### 2.4 Map preview on Details
- Replace the placeholder `ImageView` in the map card with a `com.google.android.gms.maps.MapView` (lite mode: `map:liteMode="true"`), forwarding lifecycle methods from the fragment (`onCreate/onStart/onResume/onPause/onStop/onDestroyView/onLowMemory/onSaveInstanceState`).
- With lat/lng: marker + camera zoom 15. Tapping the card opens the Full-Screen Map (keep existing navigation).
- Without lat/lng: keep showing the placeholder image with the text "Location not available — edit the address and tap Format".
- If the key is the default placeholder, the map tiles will be blank: that must not crash.

### 2.5 Full-Screen Map
- Replace the placeholder with a `SupportMapFragment` (child fragment) or `MapView`.
- Marker at the restaurant (title = name, snippet = address), camera zoom 15, zoom controls on.
- **My-location button (existing FAB):** request permission with `registerForActivityResult(RequestMultiplePermissions)`. Granted → `isMyLocationEnabled = true`, get `FusedLocationProviderClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, …)`, move camera to show both points (`LatLngBounds`), and show **"Distance: 2.4 km"** in the bottom card (`Location.distanceBetween`). Denied → Snackbar "Location permission is needed to show your position". Location null → Snackbar "Turn on location in settings".
- **Get Directions:** use `google.navigation:q=lat,lng` when coordinates exist, otherwise the address (keep the browser fallback).

### 2.6 Test checklist (Phase 2)
- [ ] Builds with NO key in `local.properties` (blank map, no crash).
- [ ] With key: Details shows a small map with a marker; Full Map shows marker.
- [ ] Emulator ⋮ → Location → set a point in Toronto → my-location shows blue dot and distance.
- [ ] Deny permission → message, no crash.
- [ ] Format a messy address ("88 college st toronto") → formatted + map works after save.
- [ ] Nonsense address → "Address not found", still saves.

---

## Phase 3 — Email sharing, UI improvements, polish

**Suggested owner: Amran** · commit message: `Add email sharing and UI improvements`

### 3.1 Email sharing (required)
On Details, the Share button opens a small bottom sheet / dialog with: **Email**, **More apps…** (existing share sheet), and optionally **Facebook** and **X** (bonus).
- Email: `Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))` with `EXTRA_SUBJECT` = "Restaurant recommendation: <name>" and `EXTRA_TEXT` = name, rating "4.5 / 5", address, phones, tags, description, and a Google Maps link (`https://www.google.com/maps/search/?api=1&query=lat,lng` or the encoded address). No email app → Toast "No email app found".
- Facebook/X bonus: share intent targeted with `setPackage("com.facebook.katana")` / `setPackage("com.twitter.android")`, falling back to the web share URL (`https://twitter.com/intent/tweet?text=…`) when the app is missing.

### 3.2 UI improvements
- List cards: show the first phone number and a small "★ 4.5" chip; empty state with an icon and "No restaurants yet — tap + to add one" when the database is empty (different from "No results" when a search finds nothing).
- Sort menu on the List toolbar: Name (A–Z) / Rating (high → low) / Newest — stored in the ViewModel.
- Swipe-to-delete on list cards with an **Undo** Snackbar (re-insert the deleted restaurant with its phones and tags).
- Add/Edit: remove-button (✕) next to each extra phone field; unsaved-changes dialog when pressing back with edits ("Discard changes?").
- About: version `0.2 · Functional Prototype` (also `versionName` in Gradle).
- Make sure every screen works in landscape and that text isn't cut off on a small phone.
- **[Fill in: any feedback the professor gave on the UI prototype — apply it here.]**

### 3.3 Final checks before recording
- [ ] Full test pass from Phase 1 and 2 checklists.
- [ ] Rotate the screen on every screen → no crash, no data lost in the Add/Edit form.
- [ ] Fast double-taps on buttons → no crash (SafeNavigation).
- [ ] Uninstall and reinstall → seed data appears once.
- [ ] Update README: features table (what works now), how to add the Maps key, how to run.

---

## Out of scope for this milestone (Final implementation, Dec 6)
Unit/instrumented tests, Room migrations beyond version 1, dark theme, photos of restaurants, cloud sync/accounts (the app is personal and local by design).

## Files expected to be added or changed
```
build.gradle.kts                         (KSP + secrets plugin versions)
app/build.gradle.kts                     (plugins, dependencies, versionName)
local.defaults.properties                (NEW, committed placeholder key)
app/src/main/AndroidManifest.xml         (permissions, API key meta-data, Application class)
.../RestaurantGuideApp.kt                (NEW)
.../data/db/*.kt                         (NEW: entities, DAOs, AppDatabase, relations)
.../data/RestaurantRepository.kt         (rewritten on Room)
.../model/Restaurant.kt                  (lat/lng)
.../ui/*/…ViewModel.kt                   (NEW, one per screen)
.../ui/list, details, edit, map          (fragments updated)
.../util/GeocodingHelper.kt              (NEW)
.../util/RestaurantIntents.kt            (email + coordinates)
res/layout/*                             (MapView, share sheet, empty state)
res/values/strings.xml                   (new messages)
README.md
```
