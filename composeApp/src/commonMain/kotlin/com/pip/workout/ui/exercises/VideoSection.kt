package com.pip.workout.ui.exercises

import com.pip.workout.ui.adaptive.PipTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pip.workout.platform.VideoEmbed

/**
 * Form-video area with friendly error degradation (T035, FR-015): load
 * failures (offline, removed/region-blocked video) swap the player for an
 * inline error panel with retry — the rest of the detail screen stays usable.
 */
@Composable
fun VideoSection(
    videoId: String?,
    modifier: Modifier = Modifier,
) {
    if (videoId == null) return

    var failed by remember(videoId) { mutableStateOf(false) }
    var attempt by remember(videoId) { mutableStateOf(0) }

    if (failed) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Video unavailable", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Check your connection, or the video may have been removed or blocked.",
                    style = MaterialTheme.typography.bodySmall,
                )
                PipTextButton(onClick = {
                    failed = false
                    attempt++
                }) { Text("Try again") }
            }
        }
    } else {
        // Keyed on attempt so retry rebuilds the WebView from scratch.
        key(attempt) {
            VideoEmbed(
                videoId = videoId,
                modifier = modifier.fillMaxWidth().aspectRatio(16f / 9f),
                onError = { failed = true },
            )
        }
    }
}
