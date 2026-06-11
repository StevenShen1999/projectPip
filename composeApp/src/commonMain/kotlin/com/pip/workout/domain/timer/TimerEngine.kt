package com.pip.workout.domain.timer

import com.pip.workout.domain.model.CompletionState
import com.pip.workout.domain.model.Outcome
import com.pip.workout.domain.model.SegmentMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

enum class Phase { IDLE, RUNNING, PAUSED, AWAITING_TAP, FINISHED }

data class TimerState(
    val phase: Phase,
    val segmentIndex: Int,
    val segment: PlannedSegment,
    val remaining: Duration?,
    val elapsedInSegment: Duration,
    val next: PlannedSegment?,
    val completion: CompletionState?,
)

sealed interface TimerEvent {
    data object GetReadyCue : TimerEvent
    data object CompletionCue : TimerEvent
    data class SegmentStarted(val index: Int) : TimerEvent
    data class SegmentEnded(val index: Int, val outcome: Outcome, val actual: Duration) : TimerEvent
    data class RepEntryRequested(val index: Int, val targetReps: Int?) : TimerEvent
    data class Finished(val completion: CompletionState) : TimerEvent
}

/**
 * Deadline-based interval timer (T014, contracts/timer-engine.md).
 *
 * Every duration is derived from monotonic [TimeSource] marks — never from
 * accumulated ticks — so display drift is bounded by one update interval and
 * cue error by the [TICK] wake-up granularity (Guarantees 1–3). Pause freezes
 * the per-segment consumed time and re-anchors on resume (Guarantee 5).
 */
class TimerEngine(
    private val plan: List<PlannedSegment>,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    init {
        require(plan.isNotEmpty()) { "TimerEngine requires a non-empty plan (FR-007)" }
    }

    private enum class Command { PAUSE, RESUME, SKIP, TAP, END }

    /** Outcome of running one segment. */
    private enum class StepResult { DONE, SKIPPED, ENDED }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val commands = Channel<Command>(Channel.UNLIMITED)
    private var runJob: Job? = null

    private val _state = MutableStateFlow(
        TimerState(
            phase = Phase.IDLE,
            segmentIndex = 0,
            segment = plan.first(),
            remaining = plan.first().durationSeconds?.seconds,
            elapsedInSegment = Duration.ZERO,
            next = plan.getOrNull(1),
            completion = null,
        )
    )
    val state: StateFlow<TimerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 256)
    val events: SharedFlow<TimerEvent> = _events.asSharedFlow()

    /** Lets session setup await collectors before [start] (events have no replay). */
    val eventSubscriptionCount: StateFlow<Int> get() = _events.subscriptionCount

    fun start() {
        if (runJob != null) return
        runJob = scope.launch { run() }
    }

    fun pause() { commands.trySend(Command.PAUSE) }
    fun resume() { commands.trySend(Command.RESUME) }
    fun skip() { commands.trySend(Command.SKIP) }
    fun tapDone() { commands.trySend(Command.TAP) }
    fun end() { commands.trySend(Command.END) }

    /** Cancels the engine's scope. Safe to call repeatedly. */
    fun dispose() { scope.cancel() }

    private fun emit(event: TimerEvent) { _events.tryEmit(event) }

    private suspend fun run() {
        for ((i, segment) in plan.withIndex()) {
            emit(TimerEvent.SegmentStarted(i))
            val (result, actual) = if (segment.mode == SegmentMode.TAP_TO_ADVANCE) {
                runTapSegment(i, segment)
            } else {
                runTimedSegment(i, segment)
            }
            when (result) {
                StepResult.ENDED -> {
                    emit(TimerEvent.SegmentEnded(i, Outcome.SKIPPED, actual))
                    finish(CompletionState.ENDED_EARLY)
                    return
                }
                StepResult.SKIPPED -> emit(TimerEvent.SegmentEnded(i, Outcome.SKIPPED, actual))
                StepResult.DONE -> {
                    emit(TimerEvent.SegmentEnded(i, Outcome.DONE, actual))
                    if (segment.isRepBased) emit(TimerEvent.RepEntryRequested(i, segment.targetReps))
                }
            }
        }
        finish(CompletionState.COMPLETED)
    }

    private fun finish(completion: CompletionState) {
        _state.value = _state.value.copy(phase = Phase.FINISHED, completion = completion, remaining = Duration.ZERO)
        emit(TimerEvent.Finished(completion))
    }

    private fun publish(
        phase: Phase,
        index: Int,
        segment: PlannedSegment,
        remaining: Duration?,
        elapsed: Duration,
    ) {
        _state.value = TimerState(
            phase = phase,
            segmentIndex = index,
            segment = segment,
            remaining = remaining,
            elapsedInSegment = elapsed,
            next = plan.getOrNull(index + 1),
            completion = null,
        )
    }

    private suspend fun runTimedSegment(index: Int, segment: PlannedSegment): Pair<StepResult, Duration> {
        val total = requireNotNull(segment.durationSeconds) { "Timed segment without duration" }.seconds
        var cuePending: Duration? = segment.cueNextAtSeconds?.let { it * 1.0 }?.seconds
        var consumed = Duration.ZERO
        var mark = timeSource.markNow()
        var paused = false

        while (true) {
            if (paused) {
                publish(Phase.PAUSED, index, segment, total - consumed, consumed)
                when (commands.receive()) {
                    Command.RESUME -> { mark = timeSource.markNow(); paused = false }
                    Command.SKIP -> return StepResult.SKIPPED to consumed
                    Command.END -> return StepResult.ENDED to consumed
                    else -> {} // PAUSE / TAP are no-ops here
                }
                continue
            }

            val elapsed = consumed + mark.elapsedNow()

            cuePending?.let { cueAt ->
                if (elapsed >= cueAt) {
                    emit(TimerEvent.GetReadyCue)
                    cuePending = null
                }
            }

            if (elapsed >= total) {
                if (segment.playCompletionCue) emit(TimerEvent.CompletionCue)
                return StepResult.DONE to total
            }

            publish(Phase.RUNNING, index, segment, total - elapsed, elapsed)

            // Sleep until the nearest of: cue moment, segment end, next UI tick.
            val toCue = cuePending?.minus(elapsed) ?: Duration.INFINITE
            val wait = minOf(toCue, total - elapsed, TICK).coerceAtLeast(Duration.ZERO)
            when (withTimeoutOrNull(wait) { commands.receive() }) {
                null -> {} // tick or deadline reached; loop re-derives from the mark
                Command.PAUSE -> { consumed += mark.elapsedNow(); paused = true }
                Command.SKIP -> return StepResult.SKIPPED to (consumed + mark.elapsedNow())
                Command.END -> return StepResult.ENDED to (consumed + mark.elapsedNow())
                else -> {} // RESUME / TAP are no-ops while running
            }
        }
    }

    private suspend fun runTapSegment(index: Int, segment: PlannedSegment): Pair<StepResult, Duration> {
        var consumed = Duration.ZERO
        var mark = timeSource.markNow()
        var paused = false

        while (true) {
            if (paused) {
                publish(Phase.PAUSED, index, segment, null, consumed)
                when (commands.receive()) {
                    Command.RESUME -> { mark = timeSource.markNow(); paused = false }
                    Command.SKIP -> return StepResult.SKIPPED to consumed
                    Command.END -> return StepResult.ENDED to consumed
                    else -> {}
                }
                continue
            }

            val elapsed = consumed + mark.elapsedNow()
            publish(Phase.AWAITING_TAP, index, segment, null, elapsed)

            when (withTimeoutOrNull(TICK) { commands.receive() }) {
                null -> {} // tick
                Command.TAP -> {
                    val actual = consumed + mark.elapsedNow()
                    if (segment.playCompletionCue) emit(TimerEvent.CompletionCue)
                    return StepResult.DONE to actual
                }
                Command.PAUSE -> { consumed += mark.elapsedNow(); paused = true }
                Command.SKIP -> return StepResult.SKIPPED to (consumed + mark.elapsedNow())
                Command.END -> return StepResult.ENDED to (consumed + mark.elapsedNow())
                else -> {}
            }
        }
    }

    private companion object {
        /** UI/state update granularity; also bounds cue wake-up jitter (≪ 1 s, SC-002). */
        val TICK = 100.milliseconds
    }
}
