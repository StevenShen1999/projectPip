# Research: Workout Interval Timer App

**Feature**: `001-workout-interval-timer` | **Date**: 2026-06-10
**Purpose**: Resolve all technical unknowns behind the plan's Technical Context. Each item records Decision / Rationale / Alternatives considered.

## R1. Cross-platform UI framework — "Jetpack Compose on iOS and Android"

**Decision**: Compose Multiplatform (CMP) on Kotlin Multiplatform, sharing UI + domain + data in `commonMain`.

**Rationale**: The user explicitly asked for Jetpack Compose on both platforms; CMP *is* JetBrains' multiplatform distribution of Jetpack Compose — same APIs, same mental model, Android target literally is Jetpack Compose. CMP for iOS has been stable since May 2025 (1.8.0), renders via Skia with near-native performance, and lets ~95% of this app (all screens, timer logic, persistence) live in one codebase. Platform gaps (audio, background execution, WebView) are well-trodden `expect`/`actual` territory.

**Alternatives considered**:
- *Two native apps (Jetpack Compose + SwiftUI)* — doubles UI/logic work for a solo project; rejected.
- *Flutter / React Native* — mature, but contradicts the explicit Jetpack Compose requirement; rejected.
- *KMP shared logic + native UIs* — halves the sharing benefit for no functional gain at this app's complexity; rejected.

## R2. Keeping the timer + chimes alive on Android (screen locked / backgrounded)

**Decision**: A foreground service (`foregroundServiceType="mediaPlayback"`) started when a workout begins, holding the timer engine; chimes played through it; an ongoing notification shows current segment + remaining time with pause/skip actions. Engine deadlines come from `TimeSource.Monotonic` (`elapsedRealtime`-backed), so Doze/app-standby cannot skew them.

**Rationale**: Foreground services are the sanctioned mechanism for user-initiated, user-visible ongoing work on Android; media-playback type matches "plays audio cues" and is exempt from the while-in-use location-style restrictions. Coroutine `delay()` in a foreground service with a partial wake lock around chime moments is accurate to well under SC-002's ±1 s.

**Alternatives considered**:
- *AlarmManager exact alarms* — designed for sparse events, needs `SCHEDULE_EXACT_ALARM` permission (Play policy friction), awkward for a dense per-second timeline; rejected.
- *WorkManager* — batches/defers work, no timing guarantees; rejected.
- *No service, rely on activity* — process is suspended when screen locks; fails FR-006; rejected.

## R3. Keeping the timer + chimes alive on iOS

**Decision**: Enable the `audio` `UIBackgroundModes` entitlement; on workout start, activate an `AVAudioSession` (category `.playback`, option `.mixWithOthers`) and keep it active for the session by looping a near-silent audio track between chimes — continuous playback is what prevents iOS from suspending the process (the standard interval-timer-app technique; the real audible cues are what legitimately justify the entitlement to App Review). As a degradation path, on each state change schedule `UNUserNotificationCenter` local notifications (with sound) for the next upcoming cue times, cancelled/rescheduled on pause/skip/tap-to-advance — so even if the audio session is interrupted (phone call, Siri), cues still fire audibly.

**Rationale**: iOS has no foreground-service equivalent; background-audio is how every mainstream interval-timer app (Seconds, Runkeeper et al.) stays alive, is App Review-accepted for apps whose core feature is timed audio cues, and keeps the in-process engine running so tap-to-advance and live state survive. The notification fallback covers interruption edge cases and the spec's "audio/notification cue signals that input is awaited" edge case for tap-to-advance segments reached while locked.

**Alternatives considered**:
- *Notifications only (no background audio)* — app suspends, live countdown and tap-to-advance state stall, resume-on-unlock requires timeline reconciliation; acceptable as fallback, not primary; partially adopted.
- *BGTaskScheduler / background fetch* — opportunistic, minutes-level granularity; useless for ±1 s cues; rejected.
- *Silent-audio-loop-only hack without entitlement* — App Review risk; the legitimate audio entitlement with real audible cues is the honest version; rejected.

## R4. Timer engine accuracy (SC-002 cue timing ±1 s, SC-003 drift < 1 s / 30 min)

**Decision**: A pure-Kotlin deadline-based engine in `commonMain`: on start, compute every segment boundary and cue moment as absolute offsets from a `TimeSource.Monotonic` mark; the engine sleeps until the next deadline (coroutine `delay` corrected against the monotonic clock on wake) and emits events; UI countdown derives each frame from `now - mark`, never from accumulated ticks. Pause stores consumed elapsed time and re-anchors on resume; tap-to-advance segments have no deadline — the engine idles until an `AdvanceTapped` event, then re-anchors the remaining timeline (including the 5 s lead-in, per clarification).

**Rationale**: Deriving everything from one monotonic anchor makes drift structurally impossible (display error is bounded by frame latency, cue error by scheduler wake-up jitter — both ≪ 1 s). Tick-accumulation (`while { delay(1000); remaining-- }`) drifts by scheduler jitter × tick count and fails SC-003; rejected by design.

**Alternatives considered**: wall-clock (`Clock.System.now`) anchoring — jumps on NTP/timezone changes mid-workout; rejected. Platform timers (`Timer`/`CADisplayLink`) — needless platform splits for logic that is pure arithmetic; rejected.

## R5. Local persistence

**Decision**: Room 2.8.x (KMP-stable since 2.7.0) with the bundled SQLite driver; entities for Exercise, Workout, Segment, WorkoutSession, SegmentResult, UserProfile (single row). The user profile lives in Room too — no second storage technology.

**Rationale**: The data is relational (workout→segments ordered, session→rep records→segments) and benefits from foreign keys, cascading deletes (FR-011 delete workout) and generated type-safe DAOs with Flow observation for Compose. Room is Google-maintained, KMP-stable, and the API Android developers already know.

**Alternatives considered**: *SQLDelight* — equally capable, SQL-first; Room chosen for official AndroidX support and generated-entity ergonomics; close call, either acceptable. *DataStore/JSON files* — no relational integrity, hand-rolled migrations; rejected. *DataStore just for profile* — second storage tech for one row; rejected (Principle IV).

## R6. Drag-and-drop segment reordering

**Decision**: `sh.calvin.reorderable` (Compose Multiplatform-compatible reorderable-LazyColumn library) with long-press drag handles, haptic feedback, and auto-scroll; reorder persists by rewriting segment `position` indices in one transaction.

**Rationale**: Purpose-built, actively maintained, works in `commonMain`, ~zero glue code for exactly FR-009's interaction. Editing is blocked while a session is running (spec edge case) by navigation design: the editor is unreachable from the active-timer screen.

**Alternatives considered**: hand-rolled `detectDragGesturesAfterLongPress` + offset math — several hundred lines of subtle gesture/animation/auto-scroll code; rejected. `compose-dnd` — oriented at cross-container drag, heavier than list reorder needs; rejected.

## R7. In-app YouTube playback

**Decision**: Embed the official YouTube IFrame player in a platform WebView via `expect`/`actual` Composable (`AndroidView` + `WebView` on Android; `UIKitView` + `WKWebView` on iOS), loading `https://www.youtube.com/embed/{videoId}`. Accept full YouTube URLs or share links from the user, parse/validate the video ID on save, store the canonical ID. Load failures, offline state, and invalid IDs render a friendly inline error panel with the rest of the exercise detail intact (FR-015).

**Rationale**: The IFrame embed is the only ToS-compliant way to play YouTube inside an app without the platform-specific official player SDKs (Android-only); WebView embeds work identically on both platforms and stream rather than download (matches spec assumption).

**Alternatives considered**: *Open externally in YouTube app/browser* — violates FR-012 "play that video from within the app"; rejected. *Stream-extraction libraries* — ToS violation; rejected. *Android YouTube Player SDK + iOS none* — asymmetric; rejected.

## R8. Calorie estimation

**Decision**: MET-based: `kcal = MET × 3.5 × weightKg / 200 × minutes`. Each seeded exercise carries a MET value (plank ≈ 3.8, squats ≈ 5.0, dead bug ≈ 2.8; user-created exercises default to 4.0, editable). Timed segments use actual segment duration; tap-to-advance rep segments use actual elapsed time in the segment (the engine measures it anyway). Session total = Σ work segments. Displayed with "≈" and an "estimates are rough" disclaimer (FR-014). Gated on profile weight (FR-014a); age/sex optional refinements applied via standard Harris-Benedict-style correction when present.

**Rationale**: MET tables (Compendium of Physical Activities) are the standard rough-estimate method, need only weight + duration, work offline, and honor the spec's "rough approximation, not medical-grade" framing.

**Alternatives considered**: heart-rate-based (needs sensors — out of scope per spec), fixed per-exercise kcal (ignores body weight — clarification chose weight-aware), external API (offline violation); all rejected.

## R9. Audio chime playback

**Decision**: `expect class ChimePlayer` with two preloaded sounds (get-ready, complete) bundled in `composeResources`; Android actual = `SoundPool` (low-latency, transient `AudioFocusRequest` with ducking); iOS actual = preloaded `AVAudioPlayer` instances on the active session. Distinct tones per FR-003/FR-004. Silent-mode/DND suppression is accepted platform behavior; the visual countdown remains authoritative (spec edge case).

**Rationale**: Both APIs are the lowest-latency simple-sound options on their platforms; preloading removes first-play latency from the ±1 s budget.

**Alternatives considered**: a cross-platform audio library — a dependency to wrap two `actual` classes of ~50 lines each; rejected (Principle IV).

## R10. Toolchain & versions (verify latest stable at project setup)

**Decision**: Kotlin 2.2.x, Compose Multiplatform 1.9.x, AGP 8.x, Gradle 8.1x, kotlinx-coroutines 1.10.x, kotlinx-datetime 0.6.x, Room 2.8.x, JetBrains navigation-compose (multiplatform) latest stable, `sh.calvin.reorderable` latest. JDK 17. Min targets: Android API 26 (covers SoundPool/foreground-service APIs used; >97% of devices), iOS 15 (CMP's floor is iOS 13; 15 chosen for AVAudioSession/SwiftUI-shell convenience and >98% coverage).

**Rationale**: All pinned to stable trains current as of 2026-06; the first implementation task verifies exact latest patch versions rather than freezing this document's numbers into the build.

**Alternatives considered**: Pinning exact patch versions here — goes stale before implementation; rejected in favor of "stable train + verify at setup".

## Resolved-unknowns summary

| Unknown | Resolution |
|---------|------------|
| How "Jetpack Compose on iOS" is possible | R1: Compose Multiplatform |
| Locked-screen timing, Android | R2: media-playback foreground service |
| Locked-screen timing, iOS | R3: background-audio session + notification fallback |
| Meeting drift/cue accuracy criteria | R4: monotonic deadline engine |
| Storage tech | R5: Room KMP |
| Drag-and-drop approach | R6: `sh.calvin.reorderable` |
| In-app YouTube w/o ToS issues | R7: IFrame embed in expect/actual WebView |
| Calorie math & profile use | R8: MET formula, weight-gated |
| Chime playback | R9: SoundPool / AVAudioPlayer |
| Versions & minimum OS targets | R10 |
