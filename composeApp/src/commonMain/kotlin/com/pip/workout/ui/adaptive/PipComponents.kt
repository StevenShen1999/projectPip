@file:OptIn(ExperimentalAdaptiveApi::class)

package com.pip.workout.ui.adaptive

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.slapps.cupertino.CupertinoButton
import com.slapps.cupertino.CupertinoButtonDefaults
import com.slapps.cupertino.adaptive.AdaptiveButton
import com.slapps.cupertino.adaptive.AdaptiveScaffold
import com.slapps.cupertino.adaptive.AdaptiveTopAppBar
import com.slapps.cupertino.adaptive.AdaptiveWidget
import com.slapps.cupertino.adaptive.ExperimentalAdaptiveApi

/**
 * Thin adaptive wrappers (option-2 native-look pass): screens use these instead
 * of raw Material components, so each renders Material 3 on Android and
 * Cupertino on iOS. Signatures mirror the Material originals to keep call
 * sites mechanical.
 */

@Composable
fun PipScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    AdaptiveScaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        content = content,
    )
}

@Composable
fun PipTopBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    AdaptiveTopAppBar(
        title = title,
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

/** Primary filled button. */
@Composable
fun PipButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AdaptiveButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}

/** Secondary button: Material outlined / Cupertino gray "tinted" style. */
@Composable
fun PipSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AdaptiveWidget(
        material = {
            OutlinedButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        },
        cupertino = {
            CupertinoButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                colors = CupertinoButtonDefaults.grayButtonColors(),
                content = content,
            )
        },
    )
}

/** Borderless text-style button (nav bar actions, inline links). */
@Composable
fun PipTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AdaptiveWidget(
        material = {
            TextButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        },
        cupertino = {
            CupertinoButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                colors = CupertinoButtonDefaults.plainButtonColors(),
                content = content,
            )
        },
    )
}

@Composable
fun PipProgressIndicator(modifier: Modifier = Modifier) {
    AdaptiveWidget(
        material = { CircularProgressIndicator(modifier = modifier) },
        cupertino = {
            com.slapps.cupertino.CupertinoActivityIndicator(modifier = modifier)
        },
    )
}

/** Error-styled borderless button (destructive actions). */
@Composable
fun PipDestructiveTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
) {
    PipTextButton(onClick = onClick, modifier = modifier) {
        AdaptiveWidget(
            material = {
                androidx.compose.material3.Text(text, color = MaterialTheme.colorScheme.error)
            },
            cupertino = {
                // iOS system red — destructive action color
                androidx.compose.material3.Text(text, color = androidx.compose.ui.graphics.Color(0xFFFF3B30))
            },
        )
    }
}
