# Tasks: Workout Interval Timer App

**Input**: Design documents from `/specs/001-workout-interval-timer/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/timer-engine.md, quickstart.md

**Tests**: Not requested by the specification (Constitution Principle III) — no test tasks are included. Validation is manual via `quickstart.md` scenarios at each checkpoint.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: Which user story this task belongs to (US1–US4)
- Include exact file paths in descriptions

## Path Conventions

Kotlin Multiplatform single module per plan.md. Shorthand used below:

- `common/` = `composeApp/src/commonMain/kotlin/com/pip/workout/`
- `android/` = `composeApp/src/androidMain/kotlin/com/pip/workout/`
- `ios/` = `composeApp/src/iosMain/kotlin/com/pip/workout/`
- Resources: `composeApp/src/commonMain/composeResources/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Bootable Compose Multiplatform skeleton on both platforms

- [X] T001 Scaffold the KMP + Compose Multiplatform project: `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, version catalog `gradle/libs.versions.toml` (Kotlin 2.2.x, CMP 1.9.x, coroutines, kotlinx-datetime, Room 2.8.x + KSP + bundled SQLite driver, JetBrains navigation-compose, `sh.calvin.reorderable` — verify latest stable patch versions per research.md R10), `composeApp/build.gradle.kts` with android/iosArm64/iosSimulatorArm64 targets, and a "Hello" `common/App.kt` proving both targets build
- [X] T002 Configure the Android target: `composeApp/src/androidMain/AndroidManifest.xml` with minSdk 26, `MainActivity`, `POST_NOTIFICATIONS` permission, and the timer foreground service declaration (`android:foregroundServiceType="mediaPlayback"`, `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` permissions) per research.md R2
- [X] T003 Configure the iOS target: `iosApp/` Xcode project with SwiftUI entry point hosting the shared `MainViewController`, and `iosApp/iosApp/Info.plist` containing `UIBackgroundModes: [audio]` per research.md R3
- [X] T004 [P] Add chime audio assets: two short distinct tones `files/chime_get_ready.wav` and `files/chime_complete.wav` under `composeApp/src/commonMain/composeResources/`, plus base strings in `values/strings.xml`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Domain models, database, repositories, navigation shell — required by every story

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [X] T005 [P] Create domain models and enums from data-model.md in `common/domain/model/`: `Exercise.kt`, `Workout.kt`, `Segment.kt`, `WorkoutSession.kt`, `SegmentResult.kt`, `UserProfile.kt`, `Enums.kt` (MeasurementType, SegmentKind, SegmentMode, Outcome, CompletionState) with validation bounds as constants (duration 5–3600 s, reps 1–500, weight 20–300 kg)
- [X] T006 Create Room entities + type converters mirroring the domain models in `common/data/db/Entities.kt` (FKs per data-model.md: Segment→Workout CASCADE, Segment→Exercise RESTRICT, SegmentResult→Session CASCADE, Session→Workout SET NULL; unique index `Segment(workoutId, position)`; index `WorkoutSession(startedAt DESC)`)
- [X] T007 Create DAOs in `common/data/db/Daos.kt`: `ExerciseDao`, `WorkoutDao` (incl. transactional segment-position rewrite for reorder), `SessionDao`, `ProfileDao` — list queries return `Flow`
- [X] T008 Create the Room database class with `expect`/`actual` builders: `common/data/db/AppDatabase.kt` (expect `databaseBuilder()`), `android/data/db/DatabaseBuilder.android.kt`, `ios/data/db/DatabaseBuilder.ios.kt` using the bundled SQLite driver
- [X] T009 Add seed exercise data + first-launch population in `common/data/db/SeedData.kt`, all `isSeeded = true`, MET values per research.md R8: plank 3.8 TIME, dead bug 2.8 TIME, squat 5.0 REPS, push-up 3.8 REPS, lunge 3.8 REPS, crunch 3.8 REPS, glute bridge 2.8 REPS, mountain climbers 8.0 TIME, jumping jacks 8.0 TIME, burpees 8.0 REPS
- [X] T010 Implement repositories in `common/data/repository/`: `ExerciseRepository.kt`, `WorkoutRepository.kt`, `SessionRepository.kt`, `ProfileRepository.kt` wrapping the DAOs (manual constructor wiring, no DI framework per plan)
- [X] T011 Build the app shell in `common/ui/`: Material 3 theme in `ui/theme/Theme.kt`, route definitions + `NavHost` with placeholder screens for the 8 routes (workout list, editor, exercise library, exercise detail, profile, active timer, summary, history — the segment editor is a sheet within the editor per T025, not a route) in `ui/navigation/Routes.kt` and `ui/navigation/AppNavHost.kt`, app composition root in `common/App.kt` constructing database + repositories
- [X] T012 Wire platform entry points: `android/MainActivity.kt`, `ios/MainViewController.kt`, and confirm the iosApp SwiftUI shell from T003 renders the nav shell on simulator + Android emulator

**Checkpoint**: Foundation ready — both apps boot to a navigable shell with a seeded database

---

## Phase 3: User Story 1 - Run an Interval Training Timer (Priority: P1) 🎯 MVP

**Goal**: Configure work × reps + rest, run it with a live countdown, get-ready chime at T−5 s, completion chime at interval end, pause/resume/skip/end — all working with the screen locked.

**Independent Test**: quickstart.md §P1 — run 45 s × 3 with 60 s rest from quick-start (no saved workouts needed); verify chime timing (±1 s, incl. locked screen), 30-min drift < 1 s, pause behavior, sub-5 s chime rule.

### Implementation for User Story 1

- [X] T013 [P] [US1] Implement `PlannedSegment` and the timeline builder in `common/domain/timer/Timeline.kt`: convert a segment list into absolute deadline offsets + cue moments, including the get-ready-cue placement rule for preceding segments < 5 s (contract Guarantee 4, clarification Q4)
- [X] T014 [US1] Implement `TimerEngine` in `common/domain/timer/TimerEngine.kt` exactly and completely per `contracts/timer-engine.md`: monotonic-anchor deadlines, `StateFlow<TimerState>` + `Flow<TimerEvent>`, start/pause/resume/skip/end, full `tapDone`/`AWAITING_TAP` behavior (Guarantee 6 — required here because US2 lets users run tap-to-advance workouts before US4), pause re-anchoring, event ordering guarantees (depends on T013)
- [X] T015 [P] [US1] Implement `ChimePlayer`: expect class in `common/platform/ChimePlayer.kt` (`playGetReady()`, `playComplete()`, preloading); Android actual in `android/platform/ChimePlayer.android.kt` using `SoundPool` with transient-duck `AudioFocusRequest` (research.md R9)
- [X] T016 [P] [US1] Implement iOS `ChimePlayer` actual in `ios/platform/ChimePlayer.ios.kt` using preloaded `AVAudioPlayer` instances
- [X] T017 [P] [US1] Implement `KeepAliveController` expect in `common/platform/KeepAliveController.kt` (start/stop session keep-alive) and the Android actual: `android/platform/TimerService.kt` foreground service (mediaPlayback type) hosting the running engine with an ongoing notification showing segment + remaining time and pause/skip actions (research.md R2)
- [X] T018 [P] [US1] Implement the iOS `KeepAliveController` actual in `ios/platform/KeepAliveController.ios.kt`: activate `AVAudioSession` (`.playback`, `.mixWithOthers`) and loop a near-silent keep-alive track between chimes so the process is never suspended mid-session, plus schedule/cancel `UNUserNotificationCenter` fallback notifications for upcoming cues on every engine state change (research.md R3); add the near-silent track asset alongside the chimes in `composeResources/files/`
- [X] T019 [US1] Build the quick-start screen in `common/ui/workoutlist/QuickStartScreen.kt`: work seconds, repetitions, rest seconds inputs with FR-007 bounds validation and inline error messages; Start builds an in-memory segment list (no persistence required)
- [X] T020 [US1] Build the active timer screen + view model in `common/ui/timer/ActiveTimerScreen.kt` and `common/ui/timer/ActiveTimerViewModel.kt`: live countdown (FR-002: segment type, exercise name, remaining, next up), pause/resume/skip/end controls, wires engine events → ChimePlayer and session start/stop → KeepAliveController; editing is unreachable from this screen (spec edge case)
- [X] T021 [US1] Build the workout-complete state in `common/ui/timer/WorkoutCompleteContent.kt`: session-complete indication (US1-AS6) and navigation back to start
- [X] T022 [US1] Request `POST_NOTIFICATIONS` (Android 13+) / notification authorization (iOS) before first workout start, in `android/platform/Permissions.android.kt` and `ios/platform/Permissions.ios.kt`, with graceful denial handling (timer still runs; visual countdown authoritative)

**Checkpoint**: MVP — quickstart.md §P1 scenarios 1–7 pass on both platforms (locked-screen test on physical iPhone)

---

## Phase 4: User Story 2 - Build and Edit a Custom Workout Sequence (Priority: P2)

**Goal**: Compose named workouts as ordered exercise/break segments with per-segment durations or modes, drag-and-drop reordering, persisted across restarts.

**Independent Test**: quickstart.md §P2 — create plank → rest → dead bug, drag-reorder, edit a duration, kill and relaunch the app, verify fidelity; run it through the US1 timer.

### Implementation for User Story 2

- [X] T023 [P] [US2] Build the workout list screen in `common/ui/workoutlist/WorkoutListScreen.kt`: saved workouts observed from `WorkoutRepository`, create/rename/delete (FR-011), Start disabled for empty workouts (FR-007), entry point to quick-start (US1) and editor
- [X] T024 [US2] Build the workout editor screen in `common/ui/editor/WorkoutEditorScreen.kt`: reorderable segment list using `sh.calvin.reorderable` (long-press drag handle, haptics, auto-scroll per research.md R6), add/duplicate/remove segment actions (FR-009)
- [X] T025 [US2] Build the segment editor sheet in `common/ui/editor/SegmentEditorSheet.kt`: kind (exercise/break), exercise picker from seeded library, mode (timed / tap-to-advance for rep-based exercises per clarification Q1), duration and optional target reps with bounds validation (FR-010, FR-007)
- [X] T026 [US2] Implement editor persistence in `common/ui/editor/WorkoutEditorViewModel.kt`: save name + segments via `WorkoutRepository`, transactional position rewrite on reorder, `updatedAt` touch — sequence must survive process death byte-for-byte (SC-004)
- [X] T027 [US2] Wire saved workouts into the runtime: Start on `WorkoutListScreen` builds the timeline from persisted segments (incl. tap-to-advance modes) and launches `ActiveTimerScreen` (US2-AS5)

**Checkpoint**: US1 and US2 work independently — quickstart.md §P2 scenarios 1–5 pass

---

## Phase 5: User Story 3 - Exercise Details with Videos, Descriptions, Calories (Priority: P3)

**Goal**: Per-exercise YouTube form videos playable in-app, editable descriptions, MET-based calorie estimates gated on a body-weight profile.

**Independent Test**: quickstart.md §P3 — attach a video + description to squat and play it in-app; verify the profile gate hides calories until weight is entered; verify offline/invalid-link errors degrade gracefully.

### Implementation for User Story 3

- [X] T028 [P] [US3] Build the exercise library screen in `common/ui/exercises/ExerciseLibraryScreen.kt`: seeded + user-created exercises, create new (name, type, MET default 4.0), seeded rows editable but not deletable while referenced
- [X] T029 [P] [US3] Implement YouTube link parsing/validation in `common/domain/YouTubeLink.kt`: extract the 11-char video ID from watch/share/shorts/embed URL forms, reject invalid input with a friendly message (data-model.md Exercise validation)
- [X] T030 [P] [US3] Implement `VideoEmbed` expect composable in `common/platform/VideoEmbed.kt` and the Android actual in `android/platform/VideoEmbed.android.kt`: `AndroidView`-hosted `WebView` loading `https://www.youtube.com/embed/{videoId}` (research.md R7)
- [X] T031 [P] [US3] Implement the iOS `VideoEmbed` actual in `ios/platform/VideoEmbed.ios.kt`: `UIKitView`-hosted `WKWebView` loading the same embed URL
- [X] T032 [P] [US3] Implement the calorie estimator in `common/domain/calories/CalorieEstimator.kt`: `kcal = MET × 3.5 × weightKg / 200 × minutes`, optional age/sex refinement, per-segment actual-time inputs and session totals (research.md R8, FR-014)
- [X] T033 [US3] Build the profile screen + calorie gate in `common/ui/profile/ProfileScreen.kt` and `common/ui/profile/CalorieGate.kt`: weight required (20–300 kg), age/sex optional, persisted via `ProfileRepository`; reusable composable that renders the estimate when weight exists, else a "complete your profile" prompt (FR-014a, US3-AS4)
- [X] T034 [US3] Build the exercise detail screen in `common/ui/exercises/ExerciseDetailScreen.kt`: editable description (≤2000 chars, FR-013), add/replace video link via T029, embedded player via T030/T031, calorie estimate via T033's gate (depends on T028–T033)
- [X] T035 [US3] Implement video error states in `common/ui/exercises/VideoSection.kt`: offline, load-failure, and invalid/removed-video cases render a friendly inline error panel while description and calories stay usable (FR-015, US3-AS5)

**Checkpoint**: US1–US3 work independently — quickstart.md §P3 scenarios 1–3 pass

---

## Phase 6: User Story 4 - Record Reps for Strength Exercises (Priority: P4)

**Goal**: Tap-to-advance flow live in the timer, one-tap inline rep entry pre-filled with targets, editable post-workout summary, persistent session history.

**Independent Test**: quickstart.md §P4 — run squats tap-to-advance with target 10, confirm inline entry + summary corrections + blanks allowed, find the session in history after a device reboot.

### Implementation for User Story 4

- [X] T036 [US4] Build the tap-to-advance UI (engine behavior already complete from T014): "Done" hold state with elapsed-time display in `common/ui/timer/ActiveTimerScreen.kt`, plus the locked-screen awaiting-input cue (notification per spec edge case) in `ios/platform/KeepAliveController.ios.kt` and the Android `TimerService` notification
- [X] T037 [US4] Build inline rep entry in `common/ui/timer/RepEntryCard.kt`: shown on `RepEntryRequested`, pre-filled with target reps, one-tap confirm or stepper adjust, dismissible without entry (FR-016a, FR-018); non-blocking — the timer continues per contract Guarantee 7
- [X] T038 [US4] Implement session recording in `common/ui/timer/SessionRecorder.kt`: accumulate `SegmentEnded`/`Finished` events + rep entries into `WorkoutSession` + `SegmentResult` rows, compute estimated calories via the estimator (null when no profile), persist via `SessionRepository` on finish or early end (FR-017, data-model.md lifecycle)
- [X] T039 [US4] Build the post-workout summary in `common/ui/summary/SummaryScreen.kt`: per-segment outcomes, add/correct rep entries before save, blanks allowed and marked, session calorie total behind the profile gate (FR-016b, FR-018, US4-AS2); this screen supersedes US1's `WorkoutCompleteContent` as the finish destination — repoint the end-of-workout navigation here
- [X] T040 [US4] Build history in `common/ui/history/HistoryScreen.kt` and `common/ui/history/SessionDetailScreen.kt`: sessions newest-first, detail shows reps per set with skipped entries marked, rep entries editable after the fact (US4-AS2/AS3), history survives workout deletion (SET NULL per data-model.md)

**Checkpoint**: All four user stories independently functional — quickstart.md §P4 scenarios 1–4 pass

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Final hardening across stories

- [X] T041 [P] Add app icons, launch screens, and display name for both platforms (`composeApp/src/androidMain/res/`, `iosApp/iosApp/Assets.xcassets`)
- [X] T042 Edge-case sweep per spec.md Edge Cases: empty/zero-duration starts blocked, extreme value bounds enforced everywhere, silent-mode behavior verified visually sufficient, force-kill mid-workout leaves saved data intact (no partial session rows)
- [ ] T043 Performance pass: 60 fps drag-and-drop and timer screen recomposition (derived-state for per-frame countdown), cold start < 2 s, verify SC-002/SC-003 timing on physical devices both platforms
- [ ] T044 Run the full quickstart.md validation procedure end-to-end on Android device + physical iPhone; fix anything failing before sign-off

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — start immediately
- **Foundational (Phase 2)**: Depends on Setup — BLOCKS all user stories
- **User Stories (Phases 3–6)**: All depend on Foundational completion
  - US1 (P1): No dependency on other stories (quick-start path is persistence-free)
  - US2 (P2): Uses US1's timer to *run* saved workouts (T027), but list/editor/persistence (T023–T026) are independently buildable and testable
  - US3 (P3): Independent of US1/US2 (operates on the seeded exercise library)
  - US4 (P4): Consumes US1's engine events (engine is complete from T014 — US4 adds no engine changes); summary/history (T038–T040) need only Foundational
- **Polish (Phase 7)**: After all desired stories

### Within-Story Task Dependencies

- US1: T013 → T014; T015–T018 parallel after Foundational; T019/T020 need T014–T018; T021/T022 last
- US2: T023 [P] anytime; T024 → T025 → T026 → T027 (T027 also needs US1's T020)
- US3: T028–T032 all [P]; T033 needs T032; T034 needs T028–T033; T035 needs T034
- US4: T036 → T037 → T038 → T039; T040 needs T038

### Parallel Opportunities

- Phase 1: T004 alongside T002/T003
- Phase 2: T005 immediately; T007/T010 fan out after T006/T008
- US1: T015, T016, T017, T018 (four platform files) + T013 — five parallel tracks
- US3: T028, T029, T030, T031, T032 — five parallel tracks
- Cross-story (with capacity): after Phase 2, US3 can proceed fully in parallel with US1; US2's T023–T026 in parallel with US1

## Parallel Example: User Story 1

```bash
# After Foundational completes, launch in parallel:
Task: "T013 Timeline builder in common/domain/timer/Timeline.kt"
Task: "T015 ChimePlayer expect + Android SoundPool actual"
Task: "T016 ChimePlayer iOS AVAudioPlayer actual"
Task: "T017 Android foreground TimerService keep-alive"
Task: "T018 iOS AVAudioSession keep-alive + notification fallback"
# Then sequentially: T014 (engine) → T019/T020 (screens) → T021/T022
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1: Setup (T001–T004)
2. Phase 2: Foundational (T005–T012) — CRITICAL, blocks everything
3. Phase 3: US1 (T013–T022)
4. **STOP and VALIDATE**: quickstart.md §P1 on both platforms (locked-screen on physical iPhone)
5. Demo: a working interval timer with chimes is already a usable app

### Incremental Delivery

1. Setup + Foundational → bootable shell
2. US1 → validate → **MVP**
3. US2 → validate → custom workouts
4. US3 → validate → form videos + calories
5. US4 → validate → rep logging + history
6. Polish → release candidate

Each story checkpoint is independently demoable per Constitution Principle II; stop at any checkpoint and the app is still coherent.

---

## Notes

- Tests intentionally omitted (spec did not request them); if added later, write timer-engine tests against `contracts/timer-engine.md` red-first per Constitution Principle III
- Commit after each task or logical group (git hooks auto-commit at lifecycle steps)
- iOS background-audio behavior must be validated on a physical device — the simulator does not faithfully suspend apps (quickstart.md)
- **Post-implementation change (2026-06-10, user request)**: adopted adaptive native iOS look via `cupertino-adaptive` (compose-cupertino fork) — `PipTheme` now wraps `AdaptiveTheme` (Cupertino on iOS, Material 3 on Android); screens consume `ui/adaptive/Pip*` wrappers (PipScaffold/PipTopBar/PipButton/PipSecondaryButton/PipTextButton/PipProgressIndicator); FABs replaced with bottom-bar buttons on both platforms; home nav actions moved into a content shortcuts row. Dependency justified in plan.md Complexity Tracking. Verified by screenshot on iOS simulator (Cupertino) and Android emulator (Material). Remaining Material-styled on iOS: text fields, dialogs, bottom sheet, filter chips, drag-list (acceptable first pass).
- **Validation status (2026-06-10)**: Android emulator (Pixel 7, API 35) — quickstart §P1 core flow verified end-to-end: notification permission prompt, quick-start config with bounds validation, 5 s lead-in → work → rest → work segment progression with live countdown/next-up/progress, foreground-service icon visible, auto-saved session, summary with profile-gated calorie prompt, history surviving force-kill, 10 seeded exercises. iOS simulator (iPhone 17) — app installs, launches, home renders. iOS physical (iPhone 17 Pro Max) — signed build installed via devicectl; first launch blocked until the developer profile is trusted on-device (Settings → General → VPN & Device Management). **Still open for T043/T044**: audible chime timing + locked-screen behavior on physical devices, 30-min drift measurement, §P2–§P4 manual passes.
