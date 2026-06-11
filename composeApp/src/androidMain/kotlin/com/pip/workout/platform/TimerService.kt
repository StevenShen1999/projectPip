package com.pip.workout.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.pip.workout.MainActivity
import com.pip.workout.R
import com.pip.workout.domain.timer.Phase
import com.pip.workout.ui.timer.ActiveSessionHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Media-playback foreground service hosting the running session (T017, research
 * R2): keeps the process alive with the screen locked, shows the live segment +
 * remaining time, and offers pause/resume/skip actions (FR-006).
 */
class TimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var wakeLock: PowerManager.WakeLock? = null
    private var sessionName: String = "Workout"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val session = ActiveSessionHolder.current
        when (intent?.action) {
            ACTION_PAUSE -> session?.engine?.pause()
            ACTION_RESUME -> session?.engine?.resume()
            ACTION_SKIP -> session?.engine?.skip()
            ACTION_START, null -> {
                sessionName = intent?.getStringExtra(EXTRA_SESSION_NAME) ?: sessionName
                startForegroundWithType(buildNotification("Starting…", paused = false))
                acquireWakeLock()
                observeEngine()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithType(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun observeEngine() {
        val session = ActiveSessionHolder.current ?: run { stopSelf(); return }
        scope.launch {
            session.engine.state
                .map { state ->
                    val remaining = state.remaining?.inWholeSeconds
                    Triple(state.phase, state.segment.name, remaining)
                }
                .distinctUntilChanged()
                .collect { (phase, segmentName, remainingSeconds) ->
                    if (phase == Phase.FINISHED) {
                        stopSelf()
                        return@collect
                    }
                    val text = when (phase) {
                        Phase.PAUSED -> "Paused — $segmentName"
                        Phase.AWAITING_TAP -> "$segmentName — tap Done in the app to continue"
                        else -> remainingSeconds?.let { "$segmentName — ${format(it)}" } ?: segmentName
                    }
                    notify(buildNotification(text, paused = phase == Phase.PAUSED))
                }
        }
    }

    private fun format(totalSeconds: Long): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return if (m > 0) "$m:${s.toString().padStart(2, '0')}" else "${s}s"
    }

    private fun buildNotification(text: String, paused: Boolean): Notification {
        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun action(label: String, action: String, requestCode: Int) = Notification.Action.Builder(
            null, label,
            PendingIntent.getService(
                this, requestCode,
                Intent(this, TimerService::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        ).build()

        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(sessionName)
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(
                if (paused) action("Resume", ACTION_RESUME, 1) else action("Pause", ACTION_PAUSE, 2)
            )
            .addAction(action("Skip", ACTION_SKIP, 3))
            .build()
    }

    private fun notify(notification: Notification) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIFICATION_ID, notification)
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Workout timer", NotificationManager.IMPORTANCE_LOW,
        ).apply { description = "Live interval timer progress" }
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)
    }

    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pip:timer").apply {
                setReferenceCounted(false)
                acquire(4 * 60 * 60 * 1000L) // 4 h safety cap
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock?.release()
        wakeLock = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.pip.workout.action.START"
        const val ACTION_PAUSE = "com.pip.workout.action.PAUSE"
        const val ACTION_RESUME = "com.pip.workout.action.RESUME"
        const val ACTION_SKIP = "com.pip.workout.action.SKIP"
        const val EXTRA_SESSION_NAME = "session_name"
        const val CHANNEL_ID = "workout_timer"
        const val NOTIFICATION_ID = 1001
    }
}
