# Daily Yoga

An offline Android app for building a daily yoga habit: follow guided sessions, build your own routines, track streaks and progress, and get practice reminders.

The UI is written entirely in **Jetpack Compose with Material 3**. The app follows **MVVM with unidirectional data flow**.

## Features

| Screen | What it does |
|---|---|
| Splash | System splash, then an animated Compose splash that routes to onboarding or the dashboard |
| Onboarding | Swipeable intro pages, then a daily goal picker (5–45 min) |
| Dashboard | Daily goal ring, streak, weekly stats, "Start yoga", your routines, featured poses |
| Exercise Library | 21 built-in poses; search by English or Sanskrit name; filter by category and difficulty |
| Exercise Details | Steps, benefits, duration and difficulty, plus a button to practise the pose |
| Yoga Session | 5 s "get ready", then a timed hold per pose; play/pause/skip; exit confirmation; saves to history |
| Custom Routines | Create, edit, reorder and delete your own routines |
| Progress | Current and longest streaks, totals, 7-day bar chart with goal line, focus-area breakdown |
| Workout History | Sessions grouped by day, with delete |
| Calendar | Month grid of practice days; tap a day to see its sessions |
| Reminder Settings | On/off, time picker, weekdays, daily goal; asks for notification permission on Android 13+ |
| Workout Categories | Four category cards (Yoga with Stick, Cardio / Jumping Jack, Push-Up Workout, Surya Namaskar), each with image, exercise count, description and Explore button |
| Category Exercises | Grid of the category's exercises: image, name, difficulty, duration, reps and View Details |
| Weight Tracker | Log one weight per day in kg or lb (today or a past date; saving again updates it), BMI from your latest weight and height (cm, or ft + in with lb) with WHO category, scale and healthy weight range, current weight, change and average, weekly and monthly line charts with previous/next navigation, entry history with delete and undo |
| Workout Exercise Details | Large image (with photo credit where needed), description, benefits, numbered steps, safety tips, recommended duration and reps, approximate calories, video thumbnail, Watch Video and Start Exercise |

Open the workout categories from the **Workout categories** card on the Dashboard, or from the dumbbell icon in the Library's top bar. Open the weight tracker from the **Weight tracker** card on the Dashboard, or from the scale icon in the Progress top bar. **Start Exercise** runs the exercise in the guided session timer and saves it to your history.

All data stays on the device and there is no account. The app uses the network for one thing only: loading YouTube video thumbnails. Exercise images are bundled, so they work offline. If a thumbnail can't load, the exercise image is shown instead. **Watch Video** opens the tutorial in the YouTube app, or in the browser if the app isn't installed.

### Workout content

- **Surya Namaskar (Sun Salutation)** follows the common 12-step sequence. The 12 steps use 8 distinct poses (steps 9–12 repeat steps 4, 3, 2 and 1 on the way back). There is one exercise per pose, labelled with its step numbers and breath (in or out), plus a **Complete Surya Namaskar Round** that lists all 12 steps in order. A round is the 12 steps leading with the right leg, then 12 leading with the left. It recommends 6 rounds (about 5 minutes) to start, building up to 12.

- **Images:** every exercise and category has its own bundled image, so all of them work offline.
  - 20 exercises and all 4 categories use original illustrations (vector drawables in `res/drawable/`, `workout_*.xml` and `category_*.xml`). They need no licence.
  - 4 exercises use real photos from Wikimedia Commons and Flickr, because those are the only ones with properly licensed photos that clearly show the right form. No licensed photos were found for the stick drills, the knee, wide-grip and diamond push-ups, or the cross, half and low-impact jacks. They are stored as 800×600 WebP files in `res/drawable-nodpi/photo_*.webp`. Each photo's credit is shown under the image on the details screen, with links to the source page and the licence.

    | Exercise | Photo | Licence |
    |---|---|---|
    | Jumping Jack | Frame from "Performing jumping jacks near the ocean" by THE BODY GUIDE; cropped, sides extended | CC BY 3.0 |
    | Standard Push-Up | "26th STS CC Maj. Michael Jensen push-ups" by Eboni Reece, U.S. Air Force; cropped | Public domain |
    | Incline Push-Up | "Civilian push-up" by Herzi Pinki; cropped and resized | CC BY-SA 4.0 (the adapted image is shared under the same licence) |
    | Star Jump | "Woman doing star jump in full country attire" by Rydale Clothing (Flickr); cropped and resized | CC BY 2.0 |

  - Notes: Commons marks the Jumping Jack video as having personality rights (the person shown has rights over commercial use of their likeness), so get advice before using it in advertising. Using the U.S. Air Force photo does not imply endorsement. If you replace a photo, keep the credit up to date in `YogaWorkoutSeedData`.
- **Videos:** every exercise links to a public YouTube tutorial. Each video ID was checked to exist through YouTube's oEmbed endpoint when it was added. Sources include NASM, Mayo Clinic, PBS Wisconsin, UCLA Recreation, the U.S. Army Holistic Health and Fitness programme, Nuffield Health and PureGym. The channel behind each link is noted in `YogaWorkoutSeedData.kt`. YouTube videos can be removed by their owners, so check the links occasionally.
- **Calories** are rough estimates for an average adult and are labelled as approximate in the app.

## Tech stack

| Area | Library |
|---|---|
| UI | Jetpack Compose, Material 3, Material Icons Extended |
| Navigation | Navigation Compose with type-safe `@Serializable` routes |
| State | ViewModel, `StateFlow`, Kotlin Coroutines, `collectAsStateWithLifecycle()` |
| DI | Hilt, Hilt Navigation Compose (`hiltViewModel()`) |
| Storage | Room (routines, sessions, workout categories and exercises), DataStore Preferences (settings) |
| Images | Bundled vector drawables; Coil 3 for remote images such as YouTube thumbnails (disk-cached) |
| Background | WorkManager (reminder notifications) |
| Splash | AndroidX Core SplashScreen |
| Tests | JUnit 4, kotlinx-coroutines-test, Compose UI Test |

Versions are defined in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Requirements

- Android Studio with **AGP 9.2** support
- JDK 17 or newer
- Android SDK Platform **36.1** (`compileSdk`/`targetSdk` 36)
- A device or emulator running **Android 8.1 (API 27)** or newer

> **About library versions:** some libraries are pinned below their latest releases, because those releases need `compileSdk` 37. This applies to the Compose BOM, core-ktx, lifecycle, navigation and hilt-navigation-compose. Coil is also held at 3.4.0, because 3.5+ silently upgrades Compose beyond the BOM version. If you install SDK Platform 37 and raise `compileSdk`, you can upgrade them together.

## Getting started

```bash
# Build a debug APK
./gradlew :app:assembleDebug

# Install on a connected device or emulator
./gradlew :app:installDebug
```

You can also open the project in Android Studio and run the `app` configuration.

## Testing

```bash
# JVM unit tests: ViewModels and domain logic
./gradlew :app:testDebugUnitTest

# Compose UI tests: needs a connected phone or phone emulator
./gradlew :app:connectedDebugAndroidTest

# Lint
./gradlew :app:lintDebug
```

- **Unit tests** (`app/src/test`) cover streak and progress calculations, reminder scheduling times, the session timer (on virtual time), library filtering, dashboard stats, routine editor validation, and onboarding and reminder settings. They use in-memory fakes from `testing/Fakes.kt` and a fixed `Clock`.
- **Workout content tests** check the seed data rules: the expected categories and exercises in order, all 12 Surya Namaskar steps with a breath cue, a unique bundled image per exercise, and a unique, well-formed YouTube URL per exercise. They also cover URL parsing, entity mapping, and the categories, list and details ViewModels.
- **Database tests** (`app/src/androidTest/.../data`) use Room in memory. They check that seeding twice never duplicates rows, that a new content version updates existing installs (and an older one never rolls it back), that weight entries keep one row per day, and that the migrations to version 4 keep existing data.
- **BMI tests** cover the formula, the WHO category cut-offs (applied to the rounded value), the healthy weight range, and parsing heights in cm or ft + in.
- **Weight tests** cover input parsing ("72.5" or "72,5", 20–300 kg or 45–661 lb), kg/lb conversion (every 0.1 lb value reads back unchanged), the default unit, week and month periods (weeks start on Monday), chart points with gaps, statistics, and the ViewModel: saving, replacing a day, picking a past date, period navigation, delete and undo.
- **UI tests** (`app/src/androidTest`) render the stateless `*Content` composables directly with test state, then check behaviour through test tags.

## Project structure

The app icon is generated by `tools/launcher_icon.py` (see *App icon* in `docs/CODE_STRUCTURE.md`).

```
app/src/main/java/com/example/dailyyoga/
├── MainActivity.kt / DailyYogaApplication.kt
├── navigation/   Routes, app scaffold with bottom bar, NavHost
├── core/         Models, data, domain logic, DI, theme, shared UI, reminders
├── feature/      One package per screen: XxxViewModel + XxxScreen
├── domain/       Workout categories and weight: models, repository interfaces, use cases
├── data/         Workout categories and weight: Room entities, DAOs, seed data, repositories
└── presentation/ Workout categories screens, and the weight tracker screen + chart
```

For a full walkthrough of the packages, the data flow and the conventions, see **[docs/CODE_STRUCTURE.md](docs/CODE_STRUCTURE.md)**.
