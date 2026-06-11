package com.pip.workout.data.db

import com.pip.workout.domain.model.MeasurementType.REPS
import com.pip.workout.domain.model.MeasurementType.TIME

/**
 * Seeded exercise library (T009). MET values per research.md R8
 * (Compendium of Physical Activities, rough calisthenics figures).
 */
object SeedData {

    private fun seed(name: String, type: String, met: Double, description: String) = ExerciseEntity(
        name = name,
        description = description,
        youtubeVideoId = null,
        measurementType = type,
        metValue = met,
        isSeeded = true,
    )

    val exercises: List<ExerciseEntity> = listOf(
        seed(
            "Plank", TIME.name, 3.8,
            "Hold a straight line from head to heels on forearms and toes. Brace your core, " +
                "squeeze your glutes, and don't let your hips sag or pike.",
        ),
        seed(
            "Dead Bug", TIME.name, 2.8,
            "Lie on your back, arms up, knees bent 90°. Lower opposite arm and leg toward the " +
                "floor while keeping your lower back pressed down, then switch sides.",
        ),
        seed(
            "Squat", REPS.name, 5.0,
            "Feet shoulder-width, chest up. Sit your hips back and down until thighs are at " +
                "least parallel, knees tracking over toes, then drive back up through your heels.",
        ),
        seed(
            "Push-Up", REPS.name, 3.8,
            "Hands under shoulders, body in a straight line. Lower your chest to just above the " +
                "floor with elbows ~45° from your body, then press back up without sagging hips.",
        ),
        seed(
            "Lunge", REPS.name, 3.8,
            "Step forward and lower until both knees are at ~90°, front knee over ankle, torso " +
                "upright. Push through the front heel to return, alternating legs.",
        ),
        seed(
            "Crunch", REPS.name, 3.8,
            "Lie on your back, knees bent. Curl your shoulder blades off the floor using your " +
                "abs — not your neck — pause briefly at the top, and lower with control.",
        ),
        seed(
            "Glute Bridge", REPS.name, 2.8,
            "Lie on your back, feet flat near your hips. Drive through your heels to lift hips " +
                "until knees, hips and shoulders form a line; squeeze glutes at the top.",
        ),
        seed(
            "Mountain Climbers", TIME.name, 8.0,
            "From a high plank, drive knees alternately toward your chest at a quick, steady " +
                "pace while keeping hips low and core braced.",
        ),
        seed(
            "Jumping Jacks", TIME.name, 8.0,
            "Jump feet out wide while raising arms overhead, then jump back to start. Stay " +
                "light on your feet and keep a consistent rhythm.",
        ),
        seed(
            "Burpees", REPS.name, 8.0,
            "From standing, drop into a squat, kick back to a plank, perform a push-up, jump " +
                "feet back in, and explode up with arms overhead.",
        ),
    )

    /** Idempotent first-launch population: inserts ignore on name conflicts. */
    suspend fun populateIfEmpty(dao: ExerciseDao) {
        if (dao.count() == 0) {
            dao.insertAll(exercises)
        }
    }
}
