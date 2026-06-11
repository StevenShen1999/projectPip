package com.pip.workout.platform

/**
 * Low-latency playback of the two workout cues (T015/T016, research R9).
 * Sounds are preloaded in [prepare] so first-play latency stays out of the
 * ±1 s cue budget (SC-002).
 */
expect class ChimePlayer() {
    suspend fun prepare(getReadyWav: ByteArray, completeWav: ByteArray)
    fun playGetReady()
    fun playComplete()
    fun release()
}
