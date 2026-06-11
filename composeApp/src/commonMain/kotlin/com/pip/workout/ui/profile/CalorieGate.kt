package com.pip.workout.ui.profile

import com.pip.workout.ui.adaptive.PipTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pip.workout.domain.model.UserProfile
import kotlin.math.roundToInt

/**
 * Calorie display gate (T033, FR-014a): renders the estimate when a profile
 * weight exists, otherwise a prompt to complete the profile. Everything else
 * in the app works without a profile.
 */
@Composable
fun CalorieGate(
    profile: UserProfile?,
    kcal: Double?,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (profile != null && kcal != null) {
        Text(
            "≈ ${kcal.roundToInt()} kcal (rough estimate)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = modifier,
        )
    } else {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "Calorie estimates need your body weight.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                PipTextButton(onClick = onOpenProfile) { Text("Complete your profile") }
            }
        }
    }
}
