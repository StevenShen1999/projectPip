package com.pip.workout.ui.workoutlist

import com.pip.workout.ui.adaptive.PipButton
import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipSecondaryButton
import com.pip.workout.ui.adaptive.PipTextButton
import com.pip.workout.ui.adaptive.PipTopBar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.pip.workout.domain.model.Bounds
import com.pip.workout.domain.model.Workout
import com.pip.workout.domain.timer.buildTimeline
import com.pip.workout.ui.timer.ActiveSessionHolder
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Home: saved workouts with create/rename/delete (T023, FR-011), quick start
 * (US1), and Start wiring saved segments into the runtime (T027, US2-AS5).
 * Start stays disabled for empty workouts (FR-007).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutListScreen(
    container: AppContainer,
    onQuickStart: () -> Unit,
    onEdit: (Long) -> Unit,
    onStarted: () -> Unit,
    onExercises: () -> Unit,
    onHistory: () -> Unit,
    onProfile: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val workouts by container.workoutRepository.observeAll().collectAsState(emptyList())
    var createDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Workout?>(null) }
    var deleteTarget by remember { mutableStateOf<Workout?>(null) }
    var starting by remember { mutableStateOf(false) }

    PipScaffold(
        topBar = {
            PipTopBar(title = { Text("Pip Workout") })
        },
        bottomBar = {
            PipButton(
                onClick = { createDialog = true },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) { Text("＋ New workout") }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PipTextButton(onClick = onExercises) { Text("Exercises") }
                    PipTextButton(onClick = onHistory) { Text("History") }
                    PipTextButton(onClick = onProfile) { Text("Profile") }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onQuickStart)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("⚡ Quick start", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Interval timer without saving a workout",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            items(workouts, key = { it.id }) { workout ->
                val segmentCount by container.workoutRepository
                    .observeSegmentCount(workout.id)
                    .collectAsState(0)

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(workout.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$segmentCount segment${if (segmentCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            PipButton(
                                enabled = segmentCount > 0 && !starting,
                                onClick = {
                                    starting = true
                                    scope.launch {
                                        val segments = container.workoutRepository
                                            .getSegmentsWithExercises(workout.id)
                                        if (segments.isNotEmpty()) {
                                            ActiveSessionHolder.begin(
                                                plan = buildTimeline(segments),
                                                workoutId = workout.id,
                                                workoutName = workout.name,
                                                container = container,
                                            )
                                            onStarted()
                                        }
                                        starting = false
                                    }
                                },
                            ) { Text("▶ Start") }
                            PipSecondaryButton(onClick = { onEdit(workout.id) }) { Text("Edit") }
                            PipTextButton(onClick = { renameTarget = workout }) { Text("Rename") }
                            PipTextButton(onClick = { deleteTarget = workout }) {
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (segmentCount == 0) {
                            Text(
                                "Add at least one segment before starting",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (createDialog) {
        NameDialog(
            title = "New workout",
            initial = "",
            onConfirm = { name ->
                createDialog = false
                scope.launch {
                    val id = container.workoutRepository.create(name)
                    onEdit(id)
                }
            },
            onDismiss = { createDialog = false },
        )
    }

    renameTarget?.let { workout ->
        NameDialog(
            title = "Rename workout",
            initial = workout.name,
            onConfirm = { name ->
                renameTarget = null
                scope.launch { container.workoutRepository.rename(workout.id, name) }
            },
            onDismiss = { renameTarget = null },
        )
    }

    deleteTarget?.let { workout ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${workout.name}\"?") },
            text = { Text("Past sessions of this workout stay in history.") },
            confirmButton = {
                PipTextButton(onClick = {
                    deleteTarget = null
                    scope.launch { container.workoutRepository.delete(workout.id) }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { PipTextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
internal fun NameDialog(
    title: String,
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    val valid = name.trim().length in 1..Bounds.MAX_NAME_LENGTH

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= Bounds.MAX_NAME_LENGTH) name = it },
                label = { Text("Name") },
                singleLine = true,
            )
        },
        confirmButton = {
            PipTextButton(enabled = valid, onClick = { onConfirm(name.trim()) }) { Text("Save") }
        },
        dismissButton = { PipTextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
