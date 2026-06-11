package com.pip.workout.ui.timer

import com.pip.workout.AppContainer
import com.pip.workout.domain.timer.PlannedSegment
import com.pip.workout.domain.timer.TimerEngine
import com.pip.workout.domain.timer.TimerEvent
import com.pip.workout.platform.ChimePlayer
import com.pip.workout.platform.KeepAliveController
import com.pip.workout.resources.Res
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * One live workout run: engine + chimes + keep-alive + recorder, owned outside
 * any screen so the session survives UI recreation and is reachable from the
 * Android foreground service and the iOS session controller alike (T020/T017).
 */
class ActiveSession(
    val plan: List<PlannedSegment>,
    val workoutId: Long?,
    val workoutName: String,
    container: AppContainer,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val engine = TimerEngine(plan)
    val recorder = SessionRecorder(
        plan = plan,
        workoutId = workoutId,
        workoutName = workoutName,
        sessionRepository = container.sessionRepository,
        profileRepository = container.profileRepository,
        scope = scope,
    )

    private val chimes = ChimePlayer()
    private val keepAlive = KeepAliveController()

    @OptIn(ExperimentalResourceApi::class)
    suspend fun begin() {
        chimes.prepare(
            getReadyWav = Res.readBytes("files/chime_get_ready.wav"),
            completeWav = Res.readBytes("files/chime_complete.wav"),
        )
        keepAlive.prepare(Res.readBytes("files/keep_alive_silence.wav"))

        recorder.attach(engine.events)
        scope.launch {
            engine.events.collect { event ->
                when (event) {
                    TimerEvent.GetReadyCue -> chimes.playGetReady()
                    TimerEvent.CompletionCue -> chimes.playComplete()
                    is TimerEvent.Finished -> keepAlive.stop()
                    else -> {}
                }
            }
        }
        // Both collectors (recorder + cues) must be subscribed before the first
        // event is emitted, or it would be dropped (SharedFlow has no replay).
        engine.eventSubscriptionCount.first { it >= 2 }

        keepAlive.start(workoutName)
        engine.start()
    }

    fun cleanup() {
        keepAlive.stop()
        chimes.release()
        engine.dispose()
        scope.cancel()
    }
}

object ActiveSessionHolder {
    var current: ActiveSession? = null
        private set

    suspend fun begin(
        plan: List<PlannedSegment>,
        workoutId: Long?,
        workoutName: String,
        container: AppContainer,
    ): ActiveSession {
        current?.cleanup()
        val session = ActiveSession(plan, workoutId, workoutName, container)
        current = session
        session.begin()
        return session
    }

    fun clear() {
        current?.cleanup()
        current = null
    }
}
