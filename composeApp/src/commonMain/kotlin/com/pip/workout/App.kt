package com.pip.workout

import androidx.compose.runtime.Composable
import com.pip.workout.ui.navigation.AppNavHost
import com.pip.workout.ui.theme.PipTheme

@Composable
fun App() {
    PipTheme {
        AppNavHost(container = AppContainer.instance)
    }
}
