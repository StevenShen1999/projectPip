package com.pip.workout.ui.profile

import com.pip.workout.ui.adaptive.PipButton
import com.pip.workout.ui.adaptive.PipScaffold
import com.pip.workout.ui.adaptive.PipTextButton
import com.pip.workout.ui.adaptive.PipTopBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pip.workout.AppContainer
import com.pip.workout.domain.model.Bounds
import com.pip.workout.domain.model.Sex
import com.pip.workout.domain.model.UserProfile
import kotlinx.coroutines.launch

/**
 * Profile entry (T033, clarification Q3): weight required for calorie
 * estimates; age and sex optional refinements. Stored locally only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val profile by container.profileRepository.observe().collectAsState(null)

    var weightText by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf<Sex?>(null) }
    var initialized by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (!initialized && profile != null) {
            weightText = profile!!.weightKg.toString().removeSuffix(".0")
            ageText = profile!!.ageYears?.toString().orEmpty()
            sex = profile!!.sex
            initialized = true
        }
    }

    val weight = weightText.toDoubleOrNull()
    val weightError = when {
        weightText.isBlank() -> "Required for calorie estimates"
        weight == null -> "Numbers only"
        weight < Bounds.MIN_WEIGHT_KG -> "At least ${Bounds.MIN_WEIGHT_KG.toInt()} kg"
        weight > Bounds.MAX_WEIGHT_KG -> "At most ${Bounds.MAX_WEIGHT_KG.toInt()} kg"
        else -> null
    }
    val age = ageText.toIntOrNull()
    val ageError = when {
        ageText.isBlank() -> null // optional
        age == null -> "Numbers only"
        age < Bounds.MIN_AGE || age > Bounds.MAX_AGE -> "Between ${Bounds.MIN_AGE} and ${Bounds.MAX_AGE}"
        else -> null
    }
    val valid = weightError == null && ageError == null

    PipScaffold(
        topBar = {
            PipTopBar(
                title = { Text("Profile") },
                navigationIcon = { PipTextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Used only for rough calorie estimates. Stays on this device.",
                style = MaterialTheme.typography.bodyMedium,
            )

            OutlinedTextField(
                value = weightText,
                onValueChange = { new ->
                    if (new.length <= 6 && new.all { it.isDigit() || it == '.' }) {
                        weightText = new
                        saved = false
                    }
                },
                label = { Text("Body weight (kg)") },
                isError = weightError != null,
                supportingText = { weightError?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = ageText,
                onValueChange = { new ->
                    if (new.length <= 3 && new.all { it.isDigit() }) {
                        ageText = new
                        saved = false
                    }
                },
                label = { Text("Age (optional)") },
                isError = ageError != null,
                supportingText = { ageError?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Sex (optional)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sex == Sex.MALE,
                    onClick = { sex = if (sex == Sex.MALE) null else Sex.MALE; saved = false },
                    label = { Text("Male") },
                )
                FilterChip(
                    selected = sex == Sex.FEMALE,
                    onClick = { sex = if (sex == Sex.FEMALE) null else Sex.FEMALE; saved = false },
                    label = { Text("Female") },
                )
            }

            PipButton(
                enabled = valid,
                onClick = {
                    scope.launch {
                        container.profileRepository.save(
                            UserProfile(weightKg = weight!!, ageYears = age, sex = sex)
                        )
                        saved = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (saved) "Saved ✓" else "Save") }
        }
    }
}
