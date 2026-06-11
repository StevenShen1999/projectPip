package com.pip.workout.ui.timer

import com.pip.workout.ui.adaptive.PipButton
import com.pip.workout.ui.adaptive.PipSecondaryButton
import com.pip.workout.ui.adaptive.PipTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pip.workout.domain.model.Bounds

/**
 * Inline rep entry, shown right after a rep-based set (T037, FR-016a):
 * pre-filled with the target so one tap confirms it; dismissible without an
 * entry (FR-018); never blocks the timer (contract Guarantee 7).
 */
@Composable
fun RepEntryCard(
    prompt: RepPrompt,
    onConfirm: (Int?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var reps by remember(prompt) { mutableStateOf(prompt.targetReps ?: 10) }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("How many reps?", style = MaterialTheme.typography.titleMedium)

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PipSecondaryButton(onClick = { if (reps > Bounds.MIN_REPS) reps-- }) { Text("−") }
                Text(
                    "$reps",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                PipSecondaryButton(onClick = { if (reps < Bounds.MAX_REPS) reps++ }) { Text("+") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PipTextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Skip") }
                PipButton(onClick = { onConfirm(reps) }, modifier = Modifier.weight(2f)) {
                    Text(if (reps == prompt.targetReps) "Confirm $reps ✓" else "Save $reps")
                }
            }
        }
    }
}
