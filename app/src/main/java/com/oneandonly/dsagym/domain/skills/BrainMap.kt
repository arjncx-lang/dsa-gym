package com.oneandonly.dsagym.domain.skills

/**
 * The honest answer to "why am I playing this game".
 *
 * Each entry names the mental failure a beginner actually hits, the muscle that fixes it,
 * and what it feels like once the muscle is automatic. The games are looked up from the
 * catalog by category, so this never drifts out of sync with what is actually playable.
 *
 * The payoff line is the load bearing one. It is the category's answer to:
 *
 *     "After mastering this, what can the player now do automatically?"
 *
 * Every category must own a different answer. If two payoffs say the same thing, the two
 * categories are one muscle wearing two names, and they get merged. That is the whole reason
 * Computer Simulator and Translation Brain are each a single category rather than a pair.
 */
data class BrainMapEntry(
    val category: String,
    val emoji: String,
    /** The moment things break, in the learner's own words. */
    val problem: String,
    /** What the reps physically build. */
    val muscle: String,
    /** What it feels like after the muscle is automatic. Must be unique across categories. */
    val payoff: String
)

object BrainMap {

    val entries: List<BrainMapEntry> = listOf(
        // ---------------- 🟢 Foundation ----------------
        BrainMapEntry(
            SkillRegistry.CATEGORY_VARIABLE_MEMORY, "📦",
            problem = "You read x = 5 and move on, but three lines later you have no idea what x holds.",
            muscle = "Seeing a variable as a labelled box in memory, not a word on a page.",
            payoff = "You can pause any line and name every value that exists right now."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_WORKING_MEMORY, "🧠",
            problem = "x = 10 becomes 13 becomes 18 and somewhere in there you lose the thread.",
            muscle = "Holding and updating several values across lines without writing them down.",
            payoff = "Tracing code stops feeling like juggling."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_ASSIGNMENT, "✍️",
            problem = "You read = as maths equals, so total = total + 1 looks like nonsense.",
            muscle = "Reading = as: work out the right side, then replace the old value.",
            payoff = "total = total + data[i] reads like a sentence, not a riddle."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_OPERATOR, "🔣",
            problem = "The symbols blur together: = == [ ] ( ) : , and the dot.",
            muscle = "Each symbol gets its own meaning, drilled on its own.",
            payoff = "Punctuation stops being noise and starts being instructions."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_ARITHMETIC, "➕",
            problem = "You can do the maths, but doing it mid-trace costs so much attention you lose the code.",
            muscle = "Arithmetic fast enough to be free, including % and //.",
            payoff = "The numbers cost you nothing, so all your focus stays on the logic."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_COMPARISON, "⚖️",
            problem = "You hesitate on whether a condition is True, so every if is a guess.",
            muscle = "Instantly resolving a single comparison to True or False.",
            payoff = "Any comparison lands on True or False without a pause."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_BOOLEAN, "🔀",
            problem = "One comparison is fine. Then you meet (x > 5) and not (y == 2) and it all collapses.",
            muscle = "Resolving each side alone, then combining with and, or, not.",
            payoff = "You can collapse a long condition into one True or False, in one pass."
        ),

        // ---------------- 🔵 Collections ----------------
        BrainMapEntry(
            SkillRegistry.CATEGORY_ARRAY, "📚",
            problem = "The classic killer: you are asked for the INDEX and you answer with the VALUE.",
            muscle = "Position and contents become two separate things that never blur.",
            payoff = "data[3] instantly means: go to position 3, grab what is stored there."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_LENGTH, "📏",
            problem = "Off by one. len is 5 so you loop to 5, and it crashes.",
            muscle = "Length counts from 1, indexes count from 0, and you feel the gap.",
            payoff = "The last index is length minus one, without stopping to think."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_RANGE, "🔁",
            problem = "You expect range(5) to include 5. It never does.",
            muscle = "Knowing exactly which numbers come out, and which never do.",
            payoff = "Loop bounds stop being trial and error."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_LOOP, "🔄",
            problem = "You do not know who moves position, so you try to move it yourself.",
            muscle = "Becoming the interpreter: the loop advances position, you never assign it.",
            payoff = "You can step through a loop in your head and predict every pass."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_STRING, "🔤",
            problem = "You treat a string as one solid thing, so word[0] and word[2:5] feel like new magic.",
            muscle = "Seeing a string as a list of characters that indexes and slices from 0.",
            payoff = "Every array muscle you already own works on text, unchanged."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_LIST_METHOD, "🧰",
            problem = "append, pop, insert, remove. You know the words but not what the list looks like after.",
            muscle = "Redrawing the list after every method, including the items that shifted.",
            payoff = "You can name the exact contents of a list after any method touches it."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_DICT, "🗝️",
            problem = "You reach for scores[0] on a dict, because index is the only lookup you know.",
            muscle = "Looking up by KEY, where there is no order and no position at all.",
            payoff = "You reach for a name instead of a number, and counting problems get easy."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_TUPLE, "📌",
            problem = "A tuple looks like a list with different brackets, so you try to change one and it explodes.",
            muscle = "Knowing a tuple is frozen, and that unpacking matches by position.",
            payoff = "You know instantly whether a line will be allowed to change the data."
        ),

        // ---------------- 🟡 Control Flow ----------------
        BrainMapEntry(
            SkillRegistry.CATEGORY_CONDITION, "🚦",
            problem = "You read every branch of an if as though all of them run.",
            muscle = "Resolving the condition first, then running ONLY the branch that won.",
            payoff = "You can point at the exact lines that will run, and the ones that never will."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_WHILE, "♾️",
            problem = "Your loop runs forever, or one time too few, and you cannot see why.",
            muscle = "Checking the condition BEFORE each pass, and asking what pushes it towards False.",
            payoff = "You can count the passes, and spot an infinite loop before you run it."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_NESTED_LOOP, "🌀",
            problem = "A loop inside a loop, and you cannot say how many times the inside actually runs.",
            muscle = "The inner loop runs FULLY on every single pass of the outer one.",
            payoff = "You can count the total passes of nested loops without tracing them all."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_FUNCTION, "📞",
            problem = "The code jumps into a function and you lose track of what went in and what came back.",
            muscle = "Following one value in through the parameters, and one value out through return.",
            payoff = "A function call becomes one value you can substitute, not a place you get lost."
        ),

        // ---------------- 🟣 Thinking ----------------
        BrainMapEntry(
            SkillRegistry.CATEGORY_ACCUMULATOR, "🪙",
            problem = "total = total + x looks circular, like the line is defining itself.",
            muscle = "Seeing that total simply remembers the previous answer.",
            payoff = "Running totals, counters, and sums all become the same one idea."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_SUBSTITUTION, "🔍",
            problem = "A line stays abstract because you never replace its parts with real values.",
            muscle = "Expanding a line one arrow at a time: 9 + data[2] becomes 9 + 8 becomes 17.",
            payoff = "Abstraction disappears. Every line becomes numbers you can see."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_EXPRESSION, "🧩",
            problem = "window = window - data[pos - k] + data[pos] is a wall. You do not know where to even start.",
            muscle = "Finding the innermost piece and resolving outwards, with = always running last.",
            payoff = "You can break any long line into an order, and start at the right end of it."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_SIMULATOR, "🖥️",
            problem = "You read code instead of running it, so you never catch what it truly does.",
            muscle = "Being the RAM and the CPU: execute one line, update memory, repeat.",
            payoff = "You stop guessing what code does, because you just ran it yourself."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_PREDICTION, "🔮",
            problem = "You run code to find out what it does, which teaches recognition, not understanding.",
            muscle = "Committing to an answer before the reveal, from memory alone.",
            payoff = "You know what the output is before you press run."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_TRANSLATION, "📖",
            problem = "You can read a line but you cannot say out loud what it does.",
            muscle = "Moving freely between English and code, in both directions.",
            payoff = "You can describe any line in plain words, and write any plain sentence as code."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_DEBUGGER, "🐞",
            problem = "It printed the wrong number and you have no idea where it went wrong.",
            muscle = "Comparing what should have happened against what did.",
            payoff = "A wrong value becomes a clue, not a wall."
        ),

        // ---------------- 🔴 Algorithms ----------------
        BrainMapEntry(
            SkillRegistry.CATEGORY_SLIDING_WINDOW, "🪟",
            problem = "Sliding Window feels impossible, so you assume the algorithm is the hard part.",
            muscle = "One value leaves, one enters, and the total is repaired instead of rebuilt.",
            payoff = "The algorithm was never hard. The hidden prerequisites were."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_TWO_POINTERS, "↔️",
            problem = "Two indexes moving at once, and you cannot say which one should move, or why.",
            muscle = "Letting the comparison decide the move: too small, move left. Too big, move right.",
            payoff = "You know which pointer to move, and why sorting had to come first."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_PREFIX_SUM, "🧾",
            problem = "Asked for the sum of a range, you loop over it again. And again. And again.",
            muscle = "Precomputing the running totals once, then subtracting to peel off the front.",
            payoff = "Any range sum becomes one subtraction instead of a loop."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_HASH_MAP, "🗺️",
            problem = "To count things you scan the whole list once per item, and it takes forever.",
            muscle = "One pass, bumping each item's own key as you meet it.",
            payoff = "Counting and lookups take one walk through the data, not one walk per question."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_BINARY_SEARCH, "🔍",
            problem = "You search a sorted array the same way you search an unsorted one: from the left.",
            muscle = "Comparing to the middle, and throwing away the half that cannot hold the answer.",
            payoff = "One comparison deletes half the array, and you can say exactly which half."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_TREES, "🌳",
            problem = "Preorder, inorder, postorder are three words that all sound like the same walk.",
            muscle = "Placing the node before, between, or after its children, and following that rule down.",
            payoff = "You can produce any traversal order from the shape of the tree alone."
        ),
        BrainMapEntry(
            SkillRegistry.CATEGORY_GRAPHS, "🌐",
            problem = "BFS and DFS are just two acronyms until you have to say which node comes next.",
            muscle = "A queue finishes a level before going deeper. A stack dives as deep as it can.",
            payoff = "You can name the visit order, and pick the search that suits the question."
        )
    )

    fun byCategory(category: String): BrainMapEntry? = entries.find { it.category == category }
}