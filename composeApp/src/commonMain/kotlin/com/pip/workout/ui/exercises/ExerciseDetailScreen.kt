package com.pip.workout.ui.exercises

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pip.workout.AppContainer
import com.pip.workout.domain.YouTubeLink
import com.pip.workout.domain.calories.CalorieEstimator
import com.pip.workout.domain.model.Bounds
import com.pip.workout.domain.model.MeasurementType
import com.pip.workout.ui.profile.CalorieGate
import kotlinx.coroutines.launch

/**
 * Exercise detail (T034, FR-012/FR-013/FR-014): editable description, YouTube
 * form video attach + in-app playback, and a profile-gated calorie estimate
 * for a representative 60 s of work.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    container: AppContainer,
    exerciseId: Long,
    onOpenProfile: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val exercise by container.exerciseRepository.observeById(exerciseId).collectAsState(null)
    val profile by container.profileRepository.observe().collectAsState(null)

    var description by remember { mutableStateOf<String?>(null) }
    var linkText by remember { mutableStateOf<String?>(null) }
    var linkError by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(exercise?.id) {
        exercise?.let {
            if (description == null) description = it.description
            if (linkText == null) linkText = it.youtubeVideoId?.let(YouTubeLink::watchUrl) ?: ""
        }
    }

    val current = exercise ?: return

    PipScaffold(
        topBar = {
            PipTopBar(
                title = { Text(current.name) },
                navigationIcon = { PipTextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                (if (current.measurementType == MeasurementType.REPS) "Rep-based" else "Time-based") +
                    (if (current.isSeeded) " · built-in" else ""),
                style = MaterialTheme.typography.labelLarge,
            )

            VideoSection(videoId = current.youtubeVideoId)

            OutlinedTextField(
                value = linkText.orEmpty(),
                onValueChange = {
                    linkText = it
                    linkError = null
                    saved = false
                },
                label = { Text("YouTube form video (link or video ID)") },
                isError = linkError != null,
                supportingText = {
                    Text(linkError ?: "Paste a youtube.com or youtu.be link — plays in the app, streaming only")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description.orEmpty(),
                onValueChange = {
                    if (it.length <= Bounds.MAX_DESCRIPTION_LENGTH) {
                        description = it
                        saved = false
                    }
                },
                label = { Text("How to perform it") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            CalorieGate(
                profile = profile,
                kcal = profile?.let { CalorieEstimator.kcal(current.metValue, it, seconds = 60.0) }
                    ?.takeIf { it > 0 },
                onOpenProfile = onOpenProfile,
            )
            if (profile != null) {
                Text(
                    "Per minute of work, based on your profile.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            PipButton(
                onClick = {
                    val input = linkText.orEmpty().trim()
                    val videoId = if (input.isEmpty()) null else YouTubeLink.parseVideoId(input)
                    if (input.isNotEmpty() && videoId == null) {
                        linkError = "That doesn't look like a YouTube link or video ID"
                        return@PipButton
                    }
                    scope.launch {
                        container.exerciseRepository.update(
                            current.copy(
                                description = description.orEmpty().trim(),
                                youtubeVideoId = videoId,
                            )
                        )
                        saved = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (saved) "Saved ✓" else "Save") }
        }
    }
}
