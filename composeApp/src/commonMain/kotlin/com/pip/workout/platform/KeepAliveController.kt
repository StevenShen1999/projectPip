package com.pip.workout.platform

/**
 * Keeps the timer process alive and audible while the screen is locked or the
 * app is backgrounded (T017/T018, FR-006, research R2/R3).
 *
 * Android: media-playback foreground service with an ongoing notification.
 * iOS: background-audio AVAudioSession looping a near-silent track between
 * chimes, plus local-notification fallback cues.
 */
expect class KeepAliveController() {
    /** [silenceWav] is the near-silent keep-alive loop; unused on Android. */
    suspend fun prepare(silenceWav: ByteArray)
    fun start(sessionName: String)
    fun stop()
}
