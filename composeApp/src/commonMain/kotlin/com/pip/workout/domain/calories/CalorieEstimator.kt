package com.pip.workout.domain.calories

import com.pip.workout.domain.model.Sex
import com.pip.workout.domain.model.UserProfile

/**
 * MET-based rough calorie estimation (T032, research R8, FR-014):
 *
 *     kcal = MET × 3.5 × weightKg / 200 × minutes
 *
 * With optional, deliberately mild age/sex corrections (the spec frames all
 * figures as rough approximations, not medical-grade).
 */
object CalorieEstimator {

    fun kcal(met: Double, profile: UserProfile, seconds: Double): Double {
        if (met <= 0.0 || seconds <= 0.0) return 0.0
        val base = met * 3.5 * profile.weightKg / 200.0 * (seconds / 60.0)
        return base * correctionFactor(profile)
    }

    private fun correctionFactor(profile: UserProfile): Double {
        var factor = 1.0
        when (profile.sex) {
            Sex.MALE -> factor *= 1.05
            Sex.FEMALE -> factor *= 0.95
            null -> {}
        }
        profile.ageYears?.let { age ->
            // Metabolic rate declines gently with age; ±10% bounds keep this "rough".
            factor *= (1.0 - ((age - 30).coerceIn(-20, 50) * 0.002)).coerceIn(0.9, 1.1)
        }
        return factor
    }
}
