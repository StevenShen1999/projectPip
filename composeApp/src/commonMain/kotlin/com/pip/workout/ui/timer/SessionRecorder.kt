package com.pip.workout.ui.timer

import com.pip.workout.data.repository.ProfileRepository
import com.pip.workout.data.repository.SessionRepository
import com.pip.workout.domain.calories.CalorieEstimator
import com.pip.workout.domain.model.CompletionState
import com.pip.workout.domain.model.Outcome
import com.pip.workout.domain.model.SegmentKind
import com.pip.workout.domain.model.SegmentResult
import com.pip.workout.domain.model.WorkoutSession
import com.pip.workout.domain.timer.PlannedKind
import com.pip.workout.domain.timer.PlannedSegment
import com.pip.workout.domain.timer.TimerEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.Duration

/**
 * Accumulates engine events into a persistable session (T038, FR-017).
 * Sessions are persisted only on [TimerEvent.Finished] — a force-killed
 * in-progress workout is lost by design (spec edge case).
 */
class SessionRecorder(
    private val plan: List<PlannedSegment>,
    private val workoutId: Long?,
    private val workoutName: String,
    private val sessionRepository: SessionRepository,
    private val profileRepository: ProfileRepository,
    private val scope: CoroutineScope,
) {
    private data class RawResult(val timelineIndex: Int, val outcome: Outcome, val actual: Duration)

    private val rawResults = mutableListOf<RawResult>()
    private val repsByTimelineIndex = mutableMapOf<Int, Int?>()
    val startedAtEpochMs: Long = Clock.System.now().toEpochMilliseconds()

    private val _savedSessionId = MutableStateFlow<Long?>(null)
    val savedSessionId: StateFlow<Long?> = _savedSessionId.asStateFlow()

    fun attach(events: SharedFlow<TimerEvent>) {
        scope.launch {
            events.collect { event ->
                when (event) {
                    is TimerEvent.SegmentEnded ->
                        rawResults += RawResult(event.index, event.outcome, event.actual)
                    is TimerEvent.Finished -> save(event.completion)
                    else -> {}
                }
            }
        }
    }

    /** Inline rep entry (FR-016a). Null = explicitly skipped (FR-018). */
    fun recordReps(timelineIndex: Int, reps: Int?) {
        repsByTimelineIndex[timelineIndex] = reps
    }

    private suspend fun save(completion: CompletionState) {
        if (_savedSessionId.value != null) return
        val profile = profileRepository.observe().firstOrNull()

        // Lead-ins are runner machinery, not part of the user's workout record.
        val persisted = rawResults
            .filter { plan[it.timelineIndex].kind != PlannedKind.LEAD_IN }
            .mapIndexed { ordinal, raw ->
                val planned = plan[raw.timelineIndex]
                SegmentResult(
                    position = ordinal,
                    exerciseName = if (planned.kind == PlannedKind.EXERCISE) planned.name else null,
                    kind = if (planned.kind == PlannedKind.EXERCISE) SegmentKind.EXERCISE else SegmentKind.BREAK,
                    plannedSeconds = planned.durationSeconds,
                    actualSeconds = raw.actual.inWholeMilliseconds.div(1000.0).roundToInt(),
                    outcome = raw.outcome,
                    targetReps = planned.targetReps,
                    recordedReps = repsByTimelineIndex[raw.timelineIndex],
                )
            }

        val calories: Double? = profile?.let { p ->
            rawResults
                .filter { plan[it.timelineIndex].kind == PlannedKind.EXERCISE && it.outcome == Outcome.DONE }
                .sumOf { raw ->
                    CalorieEstimator.kcal(
                        met = plan[raw.timelineIndex].metValue,
                        profile = p,
                        seconds = raw.actual.inWholeMilliseconds / 1000.0,
                    )
                }
        }

        val sessionId = sessionRepository.save(
            session = WorkoutSession(
                workoutId = workoutId,
                workoutName = workoutName,
                startedAtEpochMs = startedAtEpochMs,
                endedAtEpochMs = Clock.System.now().toEpochMilliseconds(),
                completionState = completion,
                estimatedCalories = calories,
            ),
            results = persisted,
        )
        _savedSessionId.value = sessionId
    }
}
