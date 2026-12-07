# Restaurant Guide (COMP3074, Group P 33)

A personal restaurant guide for Android: save the restaurants you like with their address, phone
numbers, tags, rating and a description, find them on a map, get directions and share them with
friends. Everything is stored on the phone, so it works without an account.

Kotlin, XML layouts, single activity + Navigation Component, Room, Google Maps SDK.
Package `ca.gbc.restaurantguide`, minSdk 26, version 1.0.

Team: Majd Arow, Sami Al-Sadi, Amran Hawaga.

## Features

| Screen | What it does |
|---|---|
| Splash | Logo and app name, then opens the list after about 2 seconds |
| Restaurant List (home) | All saved restaurants as cards (name, ★ rating, tags, address, first phone); **search by name or tag**; **filter by tag chip** (works together with search); **Sort** menu: Name (A–Z), Rating (high → low), Newest; **swipe a card to delete, with Undo**; separate empty messages for an empty list and for a search with no results; **+** adds a restaurant |
| Restaurant Details | Name, **rating stars you can change right here**, tags, address, every phone number (**tap to call**), description, **small Google Map with a marker**; Directions, full map, **Share** (Email, More apps…, Facebook, X); Edit; Delete with confirmation |
| Add / Edit Restaurant | Name, address with **Format** (Geocoder: tidy address + map position), **several phone numbers** (add more, ✕ removes one), **tags: pick existing or create new**, rating, description; checks required fields and phone numbers; asks **"Discard changes?"** before leaving with unsaved edits |
| Full-Screen Map | Google Map with the restaurant's marker and zoom buttons; **my-location button**: asks for location permission, shows your position and the **distance** to the restaurant; if the permission was denied for good, offers a shortcut to the app's Settings page; **Get Directions** from where you are (Google Maps) |
| About | App name, version, description, team and course |

Data is kept in a Room database (`restaurant_guide.db`) and is still there after closing and
reopening the app. Five real Toronto restaurants are added on the first start. Restaurants without
a map position (such as these five) are placed on the map automatically in the background when
the app starts; this needs an internet connection and is tried again on the next start if it fails.

## Run it

1. Android Studio → **File › Open** → select this `RestaurantGuide` folder.
2. Add your Google Maps API key (see below). Without it the app still runs, but the maps are blank.
3. Wait for Gradle sync (accept any SDK download prompts).
4. Run on a Pixel emulator **with Google Play** (API 26 or newer), or on a phone.
5. To try the distance on the emulator: **⋮ › Location**, pick a point in Toronto, then tap the
   my-location button on the full map.

## Google Maps API key

The key is **never committed**. Each of us keeps it in our own `local.properties` (git-ignored).
The committed `local.defaults.properties` only holds the placeholder `MAPS_API_KEY=DEFAULT_API_KEY`,
so the project builds without a key. The Secrets Gradle Plugin passes the key to `AndroidManifest.xml`.

1. In the [Google Cloud Console](https://console.cloud.google.com/), create or pick a project.
2. **APIs & Services › Library** → enable **Maps SDK for Android**.
3. **APIs & Services › Credentials › Create credentials › API key**.
4. Restrict the key:
   - **Application restrictions › Android apps › Add**: package `ca.gbc.restaurantguide` and your
     debug SHA-1. Get the SHA-1 with
     `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`
     (on Windows the keystore is `%USERPROFILE%\.android\debug.keystore`).
     Every computer has its own debug SHA-1: add each teammate's to the same key, or use one key each.
   - **API restrictions**: Maps SDK for Android.
5. Paste the key into `local.properties` in the project root (next to `settings.gradle.kts`):
   ```properties
   MAPS_API_KEY=AIza...your key...
   ```
6. Sync Gradle and run the app again.

The Format button (Geocoder) and the current location do not need this key.

## Project structure

```
app/src/main/java/ca/gbc/restaurantguide/
  MainActivity.kt                    toolbar + NavHostFragment (single activity)
  RestaurantGuideApp.kt              Application: shared repository, finds missing map positions at start
  model/Restaurant.kt                restaurant as the screens see it
  data/
    RestaurantRepository.kt          the only way the screens read and write data
    SampleRestaurants.kt             the five restaurants added on the first start
    db/
      AppDatabase.kt                 Room database + first-start sample data
      Entities.kt                    tables: restaurants, phones, tags, restaurant_tags
      RestaurantWithDetails.kt       a restaurant with its phones and tags
      RestaurantDao.kt               restaurant queries (search, save, delete, rating, map position)
      PhoneDao.kt, TagDao.kt         phone and tag queries
  ui/
    splash/SplashFragment.kt
    list/                            RestaurantListFragment, RestaurantListViewModel, RestaurantAdapter, SortOrder
    details/                         RestaurantDetailsFragment, RestaurantDetailsViewModel
    edit/                            AddEditRestaurantFragment, AddEditViewModel
    map/                             FullMapFragment, FullMapViewModel
    about/AboutFragment.kt
  util/
    GeocodingHelper.kt               address → formatted address + latitude/longitude
    RestaurantIntents.kt             dial, directions, email, share sheet, Facebook / X, Settings
    MapUtils.kt                      restaurant position for Google Maps, default zoom
    SafeNavigation.kt                navigateSafely(): ignores a second fast tap
    NavArgs.kt                       navigation argument names

app/src/main/res/
  layout/                            one layout per screen, list card, phone rows
  layout-land/fragment_full_map.xml  full map in landscape (info card on the side)
  navigation/nav_graph.xml           all screens and the actions between them
  menu/                              list menu (Sort, About) and details menu (Edit, Delete)
  values/                            strings, colours, theme and shared styles
```

## Tested on

- **Tester:** Amran Hawaga
- **Device:** Pixel 8 emulator (Android Studio), **API 35** (Android 15, Google Play image)
- **Date:** December 6, 2026
- **Version:** 1.0

| Area | What was tested | Result |
|---|---|---|
| List | Search by name (`sushi`), search with no match (`zzz`, empty message), clear search; tag chip filter (Japanese) | Pass |
| List | Sort: Name (A–Z), Rating (high → low), Newest | Pass |
| List | Swipe a card to delete, **Undo** brings it back | Pass |
| Add | Save with empty fields shows errors; new restaurant with name, address and phone saves and appears in the list | Pass |
| Edit | Add a tag, add a phone row, change rating, **Format** address; back with unsaved changes asks **"Discard changes?"** | Pass |
| Details | Change rating (list updates), Edit, Delete → Cancel keeps the restaurant | Pass |
| Share › Email | Gmail opens with subject and body filled in (name, rating, address, phone, tags, description, Google Maps link with coordinates) | Pass |
| Full map | Location denied twice → **Settings** shortcut opens the app's settings; location allowed → distance shown | Pass |
| Rotation | Add screen keeps typed text after rotating and back | Pass |
| Double taps | Fast double tap on a card, Edit and Delete opens only one screen / dialog, no crash | Pass |
| About | Version 1.0, team and course shown | Pass |

Tested on: Medium Phone emulator, API 30, Dec 6 2026 (Sami): Format button, Details map, full-screen map, Share.
