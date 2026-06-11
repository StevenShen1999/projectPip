package com.pip.workout.ui.editor

import com.pip.workout.ui.adaptive.PipButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pip.workout.domain.model.Bounds
import com.pip.workout.domain.model.Exercise
import com.pip.workout.domain.model.MeasurementType
import com.pip.workout.domain.model.SegmentKind
import com.pip.workout.domain.model.SegmentMode
import com.pip.workout.ui.workoutlist.NumberField

/**
 * Per-segment editing sheet (T025, FR-010): exercise picker, timed vs
 * tap-to-advance mode (clarification Q1 — tap only offered for rep-based
 * exercises), duration and optional target reps, all bounds-validated (FR-007).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentEditorSheet(
    draft: DraftSegment,
    exercises: List<Exercise>,
    onSave: (DraftSegment) -> Unit,
    onDismiss: () -> Unit,
) {
    var exercise by remember { mutableStateOf(draft.exercise) }
    var mode by remember { mutableStateOf(draft.mode) }
    var durationText by remember { mutableStateOf(draft.durationSeconds?.toString() ?: "") }
    var repsText by remember { mutableStateOf(draft.targetReps?.toString() ?: "") }
    var pickerExpanded by remember { mutableStateOf(false) }

    val isExercise = draft.kind == SegmentKind.EXERCISE
    val repCapable = isExercise && exercise?.measurementType == MeasurementType.REPS
    if (!repCapable && mode == SegmentMode.TAP_TO_ADVANCE) mode = SegmentMode.TIMED

    val duration = durationText.toIntOrNull()
    val durationNeeded = mode == SegmentMode.TIMED || !isExercise
    val durationError = when {
        !durationNeeded -> null
        durationText.isBlank() -> "Required"
        duration == null -> "Numbers only"
        duration < Bounds.MIN_SEGMENT_SECONDS -> "At least ${Bounds.MIN_SEGMENT_SECONDS} s"
        duration > Bounds.MAX_SEGMENT_SECONDS -> "At most ${Bounds.MAX_SEGMENT_SECONDS} s"
        else -> null
    }
    val reps = repsText.toIntOrNull()
    val repsError = when {
        repsText.isBlank() -> null // optional
        reps == null -> "Numbers only"
        reps < Bounds.MIN_REPS -> "At least ${Bounds.MIN_REPS}"
        reps > Bounds.MAX_REPS -> "At most ${Bounds.MAX_REPS}"
        else -> null
    }
    val valid = durationError == null && repsError == null && (!isExercise || exercise != null)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (isExercise) "Exercise segment" else "Break segment",
                style = MaterialTheme.typography.titleLarge,
            )

            if (isExercise) {
                ExposedDropdownMenuBox(
                    expanded = pickerExpanded,
                    onExpandedChange = { pickerExpanded = it },
                ) {
                    OutlinedTextField(
                        value = exercise?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Exercise") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(pickerExpanded) },
                        isError = exercise == null,
                        supportingText = { if (exercise == null) Text("Choose an exercise") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = pickerExpanded,
                        onDismissRequest = { pickerExpanded = false },
                    ) {
                        exercises.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        option.name +
                                            if (option.measurementType == MeasurementType.REPS) "  (reps)" else "  (timed)"
                                    )
                                },
                                onClick = {
                                    exercise = option
                                    pickerExpanded = false
                                },
                            )
                        }
                    }
                }

                if (repCapable) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = mode == SegmentMode.TIMED,
                            onClick = { mode = SegmentMode.TIMED },
                            label = { Text("Timed") },
                        )
                        FilterChip(
                            selected = mode == SegmentMode.TAP_TO_ADVANCE,
                            onClick = { mode = SegmentMode.TAP_TO_ADVANCE },
                            label = { Text("Until I tap Done") },
                        )
                    }
                }
            }

            if (durationNeeded) {
                NumberField("Duration (seconds)", durationText, durationError) { durationText = it }
            } else {
                Text(
                    "This segment waits until you tap Done, then gives you a 5 s lead-in to the next exercise.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (repCapable) {
                NumberField("Target reps (optional)", repsText, repsError) { repsText = it }
            }

            PipButton(
                enabled = valid,
                onClick = {
                    onSave(
                        draft.copy(
                            exercise = exercise,
                            mode = mode,
                            durationSeconds = if (durationNeeded) duration else null,
                            targetReps = if (repCapable) reps else null,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Apply") }
        }
    }
}
