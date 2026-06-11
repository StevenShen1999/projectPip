package com.pip.workout.platform

import android.content.Intent
import com.pip.workout.AppContextHolder

actual class KeepAliveController actual constructor() {

    actual suspend fun prepare(silenceWav: ByteArray) {
        // No-op: the foreground service, not audio playback, keeps Android alive.
    }

    actual fun start(sessionName: String) {
        val context = AppContextHolder.context
        val intent = Intent(context, TimerService::class.java)
            .setAction(TimerService.ACTION_START)
            .putExtra(TimerService.EXTRA_SESSION_NAME, sessionName)
        context.startForegroundService(intent)
    }

    actual fun stop() {
        val context = AppContextHolder.context
        context.stopService(Intent(context, TimerService::class.java))
    }
}
