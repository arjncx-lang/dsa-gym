package com.oneandonly.dsagym.domain.skills

enum class LoadColor(val emoji: String) {
    ONE("🟢"),
    TWO("🟡"),
    THREE("🟠"),
    FOUR("🔴")
}

/**
 * The five stages of the gym, in the order a beginner has to climb them.
 * A group is a shelf for categories; the training unit is still the category.
 */
enum class SkillGroup(val title: String, val emoji: String, val blurb: String) {
    FOUNDATION("Foundation", "🟢", "Reading a single line without guessing."),
    COLLECTIONS("Collections", "🔵", "Data with more than one thing in it."),
    CONTROL_FLOW("Control Flow", "🟡", "Deciding which lines run, and how often."),
    THINKING("Thinking", "🟣", "Running code in your head instead of reading it."),
    ALGORITHMS("Algorithms", "🔴", "Every muscle above, finally used together.")
}

data class SkillDefinition(
    val id: String,
    val name: String,
    val emoji: String,
    val category: String,
    val group: SkillGroup,
    val load: LoadColor,
    val targetSpeedMs: Long,
    val prerequisiteSkillIds: List<String> = emptyList()
)