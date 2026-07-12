package com.oneandonly.dsagym.games.common

import com.oneandonly.dsagym.domain.skills.LoadColor

data class GameDefinition(
    val id: String,
    val skillId: String,
    val title: String,
    val emoji: String,
    val load: LoadColor,
    val targetSpeedMs: Long,
    /** What you do, in a handful of words. */
    val description: String,
    /** The one thing it fixes in your head. */
    val whyItHelps: String,
    /**
     * The face of its category: the drill a player thinks of when they hear the category name,
     * and the one that gets played if they just tap the category. Exactly one per category.
     * The rest of the category reinforces the same muscle from a different angle.
     */
    val isFlagship: Boolean,
    val generator: () -> Question
)

/** How far a single exercise has been drilled, and whether it is automatic yet. */
data class GameMastery(
    val attempts: Int,
    val correct: Int,
    val distinctDays: Int
) {
    val accuracy: Int get() = if (attempts == 0) 0 else (correct * 100) / attempts

    /** 0f..1f ring fill. Reps are the road, so the ring tracks reps toward the automatic bar. */
    val progress: Float get() = (attempts / REPS_FOR_AUTOMATIC.toFloat()).coerceIn(0f, 1f)

    val isMastered: Boolean
        get() = attempts >= REPS_FOR_AUTOMATIC && accuracy >= 95 && distinctDays >= 3

    val level: MasteryLevel
        get() = when {
            isMastered -> MasteryLevel.AUTOMATIC
            attempts == 0 -> MasteryLevel.UNTOUCHED
            attempts >= 40 && accuracy >= 90 -> MasteryLevel.STRONG
            attempts >= 20 && accuracy >= 80 -> MasteryLevel.BUILDING
            else -> MasteryLevel.WARMING
        }

    /** The honest one line answer to "have I mastered this yet". */
    val statusLine: String
        get() = when (level) {
            MasteryLevel.UNTOUCHED -> "Not started"
            MasteryLevel.WARMING -> "Warming up"
            MasteryLevel.BUILDING -> "Building"
            MasteryLevel.STRONG -> "Nearly automatic"
            MasteryLevel.AUTOMATIC -> "Automatic"
        }

    companion object {
        const val REPS_FOR_AUTOMATIC = 50
        val EMPTY = GameMastery(0, 0, 0)
    }
}

enum class MasteryLevel { UNTOUCHED, WARMING, BUILDING, STRONG, AUTOMATIC }
