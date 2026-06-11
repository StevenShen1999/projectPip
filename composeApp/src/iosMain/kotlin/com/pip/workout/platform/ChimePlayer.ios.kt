@file:OptIn(ExperimentalForeignApi::class)

package com.pip.workout.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.create

@OptIn(ExperimentalForeignApi::class)
internal fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
}

actual class ChimePlayer actual constructor() {

    private var getReadyPlayer: AVAudioPlayer? = null
    private var completePlayer: AVAudioPlayer? = null

    actual suspend fun prepare(getReadyWav: ByteArray, completeWav: ByteArray) {
        getReadyPlayer = AVAudioPlayer(data = getReadyWav.toNSData(), error = null)?.apply { prepareToPlay() }
        completePlayer = AVAudioPlayer(data = completeWav.toNSData(), error = null)?.apply { prepareToPlay() }
    }

    actual fun playGetReady() {
        getReadyPlayer?.run { setCurrentTime(0.0); play() }
    }

    actual fun playComplete() {
        completePlayer?.run { setCurrentTime(0.0); play() }
    }

    actual fun release() {
        getReadyPlayer?.stop()
        completePlayer?.stop()
        getReadyPlayer = null
        completePlayer = null
    }
}
