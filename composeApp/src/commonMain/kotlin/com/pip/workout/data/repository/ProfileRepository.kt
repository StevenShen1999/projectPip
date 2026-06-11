package com.pip.workout.data.repository

import com.pip.workout.data.db.ProfileDao
import com.pip.workout.data.db.toDomain
import com.pip.workout.data.db.toEntity
import com.pip.workout.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProfileRepository(private val dao: ProfileDao) {

    /** Null until the user has entered their weight (FR-014a gate). */
    fun observe(): Flow<UserProfile?> = dao.observe().map { it?.toDomain() }

    suspend fun save(profile: UserProfile) = dao.upsert(profile.toEntity())
}
