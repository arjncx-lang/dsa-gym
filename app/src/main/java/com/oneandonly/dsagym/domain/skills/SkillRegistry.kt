package com.oneandonly.dsagym.domain.skills

/**
 * The taxonomy is built on cognitive skills, not on Python topics.
 *
 * Two rules decide what lives here, and both are load bearing:
 *
 *  1. A category exists only if it answers its own sentence of "after mastering this, what can
 *     the player now do automatically". Two categories with the same answer are the same muscle
 *     wearing two names, and get merged. That is why Become RAM and CPU Simulator are one
 *     Computer Simulator, and why English Translator and Story Translator are one Translation
 *     Brain: translating code to English and English to code is one skill, run in two directions.
 *
 *  2. A skill exists only if a drill exists for it. A node nobody can play is a promise, not a
 *     feature, so there are none left here.
 *
 * The category's own sentence is its BrainMap payoff. If you add a category, write that sentence
 * first. If you cannot write one that no other category already owns, you have found a merge.
 */
object SkillRegistry {

    // Foundation
    const val CATEGORY_VARIABLE_MEMORY = "Variable Memory"
    const val CATEGORY_WORKING_MEMORY = "Working Memory"
    const val CATEGORY_ASSIGNMENT = "Assignment Brain"
    const val CATEGORY_OPERATOR = "Operator Brain"
    const val CATEGORY_ARITHMETIC = "Arithmetic Brain"
    const val CATEGORY_COMPARISON = "Comparison Brain"
    const val CATEGORY_BOOLEAN = "Boolean Brain"

    // Collections
    const val CATEGORY_ARRAY = "Array Brain"
    const val CATEGORY_LENGTH = "Length Brain"
    const val CATEGORY_RANGE = "Range Brain"
    const val CATEGORY_LOOP = "Loop Brain"
    const val CATEGORY_STRING = "String Brain"
    const val CATEGORY_LIST_METHOD = "List Method Brain"
    const val CATEGORY_DICT = "Dictionary Brain"
    const val CATEGORY_TUPLE = "Tuple Brain"

    // Control flow
    const val CATEGORY_CONDITION = "Condition Brain"
    const val CATEGORY_WHILE = "While Brain"
    const val CATEGORY_NESTED_LOOP = "Nested Loop Brain"
    const val CATEGORY_FUNCTION = "Function Brain"

    // Thinking
    const val CATEGORY_ACCUMULATOR = "Accumulator Brain"
    const val CATEGORY_SUBSTITUTION = "Substitution Brain"
    const val CATEGORY_EXPRESSION = "Expression Brain"
    const val CATEGORY_SIMULATOR = "Computer Simulator"
    const val CATEGORY_PREDICTION = "Prediction Brain"
    const val CATEGORY_TRANSLATION = "Translation Brain"
    const val CATEGORY_DEBUGGER = "Debugger Brain"

    // Algorithms
    const val CATEGORY_SLIDING_WINDOW = "Sliding Window"
    const val CATEGORY_TWO_POINTERS = "Two Pointers"
    const val CATEGORY_PREFIX_SUM = "Prefix Sum"
    const val CATEGORY_HASH_MAP = "Hash Maps"
    const val CATEGORY_BINARY_SEARCH = "Binary Search"
    const val CATEGORY_TREES = "Trees"
    const val CATEGORY_GRAPHS = "Graphs"

    const val SKILL_INDEX = "array.index"
    const val SKILL_VALUE = "array.value"
    const val SKILL_INDEX_VS_VALUE = "array.index_vs_value"

    /** A category owns an emoji and a shelf. The skills inside it own the drills. */
    data class CategoryDefinition(
        val name: String,
        val emoji: String,
        val group: SkillGroup
    )

    val categories: List<CategoryDefinition> = listOf(
        CategoryDefinition(CATEGORY_VARIABLE_MEMORY, "📦", SkillGroup.FOUNDATION),
        CategoryDefinition(CATEGORY_WORKING_MEMORY, "🧠", SkillGroup.FOUNDATION),
        CategoryDefinition(CATEGORY_ASSIGNMENT, "✍️", SkillGroup.FOUNDATION),
        CategoryDefinition(CATEGORY_OPERATOR, "🔣", SkillGroup.FOUNDATION),
        CategoryDefinition(CATEGORY_ARITHMETIC, "➕", SkillGroup.FOUNDATION),
        CategoryDefinition(CATEGORY_COMPARISON, "⚖️", SkillGroup.FOUNDATION),
        CategoryDefinition(CATEGORY_BOOLEAN, "🔀", SkillGroup.FOUNDATION),

        CategoryDefinition(CATEGORY_ARRAY, "📚", SkillGroup.COLLECTIONS),
        CategoryDefinition(CATEGORY_LENGTH, "📏", SkillGroup.COLLECTIONS),
        CategoryDefinition(CATEGORY_RANGE, "🔁", SkillGroup.COLLECTIONS),
        CategoryDefinition(CATEGORY_LOOP, "🔄", SkillGroup.COLLECTIONS),
        CategoryDefinition(CATEGORY_STRING, "🔤", SkillGroup.COLLECTIONS),
        CategoryDefinition(CATEGORY_LIST_METHOD, "🧰", SkillGroup.COLLECTIONS),
        CategoryDefinition(CATEGORY_DICT, "🗝️", SkillGroup.COLLECTIONS),
        CategoryDefinition(CATEGORY_TUPLE, "📌", SkillGroup.COLLECTIONS),

        CategoryDefinition(CATEGORY_CONDITION, "🚦", SkillGroup.CONTROL_FLOW),
        CategoryDefinition(CATEGORY_WHILE, "♾️", SkillGroup.CONTROL_FLOW),
        CategoryDefinition(CATEGORY_NESTED_LOOP, "🌀", SkillGroup.CONTROL_FLOW),
        CategoryDefinition(CATEGORY_FUNCTION, "📞", SkillGroup.CONTROL_FLOW),

        CategoryDefinition(CATEGORY_ACCUMULATOR, "🪙", SkillGroup.THINKING),
        CategoryDefinition(CATEGORY_SUBSTITUTION, "🔍", SkillGroup.THINKING),
        CategoryDefinition(CATEGORY_EXPRESSION, "🧩", SkillGroup.THINKING),
        CategoryDefinition(CATEGORY_SIMULATOR, "🖥️", SkillGroup.THINKING),
        CategoryDefinition(CATEGORY_PREDICTION, "🔮", SkillGroup.THINKING),
        CategoryDefinition(CATEGORY_TRANSLATION, "📖", SkillGroup.THINKING),
        CategoryDefinition(CATEGORY_DEBUGGER, "🐞", SkillGroup.THINKING),

        CategoryDefinition(CATEGORY_SLIDING_WINDOW, "🪟", SkillGroup.ALGORITHMS),
        CategoryDefinition(CATEGORY_TWO_POINTERS, "↔️", SkillGroup.ALGORITHMS),
        CategoryDefinition(CATEGORY_PREFIX_SUM, "🧾", SkillGroup.ALGORITHMS),
        CategoryDefinition(CATEGORY_HASH_MAP, "🗺️", SkillGroup.ALGORITHMS),
        CategoryDefinition(CATEGORY_BINARY_SEARCH, "🔍", SkillGroup.ALGORITHMS),
        CategoryDefinition(CATEGORY_TREES, "🌳", SkillGroup.ALGORITHMS),
        CategoryDefinition(CATEGORY_GRAPHS, "🌐", SkillGroup.ALGORITHMS)
    )

    private fun categoryOf(name: String): CategoryDefinition =
        categories.find { it.name == name } ?: error("Unknown category: $name")

    private fun skill(
        id: String,
        name: String,
        emoji: String,
        category: String,
        load: LoadColor,
        targetSpeedMs: Long,
        prerequisiteSkillIds: List<String> = emptyList()
    ) = SkillDefinition(
        id = id,
        name = name,
        emoji = emoji,
        category = category,
        group = categoryOf(category).group,
        load = load,
        targetSpeedMs = targetSpeedMs,
        prerequisiteSkillIds = prerequisiteSkillIds
    )

    val all: List<SkillDefinition> = listOf(
        // ---------------- Foundation ----------------
        skill("var.memory_box", "Memory Box", "📦", CATEGORY_VARIABLE_MEMORY, LoadColor.ONE, 3000),

        skill("wm.hold_that_number", "Hold That Number", "🌪", CATEGORY_WORKING_MEMORY, LoadColor.THREE, 4500),

        skill("assign.old_new", "Old to New Value", "➡️", CATEGORY_ASSIGNMENT, LoadColor.ONE, 3000),

        skill("op.symbol_match", "Symbol Match", "🔣", CATEGORY_OPERATOR, LoadColor.ONE, 2500),

        skill("arith.speed", "Speed Arithmetic", "⚡", CATEGORY_ARITHMETIC, LoadColor.ONE, 2000),
        skill("arith.missing_operator", "Missing Operator", "❓", CATEGORY_ARITHMETIC, LoadColor.TWO, 3000),
        skill("arith.complete_equation", "Complete Equation", "🧩", CATEGORY_ARITHMETIC, LoadColor.TWO, 3000),

        skill("comp.true_false", "True or False", "⚖️", CATEGORY_COMPARISON, LoadColor.ONE, 2500),

        skill("bool.truth_table", "Truth Table", "🔀", CATEGORY_BOOLEAN, LoadColor.TWO, 3000,
            prerequisiteSkillIds = listOf("comp.true_false")),
        skill("bool.short_circuit", "Short Circuit", "⚡", CATEGORY_BOOLEAN, LoadColor.THREE, 4000,
            prerequisiteSkillIds = listOf("bool.truth_table")),

        // ---------------- Collections ----------------
        skill(SKILL_INDEX_VS_VALUE, "Index vs Value", "🔀", CATEGORY_ARRAY, LoadColor.TWO, 2500),
        skill(SKILL_INDEX, "Index Hunter", "🏹", CATEGORY_ARRAY, LoadColor.ONE, 3000),
        skill(SKILL_VALUE, "Value Finder", "🎯", CATEGORY_ARRAY, LoadColor.ONE, 3000),

        skill("len.count_race", "Count Race", "📏", CATEGORY_LENGTH, LoadColor.ONE, 2500),

        skill("range.runner", "Range Runner", "🚶", CATEGORY_RANGE, LoadColor.TWO, 3500,
            prerequisiteSkillIds = listOf("len.count_race")),
        skill("range.generator", "Range Generator", "🎲", CATEGORY_RANGE, LoadColor.TWO, 3500,
            prerequisiteSkillIds = listOf("len.count_race")),

        skill("loop.become_python", "Become Python", "🤖", CATEGORY_LOOP, LoadColor.THREE, 4000,
            prerequisiteSkillIds = listOf(SKILL_INDEX, "range.runner")),
        skill("loop.next_position", "Next Position", "▶️", CATEGORY_LOOP, LoadColor.THREE, 3500,
            prerequisiteSkillIds = listOf(SKILL_INDEX, "range.runner")),
        skill("loop.find_numbers_position", "Find numbers[position]", "🔎", CATEGORY_LOOP, LoadColor.THREE, 4000,
            prerequisiteSkillIds = listOf(SKILL_INDEX_VS_VALUE)),

        skill("str.char_hunter", "Char Hunter", "🔤", CATEGORY_STRING, LoadColor.TWO, 3500,
            prerequisiteSkillIds = listOf(SKILL_INDEX_VS_VALUE)),
        skill("str.slicer", "Slicer", "✂️", CATEGORY_STRING, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("str.char_hunter")),

        skill("list.method_lab", "Method Lab", "🧰", CATEGORY_LIST_METHOD, LoadColor.TWO, 4000,
            prerequisiteSkillIds = listOf(SKILL_INDEX_VS_VALUE)),
        skill("list.mutation_trace", "Mutation Trace", "🧪", CATEGORY_LIST_METHOD, LoadColor.THREE, 5000,
            prerequisiteSkillIds = listOf("list.method_lab")),

        skill("dict.key_lookup", "Key Lookup", "🗝️", CATEGORY_DICT, LoadColor.TWO, 3500),
        skill("dict.counter", "Word Counter", "🔢", CATEGORY_DICT, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("dict.key_lookup", "acc.piggy_bank")),

        skill("tuple.locked_box", "Locked Box", "📌", CATEGORY_TUPLE, LoadColor.TWO, 3500),
        skill("tuple.unpack", "Unpack", "🎁", CATEGORY_TUPLE, LoadColor.TWO, 3500,
            prerequisiteSkillIds = listOf("tuple.locked_box")),

        // ---------------- Control flow ----------------
        skill("cond.which_branch", "Which Branch Runs", "🚦", CATEGORY_CONDITION, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("comp.true_false")),
        skill("cond.elif_chain", "Elif Chain", "🪜", CATEGORY_CONDITION, LoadColor.THREE, 5000,
            prerequisiteSkillIds = listOf("cond.which_branch")),

        skill("while.stop_the_loop", "Stop the Loop", "🛑", CATEGORY_WHILE, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("comp.true_false", "acc.piggy_bank")),
        skill("while.forever", "Forever or Not", "♾️", CATEGORY_WHILE, LoadColor.FOUR, 5000,
            prerequisiteSkillIds = listOf("while.stop_the_loop")),

        skill("nested.grid_walker", "Grid Walker", "🌀", CATEGORY_NESTED_LOOP, LoadColor.FOUR, 5000,
            prerequisiteSkillIds = listOf("loop.become_python")),
        skill("nested.pair_counter", "Pair Counter", "🔢", CATEGORY_NESTED_LOOP, LoadColor.FOUR, 5500,
            prerequisiteSkillIds = listOf("nested.grid_walker")),

        skill("func.call_return", "Call and Return", "📞", CATEGORY_FUNCTION, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("sim.cpu")),
        skill("func.parameters", "Parameter Passing", "🎚️", CATEGORY_FUNCTION, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("func.call_return")),
        skill("func.scope", "Scope Game", "🚪", CATEGORY_FUNCTION, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("func.call_return")),

        // ---------------- Thinking ----------------
        skill("acc.piggy_bank", "Piggy Bank", "🐷", CATEGORY_ACCUMULATOR, LoadColor.TWO, 3500,
            prerequisiteSkillIds = listOf("assign.old_new")),
        // The compound rep. It needs the running total AND the lookup to be automatic on their
        // own, because it asks for both inside a single beat.
        skill("acc.sum_as_you_go", "Sum As You Go", "🔋", CATEGORY_ACCUMULATOR, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("acc.piggy_bank", "loop.find_numbers_position")),

        skill("sub.replace_everything", "Replace Everything", "🔍", CATEGORY_SUBSTITUTION, LoadColor.THREE, 4000),

        skill("expr.runs_first", "Which Part Runs First", "🎯", CATEGORY_EXPRESSION, LoadColor.THREE, 4500,
            prerequisiteSkillIds = listOf("sub.replace_everything")),
        skill("expr.step_counter", "Step Counter", "🪜", CATEGORY_EXPRESSION, LoadColor.THREE, 5000,
            prerequisiteSkillIds = listOf("expr.runs_first")),
        skill("expr.inside_out", "Inside Out", "🧩", CATEGORY_EXPRESSION, LoadColor.FOUR, 5500,
            prerequisiteSkillIds = listOf("expr.runs_first")),

        skill("sim.cpu", "Become CPU", "⚙️", CATEGORY_SIMULATOR, LoadColor.FOUR, 5000,
            prerequisiteSkillIds = listOf("sub.replace_everything")),
        skill("sim.ram", "Become RAM", "🖥", CATEGORY_SIMULATOR, LoadColor.FOUR, 5000,
            prerequisiteSkillIds = listOf("sub.replace_everything")),

        skill("pred.mental_replay", "Mental Replay", "👁", CATEGORY_PREDICTION, LoadColor.FOUR, 5000),

        skill("trans.both_ways", "Translate Both Ways", "📖", CATEGORY_TRANSLATION, LoadColor.THREE, 5000),

        skill("debug.bug_hunter", "Bug Hunter", "🐞", CATEGORY_DEBUGGER, LoadColor.FOUR, 5500,
            prerequisiteSkillIds = listOf("sub.replace_everything")),

        // ---------------- Algorithms ----------------
        skill("algo.window_slider", "Window Slider", "↔️", CATEGORY_SLIDING_WINDOW, LoadColor.FOUR, 6000,
            prerequisiteSkillIds = listOf(SKILL_INDEX_VS_VALUE, "loop.become_python", "acc.piggy_bank", "sub.replace_everything")),
        skill("algo.window_builder", "Window Builder", "🪟", CATEGORY_SLIDING_WINDOW, LoadColor.THREE, 5000,
            prerequisiteSkillIds = listOf("acc.piggy_bank")),

        skill("algo.pointer_pinch", "Pointer Pinch", "↔️", CATEGORY_TWO_POINTERS, LoadColor.FOUR, 6000,
            prerequisiteSkillIds = listOf(SKILL_INDEX_VS_VALUE, "comp.true_false")),

        skill("algo.prefix_builder", "Prefix Builder", "🧾", CATEGORY_PREFIX_SUM, LoadColor.FOUR, 6000,
            prerequisiteSkillIds = listOf("acc.piggy_bank")),

        skill("algo.count_keeper", "Count Keeper", "🗺️", CATEGORY_HASH_MAP, LoadColor.FOUR, 6000,
            prerequisiteSkillIds = listOf("dict.counter")),

        skill("algo.halve_it", "Halve It", "🔍", CATEGORY_BINARY_SEARCH, LoadColor.FOUR, 6000,
            prerequisiteSkillIds = listOf(SKILL_INDEX_VS_VALUE, "arith.speed")),

        skill("algo.tree_walk", "Tree Walk", "🌳", CATEGORY_TREES, LoadColor.FOUR, 6500,
            prerequisiteSkillIds = listOf("func.call_return")),

        skill("algo.bfs_dfs", "BFS or DFS", "🌐", CATEGORY_GRAPHS, LoadColor.FOUR, 6500,
            prerequisiteSkillIds = listOf("algo.tree_walk"))
    )

    fun byId(id: String): SkillDefinition? = all.find { it.id == id }

    fun categoryEmoji(category: String): String =
        categories.find { it.name == category }?.emoji ?: "🧠"

    fun groupOf(category: String): SkillGroup =
        categories.find { it.name == category }?.group ?: SkillGroup.FOUNDATION

    fun groupedByCategory(): Map<String, List<SkillDefinition>> = all.groupBy { it.category }
}