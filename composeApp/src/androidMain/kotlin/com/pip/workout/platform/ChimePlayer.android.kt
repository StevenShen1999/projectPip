package com.pip.workout.platform

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import com.pip.workout.AppContextHolder
import java.io.File

actual class ChimePlayer actual constructor() {

    private var soundPool: SoundPool? = null
    private var getReadyId = 0
    private var completeId = 0
    private val handler = Handler(Looper.getMainLooper())

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val audioManager: AudioManager
        get() = AppContextHolder.context.getSystemService(AudioManager::class.java)

    private val focusRequest: AudioFocusRequest =
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(audioAttributes)
            .build()

    actual suspend fun prepare(getReadyWav: ByteArray, completeWav: ByteArray) {
        val pool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(audioAttributes)
            .build()
        soundPool = pool
        getReadyId = pool.load(cacheFile("chime_get_ready.wav", getReadyWav).path, 1)
        completeId = pool.load(cacheFile("chime_complete.wav", completeWav).path, 1)
    }

    private fun cacheFile(name: String, bytes: ByteArray): File =
        File(AppContextHolder.context.cacheDir, name).apply { writeBytes(bytes) }

    actual fun playGetReady() = play(getReadyId)

    actual fun playComplete() = play(completeId)

    private fun play(soundId: Int) {
        val pool = soundPool ?: return
        // Briefly duck other audio (music) around the cue, then give focus back.
        audioManager.requestAudioFocus(focusRequest)
        pool.play(soundId, 1f, 1f, 1, 0, 1f)
        handler.postDelayed({ audioManager.abandonAudioFocusRequest(focusRequest) }, 1500)
    }

    actual fun release() {
        handler.removeCallbacksAndMessages(null)
        audioManager.abandonAudioFocusRequest(focusRequest)
        soundPool?.release()
        soundPool = null
    }
}
