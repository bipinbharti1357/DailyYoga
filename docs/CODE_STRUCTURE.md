# Code Structure

This guide explains how the Daily Yoga codebase is organised, how data moves through it, and the conventions to follow when adding or changing code.

All paths below are relative to `app/src/main/java/com/example/dailyyoga/` unless stated otherwise.

## 1. Layers at a glance

```
┌──────────────────────────────────────────────────────────────┐
│ feature/*      XxxScreen (Compose)  ◄── state ──  XxxViewModel│
│                      │                    ▲                   │
│                      └──── events ────────┘                   │
├──────────────────────────────────────────────────────────────┤
│ core/domain    Pure calculations (streaks, reminder times…)  │
├──────────────────────────────────────────────────────────────┤
│ core/data      Repositories → Room · DataStore · Catalog      │
├──────────────────────────────────────────────────────────────┤
│ core/model     Plain immutable data classes                   │
└──────────────────────────────────────────────────────────────┘
```

- **UI** (`feature/`, `core/ui`, `core/designsystem`): composables and ViewModels.
- **Domain** (`core/domain`): stateless functions with no Android dependencies, so they are easy to unit-test.
- **Data** (`core/data`): repository interfaces and their implementations.
- **Model** (`core/model`): data types shared by every layer.

Dependencies only point downwards. Features never reference each other; they connect only through navigation callbacks.

## 2. Directory tree

```
com/example/dailyyoga/
├── DailyYogaApplication.kt      @HiltAndroidApp; creates the notification channel
├── MainActivity.kt              Splash screen, edge-to-edge, DailyYogaTheme { YogaApp() }
│
├── navigation/
│   ├── Routes.kt                Type-safe @Serializable routes (NO_ID = -1L for "none")
│   ├── YogaApp.kt               Scaffold + bottom NavigationBar (TopLevelDestination)
│   └── YogaNavHost.kt           NavHost wiring every route to its Screen
│
├── core/
│   ├── model/                   Exercise, ExerciseCategory, Difficulty, Routine,
│   │                            WorkoutSession, ReminderSettings, UserPreferences
│   ├── data/
│   │   ├── catalog/             ExerciseCatalog: the 21 built-in poses + daily flow
│   │   ├── local/               Room: entities, DAOs, YogaDatabase
│   │   ├── preferences/         DataStore: UserPreferencesDataSource
│   │   └── repository/          Repository interfaces (Repositories.kt) + impls
│   ├── domain/                  ProgressCalculator, ReminderTimeCalculator, RoutineSummary
│   ├── di/                      Hilt modules (DataModule.kt)
│   ├── reminder/                ReminderScheduler (WorkManager) + ReminderWorker
│   ├── designsystem/            DailyYogaTheme: Material 3 colour schemes, typography
│   └── ui/                      Shared composables: Loading/Empty/Error states,
│                                ExerciseListItem, CategoryIcon, StatCard, formatters
│
└── feature/
    ├── splash/                  SplashViewModel + SplashScreen
    ├── onboarding/              OnboardingViewModel + OnboardingScreen
    ├── dashboard/               DashboardViewModel + DashboardScreen
    ├── library/                 LibraryViewModel + LibraryScreen
    ├── exercisedetail/          ExerciseDetailViewModel + ExerciseDetailScreen
    ├── session/                 SessionViewModel + SessionScreen
    ├── routine/                 RoutinesViewModel/Screen + RoutineEditorViewModel/Screen
    ├── progress/                ProgressViewModel + ProgressScreen
    ├── history/                 HistoryViewModel + HistoryScreen
    ├── calendar/                CalendarViewModel + CalendarScreen
    └── reminder/                ReminderViewModel + ReminderScreen

# Workout categories and weight tracker: domain / data / presentation layers
├── domain/
│   ├── model/                   YogaCategory, CategoryExercises, YogaExercise,
│   │                            YouTube + BundledImage URL helpers (MediaLinks.kt)
│   │                            WeightEntry, WeightPeriod, WeightSummary (Weight.kt)
│   ├── repository/              YogaWorkoutRepository, WeightRepository interfaces
│   └── usecase/                 GetYogaCategories, GetCategoryExercises, GetYogaExercise;
│                                WeightUseCases.kt: observe/save/delete + Weights (parsing, periods, statistics)
│                                BmiUseCases.kt: observe/set height + Bmi (formula, categories) + Heights (parsing)
├── data/
│   ├── local/entity/            YogaCategoryEntity, YogaExerciseEntity, WeightEntryEntity + asDomain() mappers
│   ├── local/dao/               YogaCategoryDao, YogaExerciseDao, WeightDao (Flow queries)
│   ├── local/database/          YogaWorkoutSeedData (4 categories, 24 exercises) + YogaWorkoutSeeder
│   └── repository/              OfflineYogaWorkoutRepository (seeds before first read), OfflineWeightRepository
└── presentation/
    ├── categories/              YogaCategoriesScreen, YogaCategoriesViewModel, YogaCategoriesUiState
    └── exercises/               ExerciseListScreen, ExerciseDetailsScreen,
        │                        ExerciseViewModel.kt (list + details ViewModels and UI states)
        └── components/          ExerciseCard, ExerciseImage (+ BundledExerciseImages), VideoButton
    └── weight/                  WeightScreen (+ stateless WeightContent), WeightViewModel
        └── components/          WeightLineChart (Compose Canvas, no chart library), BmiCard + HeightDialog
```

The workout categories and weight tracker features use the `domain/`, `data/` and `presentation/` layout that the workout specification asked for. The older features keep their `core/` + `feature/` layout. Both follow the same MVVM pattern (section 3), and both share one `YogaDatabase`, Hilt setup, theme and NavHost.

Other important locations:

| Path | Contents |
|---|---|
| `app/src/main/res/values/strings.xml` | All user-visible text, including plurals |
| `app/src/main/res/values/themes.xml` | Window theme and the splash-screen theme |
| `app/src/main/res/drawable/workout_*.xml`, `category_*.xml` | Bundled exercise and category illustrations (4:3 vector drawables) |
| `app/src/main/res/drawable-nodpi/photo_*.webp` | Licensed exercise photos (4:3, 800×600); credits live in `YogaWorkoutSeedData` |
| `app/schemas/` | Exported Room schema (commit it; needed for migrations) |
| `app/src/test/` | JVM unit tests plus `testing/` fakes and `MainDispatcherRule` |
| `app/src/androidTest/` | Compose UI tests, plus Room seeding and migration tests in `data/` |
| `gradle/libs.versions.toml` | Version catalog for every dependency |

## 3. The feature pattern

Every screen in `feature/` has the same three parts.

### 3.1 UI state

Each screen exposes one immutable UI state, usually a sealed interface that models every case the screen can show:

```kotlin
sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Success(val data: DashboardData) : DashboardUiState
    data class Error(val message: String?) : DashboardUiState
}
```

Screens that also show an empty case (Library, Routines, Progress, History, Session) add an `Empty` state. Form-style screens, namely Onboarding, Routine Editor and Calendar, use a single `@Immutable data class` with flags such as `isLoading`, `isSaving` and `errorMessage`.

### 3.2 ViewModel

- Annotated with `@HiltViewModel` and constructed through `@Inject`.
- Exposes `val uiState: StateFlow<XxxUiState>`, built by combining repository flows and then calling `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loading)`.
- Catches errors with `.catch { emit(Error(...)) }`. A `retryTrigger` `MutableStateFlow` combined with `flatMapLatest` lets `retry()` restart the pipeline.
- Has one public function for each user action (`startYoga()`, `toggleExercise(id)`, `save()`…). Those functions are the only way to change state.
- Reads route arguments from `SavedStateHandle` using the route's property names (for example `savedStateHandle["exerciseId"]`). It also keeps user input there, such as search text, filters, the routine draft and the selected month, so the input survives process death.
- Reads time from an injected `java.time.Clock`, never from `Instant.now()` directly, so tests can fix the date.

### 3.3 Screen and Content

The composables are split in two:

```kotlin
@Composable
fun DashboardScreen(
    onStartDailyFlow: () -> Unit,           // navigation callbacks from the NavHost
    // …
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // …
    DashboardContent(
        uiState = uiState,
        onStartYoga = viewModel::startYoga,
        onRetry = viewModel::retry,
        // …
    )
}

@Composable
fun DashboardContent(uiState: DashboardUiState, onStartYoga: () -> Unit, /* … */) {
    when (uiState) {
        DashboardUiState.Loading  -> LoadingContent()
        is DashboardUiState.Error -> ErrorContent(uiState.message, onRetry)
        is DashboardUiState.Success -> { /* … */ }
    }
}
```

- **`XxxScreen`** is the stateful part. It gets the ViewModel, collects its state, and maps ViewModel functions and navigation callbacks onto the content's parameters. It contains no business logic.
- **`XxxContent`** is stateless. It takes plain state and lambdas, so previews and UI tests can call it directly.
- **Local UI state:** `remember` / `rememberSaveable` hold purely visual state, such as whether a dialog is open, the pager position, or the time-picker state. Anything that affects business rules belongs in the ViewModel.
- **One-off events** (navigate after a save, show a snackbar) are modelled as state, for example `isSaved = true`, a `navigation` value or a `message`. The screen reacts to it in a `LaunchedEffect` and then tells the ViewModel the event was handled (`onNavigationHandled()`, `onMessageShown()`).

### 3.4 Data flow for one action

```
User taps "Start yoga"
  → DashboardContent calls onStartYoga()
  → DashboardViewModel.startYoga() sets navigation = StartDailyFlow
  → DashboardScreen's LaunchedEffect calls onStartDailyFlow(), then onNavigationHandled()
  → YogaNavHost navigates to SessionRoute()
  → SessionViewModel loads the Daily Flow and emits SessionUiState.Active
```

## 4. Navigation

- `Routes.kt` defines one `@Serializable` object or data class per destination. Arguments are typed: `ExerciseDetailRoute(exerciseId)`, `SessionRoute(routineId, exerciseId, workoutExerciseId)`, `RoutineEditorRoute(routineId)`, `CategoryExercisesRoute(categoryId)`, `WorkoutExerciseRoute(exerciseId)`, `WeightRoute`. `NO_ID` means "not set".
- The workout categories screens are pushed on top of the current tab. Nothing was added to the bottom bar. You reach them from the Dashboard's **Workout categories** card or the Library's top-bar icon. The flow is `YogaCategoriesRoute` → `CategoryExercisesRoute` → `WorkoutExerciseRoute` → `SessionRoute(workoutExerciseId = …)`.
- `YogaNavHost.kt` is the only place that knows which screen opens which. Screens receive navigation as lambdas and never touch the `NavController`.
- The bottom bar's top-level destinations, in `YogaApp.kt` (`TopLevelDestination`), are Home, Library, Routines, Progress and Calendar. The bar is hidden on other screens. Switching tabs uses `saveState` / `restoreState` so each tab keeps its scroll position and back stack.
- Splash and Onboarding remove themselves from the back stack when they finish, so Back from the Dashboard exits the app.

## 5. Data layer

| Repository | Implementation | Source |
|---|---|---|
| `ExerciseRepository` | `CatalogExerciseRepository` | `ExerciseCatalog`, built-in and read-only |
| `RoutineRepository` | `OfflineRoutineRepository` | Room `routines` table |
| `SessionRepository` | `OfflineSessionRepository` | Room `sessions` table |
| `UserPreferencesRepository` | `DataStoreUserPreferencesRepository` | DataStore: onboarding flag, daily goal, reminder |
| `YogaWorkoutRepository` (in `domain/`) | `OfflineYogaWorkoutRepository` (in `data/`) | Room `yoga_categories` and `yoga_exercises` tables |

- Repositories expose `Flow`s for reads and `suspend` functions for writes.
- Room entities store lists of exercise IDs as comma-separated text. `asModel()` / `asEntity()` in `Entities.kt` convert between entities and models.
- Hilt bindings are in `core/di/DataModule.kt`. `DataProvidersModule` provides the database, DAOs, DataStore and `Clock`. `DataBindingsModule` binds each interface to its implementation.
- **Changing the Room schema:** bump the `YogaDatabase` version and add a migration. The schema JSON is exported to `app/schemas/`. Version 2 added the two workout tables through `AutoMigration(from = 1, to = 2)`. Version 3 added the photo credit columns and the `content_versions` table through `AutoMigration(from = 2, to = 3)`. Version 4 added `weight_entries` through `AutoMigration(from = 3, to = 4)`.

### 5.1 Workout categories data

- **Source of truth:** Room. ViewModels reach it only through the use cases in `domain/usecase/`. Those wrap `YogaWorkoutRepository`.
- **Seeding:** `YogaWorkoutSeeder` writes `YogaWorkoutSeedData` the first time any repository flow is collected (`onStart`).
  - It runs once per process, behind a `Mutex`.
  - Content is versioned. `YogaWorkoutSeedData.CONTENT_VERSION` is compared with the version stored in the `content_versions` table. Rows are written only when the stored version is lower, so normal launches don't write anything.
  - It upserts (`@Upsert`) by fixed primary key, so rows are never duplicated, and changed content reaches existing installs. Upsert updates rows in place; `REPLACE` would delete them first and cascade-delete the category's exercises.
  - The rows and the new version number are written in one transaction, so a crash can't leave half the content.
  - The migrations create empty tables and columns, and the seeder fills them.
- **Lists in a row:** benefits, instructions and safety tips are stored one item per line, and `asDomain()` splits them back into lists.
- **Images:** `imageUrl` holds either a bundled drawable URI, `android.resource://com.example.dailyyoga/drawable/<name>` (built with `BundledImage.uri`), or an `https://` URL.
  - `ExerciseImage` draws bundled images straight from resources, using the `BundledExerciseImages` name → `R.drawable` map. It doesn't look resources up by name, so resource shrinking stays safe.
  - Remote URLs go through Coil, which shows loading and error placeholders and caches images on disk.
  - Third-party photos carry an attribution: `imageCredit`, `imageSourceUrl` and `imageLicenseUrl` on the entity, mapped to `YogaExercise.imageCredit`. `ImageCreditText` shows it under the hero image on the details screen, with links to the source and licence. Illustrations leave those fields empty. `YogaWorkoutSeedDataTest` requires a complete credit for every `photo_*` image.
- **Videos:** `videoUrl` is a YouTube watch URL. `YouTube.videoId()` parses it, and `videoThumbnailUrl` derives the `img.youtube.com` thumbnail.
  - `Context.openVideo()` in `VideoButton.kt` tries the YouTube app first, then any app that can open the link. If nothing can, the screen shows a snackbar.
- **Sessions:** `SessionViewModel` turns a `YogaExercise` into the session's `Exercise` model (`asSessionExercise()`), with category `WORKOUT` and the ID `workout:<id>`. That way the existing timer, history and streaks work unchanged. The Library's filter chips use `ExerciseCategory.poseCategories`, so `WORKOUT` doesn't show up there.

### 5.2 Adding a workout category

1. Add a category image and one image per exercise, and add each name to `BundledExerciseImages`. Illustrations go in `res/drawable/` as `workout_*`. Licensed photos go in `res/drawable-nodpi/` as `photo_*.webp` and need a `credit = Credit(...)` in the seed data. Alternatively, use licensed `https://` image URLs.
2. Append the category and its exercises to `YogaWorkoutSeedData`, using new IDs (next free: category `5`, exercises `501`+). Give each exercise a real, checked YouTube URL.
3. Increase `YogaWorkoutSeedData.CONTENT_VERSION`. Do this for any content change, including edits to existing exercises; otherwise existing installs won't receive it.
4. Update the counts in `YogaWorkoutSeedDataTest`.

You don't need a schema change, a migration or any UI changes. The seeder upserts the content on the next launch, and the screens show whatever categories Room holds.

### 5.3 Weight tracker

- **Storage:** `weight_entries` has one row per day. The primary key is the day (`epochDay`), so saving the same day again replaces it (`@Upsert`). Weights are always stored in kg, rounded to 0.01 kg. That is finer than the 0.1 shown in either unit, so a value typed in pounds reads back exactly.
- **Units:** `WeightUnit` (KG, LB) converts for display and input only. The choice is saved in DataStore (`UserPreferences.weightUnit`, key `weight_unit`). Until the user picks one, it defaults to lb in the US, Liberia and Myanmar and kg elsewhere. Statistics stay in kg at full precision, and the UI converts and rounds them when it shows them (`formatWeight`, `formatWeightChange`, `WeightLineChart`). Switching unit converts any value already typed in the form.
- **Validation:** `Weights.parse(text, unit)` accepts "72.5" or "72,5" in the given unit and returns the weight in kg, or `EMPTY`, `INVALID` or `OUT_OF_RANGE` (outside 20–300 kg, or 45–661 lb). `SaveWeightUseCase` checks the range again.
- **Charts:** `Weights.summarize(entries, period, date)` returns one `WeightChartPoint` per day of the week (Monday to Sunday) or month containing `date`, with `null` for days with no entry. It also returns average, lowest, highest and change (last entry minus first entry in the period). `WeightLineChart` draws it on a Compose `Canvas`: guides with kg labels, a dashed average line, a line through the logged days, and a dot per entry (today's in the tertiary colour).
- **ViewModel:** `WeightViewModel` exposes three flows. `uiState` holds the entries, period and chart. `form` holds the selected date, input text, error and whether that day already has an entry. `message` is a one-off "saved" or "deleted" message, which the screen shows as a snackbar and then calls `messageShown()`. Picking a date moves the chart to that date's period and pre-fills its weight. Future dates and future periods are blocked.

- **BMI:**
  - Height is stored in DataStore (`UserPreferences.heightCm`, key `height_cm`), in cm rounded to 0.1. It is entered in cm when the weight unit is kg and in ft + in when it is lb (`HeightSystem.forUnit`); valid range 50–250 cm.
  - `Bmi.calculate(weightKg, heightCm)` = kg ÷ m², rounded to 0.1. The WHO adult category (under 18.5, 18.5–24.9, 25–29.9, 30 and over) is taken from that rounded value, so the number and label always agree. It also returns the healthy weight range for the height (BMI 18.5–24.9).
  - The ViewModel works out BMI from the latest entry. The height dialog's state is the separate `heightEditor` flow; it is null while the dialog is closed.
  - `BmiCard` explains that BMI is a screening measure for adults and that some health bodies use lower cut-offs for people of Asian descent.

## 6. Domain logic

| File | Responsibility |
|---|---|
| `ProgressCalculator` | Practice dates, current and longest streak (a streak stays alive if you last practised yesterday), per-day minutes, last N days |
| `ReminderTimeCalculator` | Next reminder time strictly after "now" for the chosen hour, minute and weekdays (`null` if no days are selected) |
| `RoutineSummary` | Turns a `Routine` into its display info (pose count, total duration) |

These are plain Kotlin with no Android or coroutine dependencies. Put new calculations here, not in ViewModels or composables.

## 7. Reminders

1. `ReminderViewModel` saves settings through `UserPreferencesRepository`, then calls `ReminderScheduler.apply(settings)`.
2. `WorkManagerReminderScheduler` enqueues a unique one-time job (`daily_yoga_reminder`, policy REPLACE), delayed until `ReminderTimeCalculator.nextTrigger(...)`. If reminders are turned off, it cancels the job.
3. When `ReminderWorker` runs, it posts the notification (only if `POST_NOTIFICATIONS` has been granted) and then schedules the next occurrence itself.

## 8. Theming and shared UI

- `DailyYogaTheme` (`core/designsystem/Theme.kt`) defines light and dark Material 3 colour schemes in sage, lavender and sand tones. Dynamic colour is off by default to keep the brand look.
- Use `MaterialTheme.colorScheme` / `typography` and never hard-code colours in features.
- `core/ui/StateContent.kt` provides `LoadingContent`, `EmptyContent` and `ErrorContent`. Use them so every screen handles these states the same way.
- Put all user-visible text in `strings.xml`. Use `pluralStringResource` for counts.

### App icon

- The launcher icon is an adaptive icon (`mipmap-anydpi/ic_launcher*.xml`): a seated meditator in front of a rising sun, on a lotus. It is made of three vector layers in `res/drawable`:
  - `ic_launcher_background`: sage gradient.
  - `ic_launcher_foreground`: sun, figure and lotus.
  - `ic_launcher_monochrome`: one-colour version for Android 13+ themed icons.
- minSdk is 27, so every device uses the adaptive icon and there are no PNG mipmaps.
- `app/src/main/ic_launcher-playstore.png` is the 512×512 Play Store icon.
- **Splash:**
  - The system splash (`Theme.DailyYoga.Starting`, via core-splashscreen) shows the icon's foreground layer on `@color/splash_background`.
  - The Compose `SplashContent` draws the same drawable at the same 288dp size and position on the same colour, so the hand-off doesn't jump.
  - It then lifts the logo and fades in the app name and tagline.
  - While it shows, the system bar icons switch to light, and the original setting is restored when it closes.
- All four files are generated by `tools/launcher_icon.py`. To change the icon, edit that script and run `python3 tools/launcher_icon.py app/src/main/res`; it needs Pillow and writes a preview sheet to `build/launcher-icon-preview/`.

## 9. Testing

| Kind | Location | Approach |
|---|---|---|
| Domain unit tests | `src/test/.../core/domain` | Call the pure functions with fixed dates |
| ViewModel unit tests | `src/test/.../feature` | Fakes from `testing/Fakes.kt`, fixed `Clock` (`TEST_NOW`), `MainDispatcherRule` |
| Seed content tests | `src/test/.../data` | Expected categories and exercises in order; all 12 Surya Namaskar steps covered, each with a breath cue; unique images and videos; every image registered; well-formed YouTube URLs; every photo has a complete credit |
| Room tests | `src/androidTest/.../data` | In-memory database: seeding is idempotent; a new content version updates rows, and an older one never rolls back; weight entries keep one row per day; `MigrationTestHelper` checks every path to version 4 |
| Weight unit tests | `src/test/.../domain/WeightsTest`, `presentation/WeightViewModelTest` | Parsing, periods, chart points and statistics; save, replace, past dates, period navigation, delete and undo with `FakeWeightRepository` |
| Compose UI tests | `src/androidTest/.../ui` | `createComposeRule()` + `XxxContent(...)` with test state; find nodes by test tag |

Tips:
- To activate a `stateIn(WhileSubscribed)` flow in a test, collect it with `backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }`.
- The session timer uses `delay`, so drive it with `advanceTimeBy(...)` instead of waiting in real time.
- Test tags live in a `XxxTestTags` object next to each screen, for example `DashboardTestTags.START_YOGA`.
- `FakeYogaWorkoutRepository` is built from the real `YogaWorkoutSeedData`, mapped the same way Room maps it. ViewModel tests therefore run against the actual content.

## 10. Adding a new screen

1. Create `feature/<name>/` containing `<Name>ViewModel.kt` (UI state + `@HiltViewModel`) and `<Name>Screen.kt` (`<Name>Screen` + stateless `<Name>Content`).
2. Add a `@Serializable` route to `navigation/Routes.kt`.
3. Register it in `YogaNavHost.kt` and pass navigation as lambdas. If it is a top-level tab, also add it to `TopLevelDestination`.
4. Add the strings to `strings.xml`.
5. Write a ViewModel unit test using the fakes, and a Content UI test if the screen has meaningful interaction.
