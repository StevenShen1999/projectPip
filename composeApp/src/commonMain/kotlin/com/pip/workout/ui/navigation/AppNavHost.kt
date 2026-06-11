package com.pip.workout.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.pip.workout.AppContainer
import com.pip.workout.ui.editor.WorkoutEditorScreen
import com.pip.workout.ui.exercises.ExerciseDetailScreen
import com.pip.workout.ui.exercises.ExerciseLibraryScreen
import com.pip.workout.ui.history.HistoryScreen
import com.pip.workout.ui.history.SessionDetailScreen
import com.pip.workout.ui.profile.ProfileScreen
import com.pip.workout.ui.summary.SummaryScreen
import com.pip.workout.ui.timer.ActiveSessionHolder
import com.pip.workout.ui.timer.ActiveTimerScreen
import com.pip.workout.ui.workoutlist.QuickStartScreen
import com.pip.workout.ui.workoutlist.WorkoutListScreen

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.WORKOUT_LIST) {

        composable(Routes.WORKOUT_LIST) {
            WorkoutListScreen(
                container = container,
                onQuickStart = { navController.navigate(Routes.QUICK_START) },
                onEdit = { id -> navController.navigate(Routes.editor(id)) },
                onStarted = { navController.navigate(Routes.ACTIVE_TIMER) },
                onExercises = { navController.navigate(Routes.EXERCISE_LIBRARY) },
                onHistory = { navController.navigate(Routes.HISTORY) },
                onProfile = { navController.navigate(Routes.PROFILE) },
            )
        }

        composable(Routes.QUICK_START) {
            QuickStartScreen(
                container = container,
                onStarted = {
                    navController.navigate(Routes.ACTIVE_TIMER) {
                        popUpTo(Routes.WORKOUT_LIST)
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            Routes.EDITOR,
            arguments = listOf(navArgument("workoutId") { type = NavType.LongType }),
        ) { entry ->
            WorkoutEditorScreen(
                container = container,
                workoutId = entry.arguments?.read { getLong("workoutId") } ?: 0L,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.ACTIVE_TIMER) {
            ActiveTimerScreen(
                onFinished = { sessionId ->
                    if (sessionId != null) {
                        navController.navigate(Routes.summary(sessionId)) {
                            popUpTo(Routes.WORKOUT_LIST)
                        }
                    } else {
                        navController.popBackStack(Routes.WORKOUT_LIST, inclusive = false)
                    }
                },
                onNoActiveSession = {
                    navController.popBackStack(Routes.WORKOUT_LIST, inclusive = false)
                },
            )
        }

        composable(
            Routes.SUMMARY,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
        ) { entry ->
            SummaryScreen(
                container = container,
                sessionId = entry.arguments?.read { getLong("sessionId") } ?: 0L,
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onDone = {
                    ActiveSessionHolder.clear()
                    navController.popBackStack(Routes.WORKOUT_LIST, inclusive = false)
                },
            )
        }

        composable(Routes.EXERCISE_LIBRARY) {
            ExerciseLibraryScreen(
                container = container,
                onOpen = { id -> navController.navigate(Routes.exerciseDetail(id)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            Routes.EXERCISE_DETAIL,
            arguments = listOf(navArgument("exerciseId") { type = NavType.LongType }),
        ) { entry ->
            ExerciseDetailScreen(
                container = container,
                exerciseId = entry.arguments?.read { getLong("exerciseId") } ?: 0L,
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                container = container,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.HISTORY) {
            HistoryScreen(
                container = container,
                onOpen = { id -> navController.navigate(Routes.sessionDetail(id)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            Routes.SESSION_DETAIL,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
        ) { entry ->
            SessionDetailScreen(
                container = container,
                sessionId = entry.arguments?.read { getLong("sessionId") } ?: 0L,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
