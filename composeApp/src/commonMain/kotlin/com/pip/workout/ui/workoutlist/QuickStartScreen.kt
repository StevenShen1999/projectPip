package com.pip.workout.ui.workoutlist

import com.pip.workout.ui.adaptive.PipButton
import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipTextButton
import com.pip.workout.ui.adaptive.PipTopBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pip.workout.AppContainer
import com.pip.workout.domain.model.Bounds
import com.pip.workout.domain.timer.buildQuickStartTimeline
import com.pip.workout.ui.timer.ActiveSessionHolder
import kotlinx.coroutines.launch

/**
 * Quick-start interval config (T019, FR-001): work seconds × repetitions with
 * rest between — persistence-free, validated against FR-007 bounds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickStartScreen(
    container: AppContainer,
    onStarted: () -> Unit,
    onBack: () -> Unit,
) {
    var workText by remember { mutableStateOf("45") }
    var repsText by remember { mutableStateOf("3") }
    var restText by remember { mutableStateOf("60") }
    var starting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val work = workText.toIntOrNull()
    val reps = repsText.toIntOrNull()
    val rest = restText.toIntOrNull()

    val workError = when {
        workText.isBlank() -> "Required"
        work == null -> "Numbers only"
        work < Bounds.MIN_SEGMENT_SECONDS -> "At least ${Bounds.MIN_SEGMENT_SECONDS} s"
        work > Bounds.MAX_SEGMENT_SECONDS -> "At most ${Bounds.MAX_SEGMENT_SECONDS} s"
        else -> null
    }
    val repsError = when {
        repsText.isBlank() -> "Required"
        reps == null -> "Numbers only"
        reps < Bounds.MIN_INTERVAL_REPETITIONS -> "At least ${Bounds.MIN_INTERVAL_REPETITIONS}"
        reps > Bounds.MAX_INTERVAL_REPETITIONS -> "At most ${Bounds.MAX_INTERVAL_REPETITIONS}"
        else -> null
    }
    val restError = when {
        restText.isBlank() -> "Required (0 for none)"
        rest == null -> "Numbers only"
        rest != 0 && rest < Bounds.MIN_SEGMENT_SECONDS -> "0, or at least ${Bounds.MIN_SEGMENT_SECONDS} s"
        rest > Bounds.MAX_SEGMENT_SECONDS -> "At most ${Bounds.MAX_SEGMENT_SECONDS} s"
        else -> null
    }
    val valid = workError == null && repsError == null && restError == null

    PipScaffold(
        topBar = {
            PipTopBar(
                title = { Text("Quick start") },
                navigationIcon = { PipTextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Timed intervals with a get-ready chime 5 s before each work period.",
                style = MaterialTheme.typography.bodyMedium,
            )

            NumberField("Work duration (seconds)", workText, workError) { workText = it }
            NumberField("Repetitions", repsText, repsError) { repsText = it }
            NumberField("Rest between (seconds)", restText, restError) { restText = it }

            PipButton(
                onClick = {
                    if (!valid || starting) return@PipButton
                    starting = true
                    scope.launch {
                        ActiveSessionHolder.begin(
                            plan = buildQuickStartTimeline(work!!, reps!!, rest!!),
                            workoutId = null,
                            workoutName = "Quick start",
                            container = container,
                        )
                        onStarted()
                    }
                },
                enabled = valid && !starting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (starting) "Starting…" else "Start workout")
            }
        }
    }
}

@Composable
internal fun NumberField(
    label: String,
    value: String,
    error: String?,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { new -> if (new.length <= 5 && new.all { it.isDigit() }) onChange(new) },
        label = { Text(label) },
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
