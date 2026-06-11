package com.pip.workout.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Embedded YouTube IFrame player (T030/T031, research R7): platform WebView
 * loading youtube.com/embed/{id} — the ToS-compliant in-app playback path.
 * [onError] fires on load failure so the caller can swap in a friendly error
 * panel (FR-015).
 */
@Composable
expect fun VideoEmbed(
    videoId: String,
    modifier: Modifier = Modifier,
    onError: () -> Unit,
)
