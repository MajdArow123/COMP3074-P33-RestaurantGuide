# Restaurant Guide — UI Prototype (COMP3074, Group P 33)

Android app (Kotlin, XML Views, Navigation Component). Package `ca.gbc.restaurantguide`, minSdk 26.

## What this milestone includes

| Screen | UI | Working logic in this prototype |
|---|---|---|
| Splash | Logo, name, tagline, loader | Opens the list after ~2 s |
| Restaurant List (Home) | Search bar, tag chips, restaurant cards, + button, menu → About | **Search by name or tag, filter by tag chip** (sample data) |
| Restaurant Details | Name, editable stars, tags, address, tappable phones, description, map preview, Directions / Map / Share, Edit / Delete | Rating change, dial phone, directions intent, share sheet, delete with confirmation |
| Add / Edit Restaurant | Name, address + Format, multiple phones, tag chips + new tag, stars, description, Save | **Validation and save** (new or edited restaurant shows in the list) |
| Full-Screen Map | Map placeholder, pin, my-location button, bottom card, Get Directions | Directions intent |
| About | Logo, version, description, team, course | — |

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
  util/RestaurantIntents.kt       dial, directions, share intents
  util/GeocodingHelper.kt         address → formatted address + latitude/longitude
  ui/splash, ui/list, ui/details, ui/edit, ui/map, ui/about
app/src/main/res/navigation/nav_graph.xml   all screens and actions
```

## Submission checklist

- [ ] Repo link (instructor `ppawluk` added as collaborator)
- [ ] Commits from all three members
- [ ] Video: design + purpose of the app (see script below)
- [ ] aud.pdf (AI Usage Declaration) attached

## Testing checklist (Amran)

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
