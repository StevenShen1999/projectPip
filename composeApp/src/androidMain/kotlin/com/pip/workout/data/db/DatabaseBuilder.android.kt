package com.pip.workout.data.db

import androidx.room.Room
import androidx.room.RoomDatabase
import com.pip.workout.AppContextHolder

actual fun databaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val context = AppContextHolder.context
    return Room.databaseBuilder<AppDatabase>(
        context = context,
        name = context.getDatabasePath("pip_workout.db").absolutePath,
    )
}
