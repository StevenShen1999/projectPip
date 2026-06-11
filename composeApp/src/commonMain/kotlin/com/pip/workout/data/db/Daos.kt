package com.pip.workout.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeById(id: Long): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM exercises WHERE name = :name COLLATE NOCASE AND id != :excludeId")
    suspend fun countByName(name: String, excludeId: Long): Int

    @Query("SELECT COUNT(*) FROM segments WHERE exerciseId = :exerciseId")
    suspend fun referenceCount(exerciseId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(exercise: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observeById(id: Long): Flow<WorkoutEntity?>

    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun getById(id: Long): WorkoutEntity?

    @Query("SELECT * FROM segments WHERE workoutId = :workoutId ORDER BY position")
    fun observeSegments(workoutId: Long): Flow<List<SegmentEntity>>

    @Query("SELECT * FROM segments WHERE workoutId = :workoutId ORDER BY position")
    suspend fun getSegments(workoutId: Long): List<SegmentEntity>

    @Query("SELECT COUNT(*) FROM segments WHERE workoutId = :workoutId")
    fun observeSegmentCount(workoutId: Long): Flow<Int>

    @Insert
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Update
    suspend fun updateWorkout(workout: WorkoutEntity)

    @Query("UPDATE workouts SET name = :name, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, name: String, updatedAt: Long)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    @Insert
    suspend fun insertSegments(segments: List<SegmentEntity>)

    @Query("DELETE FROM segments WHERE workoutId = :workoutId")
    suspend fun deleteSegments(workoutId: Long)

    /**
     * Replace a workout's segment list in one transaction — used for every editor
     * save and for drag-and-drop reorder (position rewrite, data-model.md).
     */
    @Transaction
    suspend fun replaceSegments(workoutId: Long, segments: List<SegmentEntity>, updatedAt: Long) {
        deleteSegments(workoutId)
        insertSegments(segments.mapIndexed { index, s ->
            s.copy(id = 0, workoutId = workoutId, position = index)
        })
        touch(workoutId, updatedAt)
    }

    @Query("UPDATE workouts SET updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun touch(id: Long, updatedAt: Long)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY startedAtEpochMs DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE id = :id")
    fun observeById(id: Long): Flow<SessionEntity?>

    @Query("SELECT * FROM segment_results WHERE sessionId = :sessionId ORDER BY position")
    fun observeResults(sessionId: Long): Flow<List<SegmentResultEntity>>

    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Insert
    suspend fun insertResults(results: List<SegmentResultEntity>)

    @Transaction
    suspend fun insertSessionWithResults(session: SessionEntity, results: List<SegmentResultEntity>): Long {
        val sessionId = insertSession(session)
        insertResults(results.map { it.copy(id = 0, sessionId = sessionId) })
        return sessionId
    }

    @Query("UPDATE segment_results SET recordedReps = :reps WHERE id = :resultId")
    suspend fun updateRecordedReps(resultId: Long, reps: Int?)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observe(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)
}
