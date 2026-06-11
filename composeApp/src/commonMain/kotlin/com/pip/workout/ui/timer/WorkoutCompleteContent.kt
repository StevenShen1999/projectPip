package com.pip.workout.ui.timer

import com.pip.workout.ui.adaptive.PipProgressIndicator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Brief end-of-workout state (T021, US1-AS6) shown while the recorder persists
 * the session; the summary screen takes over as the finish destination (T039).
 */
@Composable
fun WorkoutCompleteContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("🎉", style = MaterialTheme.typography.displayLarge)
        Text("Workout complete!", style = MaterialTheme.typography.headlineSmall)
        PipProgressIndicator()
        Text("Saving your session…", style = MaterialTheme.typography.bodyMedium)
    }
}
