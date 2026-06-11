package com.pip.workout.ui.editor

import com.pip.workout.ui.adaptive.PipButton
import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipSecondaryButton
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.pip.workout.domain.model.SegmentKind
import com.pip.workout.domain.model.SegmentMode
import com.pip.workout.ui.formatSeconds
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Sequence builder (T024, FR-008/FR-009): position-ordered segment list with
 * long-press drag-handle reordering, add/duplicate/remove, per-segment editing
 * via the bottom sheet (T025), and explicit transactional save (T026).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutEditorScreen(
    container: AppContainer,
    workoutId: Long,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val viewModel = remember(workoutId) { WorkoutEditorViewModel(workoutId, container.workoutRepository) }
    LaunchedEffect(viewModel) { viewModel.load() }

    val exercises by container.exerciseRepository.observeAll().collectAsState(emptyList())
    var sheetTarget by remember { mutableStateOf<DraftSegment?>(null) }
    var saving by remember { mutableStateOf(false) }

    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        viewModel.move(from.index, to.index)
    }

    PipScaffold(
        topBar = {
            PipTopBar(
                title = { Text(viewModel.workoutName.value.ifBlank { "Workout" }) },
                navigationIcon = { PipTextButton(onClick = onBack) { Text("Back") } },
                actions = {
                    PipTextButton(
                        enabled = viewModel.dirty.value && !saving,
                        onClick = {
                            saving = true
                            scope.launch {
                                viewModel.save()
                                saving = false
                            }
                        },
                    ) { Text(if (saving) "Saving…" else "Save") }
                },
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PipButton(
                    onClick = { sheetTarget = viewModel.newDraft(SegmentKind.EXERCISE) },
                    modifier = Modifier.weight(1f),
                ) { Text("＋ Exercise") }
                PipSecondaryButton(
                    onClick = { sheetTarget = viewModel.newDraft(SegmentKind.BREAK) },
                    modifier = Modifier.weight(1f),
                ) { Text("＋ Break") }
            }
        },
    ) { padding ->
        if (viewModel.segments.isEmpty() && viewModel.loaded.value) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("No segments yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Add exercises and breaks below, then drag ⠿ to reorder.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            return@PipScaffold
        }

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(viewModel.segments, key = { _, item -> item.localId }) { index, draft ->
                ReorderableItem(reorderableState, key = draft.localId) { isDragging ->
                    Card(
                        elevation = CardDefaults.cardElevation(if (isDragging) 8.dp else 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sheetTarget = draft }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        ) {
                            Text(
                                "⠿",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .draggableHandle(),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${index + 1}. " + when (draft.kind) {
                                        SegmentKind.BREAK -> "Rest"
                                        SegmentKind.EXERCISE -> draft.exercise?.name ?: "Choose exercise…"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    buildString {
                                        if (draft.mode == SegmentMode.TAP_TO_ADVANCE && draft.kind == SegmentKind.EXERCISE) {
                                            append("Until done")
                                        } else {
                                            append(draft.durationSeconds?.let { formatSeconds(it) } ?: "—")
                                        }
                                        draft.targetReps?.let { append(" · target $it reps") }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            PipTextButton(onClick = { viewModel.duplicate(draft) }) { Text("⧉") }
                            PipTextButton(onClick = { viewModel.remove(draft.localId) }) {
                                Text("✕", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    sheetTarget?.let { draft ->
        SegmentEditorSheet(
            draft = draft,
            exercises = exercises,
            onSave = { updated ->
                viewModel.upsert(updated)
                sheetTarget = null
            },
            onDismiss = { sheetTarget = null },
        )
    }
}
