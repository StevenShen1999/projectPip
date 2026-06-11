package com.pip.workout.data.repository

import com.pip.workout.data.db.WorkoutDao
import com.pip.workout.data.db.toDomain
import com.pip.workout.data.db.toEntity
import com.pip.workout.domain.model.Segment
import com.pip.workout.domain.model.SegmentWithExercise
import com.pip.workout.domain.model.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class WorkoutRepository(
    private val dao: WorkoutDao,
    private val exerciseRepository: ExerciseRepository,
) {

    fun observeAll(): Flow<List<Workout>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeById(id: Long): Flow<Workout?> = dao.observeById(id).map { it?.toDomain() }

    fun observeSegmentCount(workoutId: Long): Flow<Int> = dao.observeSegmentCount(workoutId)

    fun observeSegmentsWithExercises(workoutId: Long): Flow<List<SegmentWithExercise>> =
        combine(dao.observeSegments(workoutId), exerciseRepository.observeAll()) { segments, exercises ->
            val byId = exercises.associateBy { it.id }
            segments.map { entity ->
                val segment = entity.toDomain()
                SegmentWithExercise(segment, segment.exerciseId?.let { byId[it] })
            }
        }

    suspend fun getSegmentsWithExercises(workoutId: Long): List<SegmentWithExercise> =
        dao.getSegments(workoutId).map { entity ->
            val segment = entity.toDomain()
            SegmentWithExercise(segment, segment.exerciseId?.let { exerciseRepository.getById(it) })
        }

    suspend fun getById(id: Long): Workout? = dao.getById(id)?.toDomain()

    suspend fun create(name: String): Long {
        val now = Clock.System.now().toEpochMilliseconds()
        return dao.insertWorkout(
            Workout(name = name.trim(), createdAtEpochMs = now, updatedAtEpochMs = now).toEntity()
        )
    }

    suspend fun rename(id: Long, name: String) =
        dao.rename(id, name.trim(), Clock.System.now().toEpochMilliseconds())

    suspend fun delete(id: Long) = dao.deleteWorkout(id)

    /** Transactional full replace — used on editor save and drag-and-drop reorder (T026). */
    suspend fun saveSegments(workoutId: Long, segments: List<Segment>) =
        dao.replaceSegments(
            workoutId = workoutId,
            segments = segments.map { it.toEntity() },
            updatedAt = Clock.System.now().toEpochMilliseconds(),
        )
}
