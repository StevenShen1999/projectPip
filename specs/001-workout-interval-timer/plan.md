# Implementation Plan: Workout Interval Timer App

**Branch**: `001-workout-interval-timer` | **Date**: 2026-06-10 | **Spec**: [spec.md](./spec.md)
**Input**: Feature specification from `/specs/001-workout-interval-timer/spec.md`

**Note**: This template is filled in by the `/speckit-plan` command. See `.specify/templates/plan-template.md` for the execution workflow.

## Summary

A cross-platform (Android + iOS) workout app centered on an interval training timer: users compose ordered sequences of exercise and break segments (drag-and-drop reordering, per-segment durations or tap-to-advance rep modes), run them with precisely timed audio cues ("get ready" 5 s before each work interval, completion chime at the end) that keep working while the screen is locked, attach YouTube form videos and descriptions to exercises, see MET-based calorie estimates gated on a body-weight profile, and log reps per set into a local session history.

Technical approach: a single Kotlin Multiplatform module using **Compose Multiplatform** (the multiplatform distribution of Jetpack Compose, satisfying the "Jetpack Compose on both iOS and Android" intent) with shared UI, domain, and data layers in `commonMain`. The timer is a deadline-based engine on a monotonic clock (drift-free by construction). Platform-specific behavior is isolated behind `expect`/`actual`: audio chime playback, background execution (Android foreground service; iOS background-audio session), and an embedded YouTube IFrame WebView. Persistence is Room (KMP) over SQLite, entirely on-device.

## Technical Context

**Language/Version**: Kotlin 2.2.x (Kotlin Multiplatform; JVM target for Android, Kotlin/Native for iOS). Swift only for the thin iOS app shell.
**Primary Dependencies**: Compose Multiplatform 1.9.x (UI), kotlinx-coroutines (timer engine & async), kotlinx-datetime (session timestamps), Room 2.8.x KMP + bundled SQLite driver (persistence), JetBrains `navigation-compose` multiplatform (navigation), `sh.calvin.reorderable` (drag-and-drop list reordering). Platform `expect`/`actual`: SoundPool / AVAudioPlayer (chimes), Android foreground service / AVAudioSession background audio (locked-screen timing), WebView / WKWebView (YouTube IFrame embed). Exact versions verified against latest stable at project setup (see research.md R10).
**Storage**: Room (KMP) over local SQLite — workouts, segments, exercises, sessions, rep records, user profile. No network backend; all data on-device.
**Testing**: Not requested by the spec (Constitution Principle III) — validation is manual via `quickstart.md` scenarios mapped to the spec's success criteria. `kotlin.test` is available in the toolchain if tests are explicitly added at `/speckit-tasks` time.
**Target Platform**: Android 8.0+ (API 26+) and iOS 15+, phone form factor.
**Project Type**: mobile-app (Kotlin Multiplatform + Compose Multiplatform; single shared module + iOS Xcode shell).
**Performance Goals**: Audio cues within ±1 s of schedule including screen-locked (SC-002); timer drift < 1 s over 30 min (SC-003); 60 fps UI including drag-and-drop; cold start < 2 s on mid-range devices.
**Constraints**: Fully offline except YouTube streaming; background execution with audible cues while locked; local-only data (no accounts, no sync); chime lead time fixed at 5 s; calorie display gated on body-weight profile entry.
**Scale/Scope**: Single user per device; ~9 screens (workout list, workout editor, segment editor, exercise library, exercise detail, profile, active timer, post-workout summary, history); hundreds of saved workouts/sessions (trivial for SQLite).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Gate | Status |
|-----------|------|--------|
| I. Spec-First Development | Approved spec exists at `specs/001-workout-interval-timer/spec.md`; plan derives from it; no code yet | ✅ Pass |
| II. Independently Testable User Stories | Spec defines P1–P4 independently testable stories; this plan keeps the timer engine (P1), builder (P2), exercise details (P3), and rep logging (P4) separable — P1 runs on an in-memory quick-config without P2's persistence | ✅ Pass |
| III. Test-First When Tests Are In Scope | Spec does not request tests; plan declares manual validation via quickstart. No test-first obligation triggered. If tests are added later, timer-engine tests are written red-first | ✅ Pass |
| IV. Simplicity & Justified Complexity | Single KMP module (no multi-module split); no DI framework (manual constructor wiring); one storage technology (Room — profile stored there too, no DataStore); third-party deps limited to three non-toolchain libraries, each justified in Complexity Tracking | ✅ Pass |
| V. Explicitness Over Assumption | All four clarification decisions encoded in spec; remaining defaults recorded in spec Assumptions; Technical Context contains no NEEDS CLARIFICATION markers (unknowns resolved in research.md) | ✅ Pass |

**Post-Phase-1 re-check** (after data-model.md, contracts/, quickstart.md): design introduced no new projects, patterns, or dependencies beyond those justified below — gate still ✅ Pass.

## Project Structure

### Documentation (this feature)

```text
specs/001-workout-interval-timer/
├── plan.md              # This file (/speckit-plan command output)
├── research.md          # Phase 0 output (/speckit-plan command)
├── data-model.md        # Phase 1 output (/speckit-plan command)
├── quickstart.md        # Phase 1 output (/speckit-plan command)
├── contracts/
│   └── timer-engine.md  # Phase 1 output (/speckit-plan command)
└── tasks.md             # Phase 2 output (/speckit-tasks command - NOT created by /speckit-plan)
```

### Source Code (repository root)

```text
composeApp/                          # Single Kotlin Multiplatform module
├── build.gradle.kts
└── src/
    ├── commonMain/
    │   ├── kotlin/com/pip/workout/
    │   │   ├── domain/              # Pure Kotlin, no platform deps
    │   │   │   ├── model/           # Exercise, Workout, Segment, Session, RepRecord, UserProfile
    │   │   │   ├── timer/           # TimerEngine (deadline-based state machine), cue scheduling
    │   │   │   └── calories/        # MET-based estimator
    │   │   ├── data/
    │   │   │   ├── db/              # Room database, DAOs, entities, seed data
    │   │   │   └── repository/      # WorkoutRepository, SessionRepository, ProfileRepository
    │   │   ├── ui/
    │   │   │   ├── workoutlist/     # Saved workouts + quick-start config (P1/P2)
    │   │   │   ├── editor/          # Sequence builder, drag-and-drop, segment editor (P2)
    │   │   │   ├── timer/           # Active workout screen, inline rep entry (P1/P4)
    │   │   │   ├── summary/         # Post-workout summary, rep corrections (P4)
    │   │   │   ├── exercises/       # Library + detail w/ video & description (P3)
    │   │   │   ├── history/         # Past sessions (P4)
    │   │   │   ├── profile/         # Body weight / age / sex entry (P3)
    │   │   │   └── navigation/      # Nav graph, routes
    │   │   └── platform/            # expect declarations: ChimePlayer, KeepAliveController, VideoEmbed
    │   ├── androidMain/kotlin/      # actuals: SoundPool chimes, foreground service, WebView embed
    │   ├── iosMain/kotlin/          # actuals: AVAudioPlayer chimes, AVAudioSession keep-alive, WKWebView embed
    │   └── commonMain/composeResources/   # chime audio assets, strings, icons
├── iosApp/                          # Thin Xcode project hosting the shared Compose UI
│   ├── iosApp.xcodeproj
│   └── iosApp/                      # SwiftUI entry point, Info.plist (background audio mode)
├── gradle/ , build.gradle.kts , settings.gradle.kts , gradle.properties
```

**Structure Decision**: One Gradle KMP module (`composeApp`) holding domain, data, and UI in `commonMain` with `expect`/`actual` leaves in `androidMain`/`iosMain`, plus the mandatory `iosApp` Xcode shell (required by the Compose Multiplatform toolchain to produce an iOS app — not a separate codebase, just an entry point). This is the simplest structure that ships both platforms (Principle IV); a `shared`/`androidApp`/`iosApp` multi-module split was rejected as speculative for a ~9-screen app.

## Complexity Tracking

> Constitution Principle IV requires new dependencies and structural additions to be justified here. No gate violations exist; entries below are the required dependency justifications.

| Addition | Why Needed | Simpler Alternative Rejected Because |
|----------|------------|--------------------------------------|
| Room (KMP) + SQLite | Relational persistence for workouts/segments/sessions with referential integrity (FR-011, FR-017) | Flat JSON files require hand-rolled migrations, indexing, and partial-update integrity for session history; more code and more failure modes than Room's generated DAOs |
| `sh.calvin.reorderable` | Drag-and-drop reordering of the segment list (FR-009) | Hand-rolling LazyColumn drag gestures (hit-testing, auto-scroll, haptics, animation) is several hundred lines of subtle gesture math; the library is small, CMP-compatible, and purpose-built |
| JetBrains `navigation-compose` (multiplatform) | Typed navigation across ~9 screens incl. back-stack behavior from the active-timer flow | A hand-rolled "current screen" enum loses back-stack semantics, deep state restoration, and predictable back behavior on Android |
| Android foreground service + iOS background-audio session (platform code, not a library) | FR-006/SC-002: chimes must fire on time with the screen locked — ordinary app processes are suspended on both platforms | Notifications-only fallback cannot drive the live timer state machine or tap-to-advance flow; rejected as primary mechanism (kept as iOS degradation path, see research.md R3) |
| `io.github.schott12521:cupertino-adaptive` (compose-cupertino fork, added 2026-06-10 post-implementation at user request) | Native-looking iOS UI: AdaptiveTheme + adaptive widgets render Cupertino on iOS and Material 3 on Android from one shared codebase (packages `com.slapps.cupertino.*`) | Two native UI layers (SwiftUI + Compose) doubles screen code and abandons the shared-UI premise; Material-only restyling cannot reproduce iOS nav bars/buttons. Screens consume it via thin `ui/adaptive/Pip*` wrappers so the dependency is swappable |
