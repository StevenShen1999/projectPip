# Handover: Pip Workout — Cross-Platform Interval Timer App

**Date**: 2026-06-11
**Branch**: `001-workout-interval-timer` (no commits yet — the working tree holds everything; see [Suggested first steps](#suggested-first-steps))
**Status**: Feature-complete and running on both platforms. 42 of 44 tasks done; remaining work is physical-device validation only.

---

## What this project is

A workout app for **iOS and Android** built from a single Kotlin codebase, centred on an interval training timer:

- **Interval timer** — configurable work duration × repetitions with rest periods; a "get ready" chime 5 s before each work interval and a distinct completion chime at the end; keeps running (with audio) while the screen is locked.
- **Workout builder** — compose sequences like *45 s plank → 1 min rest → 45 s dead bug* with drag-and-drop reordering and per-segment durations; rep-based segments can be *timed* or *tap-to-advance*.
- **Exercise library** — 10 seeded exercises plus user-created ones, each with a text description, an attachable YouTube form video (played in-app via IFrame embed), and a MET-based calorie estimate.
- **Rep logging & history** — one-tap inline rep entry after each set (pre-filled with the target), an editable post-workout summary, and a persistent local session history.
- **Profile gate** — calorie figures are hidden behind a "complete your profile" prompt until body weight is entered (age/sex optional refinements). All data is local-only; no accounts.

## How it was built (Spec Kit lifecycle)

The project follows spec-driven development; every artifact lives in the repo:

| Step | Artifact | Notes |
|------|----------|-------|
| `/speckit-constitution` | `.specify/memory/constitution.md` v1.0.0 | 5 principles: spec-first, independently testable stories, test-first *when tests are in scope* (they weren't requested), simplicity with justified complexity, explicitness over assumption |
| `/speckit-specify` | `specs/001-workout-interval-timer/spec.md` | 4 prioritized user stories (P1 timer → P4 rep logging), 21 functional requirements, 7 success criteria |
| `/speckit-clarify` | spec.md §Clarifications | 4 decisions: per-segment timed/tap-to-advance choice; inline + summary rep entry; **required body weight** before calorie display; sub-5 s get-ready chime fires once at the preceding segment's start |
| `/speckit-plan` | `plan.md`, `research.md` (R1–R10), `data-model.md`, `contracts/timer-engine.md`, `quickstart.md` | Tech choices + a binding timer-engine contract |
| `/speckit-tasks` | `tasks.md` | 44 tasks across 7 phases, grouped by user story |
| `/speckit-analyze` | (report only) | 7 findings, all remediated — e.g. engine completed fully in US1 so US2 tap-to-advance workouts can't hit a stub |
| `/speckit-implement` | the codebase | All of Phases 1–6 + most of Polish |

## Technical architecture

**Stack**: Kotlin 2.4.0 Multiplatform + **Compose Multiplatform 1.11.1** (the multiplatform Jetpack Compose — Android target *is* Jetpack Compose), AGP 8.13.2, Gradle 8.14.3. Single Gradle module `composeApp` with `commonMain` holding ~95% of the code; `androidMain`/`iosMain` hold only `expect`/`actual` leaves; `iosApp/` is a thin Xcode shell.

**Key dependencies** (each justified in plan.md → Complexity Tracking): Room 2.8.4 KMP + bundled SQLite (persistence), JetBrains navigation-compose 2.9.2, `sh.calvin.reorderable` 3.1.0 (drag-and-drop), `io.github.schott12521:cupertino-adaptive` 2.3.1 (native iOS look — **packages are `com.slapps.cupertino.*`**, not the documented `io.github.alexzhirkevich.*`). No DI framework — manual wiring via `AppContainer`.

**The load-bearing pieces**:

- `common/domain/timer/TimerEngine.kt` — deadline-based state machine per `contracts/timer-engine.md`. Every countdown derives from one monotonic `TimeMark` (never accumulated ticks), so drift is structurally impossible (SC-003) and cue jitter is bounded by the 100 ms tick (SC-002). Pause re-anchors deadlines; tap-to-advance segments idle in `AWAITING_TAP` until `tapDone()`, then run a 5 s lead-in.
- `common/domain/timer/Timeline.kt` — builds the executable plan: inserts implicit 5 s "Get ready" lead-ins (workout start + after tap segments) and encodes the Q4 chime rule (`cueNextAtSeconds`).
- `common/ui/timer/ActiveSessionHolder.kt` — process-scoped session owner (engine + chimes + keep-alive + recorder), so the workout survives UI recreation and is reachable from the Android service / iOS controller.
- **Locked-screen survival** (FR-006): Android = media-playback **foreground service** (`androidMain/platform/TimerService.kt`) with live notification + pause/skip actions; iOS = **background-audio session** looping a near-silent track between chimes (`iosMain/platform/KeepAliveController.ios.kt`) plus local-notification fallback cues. `Info.plist` carries `UIBackgroundModes: audio`.
- `common/ui/timer/SessionRecorder.kt` — folds engine events into a `WorkoutSession` + `SegmentResult` rows, persisted **only on finish** (force-killed sessions are lost by design; saved data never corrupts).
- **Adaptive UI** (added post-implementation at user request): `PipTheme` wraps `AdaptiveTheme` → **Cupertino on iOS, Material 3 on Android**. All screens consume thin wrappers in `common/ui/adaptive/PipComponents.kt` (`PipScaffold/PipTopBar/PipButton/PipSecondaryButton/PipTextButton/PipProgressIndicator`) — swap that one file to change the strategy. FABs were replaced with bottom-bar buttons on both platforms. Still Material-styled on iOS (acceptable first pass): text fields, dialogs, bottom sheet, filter chips, drag-list.

**Data model** (`data-model.md`): Exercise, Workout, Segment (position-ordered, FK CASCADE), WorkoutSession (workoutId SET NULL — history outlives deleted workouts), SegmentResult (carries `recordedReps`, null = skipped entry), UserProfile (singleton row). Audio chimes are synthesized WAVs in `composeResources/files/`.

## What has been verified

- **Builds**: Android `assembleDebug` ✅; iOS framework + full Xcode app ✅ (simulator and signed device builds).
- **Android emulator (Pixel 7 / API 35), driven end-to-end via adb**: permission prompt → quick-start (bounds validation) → 5 s lead-in → work/rest/work with live countdown, next-up and progress → foreground-service icon visible → auto-saved session → summary with the profile-gated calorie prompt → **history survives force-kill** → all 10 seeded exercises render. Screenshot-verified at every step.
- **iOS simulator (iPhone 17)**: installs, launches, Cupertino-styled home renders (centered SF-font nav title, iOS-style buttons).
- **iOS physical (Steven's iPhone 17 Pro Max)**: signed build **installed** via `devicectl`. First launch is blocked until the developer profile is trusted: **Settings → General → VPN & Device Management → trust the Apple Development profile**, then open Pip Workout.

## Outstanding work (T043/T044 — needs hardware/ears)

1. **Locked-screen chime timing on physical devices** — the single highest-value check (quickstart §P1 scenario 4). The simulator doesn't faithfully suspend apps; the headless emulator had no audio.
2. **30-minute drift measurement** against a stopwatch (SC-003 target < 1 s).
3. **Manual passes of quickstart §P2–§P4** — drag-and-drop feel, YouTube playback online/offline, tap-to-advance + rep entry flow.
4. (Optional polish) Convert remaining Material components on iOS: dialogs → `AdaptiveAlertDialog`, mode chips → Cupertino segmented control.

## How to build & run

```bash
# Android (device/emulator attached; AVD "pip_test" exists on this machine)
./gradlew :composeApp:installDebug

# iOS simulator — note: arm64 destination required (no x86_64 slice is built;
# the generic destination produces an empty bundle)
cd iosApp && xcodebuild -scheme iosApp -configuration Debug \
  -destination 'platform=iOS Simulator,name=iPhone 17' \
  ARCHS=arm64 ONLY_ACTIVE_ARCH=YES CODE_SIGNING_ALLOWED=NO build

# iOS physical device (team Z57QZXZ2BP set in project, automatic signing)
xcodebuild -scheme iosApp -configuration Debug \
  -destination 'platform=iOS,id=<device-udid>' -allowProvisioningUpdates build
```

Machine-specific: `local.properties` points at `~/Library/Android/sdk` (gitignored — recreate per machine). Full environment prerequisites and the manual validation procedure are in `specs/001-workout-interval-timer/quickstart.md`.

## Where to read first

1. `specs/001-workout-interval-timer/spec.md` — what and why (incl. the 4 clarification decisions)
2. `specs/001-workout-interval-timer/plan.md` — stack, structure, constitution gates, dependency justifications
3. `specs/001-workout-interval-timer/contracts/timer-engine.md` — the timing guarantees the engine must keep
4. `composeApp/src/commonMain/kotlin/com/pip/workout/domain/timer/` — the engine itself
5. `specs/001-workout-interval-timer/tasks.md` — per-task status + validation log at the bottom

## Suggested first steps

1. **Commit** — nothing is committed yet; `/speckit-git-commit` (or a manual commit) on `001-workout-interval-timer` captures the entire feature.
2. **Trust the dev profile on the iPhone** and run the locked-screen chime test.
3. Tick T043/T044 in tasks.md once physical validation passes, then consider `/speckit-checklist` or a release pass.
