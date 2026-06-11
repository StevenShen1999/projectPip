package com.pip.workout.data.repository

import com.pip.workout.data.db.ExerciseDao
import com.pip.workout.data.db.toDomain
import com.pip.workout.data.db.toEntity
import com.pip.workout.domain.model.Exercise
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExerciseRepository(private val dao: ExerciseDao) {

    fun observeAll(): Flow<List<Exercise>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeById(id: Long): Flow<Exercise?> =
        dao.observeById(id).map { it?.toDomain() }

    suspend fun getById(id: Long): Exercise? = dao.getById(id)?.toDomain()

    suspend fun isNameTaken(name: String, excludeId: Long = 0): Boolean =
        dao.countByName(name.trim(), excludeId) > 0

    suspend fun create(exercise: Exercise): Long = dao.insert(exercise.toEntity())

    suspend fun update(exercise: Exercise) = dao.update(exercise.toEntity())

    /** Seeded rows and rows referenced by any workout segment are not deletable. */
    suspend fun deleteIfUnreferenced(exercise: Exercise): Boolean {
        if (exercise.isSeeded) return false
        if (dao.referenceCount(exercise.id) > 0) return false
        dao.delete(exercise.id)
        return true
    }
}
