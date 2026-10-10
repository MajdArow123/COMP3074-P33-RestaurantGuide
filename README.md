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

Data is in memory (`data/RestaurantRepository.kt`) and resets when the app restarts.
Room (database) and the Google Maps SDK come in the Functional Prototype.

## Run it

1. Android Studio → **File › Open** → select this `RestaurantGuide` folder.
2. Wait for Gradle sync (accept any SDK download prompts).
3. Run on a Pixel emulator (API 26 or newer).

## Project structure

```
app/src/main/java/ca/gbc/restaurantguide/
  MainActivity.kt                 toolbar + NavHostFragment
  model/Restaurant.kt             data class
  data/RestaurantRepository.kt    sample data, search, save, delete
  util/RestaurantIntents.kt       dial, directions, share intents
  ui/splash, ui/list, ui/details, ui/edit, ui/map, ui/about
app/src/main/res/navigation/nav_graph.xml   all screens and actions
```

## Submission checklist

- [ ] Repo link (instructor `ppawluk` added as collaborator)
- [ ] Commits from all three members
- [ ] Video: design + purpose of the app (see script below)
- [ ] aud.pdf (AI Usage Declaration) attached

## Video script (~3–4 min, everyone speaks)

1. **Purpose (Mjd):** who the app is for, the problem it solves.
2. **Design (Sami):** colour/theme, single-activity + Navigation Component, show `nav_graph.xml`.
3. **Demo (Amran):** Splash → List → search "sushi" → tap a tag chip → open a restaurant → change rating → tap phone → Map → back → Edit → Save → Add new restaurant with validation errors, then save → Delete → About.
4. **Next steps (Mjd):** Room database, Google Maps, real location, email sharing polish.
