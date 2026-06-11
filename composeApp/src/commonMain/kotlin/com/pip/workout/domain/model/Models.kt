package com.pip.workout.domain.model

/** Validation bounds per spec FR-007 and data-model.md. */
object Bounds {
    const val MIN_SEGMENT_SECONDS = 5
    const val MAX_SEGMENT_SECONDS = 3600
    const val MIN_REPS = 1
    const val MAX_REPS = 500
    const val MIN_INTERVAL_REPETITIONS = 1
    const val MAX_INTERVAL_REPETITIONS = 99
    const val MIN_WEIGHT_KG = 20.0
    const val MAX_WEIGHT_KG = 300.0
    const val MIN_AGE = 10
    const val MAX_AGE = 120
    const val MIN_MET = 0.5
    const val MAX_MET = 20.0
    const val MAX_NAME_LENGTH = 60
    const val MAX_DESCRIPTION_LENGTH = 2000
    const val DEFAULT_MET = 4.0

    /** Get-ready cue lead time, fixed per spec. */
    const val GET_READY_LEAD_SECONDS = 5
}

enum class MeasurementType { TIME, REPS }

enum class SegmentKind { EXERCISE, BREAK }

enum class SegmentMode { TIMED, TAP_TO_ADVANCE }

enum class Outcome { DONE, SKIPPED }

enum class CompletionState { COMPLETED, ENDED_EARLY }

enum class Sex { MALE, FEMALE }

data class Exercise(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val youtubeVideoId: String? = null,
    val measurementType: MeasurementType,
    val metValue: Double = Bounds.DEFAULT_MET,
    val isSeeded: Boolean = false,
)

data class Workout(
    val id: Long = 0,
    val name: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

data class Segment(
    val id: Long = 0,
    val workoutId: Long,
    val position: Int,
    val kind: SegmentKind,
    val exerciseId: Long? = null,
    val mode: SegmentMode = SegmentMode.TIMED,
    val durationSeconds: Int? = null,
    val targetReps: Int? = null,
)

data class WorkoutSession(
    val id: Long = 0,
    val workoutId: Long? = null,
    val workoutName: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val completionState: CompletionState,
    val estimatedCalories: Double? = null,
)

data class SegmentResult(
    val id: Long = 0,
    val sessionId: Long = 0,
    val position: Int,
    val exerciseName: String? = null,
    val kind: SegmentKind,
    val plannedSeconds: Int? = null,
    val actualSeconds: Int,
    val outcome: Outcome,
    val targetReps: Int? = null,
    /** Null = user skipped entry (FR-018). */
    val recordedReps: Int? = null,
)

data class UserProfile(
    val weightKg: Double,
    val ageYears: Int? = null,
    val sex: Sex? = null,
)

/** A segment joined with its exercise, as used by the editor and timer. */
data class SegmentWithExercise(
    val segment: Segment,
    val exercise: Exercise?,
)
