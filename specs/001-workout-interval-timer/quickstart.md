# Quickstart: Workout Interval Timer App

**Feature**: `001-workout-interval-timer` | **Date**: 2026-06-10
**Purpose**: Get the app building and running on both platforms, and validate the implementation manually against the spec's success criteria (tests are not in scope per Constitution Principle III; this document is the validation procedure).

## Prerequisites

| Tool | Version | Notes |
|------|---------|-------|
| JDK | 17 | `JAVA_HOME` set |
| Android Studio | latest stable | with Android SDK 35+, an API 26+ emulator or device |
| Xcode | 16+ | macOS only; required for the iOS target |
| Kotlin Multiplatform plugin | bundled | run `kdoctor` to verify the KMP environment |

## Build & Run

```bash
# Android — debug install on connected device/emulator
./gradlew :composeApp:installDebug

# iOS — open the Xcode shell and run, or:
cd iosApp && xcodebuild -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,name=iPhone 16'
```

First build after checkout: `./gradlew build` resolves and verifies the version catalog (research R10 pins stable trains; bump patch versions here if newer stables exist).

**iOS entitlement check**: `iosApp/iosApp/Info.plist` must contain `UIBackgroundModes: [audio]` or locked-screen cues (SC-002) will fail on device. Background-audio behavior must be validated on a **physical device** — the simulator does not faithfully suspend apps.

**Android manifest check**: foreground service declared with `foregroundServiceType="mediaPlayback"` + `POST_NOTIFICATIONS` runtime permission requested before first workout start (API 33+).

## Manual Validation Scenarios

Run these after implementing each user story (they map 1:1 to spec acceptance scenarios and success criteria; stop at each story checkpoint per the constitution's workflow).

### P1 — Interval timer (US1)

1. Quick-start a workout: 45 s work × 3, 60 s rest. Verify segments run in order with live countdown and "next up" label (FR-002).
2. Listen: get-ready chime at T−5 s of each work interval; distinct completion chime at each work interval's end (FR-003/004). Stopwatch-check a cue: within ±1 s (SC-002).
3. Pause mid-interval → countdown freezes, no chimes; resume → continues (US1-AS4).
4. Lock the screen for a full work+rest cycle → both chimes audible at correct times (SC-002). **iOS: physical device.**
5. Run a 30-minute workout next to a stopwatch → final drift < 1 s (SC-003).
6. Edge: create a 3 s rest before a work interval → get-ready chime plays once at rest start, never twice (Q4).
7. Timed: configure + start a basic interval workout from scratch in under 2 minutes (SC-001).

### P2 — Workout builder (US2)

1. New workout: add 45 s plank → 60 s rest → 45 s dead bug. Verify order (US2-AS1).
2. Long-press-drag dead bug above rest → order updates (US2-AS2). Timed: 6-segment workout incl. one reorder in < 3 min (SC-004).
3. Edit a duration 45→60 s; run; verify the runtime honors it (US2-AS3).
4. Save, force-kill the app, relaunch → sequence identical (SC-004/SC-007).
5. Edge: try to start an empty workout → Start disabled/explained (FR-007). Enter 0 s duration → rejected inline.

### P3 — Exercise details (US3)

1. On squat, paste a YouTube URL + description; play the video in-app (US3-AS1/AS2).
2. With no profile: calorie figures replaced by "complete your profile" prompt (FR-014a). Enter weight → estimates appear with "≈" framing (US3-AS3/AS4).
3. Edge: airplane mode → video area shows friendly error, description still readable (FR-015); bogus URL rejected at save.

### P4 — Rep recording & history (US4)

1. Workout with squats (tap-to-advance, target 10): segment holds until "Done" tapped; completion chime then 5 s lead-in to next work segment (Q1).
2. After the set, inline entry pre-filled with 10 → one-tap confirm; adjust on another set (US4-AS1).
3. Post-workout summary: correct one entry, leave one blank → session saves; history shows reps per set with the blank marked (US4-AS2/AS4, FR-018). Timed: < 1 min (SC-006).
4. Reboot the device → workouts + history intact (SC-007).

## Project Layout Orientation

See `plan.md` → Project Structure. Start reading at `composeApp/src/commonMain/kotlin/com/pip/workout/domain/timer/` (engine, contract in `contracts/timer-engine.md`), then `ui/navigation/` for screen wiring.
