# Contract: Timer Engine

**Feature**: `001-workout-interval-timer` | **Date**: 2026-06-10
**Type**: Internal module contract (the app's only externally-observable "interface" is its UI; this contract pins the engine the UI, platform services, and future tests all consume).
**Location**: `commonMain` — pure Kotlin, no platform or UI dependencies. Consumed by the active-timer screen, the Android foreground service, and the iOS session controller alike (single source of truth on every platform).

## API Surface

```kotlin
class TimerEngine(
    plan: List<PlannedSegment>,          // built from Workout.segments, validated non-empty (FR-007)
    timeSource: TimeSource = TimeSource.Monotonic,
)

// Commands (all idempotent where repeat-safe; illegal-state commands are no-ops)
fun start()                              // IDLE → RUNNING
fun pause()                              // RUNNING → PAUSED (freezes timeline; suppresses cues, FR-005/US1-AS4)
fun resume()                             // PAUSED → RUNNING (re-anchors deadlines)
fun skip()                               // current segment → SKIPPED outcome, advance (FR-005)
fun tapDone()                            // AWAITING_TAP only: completion cue + 5 s lead-in to next work segment (Q1)
fun end()                                // any active state → FINISHED(ENDED_EARLY) (FR-005)

// Observable state — single StateFlow, Compose-friendly
val state: StateFlow<TimerState>
// Discrete one-shot events — chimes & persistence triggers
val events: Flow<TimerEvent>
```

```kotlin
data class TimerState(
    val phase: Phase,                    // IDLE | RUNNING | PAUSED | AWAITING_TAP | FINISHED
    val segmentIndex: Int,
    val segment: PlannedSegment,
    val remaining: Duration?,            // null while AWAITING_TAP (untimed)
    val elapsedInSegment: Duration,      // always measured (feeds SegmentResult.actualSeconds, R8)
    val next: PlannedSegment?,           // FR-002 "what comes next"
    val completion: CompletionState?,    // COMPLETED | ENDED_EARLY when phase == FINISHED
)

sealed interface TimerEvent {
    object GetReadyCue : TimerEvent      // → ChimePlayer.playGetReady()
    object CompletionCue : TimerEvent    // → ChimePlayer.playComplete()
    data class SegmentStarted(val index: Int) : TimerEvent
    data class SegmentEnded(val index: Int, val outcome: Outcome, val actual: Duration) : TimerEvent
    data class RepEntryRequested(val index: Int, val targetReps: Int?) : TimerEvent  // inline entry, Q2/FR-016a
    data class Finished(val completion: CompletionState) : TimerEvent               // → persist session (FR-017)
}
```

## Timing Guarantees (binding; trace to SC-002 / SC-003)

1. **Single monotonic anchor**: all deadlines are absolute offsets from one `TimeMark` taken at `start()` (adjusted for paused spans and tap-holds). No accumulated ticks anywhere.
2. **Cue accuracy**: `GetReadyCue` and `CompletionCue` are emitted within ±1 s of their scheduled offsets while the process is running (the platform layer — foreground service / background-audio session — guarantees the process *is* running; that responsibility is outside this contract).
3. **Display drift**: `remaining`/`elapsed` are recomputed from the anchor on every emission, so cumulative drift over any duration is bounded by one frame of latency (≪ 1 s per SC-003).
4. **Get-ready cue placement** (Q4): scheduled at `workStart − 5 s`; if the preceding segment is shorter than 5 s (or the work segment is first/follows a tap-hold), it fires exactly once at that preceding segment's start (or at lead-in start after `tapDone()`); never twice for one work segment, never after the segment has begun.
5. **Pause semantics**: pausing freezes the timeline and suppresses all cue emission; resuming shifts every outstanding deadline by the paused duration. No cue is ever emitted for a moment that elapsed while paused.
6. **Tap-to-advance** (Q1): segments with `mode = TAP_TO_ADVANCE` enter `AWAITING_TAP` with no deadline; `tapDone()` emits `CompletionCue` + `RepEntryRequested`, then runs a 5 s get-ready lead-in (with `GetReadyCue` at its start) before the next work segment.
7. **Rep entry hook** (Q2): `RepEntryRequested` fires at the end of every rep-capable exercise segment (timed or tapped); the UI may answer asynchronously or never (FR-018) — the engine does not block on it.

## Ordering Guarantees

- Events for a segment are emitted in order: `SegmentStarted` → (`GetReadyCue` for the *next* work segment, when applicable) → `CompletionCue`/skip → `SegmentEnded` → (`RepEntryRequested`) → next `SegmentStarted`.
- `Finished` is always the final event; exactly one is emitted per session.
- After `Finished`, all commands are no-ops; a new session requires a new engine instance.

## Non-Goals

- Persistence (the summary/notification layers consume `SegmentEnded`/`Finished` and write via repositories).
- Audio (the platform `ChimePlayer` actual subscribes to cue events).
- Process keep-alive (Android foreground service / iOS audio session own this, per research R2/R3).
