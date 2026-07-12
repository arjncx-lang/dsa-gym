package com.oneandonly.dsagym.games.common

data class Question(
    val prompt: String,
    val options: List<String>,
    val correctAnswer: String,
    /** The data the question refers to. Shown on wrong answers and stored on mistake cards. */
    val memoryState: String,
    val invisibleSteps: List<String>,
    val substitutionSteps: List<String>,
    /**
     * One line per wrong option, naming the misconception that produces exactly that option.
     * A wrong answer is a diagnosis, not a buzzer: the player has to leave knowing which step of
     * their own reasoning was the broken one.
     */
    val wrongAnswerNotes: Map<String, String> = emptyMap(),
    /** Said when a randomised filler option carries no misconception of its own. */
    val genericWrongNote: String = "",
    /** Numbers laid out as boxes, for array-style questions. */
    val visualArray: List<Int>? = null,
    /** One emoji per array slot, so positions are visually distinct objects, not just digits. */
    val visualEmojis: List<String>? = null,
    /** Named memory boxes shown above the question, e.g. x = 5, y = 9. */
    val memoryBoxes: List<MemoryBox>? = null,
    /** Code lines shown in a monospace block. */
    val codeLines: List<String>? = null
) {
    /** Why the option the player actually tapped is wrong. Never blank. */
    fun noteFor(option: String): String = wrongAnswerNotes[option] ?: genericWrongNote
}

data class MemoryBox(val name: String, val value: String, val emoji: String)
