package com.pip.workout.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pip.workout.domain.model.CompletionState
import com.pip.workout.domain.model.Exercise
import com.pip.workout.domain.model.MeasurementType
import com.pip.workout.domain.model.Outcome
import com.pip.workout.domain.model.Segment
import com.pip.workout.domain.model.SegmentKind
import com.pip.workout.domain.model.SegmentMode
import com.pip.workout.domain.model.SegmentResult
import com.pip.workout.domain.model.Sex
import com.pip.workout.domain.model.UserProfile
import com.pip.workout.domain.model.Workout
import com.pip.workout.domain.model.WorkoutSession

@Entity(tableName = "exercises", indices = [Index(value = ["name"], unique = true)])
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val youtubeVideoId: String?,
    val measurementType: String,
    val metValue: Double,
    val isSeeded: Boolean,
)

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "segments",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["workoutId", "position"], unique = true),
        Index(value = ["exerciseId"]),
    ],
)
data class SegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val position: Int,
    val kind: String,
    val exerciseId: Long?,
    val mode: String,
    val durationSeconds: Int?,
    val targetReps: Int?,
)

@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["startedAtEpochMs"]), Index(value = ["workoutId"])],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long?,
    val workoutName: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val completionState: String,
    val estimatedCalories: Double?,
)

@Entity(
    tableName = "segment_results",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"])],
)
data class SegmentResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val position: Int,
    val exerciseName: String?,
    val kind: String,
    val plannedSeconds: Int?,
    val actualSeconds: Int,
    val outcome: String,
    val targetReps: Int?,
    val recordedReps: Int?,
)

/** Singleton row, fixed id = 1 (data-model.md UserProfile). */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Long = 1,
    val weightKg: Double,
    val ageYears: Int?,
    val sex: String?,
)

// Entity <-> domain mapping

fun ExerciseEntity.toDomain() = Exercise(
    id = id,
    name = name,
    description = description,
    youtubeVideoId = youtubeVideoId,
    measurementType = MeasurementType.valueOf(measurementType),
    metValue = metValue,
    isSeeded = isSeeded,
)

fun Exercise.toEntity() = ExerciseEntity(
    id = id,
    name = name,
    description = description,
    youtubeVideoId = youtubeVideoId,
    measurementType = measurementType.name,
    metValue = metValue,
    isSeeded = isSeeded,
)

fun WorkoutEntity.toDomain() = Workout(id, name, createdAtEpochMs, updatedAtEpochMs)

fun Workout.toEntity() = WorkoutEntity(id, name, createdAtEpochMs, updatedAtEpochMs)

fun SegmentEntity.toDomain() = Segment(
    id = id,
    workoutId = workoutId,
    position = position,
    kind = SegmentKind.valueOf(kind),
    exerciseId = exerciseId,
    mode = SegmentMode.valueOf(mode),
    durationSeconds = durationSeconds,
    targetReps = targetReps,
)

fun Segment.toEntity() = SegmentEntity(
    id = id,
    workoutId = workoutId,
    position = position,
    kind = kind.name,
    exerciseId = exerciseId,
    mode = mode.name,
    durationSeconds = durationSeconds,
    targetReps = targetReps,
)

fun SessionEntity.toDomain() = WorkoutSession(
    id = id,
    workoutId = workoutId,
    workoutName = workoutName,
    startedAtEpochMs = startedAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    completionState = CompletionState.valueOf(completionState),
    estimatedCalories = estimatedCalories,
)

fun WorkoutSession.toEntity() = SessionEntity(
    id = id,
    workoutId = workoutId,
    workoutName = workoutName,
    startedAtEpochMs = startedAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    completionState = completionState.name,
    estimatedCalories = estimatedCalories,
)

fun SegmentResultEntity.toDomain() = SegmentResult(
    id = id,
    sessionId = sessionId,
    position = position,
    exerciseName = exerciseName,
    kind = SegmentKind.valueOf(kind),
    plannedSeconds = plannedSeconds,
    actualSeconds = actualSeconds,
    outcome = Outcome.valueOf(outcome),
    targetReps = targetReps,
    recordedReps = recordedReps,
)

fun SegmentResult.toEntity() = SegmentResultEntity(
    id = id,
    sessionId = sessionId,
    position = position,
    exerciseName = exerciseName,
    kind = kind.name,
    plannedSeconds = plannedSeconds,
    actualSeconds = actualSeconds,
    outcome = outcome.name,
    targetReps = targetReps,
    recordedReps = recordedReps,
)

fun UserProfileEntity.toDomain() = UserProfile(
    weightKg = weightKg,
    ageYears = ageYears,
    sex = sex?.let { Sex.valueOf(it) },
)

fun UserProfile.toEntity() = UserProfileEntity(
    id = 1,
    weightKg = weightKg,
    ageYears = ageYears,
    sex = sex?.name,
)
