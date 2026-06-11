package com.pip.workout

import com.pip.workout.data.db.AppDatabase
import com.pip.workout.data.db.SeedData
import com.pip.workout.data.db.createDatabase
import com.pip.workout.data.repository.ExerciseRepository
import com.pip.workout.data.repository.ProfileRepository
import com.pip.workout.data.repository.SessionRepository
import com.pip.workout.data.repository.WorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manual constructor wiring — no DI framework per plan (Constitution IV).
 * One instance per process, created lazily from App().
 */
class AppContainer {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database: AppDatabase = createDatabase()

    val exerciseRepository = ExerciseRepository(database.exerciseDao())
    val workoutRepository = WorkoutRepository(database.workoutDao(), exerciseRepository)
    val sessionRepository = SessionRepository(database.sessionDao())
    val profileRepository = ProfileRepository(database.profileDao())

    init {
        appScope.launch { SeedData.populateIfEmpty(database.exerciseDao()) }
    }

    companion object {
        val instance: AppContainer by lazy { AppContainer() }
    }
}
