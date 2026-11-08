# Restaurant Guide — Functional Prototype v0.2 (COMP3074, Group P 33)

Android app (Kotlin, XML Views, Navigation Component). Package `ca.gbc.restaurantguide`, minSdk 26.

## What works in this milestone (Functional Prototype)

| Screen | What works |
|---|---|
| Splash | Logo and name, opens the list after ~2 s |
| Restaurant List (Home) | Restaurants from the Room database; **search by name or tag**, **filter by tag chip**; **Sort menu** (Name A–Z / Rating high → low / Newest); **swipe a card to delete with Undo**; cards show a ★ rating chip and the first phone; empty states ("No restaurants yet — tap + to add one" vs "No restaurants match your search") |
| Restaurant Details | Editable rating (saved), tappable phones (dialer), **Google Map preview** with marker, Directions, full map; **Share → Email** (subject + all details + Google Maps link), More apps… (share sheet), Facebook, X; Edit; Delete with confirmation |
| Add / Edit Restaurant | Name, address + **Format (Geocoder)**, multiple phones (**✕ removes a phone field**), tags (pick or create), rating, description, validation; **"Discard changes?"** when leaving with unsaved edits |
| Full-Screen Map | Google Map with marker, **my location + distance**, Get Directions |
| About | Version 0.2 · Functional Prototype, team, course |

Data is stored in a Room database (`data/db/`, file `restaurant_guide.db`) and survives app restarts.
The sample restaurants are written once, on first install.

Maps use the Google Maps SDK (small map on Details, full-screen map with the user's location and
distance). The **Format** button uses Android's Geocoder to tidy the address and find its map
position. The sample restaurants have no position yet: open one, tap **Edit › Format › Save**.

## Run it

1. Android Studio → **File › Open** → select this `RestaurantGuide` folder.
2. Add your Google Maps API key (see below). Without it the app still runs, but the maps are blank.
3. Wait for Gradle sync (accept any SDK download prompts).
4. Run on a Pixel emulator with Google Play (API 26 or newer).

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
  MainActivity.kt                 toolbar + NavHostFragment
  model/Restaurant.kt             data class
  data/RestaurantRepository.kt    sample data, search, save, delete
  util/RestaurantIntents.kt       dial, directions, email, share sheet, Facebook / X
  util/GeocodingHelper.kt         address → formatted address + latitude/longitude
  ui/splash, ui/list, ui/details, ui/edit, ui/map, ui/about
app/src/main/res/navigation/nav_graph.xml   all screens and actions
```

## Submission checklist

- [ ] Repo link (instructor `ppawluk` added as collaborator)
- [ ] Commits from all three members
- [ ] Video: design + purpose of the app (see script below)
- [ ] aud.pdf (AI Usage Declaration) attached

## Functional Prototype testing checklist (Amran)

- [ ] List: sort by Name, Rating and Newest; the choice stays after rotating
- [ ] List: swipe a card to delete, then Undo brings it back with its phones, tags and rating
- [ ] List: "No restaurants yet" when everything is deleted; "No restaurants match your search" for a search with no results
- [ ] List: cards show the ★ rating chip and the first phone number
- [ ] Details: Share → Email opens the email app with subject, details and a Google Maps link
- [ ] Details: Share → More apps…, Facebook and X (web page opens if the app is not installed)
- [ ] Add / Edit: ✕ removes an extra phone field (the last one is only cleared)
- [ ] Add / Edit: Back or the toolbar arrow with unsaved changes asks "Discard changes?"; without changes it just closes
- [ ] Rotate every screen: no crash, nothing lost in the Add / Edit form
- [ ] Fast double taps on buttons: no crash
- [ ] Uninstall and reinstall: the sample restaurants appear once
- [ ] About shows Version 0.2 · Functional Prototype

## UI Prototype testing checklist (Amran)

Tested on a Pixel 8 emulator (API 35) on Oct 10, 2026.

- [x] Splash opens the list after ~2 s (also after pressing Home during the splash and coming back)
- [x] List: search by name and by tag, tag chip filter, empty message when nothing matches
- [x] List: fast double tap on a card and on + does not crash
- [x] Details: change rating, tap phone (dialer), Directions, Map, Share
- [x] Details: Edit and Delete (Cancel and Delete)
- [x] Add: Save with empty fields shows "Name is required" / "Address is required"
- [x] Add: invalid phone (letters) shows an error; valid restaurant saves and appears in the list once
- [x] Add / Edit: rotate the screen with two phone numbers and a new tag, nothing is lost
- [x] Map: placeholder, my-location message, Get Directions
- [x] About: team and course info

### Bugs found and fixed during testing

| Screen | Problem | Fix |
|---|---|---|
| List, Details | Fast double tap on a card, +, About, Edit or Map crashed with "Navigation action cannot be found from the current destination" | `util/SafeNavigation.kt` (`navigateSafely`) only navigates from the screen that owns the action |
| Splash | Leaving the app during the splash left it stuck on the splash screen | Timer runs only while the splash is visible (`repeatOnLifecycle`) |
| Add / Edit | After rotating, every phone field showed the same number, and extra phone rows and new tags were lost | Phone rows and tag chips are saved and restored in `onSaveInstanceState` |
| Add / Edit | Double tap on Save added the same restaurant twice | Second tap is ignored once the screen has closed |
| Details | Double tap on Delete opened two dialogs; the second one crashed after the screen closed | Only one delete dialog at a time, closed with the screen |
| List | Selected tag chip was lost on rotation | Selected tag saved in `onSaveInstanceState` |

## Video script (~3–4 min, everyone speaks)

1. **Purpose (Mjd):** who the app is for, the problem it solves.
2. **Design (Sami):** colour/theme, single-activity + Navigation Component, show `nav_graph.xml`.
3. **Demo (Amran):** Splash → List → search "sushi" → tap a tag chip → open a restaurant → change rating → tap phone → Map → back → Edit → Save → Add new restaurant with validation errors, then save → Delete → About.
4. **Next steps (Mjd):** Room database, Google Maps, real location, email sharing polish.
