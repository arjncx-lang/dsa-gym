package com.oneandonly.dsagym.domain.mastery

import com.oneandonly.dsagym.data.model.Attempt

object MasteryCalculator {

    /**
     * Attempts must be ordered most-recent-first.
     * targetSpeedMs is the skill's speed threshold for Automatic.
     */
    fun calculate(attempts: List<Attempt>, targetSpeedMs: Long): MasteryRank {
        if (attempts.isEmpty()) return MasteryRank.LEARNING

        // Automatic check first (highest bar), falls back down if unmet.
        if (qualifiesAutomatic(attempts, targetSpeedMs)) return MasteryRank.AUTOMATIC
        // Rust detection: if attempts already exceed automatic window but recent accuracy dropped, cap at Gold.
        if (qualifies(attempts, window = 40, minAccuracy = 0.90)) return MasteryRank.GOLD
        if (qualifies(attempts, window = 30, minAccuracy = 0.85)) return MasteryRank.SILVER
        if (qualifies(attempts, window = 20, minAccuracy = 0.70)) return MasteryRank.BRONZE
        return MasteryRank.LEARNING
    }

    private fun qualifies(attempts: List<Attempt>, window: Int, minAccuracy: Double): Boolean {
        if (attempts.size < window) return false
        val recent = attempts.take(window)
        val accuracy = recent.count { it.correct }.toDouble() / window
        return accuracy >= minAccuracy
    }

    private fun qualifiesAutomatic(attempts: List<Attempt>, targetSpeedMs: Long): Boolean {
        val window = 50
        if (attempts.size < window) return false
        val recent = attempts.take(window)
        // Assisted attempts don't count toward automatic qualification.
        val unassisted = recent.filterNot { it.assisted }
        if (unassisted.size < window) return false
        val accuracy = unassisted.count { it.correct }.toDouble() / unassisted.size
        if (accuracy < 0.95) return false
        val avgSpeed = unassisted.map { it.answerTimeMs }.average()
        if (avgSpeed >= targetSpeedMs) return false
        val distinctDays = unassisted.map { it.epochDay }.distinct().size
        return distinctDays >= 3
    }
}
