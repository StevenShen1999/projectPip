package com.pip.workout.ui.summary

import com.pip.workout.ui.adaptive.PipButton
import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipSecondaryButton
import com.pip.workout.ui.adaptive.PipTopBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pip.workout.AppContainer
import com.pip.workout.domain.model.CompletionState
import com.pip.workout.domain.model.Outcome
import com.pip.workout.domain.model.SegmentKind
import com.pip.workout.domain.model.SegmentResult
import com.pip.workout.ui.formatDateTime
import com.pip.workout.ui.formatSeconds
import com.pip.workout.ui.profile.CalorieGate
import com.pip.workout.ui.workoutlist.NameDialog
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Post-workout summary (T039, FR-016b/FR-018): the finish destination after a
 * session — per-segment outcomes with editable rep entries (blanks allowed and
 * marked) and the profile-gated calorie total.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    container: AppContainer,
    sessionId: Long,
    onOpenProfile: () -> Unit,
    onDone: () -> Unit,
) {
    val session by container.sessionRepository.observeById(sessionId).collectAsState(null)
    val results by container.sessionRepository.observeResults(sessionId).collectAsState(emptyList())
    val profile by container.profileRepository.observe().collectAsState(null)

    PipScaffold(
        topBar = { PipTopBar(title = { Text("Workout summary") }) },
        bottomBar = {
            PipButton(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) { Text("Done") }
        },
    ) { padding ->
        val current = session ?: return@PipScaffold
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(current.workoutName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        formatDateTime(current.startedAtEpochMs) +
                            if (current.completionState == CompletionState.ENDED_EARLY) " · ended early" else "",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    CalorieGate(
                        profile = profile,
                        kcal = current.estimatedCalories,
                        onOpenProfile = onOpenProfile,
                    )
                }
            }
            items(results, key = { it.id }) { result ->
                SegmentResultRow(result = result, container = container)
            }
        }
    }
}

/** Rep corrections persist immediately via the repository (FR-016b). */
@Composable
fun SegmentResultRow(
    result: SegmentResult,
    container: AppContainer,
) {
    val scope = rememberCoroutineScope()
    var editDialog by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    (result.exerciseName ?: "Rest") +
                        if (result.outcome == Outcome.SKIPPED) " · skipped" else "",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    buildString {
                        append(formatSeconds(result.actualSeconds))
                        if (result.kind == SegmentKind.EXERCISE && result.targetReps != null) {
                            append(" · target ${result.targetReps}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (result.kind == SegmentKind.EXERCISE && (result.targetReps != null || result.recordedReps != null)) {
                PipSecondaryButton(onClick = { editDialog = true }) {
                    Text(result.recordedReps?.let { "$it reps" } ?: "No rep entry")
                }
            }
        }
    }

    if (editDialog) {
        NameDialog(
            title = "Reps for ${result.exerciseName ?: "set"}",
            initial = result.recordedReps?.toString() ?: result.targetReps?.toString() ?: "",
            onConfirm = { text ->
                editDialog = false
                val reps = text.toIntOrNull()?.coerceIn(0, 500)
                scope.launch { container.sessionRepository.updateRecordedReps(result.id, reps) }
            },
            onDismiss = { editDialog = false },
        )
    }
}
