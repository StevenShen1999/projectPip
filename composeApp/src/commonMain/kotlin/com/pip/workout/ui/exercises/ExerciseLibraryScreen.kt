package com.pip.workout.ui.exercises

import com.pip.workout.ui.adaptive.PipButton
import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipTextButton
import com.pip.workout.ui.adaptive.PipTopBar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import com.pip.workout.domain.model.Exercise
import com.pip.workout.domain.model.MeasurementType
import kotlinx.coroutines.launch

/**
 * Exercise library (T028): seeded + user-created movements; user-created ones
 * start from a sensible default MET (research R8) and are editable in detail.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    container: AppContainer,
    onOpen: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val exercises by container.exerciseRepository.observeAll().collectAsState(emptyList())
    var createDialog by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }

    PipScaffold(
        topBar = {
            PipTopBar(
                title = { Text("Exercises") },
                navigationIcon = { PipTextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = {
            PipButton(
                onClick = { createDialog = true },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) { Text("＋ New exercise") }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(exercises, key = { it.id }) { exercise ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onOpen(exercise.id) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                (if (exercise.measurementType == MeasurementType.REPS) "Rep-based" else "Time-based") +
                                    (if (exercise.youtubeVideoId != null) " · 🎬 form video" else ""),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (exercise.isSeeded) {
                            Text("Built-in", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    if (createDialog) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(MeasurementType.REPS) }
        AlertDialog(
            onDismissRequest = { createDialog = false },
            title = { Text("New exercise") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            if (it.length <= Bounds.MAX_NAME_LENGTH) name = it
                            createError = null
                        },
                        label = { Text("Name") },
                        isError = createError != null,
                        supportingText = { createError?.let { Text(it) } },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == MeasurementType.REPS,
                            onClick = { type = MeasurementType.REPS },
                            label = { Text("Rep-based") },
                        )
                        FilterChip(
                            selected = type == MeasurementType.TIME,
                            onClick = { type = MeasurementType.TIME },
                            label = { Text("Time-based") },
                        )
                    }
                }
            },
            confirmButton = {
                PipTextButton(
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        scope.launch {
                            if (container.exerciseRepository.isNameTaken(name)) {
                                createError = "An exercise with this name already exists"
                            } else {
                                val id = container.exerciseRepository.create(
                                    Exercise(name = name.trim(), measurementType = type)
                                )
                                createDialog = false
                                onOpen(id)
                            }
                        }
                    },
                ) { Text("Create") }
            },
            dismissButton = { PipTextButton(onClick = { createDialog = false }) { Text("Cancel") } },
        )
    }
}
