package com.pip.workout.ui.navigation

/**
 * The app's 8 routes (T011). The segment editor is a bottom sheet inside the
 * workout editor, not a route.
 */
object Routes {
    const val WORKOUT_LIST = "workout_list"
    const val QUICK_START = "quick_start"
    const val EDITOR = "editor/{workoutId}"
    const val EXERCISE_LIBRARY = "exercise_library"
    const val EXERCISE_DETAIL = "exercise_detail/{exerciseId}"
    const val PROFILE = "profile"
    const val ACTIVE_TIMER = "active_timer"
    const val SUMMARY = "summary/{sessionId}"
    const val HISTORY = "history"
    const val SESSION_DETAIL = "session_detail/{sessionId}"

    fun summary(sessionId: Long) = "summary/$sessionId"
    fun editor(workoutId: Long) = "editor/$workoutId"
    fun exerciseDetail(exerciseId: Long) = "exercise_detail/$exerciseId"
    fun sessionDetail(sessionId: Long) = "session_detail/$sessionId"
}
