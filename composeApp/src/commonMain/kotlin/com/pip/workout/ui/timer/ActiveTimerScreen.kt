package com.pip.workout.ui.timer

import com.pip.workout.ui.adaptive.PipButton
import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipSecondaryButton
import com.pip.workout.ui.adaptive.PipTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pip.workout.domain.timer.Phase
import com.pip.workout.domain.timer.PlannedKind
import com.pip.workout.ui.formatClock
import com.pip.workout.ui.formatRemaining
import kotlin.time.Duration.Companion.seconds

/**
 * The live workout screen (T020, FR-002/FR-005): current segment, countdown,
 * next-up, pause/resume/skip/end, tap-to-advance Done hold (T036), and the
 * inline rep-entry card (T037). Editing is unreachable from here (spec edge
 * case): the only exits are workout end or back-out, never the editor.
 */
@Composable
fun ActiveTimerScreen(
    onFinished: (sessionId: Long?) -> Unit,
    onNoActiveSession: () -> Unit,
) {
    val session = ActiveSessionHolder.current
    if (session == null) {
        LaunchedEffect(Unit) { onNoActiveSession() }
        return
    }

    val scope = rememberCoroutineScope()
    val viewModel = remember(session) { ActiveTimerViewModel(session, scope) }
    val state by viewModel.state.collectAsState()
    val repPrompt by viewModel.repPrompt.collectAsState()
    val savedSessionId by viewModel.savedSessionId.collectAsState()

    // Workout over: hand off to the post-workout summary once the recorder has
    // persisted the session (T039 supersedes the in-place complete content).
    LaunchedEffect(state.phase, savedSessionId) {
        if (state.phase == Phase.FINISHED && savedSessionId != null) {
            onFinished(savedSessionId)
        }
    }

    PipScaffold { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (state.phase == Phase.FINISHED) {
                WorkoutCompleteContent(modifier = Modifier.align(Alignment.Center))
                return@PipScaffold
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val segment = state.segment
                val kindLabel = when {
                    state.phase == Phase.PAUSED -> "PAUSED"
                    segment.kind == PlannedKind.LEAD_IN -> "GET READY"
                    segment.kind == PlannedKind.BREAK -> "REST"
                    else -> "WORK"
                }
                Text(
                    kindLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    segment.name,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(24.dp))

                if (state.phase == Phase.AWAITING_TAP) {
                    Text(
                        formatClock(state.elapsedInSegment.inWholeSeconds),
                        style = MaterialTheme.typography.displayLarge,
                    )
                    segment.targetReps?.let {
                        Text("Target: $it reps", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(16.dp))
                    PipButton(
                        onClick = viewModel::tapDone,
                        modifier = Modifier.fillMaxWidth().height(72.dp),
                    ) {
                        Text("Done ✓", style = MaterialTheme.typography.titleLarge)
                    }
                } else {
                    val remaining = state.remaining ?: 0.seconds
                    Text(
                        formatRemaining(remaining),
                        style = MaterialTheme.typography.displayLarge,
                    )
                    val total = segment.durationSeconds?.takeIf { it > 0 }
                    if (total != null) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = {
                                (1f - (remaining.inWholeMilliseconds / (total * 1000f))).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                state.next?.let { next ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(
                            "Next: ${next.name}" +
                                (next.durationSeconds?.let { " · ${formatClock(it.toLong())}" } ?: " · until done"),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                repPrompt?.let { prompt ->
                    RepEntryCard(
                        prompt = prompt,
                        onConfirm = viewModel::confirmReps,
                        onDismiss = viewModel::dismissRepPrompt,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.phase == Phase.PAUSED) {
                        PipButton(onClick = viewModel::resume, modifier = Modifier.weight(1f)) { Text("Resume") }
                    } else {
                        PipSecondaryButton(onClick = viewModel::pause, modifier = Modifier.weight(1f)) { Text("Pause") }
                    }
                    PipSecondaryButton(onClick = viewModel::skip, modifier = Modifier.weight(1f)) { Text("Skip") }
                }
                PipTextButton(
                    onClick = viewModel::end,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("End workout", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
