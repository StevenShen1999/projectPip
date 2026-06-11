package com.pip.workout.ui.timer

import com.pip.workout.domain.timer.TimerEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Inline rep-entry prompt raised by the engine (FR-016a). */
data class RepPrompt(val timelineIndex: Int, val targetReps: Int?)

/**
 * Thin UI adapter over the process-scoped [ActiveSession] (T020). The session
 * itself lives in [ActiveSessionHolder], so this holder can be recreated with
 * the screen at any time without disturbing the running workout.
 */
class ActiveTimerViewModel(
    val session: ActiveSession,
    scope: CoroutineScope,
) {
    private val _repPrompt = MutableStateFlow<RepPrompt?>(null)
    val repPrompt: StateFlow<RepPrompt?> = _repPrompt.asStateFlow()

    val state = session.engine.state
    val savedSessionId = session.recorder.savedSessionId

    init {
        scope.launch {
            session.engine.events.collect { event ->
                if (event is TimerEvent.RepEntryRequested) {
                    _repPrompt.value = RepPrompt(event.index, event.targetReps)
                }
            }
        }
    }

    fun pause() = session.engine.pause()
    fun resume() = session.engine.resume()
    fun skip() = session.engine.skip()
    fun tapDone() = session.engine.tapDone()
    fun end() = session.engine.end()

    fun confirmReps(reps: Int?) {
        _repPrompt.value?.let { prompt ->
            session.recorder.recordReps(prompt.timelineIndex, reps)
        }
        _repPrompt.value = null
    }

    fun dismissRepPrompt() {
        _repPrompt.value = null
    }
}
