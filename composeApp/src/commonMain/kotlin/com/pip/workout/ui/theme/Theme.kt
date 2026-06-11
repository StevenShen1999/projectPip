package com.pip.workout.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.slapps.cupertino.adaptive.AdaptiveTheme
import com.slapps.cupertino.adaptive.ExperimentalAdaptiveApi
import com.slapps.cupertino.theme.CupertinoTheme

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB7EFB9),
    onPrimaryContainer = Color(0xFF002106),
    secondary = Color(0xFF526350),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5E8D0),
    onSecondaryContainer = Color(0xFF101F10),
    tertiary = Color(0xFF39656B),
    error = Color(0xFFBA1A1A),
    background = Color(0xFFFCFDF7),
    surface = Color(0xFFFCFDF7),
    surfaceVariant = Color(0xFFDEE5D9),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9CD49E),
    onPrimary = Color(0xFF00390F),
    primaryContainer = Color(0xFF14521D),
    onPrimaryContainer = Color(0xFFB7EFB9),
    secondary = Color(0xFFB9CCB4),
    onSecondary = Color(0xFF253423),
    secondaryContainer = Color(0xFF3B4B39),
    onSecondaryContainer = Color(0xFFD5E8D0),
    tertiary = Color(0xFFA1CED5),
    error = Color(0xFFFFB4AB),
    background = Color(0xFF1A1C19),
    surface = Color(0xFF1A1C19),
    surfaceVariant = Color(0xFF424940),
)

/**
 * Adaptive app theme: Material 3 (our green scheme) on Android, Cupertino on
 * iOS so the app reads as native on both platforms. Material components used
 * inside Cupertino screens still resolve MaterialTheme values via the
 * AdaptiveTheme bridge.
 */
@OptIn(ExperimentalAdaptiveApi::class)
@Composable
fun PipTheme(content: @Composable () -> Unit) {
    AdaptiveTheme(
        target = platformTheme(),
        material = { inner ->
            MaterialTheme(
                colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
                content = inner,
            )
        },
        cupertino = { inner ->
            CupertinoTheme(
                colorScheme = if (isSystemInDarkTheme()) {
                    com.slapps.cupertino.theme.darkColorScheme(
                        accent = Color(0xFF2E7D32),
                    )
                } else {
                    com.slapps.cupertino.theme.lightColorScheme(
                        accent = Color(0xFF2E7D32),
                    )
                },
                content = inner,
            )
        },
        content = content,
    )
}
