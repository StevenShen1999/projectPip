package com.pip.workout.data.repository

import com.pip.workout.data.db.SessionDao
import com.pip.workout.data.db.toDomain
import com.pip.workout.data.db.toEntity
import com.pip.workout.domain.model.SegmentResult
import com.pip.workout.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SessionRepository(private val dao: SessionDao) {

    fun observeAll(): Flow<List<WorkoutSession>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeById(id: Long): Flow<WorkoutSession?> = dao.observeById(id).map { it?.toDomain() }

    fun observeResults(sessionId: Long): Flow<List<SegmentResult>> =
        dao.observeResults(sessionId).map { list -> list.map { it.toDomain() } }

    suspend fun save(session: WorkoutSession, results: List<SegmentResult>): Long =
        dao.insertSessionWithResults(session.toEntity(), results.map { it.toEntity() })

    suspend fun updateRecordedReps(resultId: Long, reps: Int?) = dao.updateRecordedReps(resultId, reps)

    suspend fun delete(sessionId: Long) = dao.deleteSession(sessionId)
}
