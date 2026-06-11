package com.pip.workout.ui.history

import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipTextButton
import com.pip.workout.ui.adaptive.PipTopBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pip.workout.AppContainer
import com.pip.workout.domain.model.CompletionState
import com.pip.workout.ui.formatDateTime
import com.pip.workout.ui.summary.SegmentResultRow
import kotlin.math.roundToInt

/**
 * One past session (T040, US4-AS3): reps per set with skipped entries marked
 * as "No rep entry", editable after the fact (US4-AS2).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    container: AppContainer,
    sessionId: Long,
    onBack: () -> Unit,
) {
    val session by container.sessionRepository.observeById(sessionId).collectAsState(null)
    val results by container.sessionRepository.observeResults(sessionId).collectAsState(emptyList())

    PipScaffold(
        topBar = {
            PipTopBar(
                title = { Text(session?.workoutName ?: "Session") },
                navigationIcon = { PipTextButton(onClick = onBack) { Text("Back") } },
            )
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
                    Text(
                        buildString {
                            append(formatDateTime(current.startedAtEpochMs))
                            if (current.completionState == CompletionState.ENDED_EARLY) append(" · ended early")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    current.estimatedCalories?.let {
                        Text(
                            "≈ ${it.roundToInt()} kcal (rough estimate)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
            items(results, key = { it.id }) { result ->
                SegmentResultRow(result = result, container = container)
            }
        }
    }
}
