package com.oneandonly.dsagym.domain.mastery

import com.oneandonly.dsagym.data.model.Attempt
import java.util.concurrent.TimeUnit

object BrainHeatCalculator {

    /** Returns a heat level from 0 (cold) to 5 (blazing), based on recent accurate reps. */
    fun calculate(attempts: List<Attempt>, nowMs: Long): Int {
        if (attempts.isEmpty()) return 0
        val sevenDaysAgo = nowMs - TimeUnit.DAYS.toMillis(7)
        val recentCorrect = attempts.count { it.correct && it.timestamp >= sevenDaysAgo }
        return when {
            recentCorrect >= 25 -> 5
            recentCorrect >= 15 -> 4
            recentCorrect >= 8 -> 3
            recentCorrect >= 3 -> 2
            recentCorrect >= 1 -> 1
            else -> 0
        }
    }
}
