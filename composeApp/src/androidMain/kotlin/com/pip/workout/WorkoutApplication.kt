package com.pip.workout

import android.app.Application
import android.content.Context

object AppContextHolder {
    lateinit var context: Context
}

class WorkoutApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContextHolder.context = applicationContext
    }
}
