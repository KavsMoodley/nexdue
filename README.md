# Nexdue — University Task Tracker

A native Android app (Kotlin + Jetpack Compose + Room) for tracking outstanding
work across university modules. Tasks are tagged by module (PROG, INSY, CONE,
MAPC, BUIS, …), and each task shows an auto-calculated, due-date-based priority
meter that can never go stale.

## Screenshots

| | |
|---|---|
| ![Active tasks, light](docs/screenshots/active-light.png) | ![Completed tasks, light](docs/screenshots/completed-light.png) |
| Active list with urgency-tinted overdue card and priority meter/pill | Completed tab: cards flatten and dim |
| ![Tag filter, light](docs/screenshots/filtered-light.png) | ![Edit task dialog, light](docs/screenshots/edit-dialog-light.png) |
| Filter chips per module tag (with counts) | Add / edit form with tag autosuggest and date picker |
| ![Active tasks, dark](docs/screenshots/active-dark.png) | ![Edit task dialog, dark](docs/screenshots/edit-dialog-dark.png) |
| Full dark theme (follows system setting) | Same form in dark mode |

## Download

Grab the latest APK from the **Releases** page
(https://github.com/KavsMoodley/nexdue/releases) and install it on your phone:

1. Tap the APK in Downloads (or your file manager)
2. If prompted, allow "Install unknown apps" for that app
3. Tap **Install** — if Play Protect shows a warning, tap **More details → Install
   anyway** (the APK is signed with a release key; the warning appears only
   because it is not from the Play Store)
4. Open **Nexdue** — no account, no permissions required; all data stays on
   your device

## Requirements

- JDK 17+ (project builds with Temurin 25)
- Android SDK with platform 36, AGP 9.2.1 (managed by Gradle wrapper 9.4.1)
- An Android emulator (API 26+) or device

## How to run

```bash
./gradlew :app:assembleDebug          # build
./gradlew :app:testDebugUnitTest      # priority logic unit tests
```

Then install and launch (with an emulator running):

```bash
./gradlew :app:installDebug
adb shell am start -n com.example.nexdue/.MainActivity
```

Or open the project in Android Studio and press Run.

## How the priority calculation works

Priority is **never stored** — it is recomputed on every render from the
current time, and a 60-second ticker in the ViewModel refreshes it while the
app is open, so a task that becomes due mid-session updates live. Logic lives
in `domain/Priority.kt` (`PriorityCalculator`) with unit tests in
`PriorityCalculatorTest.kt`.

| Days until due                     | Priority | Meter color |
|------------------------------------|----------|-------------|
| Overdue                            | Overdue  | red, bar full |
| ≤ 2 days (incl. today)             | Very high| deep red    |
| ≤ 7 days                           | High     | orange      |
| ≤ 14 days                          | Medium   | yellow      |
| > 14 days                          | Low      | green       |

Details:

- **Date-only tasks** are compared in whole calendar days (a task due
  "Thursday" only becomes Overdue once Thursday has passed). Internally they
  are stored at 23:59:59 of the due day.
- **Tasks with a time** are compared at the exact instant (due today at 17:00
  is not overdue at 12:00, but is at 18:00).
- The **meter fill is continuous**: overdue = full bar; future tasks fill
  proportionally to proximity within a 14-day window (`1 − days/14`).
- **Completed tasks** always render a neutral grey meter labelled "Done" — no
  urgent styling, ever.

The active list is sorted by urgency: Overdue first, then earliest due date.

## Structure

```
app/src/main/java/com/example/nexdue/
├── MainActivity.kt              # wiring + manual DI (database → repository → ViewModel)
├── data/                        # Room layer
│   ├── Task.kt                  # @Entity
│   ├── TaskDao.kt               # Flow-based queries
│   ├── AppDatabase.kt
│   └── TaskRepository.kt
├── domain/
│   ├── Priority.kt              # PriorityCalculator: pure due-date logic
│   └── PriorityColors.kt        # green → yellow → orange → red scale
├── viewmodel/
│   └── TaskViewModel.kt         # StateFlow state, 60s recalc ticker, Tab/Tag state
└── ui/
    ├── TaskListScreen.kt        # tabs, tag filter chips, FAB, gradient background
    ├── theme/
    │   ├── TagColors.kt         # per-tag accent palette (PROG/CONE/INSY/BUIS + hash fallbacks)
    │   └── Motion.kt            # reduce-motion detection (ANIMATOR_DURATION_SCALE)
    └── components/
        ├── TaskListItem.kt      # checkbox, tag accent, due date, priority meter, menu
        ├── SwipeableTaskCard.kt # swipe right → complete, swipe left → delete
        ├── EmptyState.kt        # animated per-case empty states (active/completed/filtered)
        ├── TaskFormDialog.kt    # add/edit form, M3 DatePicker/TimePicker, tag autosuggest
        └── PriorityMeter.kt     # gradient progress bar + integrated priority pill
```

## Features

- Add / edit / delete tasks (title, tag, notes, due date, optional time)
- Create new tags on the fly in the form; existing tags autocomplete
- Filter the list by tag chip (filled + checkmark selected state, per-tag counts); separate Active / Completed views
- At-a-glance header summary ("4 active · 1 overdue") that updates live
- Sort menu in the top bar: Priority (default) / Due date / Tag
- Checkbox to complete/un-complete; completed items move to the Completed tab
- Swipe a card **right** to complete or **left** to delete, with colored reveal
  layers and an Undo snackbar for both
- Snackbar with Undo when completing or deleting a task (restores it in place)
- Per-tag accent colors (PROG indigo, CONE teal, INSY amber, BUIS coral) on
  chips and rounded tag pills; unknown tags get a stable hash-based color
- Priority meter is a rounded gradient bar with an integrated color-tinted
  priority pill on the same row; overdue cards get a red-tinted container and
  a warning-bearing pill (deliberate urgency — no borders)
- Completed cards flatten (no shadow) and dim; overdue cards get a red-tinted
  container and a warning-bearing pill (deliberate urgency — no borders);
  tapping a card opens its edit dialog; swipe gestures stay independent
- Animated polish throughout — meter fill, chip selection spring, FAB press
  bounce, list item add/remove, empty states — all disabled automatically when
  the system "remove animations" (reduce motion) setting is on
- Full dark theme: follows the system dark-mode setting with a curated
  indigo-seed palette in both light and dark (no dynamic wallpaper color, so
  the tag colors and meters stay consistent); dark-aware window background and
  status-bar icons included
- Due time shown on every card (date-only tasks read "11:59 PM" = end of day)
- Room persistence — tasks survive app restarts