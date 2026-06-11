package com.pip.workout.ui.history

import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipTextButton
import com.pip.workout.ui.adaptive.PipTopBar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pip.workout.AppContainer
import com.pip.workout.domain.model.CompletionState
import com.pip.workout.ui.formatDateTime
import kotlin.math.roundToInt

/**
 * Session history, newest first (T040, FR-017). Sessions outlive their
 * workouts (SET NULL on workout delete, data-model.md).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    container: AppContainer,
    onOpen: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val sessions by container.sessionRepository.observeAll().collectAsState(emptyList())

    PipScaffold(
        topBar = {
            PipTopBar(
                title = { Text("History") },
                navigationIcon = { PipTextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        if (sessions.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("No sessions yet", style = MaterialTheme.typography.titleMedium)
                Text("Finish a workout and it will show up here.", style = MaterialTheme.typography.bodyMedium)
            }
            return@PipScaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(sessions, key = { it.id }) { session ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onOpen(session.id) }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(session.workoutName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            buildString {
                                append(formatDateTime(session.startedAtEpochMs))
                                if (session.completionState == CompletionState.ENDED_EARLY) append(" · ended early")
                                session.estimatedCalories?.let { append(" · ≈ ${it.roundToInt()} kcal") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}
