@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.pip.workout.platform

import com.pip.workout.domain.timer.Phase
import com.pip.workout.ui.timer.ActiveSessionHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionMixWithOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

/**
 * iOS keep-alive (T018, research R3): a background-audio AVAudioSession looping
 * a near-silent track between chimes prevents process suspension while the
 * screen is locked; local notifications are scheduled as a fallback cue layer
 * (and as the awaiting-input signal for tap-to-advance segments, spec edge case).
 */
actual class KeepAliveController actual constructor() {

    private var silencePlayer: AVAudioPlayer? = null
    private var scope: CoroutineScope? = null
    private val center = UNUserNotificationCenter.currentNotificationCenter()

    actual suspend fun prepare(silenceWav: ByteArray) {
        silencePlayer = AVAudioPlayer(data = silenceWav.toNSData(), error = null)?.apply {
            numberOfLoops = -1
            volume = 0.05f
            prepareToPlay()
        }
    }

    actual fun start(sessionName: String) {
        center.requestAuthorizationWithOptions(
            UNAuthorizationOptionSound or UNAuthorizationOptionAlert
        ) { _, _ -> }

        val audioSession = AVAudioSession.sharedInstance()
        audioSession.setCategory(
            category = AVAudioSessionCategoryPlayback,
            withOptions = AVAudioSessionCategoryOptionMixWithOthers,
            error = null,
        )
        audioSession.setActive(true, error = null)
        silencePlayer?.play()

        observeEngineForFallbackCues(sessionName)
    }

    /**
     * Fallback layer: if the audio session is interrupted (call, Siri) the
     * process may suspend — pre-scheduled notifications still cue the user.
     * Rescheduled on every segment change; cancelled on pause/stop.
     */
    private fun observeEngineForFallbackCues(sessionName: String) {
        val session = ActiveSessionHolder.current ?: return
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = newScope
        newScope.launch {
            session.engine.state
                .map { Triple(it.segmentIndex, it.phase, it.segment.name) }
                .distinctUntilChanged()
                .collect { (_, phase, segmentName) ->
                    cancelPending()
                    when (phase) {
                        Phase.RUNNING -> {
                            val remaining = session.engine.state.value.remaining
                            if (remaining != null && remaining.inWholeSeconds >= 1) {
                                scheduleNotification(
                                    id = "segment_complete",
                                    title = sessionName,
                                    body = "$segmentName complete",
                                    inSeconds = remaining.inWholeMilliseconds / 1000.0,
                                )
                            }
                        }
                        Phase.AWAITING_TAP -> scheduleNotification(
                            id = "awaiting_tap",
                            title = sessionName,
                            body = "$segmentName — tap Done in the app to continue",
                            inSeconds = 1.0,
                        )
                        else -> {}
                    }
                }
        }
    }

    private fun scheduleNotification(id: String, title: String, body: String, inSeconds: Double) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(body)
            setSound(UNNotificationSound.defaultSound)
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            timeInterval = inSeconds.coerceAtLeast(0.5),
            repeats = false,
        )
        center.addNotificationRequest(
            UNNotificationRequest.requestWithIdentifier(id, content, trigger),
            withCompletionHandler = null,
        )
    }

    private fun cancelPending() {
        center.removeAllPendingNotificationRequests()
    }

    actual fun stop() {
        scope?.cancel()
        scope = null
        cancelPending()
        silencePlayer?.stop()
        AVAudioSession.sharedInstance().setActive(false, error = null)
    }
}
