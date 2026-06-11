package com.pip.workout.domain.timer

import com.pip.workout.domain.model.Bounds
import com.pip.workout.domain.model.MeasurementType
import com.pip.workout.domain.model.SegmentKind
import com.pip.workout.domain.model.SegmentMode
import com.pip.workout.domain.model.SegmentWithExercise

/** What a planned step is, from the runner's point of view. */
enum class PlannedKind { EXERCISE, BREAK, LEAD_IN }

/**
 * One executable step of a workout timeline (T013).
 *
 * [cueNextAtSeconds] encodes the get-ready cue placement rule for the NEXT work
 * segment (contract Guarantee 4, clarification Q4): the cue fires once at this
 * offset within THIS segment, computed so it lands at nextWorkStart − 5 s when
 * this segment is ≥ 5 s long, and at this segment's start otherwise.
 */
data class PlannedSegment(
    val index: Int,
    val kind: PlannedKind,
    val name: String,
    val mode: SegmentMode,
    val durationSeconds: Int?,
    val targetReps: Int?,
    val isRepBased: Boolean,
    val metValue: Double,
    val cueNextAtSeconds: Double?,
    val playCompletionCue: Boolean,
    /** Original position within the saved workout; null for inserted lead-ins. */
    val sourcePosition: Int?,
)

private const val LEAD_IN_SECONDS = Bounds.GET_READY_LEAD_SECONDS

/**
 * Build the executable timeline from a workout's segments.
 *
 * Inserts an implicit 5 s "Get ready" lead-in before a work segment at the very
 * start of the workout and after every tap-to-advance segment (contract
 * Guarantee 6), then computes get-ready cue offsets per the Q4 rule.
 */
fun buildTimeline(segments: List<SegmentWithExercise>): List<PlannedSegment> {
    require(segments.isNotEmpty()) { "Cannot build a timeline from an empty workout (FR-007)" }

    data class Step(
        val kind: PlannedKind,
        val name: String,
        val mode: SegmentMode,
        val durationSeconds: Int?,
        val targetReps: Int?,
        val isRepBased: Boolean,
        val metValue: Double,
        val sourcePosition: Int?,
    )

    val steps = mutableListOf<Step>()

    fun leadIn() = Step(
        kind = PlannedKind.LEAD_IN,
        name = "Get ready",
        mode = SegmentMode.TIMED,
        durationSeconds = LEAD_IN_SECONDS,
        targetReps = null,
        isRepBased = false,
        metValue = 0.0,
        sourcePosition = null,
    )

    segments.forEachIndexed { i, sw ->
        val seg = sw.segment
        val isExercise = seg.kind == SegmentKind.EXERCISE
        val isRepBased = isExercise &&
            (sw.exercise?.measurementType == MeasurementType.REPS || seg.targetReps != null)

        if (isExercise) {
            val previousNeedsLeadIn = if (i == 0) {
                true // workout opens with work: give the user a 5 s ramp
            } else {
                segments[i - 1].segment.mode == SegmentMode.TAP_TO_ADVANCE
            }
            if (previousNeedsLeadIn) steps += leadIn()
        }

        steps += Step(
            kind = if (isExercise) PlannedKind.EXERCISE else PlannedKind.BREAK,
            name = if (isExercise) (sw.exercise?.name ?: "Exercise") else "Rest",
            mode = if (isExercise) seg.mode else SegmentMode.TIMED,
            durationSeconds = if (seg.mode == SegmentMode.TAP_TO_ADVANCE && isExercise) null else seg.durationSeconds,
            targetReps = seg.targetReps,
            isRepBased = isRepBased,
            metValue = if (isExercise) (sw.exercise?.metValue ?: Bounds.DEFAULT_MET) else 0.0,
            sourcePosition = seg.position,
        )
    }

    return steps.mapIndexed { i, step ->
        val next = steps.getOrNull(i + 1)
        val cueAt: Double? = if (next?.kind == PlannedKind.EXERCISE) {
            when {
                step.mode == SegmentMode.TAP_TO_ADVANCE -> null // lead-in after tap carries the cue
                step.kind == PlannedKind.LEAD_IN -> 0.0
                step.durationSeconds != null && step.durationSeconds >= LEAD_IN_SECONDS ->
                    (step.durationSeconds - LEAD_IN_SECONDS).toDouble()
                else -> 0.0 // shorter than the lead time: fire once at this segment's start (Q4)
            }
        } else null

        PlannedSegment(
            index = i,
            kind = step.kind,
            name = step.name,
            mode = step.mode,
            durationSeconds = step.durationSeconds,
            targetReps = step.targetReps,
            isRepBased = step.isRepBased,
            metValue = step.metValue,
            cueNextAtSeconds = cueAt,
            playCompletionCue = step.kind == PlannedKind.EXERCISE,
            sourcePosition = step.sourcePosition,
        )
    }
}

/**
 * Quick-start timeline (US1, FR-001): work × repetitions with rest between,
 * persistence-free. Produces: lead-in, work, [rest, (cue), work] × (n−1).
 */
fun buildQuickStartTimeline(workSeconds: Int, repetitions: Int, restSeconds: Int): List<PlannedSegment> {
    require(repetitions >= 1)

    data class Raw(val kind: PlannedKind, val name: String, val durationSeconds: Int)

    val raw = mutableListOf(Raw(PlannedKind.LEAD_IN, "Get ready", LEAD_IN_SECONDS))
    repeat(repetitions) { rep ->
        if (rep > 0 && restSeconds > 0) raw += Raw(PlannedKind.BREAK, "Rest", restSeconds)
        raw += Raw(PlannedKind.EXERCISE, "Work", workSeconds)
    }

    return raw.mapIndexed { i, step ->
        val next = raw.getOrNull(i + 1)
        val cueAt: Double? = if (next?.kind == PlannedKind.EXERCISE) {
            when {
                step.kind == PlannedKind.LEAD_IN -> 0.0
                step.durationSeconds >= LEAD_IN_SECONDS -> (step.durationSeconds - LEAD_IN_SECONDS).toDouble()
                else -> 0.0
            }
        } else null
        PlannedSegment(
            index = i,
            kind = step.kind,
            name = step.name,
            mode = SegmentMode.TIMED,
            durationSeconds = step.durationSeconds,
            targetReps = null,
            isRepBased = false,
            metValue = if (step.kind == PlannedKind.EXERCISE) Bounds.DEFAULT_MET else 0.0,
            cueNextAtSeconds = cueAt,
            playCompletionCue = step.kind == PlannedKind.EXERCISE,
            sourcePosition = null,
        )
    }
}
