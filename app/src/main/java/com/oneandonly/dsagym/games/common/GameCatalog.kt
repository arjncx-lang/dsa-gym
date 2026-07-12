package com.oneandonly.dsagym.games.common

import com.oneandonly.dsagym.domain.skills.SkillRegistry
import kotlin.random.Random

/**
 * Every skill gets one focused, randomly generated drill.
 *
 * Two rules every generator here must obey, because breaking them kills the training value:
 *  1. The correct answer must move. If a game can be beaten by tapping the same thing every
 *     time, it trains recognition of the option, not the mental step.
 *  2. The prompt plus memoryState must be enough to answer the question on its own, since a
 *     mistake card replays exactly that pair with no game screen around it.
 *
 * A third rule governs the catalog as a whole: exactly one game per category is the flagship,
 * the face of that category. Everything else in the category trains the same muscle from a
 * different angle. If a game does not train its category's muscle, it is in the wrong category.
 */
object GameCatalog {

    private fun speed(skillId: String) = SkillRegistry.byId(skillId)!!.targetSpeedMs
    private fun load(skillId: String) = SkillRegistry.byId(skillId)!!.load

    private val ITEM_EMOJIS = listOf("🍎", "🍌", "🍇", "🍒", "🥝", "🍑", "🍋", "🍉")
    private val BOX_EMOJIS = listOf("📦", "🎁", "🗃", "🧰", "🎒")
    private val VAR_NAMES = listOf("x", "y", "count", "score", "total", "n")

    /** Every letter distinct, so "which index holds this letter" can only have one answer. */
    private val WORDS = listOf("python", "code", "stack", "index", "logic", "brain", "value", "debug")

    private fun q(
        prompt: String,
        correct: Any,
        options: List<Any>,
        memoryState: String,
        steps: List<String>,
        subs: List<String> = listOf(correct.toString()),
        /**
         * Every generator must say what a wrong tap MEANS. genericWrong covers the randomised
         * filler options, which carry no misconception of their own; wrong names the ones that do,
         * and those are the options worth having.
         */
        genericWrong: String,
        wrong: Map<Any, String> = emptyMap(),
        visualArray: List<Int>? = null,
        visualEmojis: List<String>? = null,
        memoryBoxes: List<MemoryBox>? = null,
        codeLines: List<String>? = null
    ) = Question(
        prompt = prompt,
        options = options.map { it.toString() }.distinct().shuffled(),
        correctAnswer = correct.toString(),
        memoryState = memoryState,
        invisibleSteps = steps,
        substitutionSteps = subs,
        wrongAnswerNotes = wrong
            .map { it.key.toString() to it.value }
            .filter { it.first != correct.toString() }
            .toMap(),
        genericWrongNote = genericWrong,
        visualArray = visualArray,
        visualEmojis = visualEmojis,
        memoryBoxes = memoryBoxes,
        codeLines = codeLines
    )

    /**
     * Distractors must be plausible. A negative option next to a positive answer is a free
     * elimination, so the range is clamped at zero unless the answer itself is negative.
     */
    private fun distractInts(correct: Int, range: IntRange, count: Int = 3): List<Int> {
        val low = if (correct < 0) range.first else maxOf(0, range.first)
        val safe = low..maxOf(low + count, range.last)
        val set = mutableSetOf(correct)
        var guard = 0
        while (set.size < count + 1 && guard++ < 200) set.add(safe.random())
        var filler = correct + 1
        while (set.size < count + 1) set.add(filler++)
        return set.toList()
    }

    private fun emojisFor(size: Int) = ITEM_EMOJIS.shuffled().take(size)

    private fun boxEmojis(count: Int) = BOX_EMOJIS.shuffled().take(count)

    /**
     * A box whose value is still unknown to the player. Showing the box but hiding the number
     * is what keeps the code line, not the picture, as the thing being read.
     */
    private fun unknownBox(name: String, emoji: String) = MemoryBox(name, "?", emoji)

    private val YES = "Yes ✅"
    private val NO = "No ❌"
    private val TRUE = "True ✅"
    private val FALSE = "False ❌"

    private fun bool(value: Boolean) = if (value) TRUE else FALSE
    private fun yesNo(value: Boolean) = if (value) YES else NO

    // ---------------- Variable Memory ----------------
    private fun memoryBox(): Question {
        val count = (2..3).random()
        val names = VAR_NAMES.shuffled().take(count)
        val values = List(count) { (1..50).random() }
        val emojis = boxEmojis(count)
        val target = names.indices.random()
        // Code first, then the memory it produced, so the line and the box are always linked.
        val code = names.indices.map { "${names[it]} = ${values[it]}" }
        val boxes = names.indices.map { MemoryBox(names[it], values[it].toString(), emojis[it]) }
        // The other boxes are the distractors that matter: reaching into the wrong box is the
        // whole failure this drill exists to catch.
        val otherBoxes = names.indices.filter { it != target }
            .associate { values[it] as Any to "That is what ${names[it]} holds. The question asked for ${names[target]}, which is a different box." }
        return q(
            "What is inside ${names[target]}?",
            values[target],
            distractInts(values[target], 1..50) + values,
            code.joinToString(", "),
            listOf(
                "The line ${code[target]} put a value into the box named ${names[target]}",
                "Find that box and read it",
                "${names[target]} holds ${values[target]}"
            ),
            genericWrong = "No line ever put that number into ${names[target]}. Find the line that writes to ${names[target]} and read only that one.",
            wrong = otherBoxes,
            codeLines = code,
            memoryBoxes = boxes
        )
    }

    // ---------------- Working Memory ----------------
    private fun holdThatNumber(): Question {
        val emojis = boxEmojis(3)
        val a = (1..10).random(); val b = (1..10).random(); val c = a + b
        val newA = (1..10).random()
        val code = listOf("a = $a", "b = $b", "c = a + b", "a = $newA")
        val askC = Random.nextBoolean()
        val target = if (askC) "c" else "a"
        val answer = if (askC) c else newA
        // The killer distractor is newA + b: the player who thinks c re-computes itself when a
        // changes. It is the exact misconception the drill hunts, so it is always on the board.
        val recomputed = newA + b
        return q(
            "What is $target now?",
            answer,
            distractInts(answer, 1..30) + listOf(a, b, c, newA, recomputed),
            code.joinToString(", "),
            listOf(
                if (askC) "c was computed once and frozen at $c" else "a was overwritten to $newA on the last line",
                "Changing a later does not recompute c",
                "$target = $answer"
            ),
            genericWrong = "No line ever leaves that number in $target. Redraw all three boxes after every single line.",
            wrong = mapOf(
                recomputed as Any to "That is $newA + $b: you re-ran c = a + b with the NEW a. c was worked out once, back when a was still $a, and it has been frozen at $c ever since.",
                a as Any to "That was a's value before the last line overwrote it with $newA.",
                newA as Any to (if (askC) "That is a's new value. The question asked for c, which never moved." else "That IS a. Read the question again."),
                c as Any to (if (askC) "That is c." else "That is c, not a. c was computed from a, but it is a separate box.")
            ),
            codeLines = code,
            memoryBoxes = listOf(
                unknownBox("a", emojis[0]),
                unknownBox("b", emojis[1]),
                unknownBox("c", emojis[2])
            )
        )
    }

    // ---------------- Assignment Brain ----------------
    /**
     * The operator moves, so the drill cannot be beaten by learning "it is always plus". Both
     * halves of the same line are asked at random: the OLD value being read on the right, and the
     * NEW value that lands on the left. Seeing one line hold two different numbers at two
     * different moments is the whole muscle.
     */
    private fun oldToNewValue(): Question {
        val name = VAR_NAMES.random()
        val emoji = boxEmojis(1).first()
        val old = (5..40).random()
        // n is bounded per operator so the result never goes negative, which would make the
        // correct answer identifiable by its sign alone.
        val (op, n) = when ((0..2).random()) {
            0 -> "+" to (1..15).random()
            1 -> "-" to (1..old).random()
            else -> "*" to (2..4).random()
        }
        val fresh = when (op) { "+" -> old + n; "-" -> old - n; else -> old * n }
        val askOld = Random.nextBoolean()
        val code = listOf("$name = $old", "$name = $name $op $n")
        val answer = if (askOld) old else fresh
        return q(
            if (askOld) "On the second line, what is the OLD value being read?"
            else "What is the NEW value of $name?",
            answer,
            distractInts(answer, 1..60) + listOf(old, fresh, n),
            "$name = $old",
            listOf(
                "The right side is calculated first, using the old $name of $old",
                "Only then does $name get replaced",
                if (askOld) "The old value is $old" else "The new value is $fresh"
            ),
            listOf("$name = $name $op $n", "$name = $old $op $n", "$name = $fresh"),
            genericWrong = "That number never appears on either side of this line. The line reads $old, works out $old $op $n, and stores the result.",
            wrong = mapOf(
                (if (askOld) fresh else old) as Any to (if (askOld)
                    "That is the NEW value, the one that lands in $name after the line finishes. The question asked what the line READ before it did anything."
                else
                    "That is the OLD value. The line does not stop there: it works out $old $op $n and overwrites $name with the result."),
                n as Any to "That is just the number written in the line. $name is not replaced by $n, it is replaced by $old $op $n."
            ),
            codeLines = code,
            memoryBoxes = listOf(MemoryBox(name, "$old ➜ ?", emoji))
        )
    }

    // ---------------- Operator Brain ----------------
    /**
     * Symbol drills are generated by blanking one symbol out of a real line, so the answer
     * moves between = [ ] ( ) : , and . instead of always being the game's namesake symbol.
     */
    private data class SymbolCase(val line: String, val answer: String, val why: String)

    private fun symbolCases(): List<SymbolCase> {
        val n = (0..4).random()
        val name = VAR_NAMES.random()
        return listOf(
            SymbolCase("$name ? ${(1..9).random()}", "=", "One equals sign stores a value into $name"),
            SymbolCase("data?$n]", "[", "A square bracket opens an index lookup"),
            SymbolCase("data[$n?", "]", "The square bracket must be closed"),
            SymbolCase("print?$name)", "(", "A round bracket opens a function call"),
            SymbolCase("len($name?", ")", "The round bracket must be closed"),
            SymbolCase("for i in range($n)?", ":", "A colon opens the loop body"),
            SymbolCase("if $name > $n?", ":", "A colon opens the if body"),
            SymbolCase("[1? 2, 3]", ",", "A comma separates list items"),
            SymbolCase("text?upper()", ".", "A dot reaches into the object for a method")
        )
    }

    /** Each symbol carries its own job, so a wrong tap names the job the player picked instead. */
    private val SYMBOL_JOBS = mapOf<Any, String>(
        "=" to "= stores a value into a name. This slot is not doing a store.",
        "[" to "[ opens an index lookup into a list or string. This slot is not opening a lookup.",
        "]" to "] closes an index lookup. Nothing is waiting to be closed here.",
        "(" to "( opens a call or a group. This slot is not opening one.",
        ")" to ") closes a call or a group. Nothing is waiting to be closed here.",
        ":" to ": opens an indented block under an if, for or while. This line is not opening a block.",
        "," to ", separates items in a list or arguments in a call. There is nothing to separate here.",
        "." to ". reaches into an object for a method or an attribute. This slot is not reaching into anything."
    )

    private fun symbolDrill(): Question {
        val case = symbolCases().random()
        val options = listOf("=", "[", "]", "(", ")", ":", ",", ".")
            .filter { it != case.answer }.shuffled().take(3) + case.answer
        return q(
            "Which symbol belongs where the ? is?",
            case.answer,
            options,
            case.line,
            listOf(case.why, "Read the line as an action, then pick the symbol that performs it"),
            genericWrong = case.why,
            wrong = SYMBOL_JOBS,
            codeLines = listOf(case.line)
        )
    }

    // ---------------- Arithmetic Brain ----------------
    private fun speedArithmetic(): Question {
        val a = (2..20).random(); val b = (2..12).random()
        val op = listOf("+", "-", "*", "%", "//").random()
        val result = when (op) {
            "+" -> a + b; "-" -> a - b; "*" -> a * b
            "%" -> a % b; else -> a / b
        }
        // The two ways % and // get confused with each other are worth their own sentence, since
        // that swap is the one that survives into mid = (low + high) // 2 later.
        val quotient = a / b
        val remainder = a % b
        return q(
            "$a $op $b = ?",
            result,
            distractInts(result, (result - 8)..(result + 8)),
            "$a $op $b",
            listOf(
                when (op) {
                    "%" -> "% gives the remainder left after dividing"
                    "//" -> "// divides and throws away the remainder"
                    else -> "Apply $op to the two numbers"
                },
                "Result is $result"
            ),
            genericWrong = "That is a near miss. $a $op $b is exactly $result.",
            wrong = when (op) {
                "%" -> mapOf(quotient as Any to "That is $a // $b, how many whole times $b fits in. % asks for what is LEFT OVER after those fit, which is $remainder.")
                "//" -> mapOf(remainder as Any to "That is $a % $b, the leftover. // asks how many whole times $b fits in, which is $quotient.")
                else -> emptyMap()
            }
        )
    }

    private fun missingOperator(): Question {
        val ops = listOf("+", "-", "*", "%", "//")
        fun apply(op: String, a: Int, b: Int) = when (op) {
            "+" -> a + b; "-" -> a - b; "*" -> a * b
            "%" -> a % b; else -> a / b
        }

        // Keep drawing until exactly one operator produces the result. Otherwise the question
        // has two correct answers (4 ? 2 = 2 is satisfied by both - and //) and punishes a
        // player who reasoned correctly.
        var a: Int; var b: Int; var op: String; var result: Int
        var guard = 0
        do {
            a = (2..14).random()
            b = (2..8).random()
            op = ops.random()
            result = apply(op, a, b)
        } while (ops.count { apply(it, a, b) == result } != 1 && guard++ < 100)

        val landsOn = ops.associate { candidate ->
            candidate as Any to "$a $candidate $b is ${apply(candidate, a, b)}, not $result. Test an operator by running it, not by the shape of the numbers."
        }
        return q(
            "$a ? $b = $result. Which operator fits?",
            op,
            ops,
            "$a ? $b = $result",
            listOf("Try each operator on $a and $b", "Only one lands on $result", "$op is the one"),
            genericWrong = "Run that operator on $a and $b and it does not land on $result. Only $op does.",
            wrong = landsOn
        )
    }

    private fun completeEquation(): Question {
        val a = (2..15).random()
        val missing = (2..15).random()
        val op = listOf("+", "-", "*").random()
        val result = when (op) { "+" -> a + missing; "-" -> a - missing; else -> a * missing }
        val blankFirst = Random.nextBoolean()
        val prompt = if (blankFirst) "? $op $missing = $result" else "$a $op ? = $result"
        val answer = if (blankFirst) a else missing
        val undo = when (op) { "+" -> "subtract"; "-" -> "add"; else -> "divide" }
        return q(
            "Fill the blank: $prompt",
            answer,
            // result only joins the options when it is positive: a negative option next to a
            // positive answer would be a free elimination.
            distractInts(answer, 1..20) + listOfNotNull(result.takeIf { it >= 0 }),
            prompt,
            listOf("Work backwards from $result", "Undo the $op", "The blank is $answer"),
            genericWrong = "Put that number in the blank and the line does not come out at $result. To go backwards through a $op, $undo.",
            wrong = mapOf(result as Any to "That is the ANSWER of the line, not the missing input. You are being asked what goes in, not what comes out.")
        )
    }

    // ---------------- Comparison Brain ----------------
    private fun comparisonQuestion(): Question {
        val a = (1..20).random(); val b = (1..20).random()
        val op = listOf(">", "<", "==", "!=", ">=", "<=").random()
        val result = when (op) {
            ">" -> a > b; "<" -> a < b; "==" -> a == b
            "!=" -> a != b; ">=" -> a >= b; else -> a <= b
        }
        val meaning = when (op) {
            ">" -> "$a is bigger than $b"
            "<" -> "$a is smaller than $b"
            "==" -> "$a is exactly the same as $b"
            "!=" -> "$a is different from $b"
            ">=" -> "$a is bigger than $b OR equal to it"
            else -> "$a is smaller than $b OR equal to it"
        }
        return q(
            "Is this True or False?  $a $op $b",
            bool(result),
            listOf(TRUE, FALSE),
            "$a $op $b",
            listOf(
                when (op) {
                    "==" -> "== asks if they are the same, it does not assign"
                    "!=" -> "!= asks if they are different"
                    else -> "Compare the left number to the right number"
                },
                "$a $op $b is ${if (result) "True" else "False"}"
            ),
            genericWrong = "$op asks: $meaning. That is ${if (result) "true" else "not true"} here, so $a $op $b is ${if (result) "True" else "False"}."
        )
    }

    // ---------------- Boolean Brain ----------------
    /** Both sides are real comparisons, so the player must resolve each half before combining. */
    private data class BoolSetup(
        val varName: String,
        val value: Int,
        val left: String,
        val leftResult: Boolean,
        val right: String,
        val rightResult: Boolean
    )

    private fun boolSetup(): BoolSetup {
        val name = listOf("x", "n", "score").random()
        val value = (1..20).random()
        fun sideFor(): Pair<String, Boolean> {
            val op = listOf(">", "<", ">=", "<=", "==", "!=").random()
            val n = (1..20).random()
            val result = when (op) {
                ">" -> value > n; "<" -> value < n; ">=" -> value >= n
                "<=" -> value <= n; "==" -> value == n; else -> value != n
            }
            return "$name $op $n" to result
        }
        val (left, leftResult) = sideFor()
        val (right, rightResult) = sideFor()
        return BoolSetup(name, value, left, leftResult, right, rightResult)
    }

    private fun truthTable(): Question {
        val s = boolSetup()
        // not is included so the answer is not just "combine two comparisons" every single time.
        return if (Random.nextInt(4) == 0) {
            val result = !s.leftResult
            q(
                "${s.varName} = ${s.value}. Is this True or False?  not (${s.left})",
                bool(result),
                listOf(TRUE, FALSE),
                "${s.varName} = ${s.value}",
                listOf(
                    "${s.left} is ${s.leftResult}",
                    "not flips it",
                    "So the whole thing is ${!s.leftResult}"
                ),
                listOf("not (${s.left})", "not ${s.leftResult}", "${!s.leftResult}"),
                genericWrong = "You resolved ${s.left} to ${s.leftResult} and stopped there. not is a step of its own: it flips that ${s.leftResult} into ${!s.leftResult}.",
                codeLines = listOf("${s.varName} = ${s.value}", "not (${s.left})")
            )
        } else {
            val op = listOf("and", "or").random()
            val result = if (op == "and") s.leftResult && s.rightResult else s.leftResult || s.rightResult
            q(
                "${s.varName} = ${s.value}. Is this True or False?  (${s.left}) $op (${s.right})",
                bool(result),
                listOf(TRUE, FALSE),
                "${s.varName} = ${s.value}",
                listOf(
                    "Resolve each side on its own: ${s.left} is ${s.leftResult}, ${s.right} is ${s.rightResult}",
                    if (op == "and") "and needs BOTH sides True" else "or needs only ONE side True",
                    "So the whole thing is $result"
                ),
                listOf(
                    "(${s.left}) $op (${s.right})",
                    "${s.leftResult} $op ${s.rightResult}",
                    "$result"
                ),
                genericWrong = if (op == "and")
                    "The two sides are ${s.leftResult} and ${s.rightResult}. and only gives True when BOTH are True, so this is $result."
                else
                    "The two sides are ${s.leftResult} and ${s.rightResult}. or gives True as soon as EITHER one is True, so this is $result.",
                codeLines = listOf("${s.varName} = ${s.value}", "(${s.left}) $op (${s.right})")
            )
        }
    }

    private fun shortCircuit(): Question {
        val s = boolSetup()
        val op = listOf("and", "or").random()
        // and stops the moment it sees False; or stops the moment it sees True.
        val skipsRight = if (op == "and") !s.leftResult else s.leftResult
        val skipped = "The right side is skipped ⏭"
        val bothRun = "Both sides are checked ✅"
        return q(
            "${s.varName} = ${s.value}. Does Python even look at the right side?",
            if (skipsRight) skipped else bothRun,
            listOf(skipped, bothRun),
            "${s.varName} = ${s.value}, expression (${s.left}) $op (${s.right})",
            listOf(
                "The left side ${s.left} is ${s.leftResult}",
                if (op == "and") "and gives up the moment a side is False"
                else "or is satisfied the moment a side is True",
                if (skipsRight) "So Python never even reads ${s.right}"
                else "The left side did not settle it, so the right side has to run too"
            ),
            genericWrong = if (skipsRight)
                "${s.left} is ${s.leftResult}, and that already decides the whole $op. Python stops there: the right side is never even looked at."
            else
                "${s.left} is ${s.leftResult}, which does NOT settle a $op on its own. Python has to go and check the right side before it knows the answer.",
            codeLines = listOf("${s.varName} = ${s.value}", "(${s.left}) $op (${s.right})")
        )
    }

    // ---------------- Array Brain ----------------
    private fun arrayIndexToValue(): Question {
        val size = (4..6).random()
        val array = List(size) { (1..99).random() }
        val emojis = emojisFor(size)
        val idx = array.indices.random()
        // The off-by-one neighbours are the answer of someone who counted from 1, so they are
        // always on the board rather than left to chance.
        val offByOne = buildMap<Any, String> {
            if (idx + 1 < size) put(array[idx + 1],
                "That is the value at index ${idx + 1}. You counted from 1 instead of 0, so you landed one box too far right.")
            if (idx - 1 >= 0) put(array[idx - 1],
                "That is the value at index ${idx - 1}, one box too far left.")
        }
        return q(
            "What number is AT index $idx?",
            array[idx],
            distractInts(array[idx], 1..99) + offByOne.keys.map { it as Int },
            "array = $array",
            listOf("Start counting positions at 0", "Walk to position $idx", "Read the number stored there"),
            listOf("data[$idx]", "${array[idx]}"),
            genericWrong = "That number is not sitting at index $idx. Count the boxes 0, 1, 2... and read the one you land on.",
            wrong = offByOne + mapOf(idx as Any to "That is the INDEX itself, the position number. The question asked for the value stored AT that position, which is ${array[idx]}."),
            visualArray = array, visualEmojis = emojis
        )
    }

    private fun arrayValueToIndex(): Question {
        val size = (4..6).random()
        // Values must be unique. A repeated value would give the question two correct indexes.
        val array = (1..99).shuffled().take(size)
        val emojis = emojisFor(array.size)
        val idx = array.indices.random()
        return q(
            "Which INDEX holds ${array[idx]}?",
            idx,
            distractInts(idx, array.indices.first..array.indices.last),
            "array = $array",
            listOf("Scan left to right for ${array[idx]}", "Count positions starting at 0", "That position number is the answer"),
            listOf("index of ${array[idx]}", "$idx"),
            genericWrong = "That box does not hold ${array[idx]}. Count the boxes from 0 and stop where ${array[idx]} actually sits.",
            wrong = mapOf((idx + 1) as Any to "That is the count, not the index: ${array[idx]} is the ${idx + 1}${ordinalSuffix(idx + 1)} box, but boxes are numbered from 0, so its index is $idx."),
            visualArray = array, visualEmojis = emojis
        )
    }

    private fun ordinalSuffix(n: Int) = when {
        n % 100 in 11..13 -> "th"
        n % 10 == 1 -> "st"
        n % 10 == 2 -> "nd"
        n % 10 == 3 -> "rd"
        else -> "th"
    }

    private fun arrayIndexVsValue(): Question =
        if (Random.nextBoolean()) arrayIndexToValue() else arrayValueToIndex()

    // ---------------- Length Brain ----------------
    private fun countRace(): Question {
        val size = (3..8).random()
        val array = List(size) { (1..99).random() }
        val emojis = emojisFor(size)
        val askLastIndex = Random.nextBoolean()
        val answer = if (askLastIndex) size - 1 else size
        return q(
            if (askLastIndex) "What is the LAST index?" else "What is len(data)?",
            answer,
            distractInts(answer, 1..10) + listOf(size, size - 1),
            "data = $array",
            listOf(
                if (askLastIndex) "Counting starts at 0, so the last index is one less than the length"
                else "Count every item once",
                "The answer is $answer"
            ),
            genericWrong = "There are $size items here, numbered 0 to ${size - 1}. Length counts from 1, indexes count from 0.",
            wrong = mapOf(
                (if (askLastIndex) size else size - 1) as Any to (if (askLastIndex)
                    "That is the LENGTH, the number of items. The last INDEX is one less, because the first box is numbered 0, not 1."
                else
                    "That is the last INDEX. Length counts the items starting at 1, so it is one more: $size.")
            ),
            visualArray = array, visualEmojis = emojis
        )
    }

    // ---------------- Range Brain ----------------
    private fun rangeRunner(): Question {
        val n = (3..9).random()
        val exclusive = "range($n) runs 0, 1, ... ${n - 1}. It never hands out $n itself."
        return when ((0..2).random()) {
            0 -> q("range($n) stops BEFORE which number?", n, distractInts(n, 1..12) + (n - 1),
                "range($n) gives 0..${n - 1}",
                listOf("range($n) starts at 0", "It never reaches $n itself", "$n is excluded"),
                genericWrong = exclusive,
                wrong = mapOf((n - 1) as Any to "${n - 1} is the last number range($n) actually GIVES you. The number it stops before is the one after it, $n."))
            1 -> q("What is the LAST number range($n) gives?", n - 1, distractInts(n - 1, 0..12) + n,
                "range($n) gives 0..${n - 1}",
                listOf("range($n) starts at 0", "It stops before $n", "So the last one is ${n - 1}"),
                genericWrong = exclusive,
                wrong = mapOf(n as Any to "$n is the number range($n) stops BEFORE. It is never handed out, so the last one you actually get is ${n - 1}."))
            else -> q("How many numbers does range($n) give?", n, distractInts(n, 1..12) + (n - 1),
                "range($n) gives 0..${n - 1}",
                listOf("It runs 0 up to ${n - 1}", "That is $n numbers in total"),
                genericWrong = exclusive,
                wrong = mapOf((n - 1) as Any to "${n - 1} is the LAST number, not how many there are. Counting 0 as one of them, 0 to ${n - 1} is $n numbers."))
        }
    }

    private fun rangeGenerator(): Question {
        val start = (1..5).random(); val end = start + (2..6).random()
        val shape = "range($start, $end) runs $start, ... ${end - 1}: it starts AT $start and stops BEFORE $end."
        return when ((0..2).random()) {
            0 -> q("range($start, $end) starts at which number?", start, distractInts(start, 0..12) + listOf(0, end),
                "range($start, $end)",
                listOf("The first argument is the start", "It begins at $start"),
                genericWrong = shape,
                wrong = mapOf(
                    0 as Any to "0 is where range($end) would start. Once you give it two arguments, the first one IS the start, so it begins at $start.",
                    end as Any to "$end is the STOP, and it is never even reached. $start is the start."
                ))
            1 -> q("What is the LAST number range($start, $end) gives?", end - 1, distractInts(end - 1, 0..12) + end,
                "range($start, $end)",
                listOf("It stops before $end", "So the last one is ${end - 1}"),
                genericWrong = shape,
                wrong = mapOf(end as Any to "$end is the stop, and the stop is excluded exactly like in range($end). The last number you actually get is ${end - 1}."))
            else -> q("How many numbers does range($start, $end) give?", end - start, distractInts(end - start, 1..10) + (end - start + 1),
                "range($start, $end)",
                listOf("From $start up to ${end - 1}", "That is ${end - start} numbers"),
                genericWrong = shape,
                wrong = mapOf((end - start + 1) as Any to "You counted $end as one of them. It is excluded, so it is $end - $start = ${end - start} numbers, not one more."))
        }
    }

    // ---------------- Loop Brain ----------------
    private fun becomePython(): Question {
        val size = (4..6).random()
        val array = List(size) { (1..40).random() }
        val emojis = emojisFor(size)
        val stepsTaken = (0 until size).random()
        return q(
            "The loop has finished $stepsTaken steps. What is position now?",
            stepsTaken,
            distractInts(stepsTaken, 0..size) + (stepsTaken + 1),
            "data = $array, position started at 0",
            listOf("Python moves position by 1 after each step, you never assign it", "After $stepsTaken steps position is $stepsTaken"),
            genericWrong = "position started at 0 and Python bumps it by exactly 1 per step. After $stepsTaken steps it is sitting on $stepsTaken.",
            wrong = mapOf(
                (stepsTaken + 1) as Any to "You counted the step the loop is ABOUT to take. $stepsTaken steps are FINISHED, so position is $stepsTaken and step number ${stepsTaken + 1} has not happened yet.",
                array[stepsTaken] as Any to "That is the VALUE sitting at that spot. position holds the position number, not the number stored there."
            ),
            visualArray = array, visualEmojis = emojis
        )
    }

    private fun nextPosition(): Question {
        val size = (4..6).random()
        val pos = (0 until size).random()
        val atEnd = pos == size - 1
        return q(
            if (atEnd) "position = $pos and the array has $size items. Does the loop take another step?"
            else "position = $pos. What is position after the next step?",
            if (atEnd) "No, it stops 🛑" else "${pos + 1}",
            if (atEnd) listOf("No, it stops 🛑", "Yes, position ${pos + 1} ▶️")
            else distractInts(pos + 1, 0..size + 1).map { it.toString() },
            "position = $pos, length = $size",
            if (atEnd) listOf("The last index is ${size - 1}", "position $pos is already the last one", "The loop ends here")
            else listOf("Take the current position $pos", "Add 1", "New position is ${pos + 1}"),
            genericWrong = if (atEnd)
                "There are $size items, so the last index is ${size - 1}. position is already $pos, standing on the final one, and there is nowhere left to step."
            else
                "The loop moves position by exactly 1 each step, so $pos becomes ${pos + 1}.",
            wrong = if (atEnd) mapOf(
                "Yes, position ${pos + 1} ▶️" as Any to "Index ${pos + 1} would be the ${pos + 2}${ordinalSuffix(pos + 2)} box, and there are only $size. The loop stops after the last index, ${size - 1}."
            ) else mapOf(
                (pos + 2) as Any to "That is two steps ahead. The loop takes ONE step at a time.",
                pos as Any to "That is where position is now. The question asked where it lands AFTER the next step."
            )
        )
    }

    private fun findNumbersPosition(): Question {
        val size = (4..6).random()
        val array = List(size) { (1..99).random() }
        val emojis = emojisFor(size)
        val pos = array.indices.random()
        return q(
            "position = $pos. What is numbers[position]?",
            array[pos],
            distractInts(array[pos], 1..99) + pos,
            "numbers = $array, position = $pos",
            listOf("First substitute position, giving numbers[$pos]", "Now look up index $pos", "The value there is ${array[pos]}"),
            listOf("numbers[position]", "numbers[$pos]", "${array[pos]}"),
            genericWrong = "Two steps, in this order: swap position for $pos, then look index $pos up in numbers. That lands on ${array[pos]}.",
            wrong = mapOf(pos as Any to "That is what POSITION holds. numbers[position] does not stop there: it uses $pos as a door number and hands back what is behind that door, which is ${array[pos]}."),
            visualArray = array, visualEmojis = emojis
        )
    }

    // ---------------- String Brain ----------------
    private fun charHunter(): Question {
        val word = WORDS.random()
        val idx = word.indices.random()
        return when ((0..2).random()) {
            0 -> q(
                "What is word[$idx]?",
                "'${word[idx]}'",
                word.map { "'$it'" },
                "word = \"$word\"",
                listOf(
                    "A string is a row of characters, indexed from 0 just like a list",
                    "Walk to position $idx",
                    "The character there is '${word[idx]}'"
                ),
                listOf("word[$idx]", "'${word[idx]}'"),
                genericWrong = "Number the letters of \"$word\" from 0. Index $idx lands on '${word[idx]}'.",
                wrong = buildMap<Any, String> {
                    if (idx + 1 < word.length) put("'${word[idx + 1]}'",
                        "That is the letter at index ${idx + 1}. You counted the first letter as 1, but it is 0, so you overshot by one.")
                    if (idx > 0) put("'${word[idx - 1]}'", "That is the letter at index ${idx - 1}, one to the left.")
                    put("'${word[0]}'", "That is the letter at index 0, the very first one.")
                },
                codeLines = listOf("word = \"$word\"", "word[$idx]")
            )
            1 -> q(
                "Which INDEX holds '${word[idx]}'?",
                idx,
                distractInts(idx, word.indices.first..word.indices.last),
                "word = \"$word\"",
                listOf(
                    "Scan the characters left to right",
                    "Count positions starting at 0",
                    "'${word[idx]}' sits at index $idx"
                ),
                genericWrong = "That box does not hold '${word[idx]}'. Count the letters of \"$word\" from 0.",
                wrong = mapOf((idx + 1) as Any to "'${word[idx]}' is the ${idx + 1}${ordinalSuffix(idx + 1)} letter, but letters are numbered from 0, so its index is $idx."),
                codeLines = listOf("word = \"$word\"")
            )
            else -> q(
                "What is len(word)?",
                word.length,
                distractInts(word.length, 2..9) + (word.length - 1),
                "word = \"$word\"",
                listOf(
                    "len counts characters, starting from 1",
                    "\"$word\" has ${word.length} characters",
                    "So the last index is ${word.length - 1}, one less"
                ),
                genericWrong = "Count the letters of \"$word\" one by one: there are ${word.length}.",
                wrong = mapOf((word.length - 1) as Any to "That is the LAST INDEX of \"$word\". len counts the letters starting at 1, so it is one more: ${word.length}."),
                codeLines = listOf("word = \"$word\"", "len(word)")
            )
        }
    }

    private fun slicer(): Question {
        val word = WORDS.filter { it.length >= 5 }.random()
        val start = (0..word.length - 3).random()
        val end = (start + 2..word.length).random()
        val answer = word.substring(start, end)
        // The distractors are the classic off-by-one readings of a slice, not random strings.
        val options = mutableSetOf("\"$answer\"")
        val notes = mutableMapOf<Any, String>()
        if (end < word.length) {
            options.add("\"${word.substring(start, end + 1)}\"")
            notes["\"${word.substring(start, end + 1)}\""] =
                "You included the letter at index $end. A slice stops BEFORE its end index, so index $end is left out."
        }
        if (start > 0) {
            options.add("\"${word.substring(start - 1, end)}\"")
            notes["\"${word.substring(start - 1, end)}\""] =
                "You started one letter early. A slice starts AT index $start, and index ${start - 1} is not part of it."
        }
        if (end - 1 > start) {
            options.add("\"${word.substring(start, end - 1)}\"")
            notes["\"${word.substring(start, end - 1)}\""] =
                "You stopped one letter short. The slice runs up to and including index ${end - 1}, so '${word[end - 1]}' is in."
        }
        if (end + 1 <= word.length && start + 1 < end) {
            options.add("\"${word.substring(start + 1, end)}\"")
            notes["\"${word.substring(start + 1, end)}\""] =
                "You skipped index $start. The start index IS included, unlike the end index."
        }
        return q(
            "What is word[$start:$end]?",
            "\"$answer\"",
            options.toList(),
            "word = \"$word\"",
            listOf(
                "A slice starts AT index $start",
                "It stops BEFORE index $end, exactly like range does",
                "So it takes indexes $start to ${end - 1}, giving \"$answer\""
            ),
            listOf("word[$start:$end]", "\"$answer\""),
            genericWrong = "A slice is inclusive at the start and exclusive at the end: indexes $start to ${end - 1}, which spells \"$answer\".",
            wrong = notes,
            codeLines = listOf("word = \"$word\"", "word[$start:$end]")
        )
    }

    // ---------------- List Method Brain ----------------
    private data class MethodCase(val call: String, val result: List<Int>, val why: String)

    private fun methodCase(data: List<Int>): MethodCase {
        val fresh = (1..9).random()
        return when ((0..4).random()) {
            0 -> MethodCase("data.append($fresh)", data + fresh, "append adds to the END, and nothing else moves")
            1 -> MethodCase("data.pop()", data.dropLast(1), "pop() with no argument removes the LAST item")
            2 -> {
                val i = data.indices.random()
                MethodCase("data.pop($i)", data.filterIndexed { index, _ -> index != i },
                    "pop($i) removes the item AT index $i, so everything after it shifts left")
            }
            3 -> {
                val i = (0..data.size).random()
                MethodCase("data.insert($i, $fresh)", data.take(i) + fresh + data.drop(i),
                    "insert($i, $fresh) pushes $fresh IN at index $i, shifting the rest right")
            }
            else -> {
                val v = data.random()
                MethodCase("data.remove($v)", data.toMutableList().apply { remove(v) },
                    "remove($v) deletes the FIRST item equal to $v, not the item at index $v")
            }
        }
    }

    private fun methodLab(): Question {
        // Distinct values, so remove() has exactly one victim and the answer stays unambiguous.
        val data = (1..9).shuffled().take((3..4).random())
        val case = methodCase(data)
        // Three other methods on the same list make the distractors, so every option is a list
        // that some real method would have produced. Guessing by shape does not work. Each one
        // is kept with the call that made it, so a wrong tap can name the method you actually ran.
        val options = mutableSetOf(case.result.toString())
        val notes = mutableMapOf<Any, String>()
        var guard = 0
        while (options.size < 4 && guard++ < 40) {
            val other = methodCase(data)
            if (options.add(other.result.toString())) {
                notes[other.result.toString()] =
                    "That is what ${other.call} would leave behind, not ${case.call}. ${case.why}"
            }
        }
        return q(
            "What is data after this line?",
            case.result.toString(),
            options.toList(),
            "data = $data",
            listOf(case.why, "Apply it to $data", "data becomes ${case.result}"),
            listOf(case.call, case.result.toString()),
            genericWrong = "${case.why} Applied to $data, that leaves ${case.result}.",
            wrong = notes,
            visualArray = data, visualEmojis = emojisFor(data.size),
            codeLines = listOf("data = $data", case.call)
        )
    }

    private fun mutationTrace(): Question {
        var data = (1..9).shuffled().take(4)
        val code = mutableListOf("data = $data")
        repeat((2..3).random()) {
            val case = methodCase(data)
            code.add(case.call)
            data = case.result
        }
        val finalData = data
        val options = mutableSetOf(finalData.toString())
        var guard = 0
        while (options.size < 4 && guard++ < 40) {
            val noise = methodCase(finalData).result
            if (noise != finalData) options.add(noise.toString())
        }
        return q(
            "Run every line. What is data at the end?",
            finalData.toString(),
            options.toList(),
            code.joinToString(", "),
            listOf(
                "The list is changed IN PLACE by each line, there is no new list",
                "Apply one line at a time and redraw the list before moving on",
                "data ends as $finalData"
            ),
            genericWrong = "That is one method short, or one method too many. Each line edits the SAME list, so redraw it after every line and feed that into the next one. data ends as $finalData.",
            codeLines = code
        )
    }

    // ---------------- Dictionary Brain ----------------
    private val DICT_KEYS = listOf("ana", "ben", "cleo", "dev", "eli", "finn")

    private fun keyLookup(): Question {
        val size = (3..4).random()
        val keys = DICT_KEYS.shuffled().take(size)
        val values = (10..99).shuffled().take(size)
        val dict = keys.zip(values)
        val shown = dict.joinToString(", ") { "\"${it.first}\": ${it.second}" }
        val target = dict.random()
        return when ((0..2).random()) {
            0 -> q(
                "What is scores[\"${target.first}\"]?",
                target.second,
                values,
                "scores = {$shown}",
                listOf(
                    "A dict is looked up by KEY, not by position",
                    "Find the key \"${target.first}\"",
                    "The value stored under it is ${target.second}"
                ),
                listOf("scores[\"${target.first}\"]", "${target.second}"),
                genericWrong = "That value is stored under a different key. A dict is not read by position: go to the name \"${target.first}\" and read what sits beside it.",
                wrong = dict.filter { it != target }.associate { (key, value) ->
                    value as Any to "That is the value under \"$key\". The lookup asked for \"${target.first}\", and a dict finds its value by that name alone, never by where it sits in the line."
                },
                codeLines = listOf("scores = {$shown}", "scores[\"${target.first}\"]")
            )
            1 -> {
                val missing = DICT_KEYS.first { it !in keys }
                val askPresent = Random.nextBoolean()
                val key = if (askPresent) target.first else missing
                q(
                    "Is \"$key\" in scores?",
                    yesNo(askPresent),
                    listOf(YES, NO),
                    "scores = {$shown}",
                    listOf(
                        "in checks the KEYS of a dict, never the values",
                        if (askPresent) "\"$key\" is one of the keys" else "\"$key\" is not a key here, so this is False",
                        if (askPresent) "Looking it up would work" else "Looking it up would raise a KeyError"
                    ),
                    genericWrong = if (askPresent)
                        "\"$key\" IS one of the keys of scores, so this is True. in searches the keys, and it found this one."
                    else
                        "\"$key\" is not among the keys ${keys.joinToString(", ")}, so this is False. in searches only the keys, never the values.",
                    codeLines = listOf("scores = {$shown}", "\"$key\" in scores")
                )
            }
            else -> q(
                "What is len(scores)?",
                size,
                distractInts(size, 2..7) + size * 2,
                "scores = {$shown}",
                listOf("len counts the KEY VALUE PAIRS, not the values on their own", "There are $size of them"),
                genericWrong = "Count the pairs: there are $size names in scores, so len is $size.",
                wrong = mapOf((size * 2) as Any to "You counted the keys AND the values as separate items. A pair counts once, so len is $size, not ${size * 2}."),
                codeLines = listOf("scores = {$shown}", "len(scores)")
            )
        }
    }

    private fun wordCounter(): Question {
        val letters = listOf("a", "b", "c")
        val items = List((5..7).random()) { letters.random() }
        val target = letters.random()
        val counts = letters.associateWith { l -> items.count { it == l } }
        val answer = counts.getValue(target)
        val code = listOf(
            "counts = {}",
            "for item in $items:",
            "    counts[item] = counts.get(item, 0) + 1"
        )
        return q(
            "After the loop, what is counts[\"$target\"]?",
            answer,
            distractInts(answer, 0..items.size) + items.size,
            "items = $items",
            listOf(
                "counts.get(item, 0) reads the running count, or 0 the first time the letter is seen",
                "Each pass adds 1 onto that count and stores it back, exactly like a piggy bank per key",
                "\"$target\" appears $answer times in $items"
            ),
            listOf("counts[\"$target\"]", "$answer"),
            genericWrong = "Walk the list once and bump only the key you land on. \"$target\" comes up $answer times, so its count ends at $answer.",
            wrong = mapOf(
                items.size as Any to "That is how many items there are in TOTAL. Each key keeps its own separate count, and \"$target\" only owns $answer of them.",
                1 as Any to "1 is what counts[\"$target\"] holds after the FIRST time \"$target\" is seen. The loop keeps going, and every later \"$target\" adds onto that count instead of resetting it."
            ),
            codeLines = code
        )
    }

    // ---------------- Tuple Brain ----------------
    private fun lockedBox(): Question {
        val a = (1..9).random(); val b = (1..9).random(); val c = (1..9).random()
        val point = "($a, $b, $c)"
        data class TupleCase(val line: String, val works: Boolean, val why: String)
        val cases = listOf(
            TupleCase("point[0] = $c", false, "A tuple is frozen. You can READ any slot, but you can never write to one."),
            TupleCase("print(point[1])", true, "Reading is always allowed. Indexing works exactly like a list, from 0."),
            TupleCase("point.append($c)", false, "append belongs to lists. A tuple has no way to grow."),
            TupleCase("len(point)", true, "len works on any collection, and this one has 3 slots."),
            TupleCase("bigger = point + ($c,)", true, "This does not change point. It builds a NEW tuple and names it bigger.")
        )
        val case = cases.random()
        return q(
            "Does this line work?",
            yesNo(case.works),
            listOf(YES, NO),
            "point = $point",
            listOf(
                case.why,
                if (case.works) "So this line runs fine" else "So Python refuses and raises an error"
            ),
            genericWrong = if (case.works)
                "${case.why} This line only reads or rebuilds, so Python allows it."
            else
                "${case.why} This line tries to CHANGE the tuple, so Python refuses it.",
            codeLines = listOf("point = $point", case.line)
        )
    }

    private fun unpack(): Question {
        val values = (1..20).shuffled().take(3)
        val names = listOf("x", "y", "z")
        val swap = Random.nextBoolean()
        return if (swap) {
            // The swap is the reason unpacking exists. The right side is built FIRST, from the
            // old values, which is why a, b = b, a does not need a temp variable.
            val a = values[0]; val b = values[1]
            val askA = Random.nextBoolean()
            val answer = if (askA) b else a
            q(
                "What is ${if (askA) "a" else "b"} after the swap?",
                answer,
                distractInts(answer, 1..20) + listOf(a, b),
                "a = $a, b = $b",
                listOf(
                    "The right side b, a is packed into a tuple FIRST, using the old values ($b, $a)",
                    "Only then is that tuple unpacked back into a and b",
                    "So a becomes $b and b becomes $a, with no temp variable needed"
                ),
                listOf("a, b = b, a", "a, b = ($b, $a)", "${if (askA) "a" else "b"} = $answer"),
                genericWrong = "The right side is packed first, from the OLD values: ($b, $a). Then it is unpacked, so a ends at $b and b ends at $a.",
                wrong = mapOf(
                    (if (askA) a else b) as Any to "That is the value ${if (askA) "a" else "b"} held BEFORE the swap. The swap is one line, but it is two steps: build ($b, $a) from the old values, then hand them back out crossed over."
                ),
                codeLines = listOf("a = $a", "b = $b", "a, b = b, a"),
                memoryBoxes = listOf(MemoryBox("a", "$a ➜ ?", "📦"), MemoryBox("b", "$b ➜ ?", "🎁"))
            )
        } else {
            val idx = names.indices.random()
            q(
                "What is ${names[idx]} after unpacking?",
                values[idx],
                distractInts(values[idx], 1..20) + values,
                "point = (${values.joinToString(", ")})",
                listOf(
                    "Unpacking matches by POSITION, left to right",
                    "${names[idx]} is in position $idx, so it takes the item at index $idx",
                    "${names[idx]} = ${values[idx]}"
                ),
                listOf("x, y, z = point", "${names[idx]} = ${values[idx]}"),
                genericWrong = "Unpacking pairs them off left to right: x takes item 0, y takes item 1, z takes item 2. ${names[idx]} sits in position $idx, so it gets ${values[idx]}.",
                wrong = names.indices.filter { it != idx }.associate { other ->
                    values[other] as Any to "That is the item at position $other, which went to ${names[other]}. Unpacking matches by position only, and ${names[idx]} is in position $idx."
                },
                codeLines = listOf("point = (${values.joinToString(", ")})", "x, y, z = point")
            )
        }
    }

    // ---------------- Condition Brain ----------------
    private fun whichBranch(): Question {
        val name = listOf("score", "age", "n").random()
        val value = (1..100).random()
        val cut = (1..100).random()
        val op = listOf(">", "<", ">=", "<=", "==").random()
        val condition = "$name $op $cut"
        val holds = when (op) {
            ">" -> value > cut; "<" -> value < cut; ">=" -> value >= cut
            "<=" -> value <= cut; else -> value == cut
        }
        val thenWord = "\"high\""; val elseWord = "\"low\""
        val answer = if (holds) "high" else "low"
        val code = listOf(
            "$name = $value",
            "if $condition:",
            "    print($thenWord)",
            "else:",
            "    print($elseWord)"
        )
        return q(
            "What does this print?",
            answer,
            listOf("high", "low"),
            "$name = $value",
            listOf(
                "Resolve the condition first: $condition is $holds",
                if (holds) "True means the if body runs and the else is skipped entirely"
                else "False means the if body is skipped and the else runs",
                "It prints $answer"
            ),
            listOf("if $condition:", "if $holds:", answer),
            genericWrong = "$name is $value, so $condition is $holds. ${if (holds) "The if body runs and the else is skipped entirely, so it prints high." else "The if body is skipped and the else runs, so it prints low."} Only ever ONE of the two runs.",
            codeLines = code
        )
    }

    private fun elifChain(): Question {
        val score = (0..100).random()
        // The cuts are checked in order, and MORE THAN ONE can be true. That is the whole point:
        // an elif chain stops at the first match, so a later true branch never gets a turn.
        val code = listOf(
            "score = $score",
            "if score >= 90:",
            "    print(\"A\")",
            "elif score >= 70:",
            "    print(\"B\")",
            "elif score >= 50:",
            "    print(\"C\")",
            "else:",
            "    print(\"F\")"
        )
        val answer = when {
            score >= 90 -> "A"
            score >= 70 -> "B"
            score >= 50 -> "C"
            else -> "F"
        }
        val cuts = listOf(90 to "A", 70 to "B", 50 to "C")
        val alsoTrue = cuts.filter { score >= it.first }
        // The later branches that are ALSO true are the whole trap: they are true, and they still
        // never run, because an earlier one already won.
        val notes = cuts.associate { (cut, letter) ->
            letter as Any to when {
                letter == answer -> ""
                score >= cut -> "score >= $cut IS true for $score, so you were right that this branch matches. But an elif chain is checked top to bottom and STOPS at the first match, and \"$answer\" matched above it. This line never even gets read."
                else -> "score >= $cut is false for $score, so this branch never runs."
            }
        }.filterValues { it.isNotBlank() } + mapOf(
            "F" as Any to (if (answer == "F") "" else "else only runs when every condition above it failed. Here \"$answer\" matched, so the else is skipped entirely.")
        ).filterValues { it.isNotBlank() }
        return q(
            "What does this print?",
            answer,
            listOf("A", "B", "C", "F"),
            "score = $score",
            listOf(
                "Check the branches strictly top to bottom",
                if (alsoTrue.size > 1)
                    "Careful: ${alsoTrue.size} of these conditions are True for $score, but an elif chain stops at the FIRST one"
                else "The first condition that is True wins, and the rest are never even checked",
                "It prints $answer"
            ),
            genericWrong = "Read the branches top to bottom and stop at the first True one. For $score that is \"$answer\".",
            wrong = notes,
            codeLines = code
        )
    }

    // ---------------- While Brain ----------------
    private fun stopTheLoop(): Question {
        val start = (0..3).random()
        val step = (1..4).random()
        val limit = start + step * (2..5).random()
        var value = start
        var passes = 0
        while (value < limit) { value += step; passes++ }
        val code = listOf(
            "x = $start",
            "while x < $limit:",
            "    x = x + $step"
        )
        val askPasses = Random.nextBoolean()
        val answer = if (askPasses) passes else value
        return q(
            if (askPasses) "How many times does the loop body run?" else "What is x when the loop stops?",
            answer,
            distractInts(answer, (answer - 4)..(answer + 4)) + listOf(limit, start),
            "x = $start, condition x < $limit, step +$step",
            listOf(
                "The condition is checked BEFORE each pass, not after",
                "x climbs $start${(1..passes).joinToString("") { " -> ${start + step * it}" }}",
                if (askPasses) "That is $passes passes"
                else "The loop stops the moment x is no longer under $limit, and x is $value by then"
            ),
            genericWrong = if (askPasses)
                "Walk it: x goes $start${(1..passes).joinToString("") { " -> ${start + step * it}" }}, and the condition is tested before each pass. That is $passes passes."
            else
                "The body keeps running while x < $limit. It overshoots on the last pass, so x lands on $value, not on $limit exactly.",
            wrong = if (askPasses) emptyMap() else mapOf(
                limit as Any to "The loop does not stop AT $limit. The last pass adds $step to an x that was still under the limit, so x overshoots to $value and only then is the condition found false.",
                start as Any to "That is where x started. The body ran $passes times, and each pass added $step."
            ),
            codeLines = code,
            memoryBoxes = listOf(MemoryBox("x", "$start ➜ ?", "📦"))
        )
    }

    private fun foreverOrNot(): Question {
        val start = (1..5).random()
        val limit = start + (3..6).random()
        data class LoopCase(val code: List<String>, val ends: Boolean, val why: String)
        val cases = listOf(
            LoopCase(
                listOf("x = $start", "while x < $limit:", "    print(x)"),
                false, "x never changes inside the body, so x < $limit stays True forever"
            ),
            LoopCase(
                listOf("x = $start", "while x < $limit:", "    x = x + 1"),
                true, "x climbs by 1 every pass, so it reaches $limit and the condition turns False"
            ),
            LoopCase(
                listOf("x = $start", "while x < $limit:", "    x = x - 1"),
                false, "x is moving AWAY from $limit, so the condition can never turn False"
            ),
            LoopCase(
                listOf("x = $limit", "while x > $start:", "    x = x - 1"),
                true, "x falls by 1 every pass until it hits $start, which ends the loop"
            ),
            LoopCase(
                listOf("x = $start", "while True:", "    x = x + 1"),
                false, "while True has no condition to turn False, and there is no break to escape"
            )
        )
        val case = cases.random()
        return q(
            "Does this loop ever stop?",
            yesNo(case.ends),
            listOf(YES, NO),
            case.code.joinToString("; "),
            listOf(
                "A while loop only ends when its condition turns False",
                "So ask: does anything in the body push the condition towards False?",
                case.why
            ),
            genericWrong = if (case.ends)
                "It does stop. ${case.why}"
            else
                "It never stops. ${case.why} A loop does not end because it has run a lot of times, only because its condition turns False.",
            codeLines = case.code
        )
    }

    // ---------------- Nested Loop Brain ----------------
    private fun gridWalker(): Question {
        val rows = (2..4).random()
        val cols = (2..4).random()
        val total = rows * cols
        val code = listOf(
            "for i in range($rows):",
            "    for j in range($cols):",
            "        print(i, j)"
        )
        val askTotal = Random.nextBoolean()
        return if (askTotal) {
            q(
                "How many lines does this print?",
                total,
                distractInts(total, 1..20) + listOf(rows + cols, rows, cols),
                "outer range($rows), inner range($cols)",
                listOf(
                    "The inner loop runs FULLY for every single pass of the outer loop",
                    "That is $cols inner passes, $rows times over",
                    "$rows * $cols = $total"
                ),
                listOf("$rows * $cols", "$total"),
                genericWrong = "The inner loop restarts from scratch on every outer pass, so the passes multiply: $rows * $cols = $total.",
                wrong = mapOf(
                    (rows + cols) as Any to "You ADDED the two loops, as if they ran one after the other. They are nested: the inner loop runs all $cols of its passes inside EACH of the $rows outer passes, so they multiply to $total.",
                    rows as Any to "That is just the outer loop's passes. Each one of them drags the entire inner loop along with it.",
                    cols as Any to "That is one full run of the inner loop. It happens $rows times over, once per outer pass."
                ),
                codeLines = code
            )
        } else {
            val step = (0 until total).random()
            val i = step / cols
            val j = step % cols
            val answer = "i=$i, j=$j"
            // Distractors are other real steps of the same walk, so the shape gives nothing away.
            val options = mutableSetOf(answer)
            var guard = 0
            while (options.size < 4 && guard++ < 40) {
                val s = (0 until total).random()
                options.add("i=${s / cols}, j=${s % cols}")
            }
            q(
                "On print number ${step + 1}, what are i and j?",
                answer,
                options.toList(),
                "outer range($rows), inner range($cols)",
                listOf(
                    "j is the fast one: it runs 0 to ${cols - 1}, then resets and i moves once",
                    "So print number ${step + 1} means $step full steps done: $step / $cols = $i for i, remainder $j for j",
                    "That is $answer"
                ),
                genericWrong = "j is the fast counter: it sweeps 0 to ${cols - 1} and only then does i tick over by one. After $step finished prints, that puts you at $answer.",
                wrong = mapOf(
                    "i=$j, j=$i" as Any to "You have i and j the wrong way round. i is the OUTER, slow counter; j is the inner one that resets every $cols prints."
                ),
                codeLines = code
            )
        }
    }

    private fun pairCounter(): Question {
        val n = (3..6).random()
        val total = n * (n - 1) / 2
        val code = listOf(
            "count = 0",
            "for i in range($n):",
            "    for j in range(i + 1, $n):",
            "        count = count + 1"
        )
        return q(
            "What is count at the end?",
            total,
            distractInts(total, 1..20) + listOf(n * n, n),
            "n = $n, inner loop starts at i + 1",
            listOf(
                "The inner loop starts at i + 1, so it SHRINKS as i grows",
                "i = 0 gives ${n - 1} passes, i = 1 gives ${n - 2}, down to 0",
                "${(0 until n).joinToString(" + ") { "${n - 1 - it}" }} = $total"
            ),
            listOf("count", "$total"),
            genericWrong = "The inner loop starts at i + 1, so it gets shorter every pass: ${(0 until n).joinToString(" + ") { "${n - 1 - it}" }} = $total.",
            wrong = mapOf(
                (n * n) as Any to "$n * $n is what you would get if the inner loop ran fully every time. It does not: it starts at i + 1, so it shrinks as i grows, and each pair is only counted once.",
                n as Any to "That is the size of the list, not the number of PAIRS you can make from it."
            ),
            codeLines = code
        )
    }

    // ---------------- Function Brain ----------------
    private fun callAndReturn(): Question {
        val n = (2..12).random()
        val arg = (2..12).random()
        val op = listOf("+", "-", "*").random()
        val result = when (op) { "+" -> arg + n; "-" -> arg - n; else -> arg * n }
        val code = listOf(
            "def f(a):",
            "    return a $op $n",
            "x = f($arg)"
        )
        return q(
            "What is x?",
            result,
            distractInts(result, (result - 8)..(result + 8)) + listOf(arg, n),
            "f(a) returns a $op $n, called with $arg",
            listOf(
                "The call f($arg) hands $arg over to the parameter a",
                "Inside, a is $arg, so the function works out $arg $op $n",
                "return sends $result back OUT, and x catches it"
            ),
            listOf("f($arg)", "$arg $op $n", "$result"),
            genericWrong = "f($arg) sets a to $arg, works out $arg $op $n, and returns it. x catches whatever comes back, which is $result.",
            wrong = mapOf(
                arg as Any to "That is what you sent IN. x holds what the function sent BACK, after it ran $arg $op $n on it.",
                n as Any to "That is the number written inside the function, not the value it returns."
            ),
            codeLines = code,
            memoryBoxes = listOf(MemoryBox("x", "?", "📦"))
        )
    }

    private fun parameterPassing(): Question {
        // The distractor that matters is the swapped call, f(second, first). Subtraction would
        // leak it: second - first is negative exactly when the real answer is positive, so the
        // player could bin it on sign alone. % keeps both results positive and makes the point
        // harder anyway, since 7 % 3 is 1 but 3 % 7 is 3.
        val a = (5..20).random()
        val b = (2..9).random()
        val answer = a % b
        val swapped = b % a
        val code = listOf(
            "def f(first, second):",
            "    return first % second",
            "x = f($a, $b)"
        )
        return q(
            "What is x?",
            answer,
            listOf(answer, swapped, a + b, a),
            "f($a, $b), and f(first, second) returns first % second",
            listOf(
                "Arguments are matched by POSITION, not by name and not by size",
                "$a is the first argument, so first = $a. $b is the second, so second = $b",
                "So it works out $a % $b = $answer. Swapping them would give $b % $a = $swapped, a different answer entirely"
            ),
            listOf("f($a, $b)", "$a % $b", "$answer"),
            genericWrong = "first takes $a because it was written first, second takes $b. That makes $a % $b = $answer.",
            wrong = mapOf(
                swapped as Any to "That is $b % $a: you fed the arguments in backwards. Position is the only thing that decides which is which, so first = $a and second = $b, giving $a % $b = $answer.",
                (a + b) as Any to "That is the two arguments added. The function does not add them, it runs first % second.",
                a as Any to "That is the first argument going in, not what comes back out."
            ),
            codeLines = code
        )
    }

    private fun scopeQuestion(): Question {
        data class ScopeCase(val code: List<String>, val prompt: String, val answer: String, val why: String)
        val n = (1..9).random()
        val cases = listOf(
            ScopeCase(
                listOf("def f():", "    temp = $n", "f()", "print(temp)"),
                "Does temp still exist after f() finishes?",
                NO, "temp was born inside the function and dies when it returns"
            ),
            ScopeCase(
                listOf("for i in range($n):", "    pass", "print(i)"),
                "Does i still exist after the loop ends?",
                YES, "In Python the loop variable survives after the loop"
            ),
            ScopeCase(
                listOf("total = 0", "def f():", "    print(total)"),
                "Can f() read total?",
                YES, "A variable made outside can be read inside the function"
            ),
            ScopeCase(
                listOf("def f():", "    inner = $n", "print(inner)"),
                "Will print(inner) work?",
                NO, "inner only exists inside f()"
            )
        )
        val case = cases.random()
        return q(
            case.prompt,
            case.answer,
            listOf(YES, NO),
            case.code.joinToString("; "),
            listOf(case.why),
            genericWrong = "${case.why}. A name is only visible where it was born: inside a function stays inside, and the NameError you keep hitting is Python saying exactly that.",
            codeLines = case.code
        )
    }

    // ---------------- Accumulator Brain ----------------
    private fun accumulatorChain(): Question {
        val emoji = "🐷"
        val start = listOf(0, 0, (1..5).random()).random()
        var total = start
        val adds = List((2..4).random()) { (1..9).random() }
        val code = mutableListOf("total = $start")
        adds.forEach { total += it; code.add("total = total + $it") }
        val askMidway = adds.size > 2 && Random.nextBoolean()
        val midIndex = if (askMidway) (1..adds.size - 1).random() else adds.size
        val answer = start + adds.take(midIndex).sum()
        val lastAdd = adds[midIndex - 1]
        return q(
            if (askMidway) "What is total after $midIndex of the additions?" else "What is total at the end?",
            answer,
            distractInts(answer, (answer - 10)..(answer + 10)) + listOf(start, adds.sum(), lastAdd),
            code.joinToString(" -> "),
            listOf("total starts at $start", "Each line adds onto whatever total already held", "total reaches $answer"),
            genericWrong = "Each line reads the total it already had and adds onto it: $start${adds.take(midIndex).joinToString("") { " + $it" }} = $answer.",
            wrong = mapOf(
                lastAdd as Any to "That is the number on the last line, not the total. total = total + $lastAdd does not SET total to $lastAdd, it adds $lastAdd onto everything total was already holding.",
                start as Any to "That is where total started. Every line after it adds on top.",
                adds.sum() as Any to "You summed the additions but forgot the $start total was already sitting in the box before the first line ran."
            ),
            codeLines = code,
            memoryBoxes = listOf(MemoryBox("total", "$start ➜ ?", emoji))
        )
    }

    /**
     * Problem #10, the compound rep: total = total + data[position] is FOUR invisible steps fused
     * into one line, and the learner who can do each of them separately still stalls here. Nothing
     * else in the app makes index lookup, value read, arithmetic and memory update happen in a
     * single beat, which is exactly the beat that every loop body is made of.
     */
    private fun sumAsYouGo(): Question {
        val size = (4..6).random()
        val data = List(size) { (1..20).random() }
        val emojis = emojisFor(size)
        val pos = data.indices.random()
        val total = (5..30).random()
        val value = data[pos]
        val answer = total + value
        return q(
            "total = $total, position = $pos. What is total after this line?",
            answer,
            distractInts(answer, (answer - 8)..(answer + 8)) + listOf(total + pos, value, total, pos),
            "data = $data, total = $total, position = $pos",
            listOf(
                "Swap position for its value: data[position] becomes data[$pos]",
                "Look that up: data[$pos] is $value. Only now is there a number to add",
                "Add it onto the total that is already there: $total + $value = $answer"
            ),
            listOf(
                "total = total + data[position]",
                "total = $total + data[$pos]",
                "total = $total + $value",
                "total = $answer"
            ),
            genericWrong = "Four steps, in this order: position is $pos, data[$pos] is $value, $total + $value is $answer, and that lands back in total.",
            wrong = mapOf(
                (total + pos) as Any to "You added the POSITION instead of the value stored there. data[$pos] is a lookup: it hands back $value, and $value is what gets added.",
                value as Any to "That is the value you looked up, but the line does not stop there. It adds that $value onto the total already in the box: $total + $value = $answer.",
                total as Any to "That is the total BEFORE the line ran. The line reads it, adds data[$pos] onto it, and stores the new number back.",
                pos as Any to "That is the position. It is a door number, not the thing behind the door."
            ),
            visualArray = data, visualEmojis = emojis,
            codeLines = listOf("total = total + data[position]"),
            memoryBoxes = listOf(MemoryBox("total", "$total ➜ ?", "🐷"), MemoryBox("position", "$pos", "📍"))
        )
    }

    // ---------------- Substitution Brain ----------------
    private fun substitutionChain(): Question {
        val size = (4..5).random()
        val array = List(size) { (1..30).random() }
        val emojis = emojisFor(size)
        val idx = array.indices.random()
        val base = (1..15).random()
        val askIntermediate = Random.nextBoolean()
        val result = base + array[idx]
        return q(
            if (askIntermediate) "Substitute one step: $base + data[$idx] becomes what?"
            else "$base + data[$idx] equals what?",
            if (askIntermediate) "$base + ${array[idx]}" else "$result",
            if (askIntermediate)
                listOf("$base + ${array[idx]}", "$base + $idx", "$idx + ${array[idx]}", "${array[idx]} + $result")
            else distractInts(result, 1..60).map { it.toString() },
            "data = $array",
            listOf("data[$idx] is a lookup, not a number yet", "Replace it with ${array[idx]}", "That leaves $base + ${array[idx]} = $result"),
            listOf("$base + data[$idx]", "$base + ${array[idx]}", "$result"),
            genericWrong = "data[$idx] is not a number yet. Swap it for the value it stands for, ${array[idx]}, and the line becomes $base + ${array[idx]} = $result.",
            wrong = mapOf(
                "$base + $idx" as Any to "You substituted the INDEX. data[$idx] does not stand for $idx, it stands for the value parked at index $idx, which is ${array[idx]}.",
                (base + idx) as Any to "You added the index instead of the value it points at. data[$idx] is ${array[idx]}, so the sum is $base + ${array[idx]}.",
                "$idx + ${array[idx]}" as Any to "You swapped the lookup in correctly but then lost $base, the number that was already sitting in the line.",
                array[idx] as Any to "That is what data[$idx] stands for, but the line still has a $base + waiting in front of it."
            ),
            visualArray = array, visualEmojis = emojis
        )
    }

    // ---------------- Expression Brain ----------------
    /**
     * The skill is reading ONE line that has several things happening inside it, like
     * window = window - data[pos - k] + data[pos]. Beginners see a wall. The fix is knowing
     * that the innermost bracket always resolves first, and everything else waits on it.
     */
    private fun runsFirst(): Question {
        val pos = (2..5).random()
        val k = (1..2).random()
        data class ExprCase(val line: String, val first: String, val others: List<String>, val why: String)
        val cases = listOf(
            ExprCase(
                "value = data[pos + 1]",
                "pos + 1",
                listOf("data[...] lookup", "value = ...", "data[pos]"),
                "The index has to be a real number before the lookup can happen, so pos + 1 goes first."
            ),
            ExprCase(
                "window = window - data[pos - $k]",
                "pos - $k",
                listOf("data[...] lookup", "window - ...", "window = ..."),
                "The subtraction inside the brackets is the innermost piece, so it resolves before anything else."
            ),
            ExprCase(
                "total = total + data[i] * 2",
                "data[i] lookup",
                listOf("data[i] * 2", "total + ...", "total = ..."),
                "You cannot multiply data[i] by 2 until you know what data[i] IS, so the lookup goes first."
            ),
            ExprCase(
                "result = (a + b) * c",
                "a + b",
                listOf("... * c", "result = ...", "b * c"),
                "Brackets jump the queue. a + b resolves before the multiply, which is why the brackets are there."
            ),
            ExprCase(
                "mid = (low + high) // 2",
                "low + high",
                listOf("... // 2", "mid = ...", "high // 2"),
                "The bracket resolves first, then the halving. Without the bracket this line would be a bug."
            )
        )
        val case = cases.random()
        // The "name = ..." option is the store step, and it deserves its own sentence: it is the
        // one part of the line that is guaranteed to be last, every time.
        val target = case.line.substringBefore(" =")
        val assignment = case.others.find { it.startsWith("$target = ") }
        return q(
            "Which part of this line runs FIRST?",
            case.first,
            case.others + case.first,
            case.line,
            listOf(
                case.why,
                "The assignment = is always LAST. It cannot store anything until the whole right side is one value.",
                "So the first thing to run is ${case.first}"
            ),
            genericWrong = "That part cannot run yet: it is still waiting on something inside it. ${case.why}",
            wrong = buildMap<Any, String> {
                assignment?.let {
                    put(it, "The = is always the LAST step, never the first. It has nothing to store until the entire right side has collapsed into a single value.")
                }
                case.others.filter { it != assignment }.forEach {
                    put(it, "That step is waiting on a piece that has not been worked out yet. ${case.why}")
                }
            },
            codeLines = listOf(case.line)
        )
    }

    /**
     * Problem #17: one line is many invisible steps. Which Part Runs First asks for the opening
     * move; this asks the learner to see the WHOLE hidden sequence at once and count it. A line
     * that looks like one action is really three, four, five, and until that is visible the
     * learner keeps reading a line as a single unsplittable thing they either get or do not get.
     */
    private fun stepCounter(): Question {
        val i = (1..4).random()
        val k = (1..2).random()
        val n = (2..9).random()
        data class StepCase(val line: String, val steps: List<String>)
        val cases = listOf(
            StepCase(
                "x = data[$i]",
                listOf("look up index $i in data", "store the result in x")
            ),
            StepCase(
                "total = total + $n",
                listOf("read the old total", "add $n to it", "store the result back in total")
            ),
            StepCase(
                "total = total + data[$i]",
                listOf("read the old total", "look up index $i in data", "add the two", "store the result back in total")
            ),
            StepCase(
                "value = data[pos + $k]",
                listOf("work out pos + $k", "look that index up in data", "store the result in value")
            ),
            StepCase(
                "window = window - data[$i] + data[${i + 1}]",
                listOf("read the old window", "look up index $i", "look up index ${i + 1}", "subtract, then add", "store the result back in window")
            ),
            StepCase(
                "mid = (low + high) // 2",
                listOf("read low and high", "add them", "halve it with //", "store the result in mid")
            )
        )
        val case = cases.random()
        val count = case.steps.size
        return q(
            "How many separate steps does Python take to run this ONE line?",
            count,
            listOf(count, count - 1, count + 1, count - 2).filter { it >= 1 },
            case.line,
            listOf(
                "A line is not one action. Every lookup, every calculation and every store is its own step",
                "Here they are: ${case.steps.joinToString(", then ")}",
                "That is $count steps hiding in one line"
            ),
            listOf(case.line) + case.steps,
            genericWrong = "Count them one at a time: ${case.steps.joinToString(", then ")}. That is $count.",
            wrong = mapOf(
                (count - 1) as Any to "You missed one. It is easy to forget the last step: storing the result back into ${case.line.substringBefore(" =")} is work Python has to do, not something that just happens.",
                (count + 1) as Any to "You counted a step that is not there. Go through it slowly: ${case.steps.joinToString(", then ")}.",
                (count - 2) as Any to "This line looks like one action, but it is $count. Each lookup and each calculation has to happen before the next one can start.",
                1 as Any to "One line is not one step. This line hides $count of them: ${case.steps.joinToString(", then ")}."
            ),
            codeLines = listOf(case.line)
        )
    }

    private fun insideOut(): Question {
        val size = (5..6).random()
        val data = List(size) { (1..20).random() }
        val emojis = emojisFor(size)
        val pos = (2..size - 1).random()
        val k = (1..2).random()
        val window = (20..60).random()
        // This is literally the sliding window update line, met before the algorithm is named.
        val leaving = data[pos - k]
        val entering = data[pos]
        val answer = window - leaving + entering
        return q(
            "window = $window. What does this line leave in window?",
            answer,
            distractInts(answer, (answer - 10)..(answer + 10)) + listOf(window, window + entering),
            "data = $data, window = $window, pos = $pos",
            listOf(
                "Innermost first: pos - $k is ${pos - k}",
                "Now the lookups: data[${pos - k}] is $leaving, and data[$pos] is $entering",
                "Only now does the arithmetic run: $window - $leaving + $entering = $answer"
            ),
            listOf(
                "window - data[pos - $k] + data[pos]",
                "$window - data[${pos - k}] + data[$pos]",
                "$window - $leaving + $entering",
                "$answer"
            ),
            genericWrong = "Work from the inside out: pos - $k is ${pos - k}, so the line is $window - $leaving + $entering = $answer.",
            wrong = mapOf(
                (window - pos + k) as Any to "You subtracted the INDEX ${pos - k} instead of the value parked there. data[${pos - k}] is $leaving, and $leaving is what leaves the window.",
                (window + entering) as Any to "You added the incoming $entering but never took the outgoing $leaving away. A window that only grows is not a window.",
                (window - leaving) as Any to "You dropped the outgoing $leaving but never let the new number in. data[$pos] is $entering, and it joins the window on the same line.",
                window as Any to "That is the window before the line ran. One number leaves it and one joins it, so it cannot come out unchanged.",
                (window + leaving - entering) as Any to "You have the two the wrong way round. data[${pos - k}] = $leaving is the one FALLING OFF the left, and data[$pos] = $entering is the one arriving on the right."
            ),
            visualArray = data, visualEmojis = emojis,
            codeLines = listOf("window = window - data[pos - $k] + data[pos]")
        )
    }

    // ---------------- Computer Simulator ----------------
    private fun becomeCpu(): Question {
        val emojis = boxEmojis(2)
        val a = (1..12).random(); val b = (1..12).random()
        val op = listOf("+", "-", "*").random()
        val result = when (op) { "+" -> a + b; "-" -> a - b; else -> a * b }
        val code = listOf("a = $a", "b = $b", "a = a $op b")
        val askA = Random.nextBoolean()
        val answer = if (askA) result else b
        return q(
            "Run the lines in order. What is ${if (askA) "a" else "b"}?",
            answer,
            distractInts(answer, (answer - 8)..(answer + 8)) + listOf(a, b),
            code.joinToString(", "),
            listOf(
                if (askA) "a starts at $a, then becomes $a $op $b" else "b was set once and never touched again",
                "${if (askA) "a" else "b"} = $answer"
            ),
            genericWrong = if (askA)
                "Run the lines strictly in order: a is $a, b is $b, then a = a $op b overwrites a with $a $op $b = $result."
            else
                "Run the lines strictly in order. Only a is touched by the last line. b was set to $b and nothing ever changed it.",
            wrong = mapOf(
                a as Any to (if (askA) "That is where a STARTED. The last line overwrote it with $a $op $b." else "That is a's starting value, not b."),
                result as Any to (if (askA) "That is a." else "That is what a ended up as. The last line only writes to a, so b is untouched.")
            ),
            codeLines = code,
            memoryBoxes = listOf(unknownBox("a", emojis[0]), unknownBox("b", emojis[1]))
        )
    }

    private fun becomeRam(): Question {
        val emojis = boxEmojis(2)
        val x = (1..20).random(); val newX = (1..20).random()
        val code = listOf("x = $x", "y = x", "x = $newX")
        val askY = Random.nextBoolean()
        val answer = if (askY) x else newX
        return q(
            "What is ${if (askY) "y" else "x"} at the end?",
            answer,
            distractInts(answer, 1..20) + listOf(x, newX),
            code.joinToString(", "),
            listOf(
                if (askY) "y = x copied the value $x at that moment, it did not link to x"
                else "x was directly overwritten to $newX",
                "Later changes to x do not travel back into y",
                "${if (askY) "y" else "x"} = $answer"
            ),
            genericWrong = if (askY)
                "y = x took a COPY of what x held right then, which was $x. When x was later changed to $newX, y did not follow: it was never linked to x, only filled from it once."
            else
                "x was handed a new value, $newX, on the last line. The y = x line is history and does not reach back into x.",
            wrong = mapOf(
                (if (askY) newX else x) as Any to (if (askY)
                    "That is x's LATEST value. y was filled from x once, back when x was $x, and it has been sitting on that copy ever since. Changing x does not drag y along."
                else
                    "That was x's value before the last line replaced it with $newX.")
            ),
            codeLines = code,
            memoryBoxes = listOf(unknownBox("x", emojis[0]), unknownBox("y", emojis[1]))
        )
    }

    // ---------------- Prediction Brain ----------------
    private fun mentalReplay(): Question {
        val size = (4..6).random()
        val array = List(size) { (1..40).random() }
        val emojis = emojisFor(size)
        val pos = array.indices.random()
        val stepped = Random.nextBoolean()
        // Either read memory as it stands, or advance the loop one step first. Without the
        // second case the answer is simply the number printed in the question.
        val target = if (stepped) (pos + 1) % size else pos
        return q(
            if (stepped) "Code hidden. position = $pos, then the loop steps once. What is numbers[position] now?"
            else "Code hidden. position = $pos. What is numbers[position]?",
            array[target],
            distractInts(array[target], 1..40) + array,
            "numbers = $array, position = $pos",
            if (stepped) listOf("The step moves position to $target", "Look up numbers[$target]", "The value is ${array[target]}")
            else listOf("position holds $pos", "numbers[$pos] reaches into the array", "The value is ${array[pos]}"),
            genericWrong = if (stepped)
                "The code is hidden, but the state is not. position moves from $pos to $target, and numbers[$target] is ${array[target]}."
            else
                "The code is hidden, but the state is not. position holds $pos, and numbers[$pos] is ${array[pos]}.",
            wrong = buildMap<Any, String> {
                if (stepped) {
                    put(array[pos], "That is numbers[$pos], the value BEFORE the step. The loop moved position on to $target first.")
                }
                put(pos, "That is the position number, not the value parked there.")
                put(target, "That is a position number, not a value.")
            },
            visualArray = array, visualEmojis = emojis
        )
    }

    // ---------------- Translation Brain ----------------
    /**
     * Code to English and English to code are ONE muscle run in two directions, so they are one
     * game that flips at random. Two separate games here trained the same thing twice.
     */
    private data class TransCase(
        val code: String,
        val english: String,
        val wrongEnglish: List<String>,
        val wrongCode: List<String>
    )

    private fun transCases(): List<TransCase> {
        val i = (0..4).random()
        val n = (1..9).random()
        return listOf(
            TransCase(
                "total = total + data[$i]",
                "Take the current total, add the value at position $i, store it back in total",
                listOf(
                    "Replace total with the position number $i",
                    "Store total into the array at position $i",
                    "Multiply total by the value at position $i"
                ),
                listOf("total = data[$i]", "data[$i] = total", "total = $i + data[$i]")
            ),
            TransCase(
                "count = count + 1",
                "Take the current count, add one, store it back in count",
                listOf("Set count to exactly 1", "Compare count with 1", "Reset count back to zero"),
                listOf("count = 1", "count == 1", "1 = count + 1")
            ),
            TransCase(
                "x = data[$i]",
                "Look up the value at position $i and store it in x",
                listOf(
                    "Store x into the array at position $i",
                    "Add the value at position $i onto x",
                    "Set x to the position number $i"
                ),
                listOf("data[$i] = x", "x = $i", "x = x + data[$i]")
            ),
            TransCase(
                "if x > $n:",
                "If x is bigger than $n, run the indented block",
                listOf("Set x to $n", "Always run the block no matter what x is", "Check whether x equals $n"),
                listOf("if x = $n:", "if x >= $n:", "while x > $n:")
            ),
            TransCase(
                "for i in range($n):",
                "Repeat the block $n times, with i going 0 up to ${n - 1}",
                listOf(
                    "Repeat the block $n times with i going 1 up to $n",
                    "Run the block once with i set to $n",
                    "Keep looping until i is bigger than $n"
                ),
                listOf("for i in range(1, $n):", "for i in range($n + 1):", "while i < $n:")
            )
        )
    }

    private fun translateBothWays(): Question {
        val case = transCases().random()
        return if (Random.nextBoolean()) {
            q(
                "What does this line actually say?",
                case.english,
                case.wrongEnglish + case.english,
                case.code,
                listOf(
                    "Read the RIGHT side first, because that is what runs first",
                    "Then see where the result gets stored",
                    "Say it out loud as one plain sentence"
                ),
                genericWrong = "That sentence describes a different line. Read `${case.code}` right side first, then say where the result lands: ${case.english.replaceFirstChar { it.lowercase() }}.",
                wrong = case.wrongEnglish.associate { it as Any to
                    "That is not what `${case.code}` does. Walk it: the right side runs first, then the result is stored. In plain English it says: ${case.english.replaceFirstChar { c -> c.lowercase() }}." },
                codeLines = listOf(case.code)
            )
        } else {
            q(
                "Which line of code says this?",
                case.code,
                case.wrongCode + case.code,
                case.english,
                listOf(
                    "Find which variable is being updated, that goes on the left of the =",
                    "Find what is being looked up or added, that goes on the right",
                    "Match it to the line"
                ),
                genericWrong = "That line does something else. The sentence says: ${case.english.replaceFirstChar { it.lowercase() }}. Written out, that is `${case.code}`.",
                wrong = case.wrongCode.associate { it as Any to
                    "`$it` does not say that. Read the sentence again and ask which name gets UPDATED, and what gets read to update it. That gives `${case.code}`." }
            )
        }
    }

    // ---------------- Debugger Brain ----------------
    private fun bugHunter(): Question {
        val size = (3..5).random()
        val array = List(size) { (1..9).random() }
        val emojis = emojisFor(size)
        val correctTotal = array.sum()
        return when ((0..1).random()) {
            0 -> {
                val skipped = array.random()
                val shown = correctTotal - skipped
                q(
                    "Summing this array should give $correctTotal but the code printed $shown. Which number got skipped?",
                    skipped,
                    distractInts(skipped, 1..9) + array,
                    "data = $array, expected $correctTotal, got $shown",
                    listOf("Find the gap: $correctTotal - $shown", "That gap is $skipped", "So $skipped never got added"),
                    genericWrong = "The gap between what was expected and what was printed IS the culprit: $correctTotal - $shown = $skipped, so $skipped is the number that never got added.",
                    wrong = mapOf(
                        (correctTotal - shown + 1) as Any to "Close, but subtract exactly: $correctTotal - $shown = $skipped.",
                        shown as Any to "That is the wrong total the code printed, not the number missing from it.",
                        correctTotal as Any to "That is the total it should have reached. The bug is the DIFFERENCE between the two."
                    ),
                    visualArray = array, visualEmojis = emojis
                )
            }
            else -> {
                val doubled = array.random()
                val shown = correctTotal + doubled
                q(
                    "Summing this array should give $correctTotal but the code printed $shown. Which number got added twice?",
                    doubled,
                    distractInts(doubled, 1..9) + array,
                    "data = $array, expected $correctTotal, got $shown",
                    listOf("Find the excess: $shown - $correctTotal", "That excess is $doubled", "So $doubled was counted twice"),
                    genericWrong = "The overshoot IS the culprit: $shown - $correctTotal = $doubled, so $doubled is the number that got added a second time.",
                    wrong = mapOf(
                        shown as Any to "That is the wrong total the code printed, not the number that was double counted.",
                        correctTotal as Any to "That is the total it should have reached. The bug is the DIFFERENCE between the two."
                    ),
                    visualArray = array, visualEmojis = emojis
                )
            }
        }
    }

    // ---------------- Sliding Window ----------------
    private fun windowSlider(): Question {
        val size = (5..7).random()
        val array = List(size) { (1..15).random() }
        val emojis = emojisFor(size)
        val k = (2..3).random()
        val start = (0..(size - k - 1)).random()
        val oldSum = array.subList(start, start + k).sum()
        val leaving = array[start]
        val entering = array[start + k]
        val newSum = oldSum - leaving + entering
        val askLeaving = Random.nextBoolean()
        return if (askLeaving) {
            q(
                "The window covers indexes $start to ${start + k - 1} and slides one step right. Which number LEAVES?",
                leaving,
                distractInts(leaving, 1..15) + array,
                "data = $array, window $start..${start + k - 1}",
                listOf("Sliding right drops the leftmost number", "That is the one at index $start", "$leaving waves goodbye"),
                genericWrong = "Sliding right means the window lets go of its LEFTMOST number, the one at index $start, which is $leaving.",
                wrong = mapOf(
                    entering as Any to "That is the number JOINING the window from the right, at index ${start + k}. The question asked which one leaves.",
                    array[start + k - 1] as Any to "That is the rightmost number already inside the window. It stays. The one that leaves is the leftmost, $leaving."
                ),
                visualArray = array, visualEmojis = emojis
            )
        } else {
            q(
                "Window sum over indexes $start to ${start + k - 1} is $oldSum. Slide right. What is the new sum?",
                newSum,
                distractInts(newSum, (newSum - 8)..(newSum + 8)) + listOf(oldSum, oldSum + entering),
                "data = $array, old sum $oldSum",
                listOf("$leaving leaves the window", "$entering enters the window", "$oldSum - $leaving + $entering = $newSum"),
                listOf("$oldSum - $leaving + $entering", "$newSum"),
                genericWrong = "One number leaves and one joins, in the same step: $oldSum - $leaving + $entering = $newSum. You never re-add the whole window.",
                wrong = mapOf(
                    (oldSum + entering) as Any to "You let $entering in but never dropped $leaving. The window is a fixed size, so something has to leave every time something joins.",
                    (oldSum - leaving) as Any to "You dropped $leaving but forgot to let $entering in. The slide does both on the same step.",
                    oldSum as Any to "That is the sum before the slide. $leaving left and $entering arrived, so it cannot come out unchanged.",
                    (oldSum - entering + leaving) as Any to "You have them backwards: $leaving is on the LEFT edge and falls out, $entering arrives on the right."
                ),
                visualArray = array, visualEmojis = emojis
            )
        }
    }

    private fun windowBuilder(): Question {
        val size = (5..7).random()
        val array = List(size) { (1..15).random() }
        val emojis = emojisFor(size)
        val k = (2..3).random()
        val sum = array.take(k).sum()
        val oneTooMany = array.take(k + 1).sum()
        return q(
            "The window is the first $k numbers. What is the window sum?",
            sum,
            distractInts(sum, (sum - 8)..(sum + 8)) + oneTooMany,
            "data = $array, window size $k",
            listOf("The first window covers indexes 0 to ${k - 1}", "Add just those $k numbers", "Window sum is $sum"),
            genericWrong = "The first window is indexes 0 to ${k - 1}, so add exactly those $k numbers: ${array.take(k).joinToString(" + ")} = $sum.",
            wrong = mapOf(
                oneTooMany as Any to "You added $k + 1 numbers. A window of size $k covers indexes 0 to ${k - 1}, so index $k is one step too far.",
                array.sum() as Any to "That is the whole array. The window is only the first $k of them."
            ),
            visualArray = array, visualEmojis = emojis
        )
    }

    // ---------------- Two Pointers ----------------
    private fun pointerPinch(): Question {
        val size = (5..7).random()
        val array = (1..20).shuffled().take(size).sorted()
        val emojis = emojisFor(size)
        val left = (0..1).random()
        val right = size - 1 - (0..1).random()
        val sum = array[left] + array[right]
        // The target is drawn so all three moves come up: too small, too big, and a hit.
        val target = listOf(sum, sum + (1..6).random(), sum - (1..6).random()).random()
        val moveLeft = "Move left ▶️"
        val moveRight = "◀️ Move right"
        val found = "Found it 🎯"
        val answer = when {
            sum == target -> found
            sum < target -> moveLeft
            else -> moveRight
        }
        return q(
            "Sorted. left = $left, right = $right, target = $target. What happens next?",
            answer,
            listOf(moveLeft, moveRight, found),
            "data = $array, left = $left, right = $right, target = $target",
            listOf(
                "Add the two ends: ${array[left]} + ${array[right]} = $sum",
                when {
                    sum == target -> "$sum is exactly the target, so the search is over"
                    sum < target -> "$sum is too SMALL. The array is sorted, so the only way to get a bigger sum is to move left rightwards onto a bigger number"
                    else -> "$sum is too BIG. Moving right leftwards is the only way to reach a smaller number"
                },
                "That is why the array had to be sorted first"
            ),
            listOf("data[$left] + data[$right]", "${array[left]} + ${array[right]}", "$sum vs $target"),
            genericWrong = "Add the two ends first: ${array[left]} + ${array[right]} = $sum, against a target of $target.",
            wrong = buildMap<Any, String> {
                if (answer != moveLeft) put(moveLeft,
                    "Moving left rightwards lands on a BIGGER number, so it makes the sum grow. $sum is ${if (sum > target) "already too big" else "exactly the target"}, so growing it is the wrong direction.")
                if (answer != moveRight) put(moveRight,
                    "Moving right leftwards lands on a SMALLER number, so it shrinks the sum. $sum is ${if (sum < target) "already too small" else "exactly the target"}, so shrinking it is the wrong direction.")
                if (answer != found) put(found,
                    "$sum is not $target. The sum has to hit the target exactly before the search is over.")
            },
            visualArray = array, visualEmojis = emojis
        )
    }

    // ---------------- Prefix Sum ----------------
    private fun prefixBuilder(): Question {
        val size = (4..5).random()
        val data = List(size) { (1..9).random() }
        val emojis = emojisFor(size)
        val prefix = mutableListOf(0)
        data.forEach { prefix.add(prefix.last() + it) }
        val askRangeSum = Random.nextBoolean()
        return if (askRangeSum) {
            val i = (0..size - 2).random()
            val j = (i + 1 until size).random()
            val answer = prefix[j + 1] - prefix[i]
            q(
                "prefix = $prefix. What is the sum of data[$i] to data[$j]?",
                answer,
                distractInts(answer, (answer - 6)..(answer + 6)) + listOf(prefix[j] - prefix[i], prefix[j + 1]),
                "data = $data, prefix = $prefix",
                listOf(
                    "prefix[k] is the total of everything BEFORE index k",
                    "Everything up to and including $j is prefix[${j + 1}] = ${prefix[j + 1]}. Everything before $i is prefix[$i] = ${prefix[i]}",
                    "Subtract to peel off the front: ${prefix[j + 1]} - ${prefix[i]} = $answer, in one step instead of a loop"
                ),
                listOf("prefix[${j + 1}] - prefix[$i]", "${prefix[j + 1]} - ${prefix[i]}", "$answer"),
                genericWrong = "Take everything up to and including $j, then peel the front off: prefix[${j + 1}] - prefix[$i] = ${prefix[j + 1]} - ${prefix[i]} = $answer.",
                wrong = mapOf(
                    (prefix[j] - prefix[i]) as Any to "You used prefix[$j] instead of prefix[${j + 1}], which stops one short and leaves data[$j] out of the sum. prefix[k] is everything BEFORE k, so to include index $j you need prefix[${j + 1}].",
                    prefix[j + 1] as Any to "That is the total from the very start up to index $j. You still have to subtract prefix[$i] = ${prefix[i]} to peel off the part before index $i."
                ),
                visualArray = data, visualEmojis = emojis
            )
        } else {
            val k = (1..size).random()
            val answer = prefix[k]
            q(
                "prefix[0] is 0. What is prefix[$k]?",
                answer,
                distractInts(answer, (answer - 6)..(answer + 6)) + data,
                "data = $data",
                listOf(
                    "prefix[$k] holds the running total of the FIRST $k numbers",
                    "That is ${data.take(k).joinToString(" + ")}",
                    "prefix[$k] = $answer"
                ),
                listOf("prefix[$k]", data.take(k).joinToString(" + "), "$answer"),
                genericWrong = "prefix[$k] is the running total of the first $k numbers: ${data.take(k).joinToString(" + ")} = $answer.",
                wrong = buildMap<Any, String> {
                    put(data[k - 1], "That is just data[${k - 1}], one number. prefix[$k] is the TOTAL of everything up to it: ${data.take(k).joinToString(" + ")} = $answer.")
                    if (k < data.size) put(prefix[k + 1],
                        "That is prefix[${k + 1}], which is one number further along. prefix[$k] stops after the first $k.")
                },
                visualArray = data, visualEmojis = emojis
            )
        }
    }

    // ---------------- Hash Maps ----------------
    private fun countKeeper(): Question {
        val letters = listOf("a", "b", "c", "d")
        val items = List((6..8).random()) { letters.random() }
        val counts = letters.associateWith { l -> items.count { it == l } }
        val best = counts.maxByOrNull { it.value }!!
        val tied = counts.count { it.value == best.value } > 1
        return if (tied) {
            // A tie would have two right answers, so ask a question a tie cannot break.
            val target = letters.random()
            val answer = counts.getValue(target)
            q(
                "The loop counts every item. What is counts[\"$target\"]?",
                answer,
                distractInts(answer, 0..items.size),
                "items = $items",
                listOf(
                    "A hash map turns \"how many of each\" into ONE pass instead of one pass per letter",
                    "Each item bumps its own key by 1",
                    "\"$target\" appears $answer times"
                ),
                genericWrong = "One walk through the list, bumping only the key you land on. \"$target\" comes up $answer times.",
                wrong = mapOf(
                    items.size as Any to "That is the total number of items. Each key keeps its own count, and \"$target\" owns only $answer of them."
                ),
                codeLines = listOf("counts = {}", "for item in items:", "    counts[item] = counts.get(item, 0) + 1")
            )
        } else {
            q(
                "The loop counts every item. Which key ends with the HIGHEST count?",
                "\"${best.key}\"",
                letters.map { "\"$it\"" },
                "items = $items",
                listOf(
                    "Walk the list once, bumping each item's own key by 1",
                    "Final counts: ${counts.entries.joinToString(", ") { "\"${it.key}\": ${it.value}" }}",
                    "\"${best.key}\" wins with ${best.value}, and you never had to scan the list twice"
                ),
                genericWrong = "After one pass the counts are ${counts.entries.joinToString(", ") { "\"${it.key}\": ${it.value}" }}. \"${best.key}\" is the tallest with ${best.value}.",
                wrong = counts.filter { it.key != best.key }.map { (key, value) ->
                    "\"$key\"" as Any to "\"$key\" only comes up $value times. \"${best.key}\" comes up ${best.value}, which is more."
                }.toMap(),
                codeLines = listOf("counts = {}", "for item in items:", "    counts[item] = counts.get(item, 0) + 1")
            )
        }
    }

    // ---------------- Binary Search ----------------
    private fun halveIt(): Question {
        val size = listOf(5, 7, 9).random()
        val array = (1..40).shuffled().take(size).sorted()
        val emojis = emojisFor(size)
        val low = 0
        val high = size - 1
        val mid = (low + high) / 2
        val target = array.random()
        val goLeft = "Search the LEFT half ◀️"
        val goRight = "Search the RIGHT half ▶️"
        val found = "Found it 🎯"
        val answer = when {
            array[mid] == target -> found
            target < array[mid] -> goLeft
            else -> goRight
        }
        val askMid = Random.nextBoolean()
        return if (askMid) {
            q(
                "low = $low, high = $high. What is mid?",
                mid,
                distractInts(mid, 0..high),
                "data = $array, low = $low, high = $high",
                listOf(
                    "mid = (low + high) // 2, and the bracket runs first",
                    "($low + $high) // 2 = ${low + high} // 2",
                    "// throws away the remainder, so mid = $mid"
                ),
                listOf("(low + high) // 2", "($low + $high) // 2", "$mid"),
                genericWrong = "The bracket runs first: ($low + $high) is ${low + high}, and // 2 halves it and throws away any remainder, giving $mid.",
                wrong = mapOf(
                    (low + high) as Any to "That is low + high, but the line does not stop there. // 2 halves it, giving $mid.",
                    high as Any to "That is high, the right-hand edge. mid is the middle between low and high.",
                    array[mid] as Any to "That is the VALUE sitting at the middle. mid is the middle INDEX, which is $mid."
                ),
                visualArray = array, visualEmojis = emojis
            )
        } else {
            q(
                "Sorted. Looking for $target. mid = $mid, so data[mid] = ${array[mid]}. What next?",
                answer,
                listOf(goLeft, goRight, found),
                "data = $array, target = $target, mid = $mid",
                listOf(
                    "Compare the target to the middle: $target vs ${array[mid]}",
                    when {
                        array[mid] == target -> "They match, so the search is over"
                        target < array[mid] -> "$target is SMALLER, and the array is sorted, so everything right of mid is too big to bother with"
                        else -> "$target is BIGGER, and the array is sorted, so everything left of mid is too small to bother with"
                    },
                    if (answer == found) "One comparison, one answer"
                    else "Half the array just disappeared from one comparison"
                ),
                genericWrong = "Compare the target to the middle value: $target against ${array[mid]}. The array is sorted, so that one comparison tells you which half the target cannot possibly be in.",
                wrong = buildMap<Any, String> {
                    if (answer != goLeft) put(goLeft,
                        "Everything left of mid is SMALLER than ${array[mid]}, and $target is ${if (target > array[mid]) "bigger than that, so it cannot be hiding down there" else "the middle value itself"}.")
                    if (answer != goRight) put(goRight,
                        "Everything right of mid is BIGGER than ${array[mid]}, and $target is ${if (target < array[mid]) "smaller than that, so it cannot be hiding up there" else "the middle value itself"}.")
                    if (answer != found) put(found,
                        "data[mid] is ${array[mid]}, not $target. You have not found it yet, you have only ruled out half the array.")
                },
                visualArray = array, visualEmojis = emojis
            )
        }
    }

    // ---------------- Trees ----------------
    /** A fixed shape, random values, so the traversal ORDER is the thing being learned. */
    private fun treeWalk(): Question {
        val v = (1..9).shuffled().take(5)
        val root = v[0]; val l = v[1]; val r = v[2]; val ll = v[3]; val lr = v[4]
        val drawing = listOf(
            "      $root",
            "    /   \\",
            "   $l     $r",
            "  / \\",
            " $ll   $lr"
        )
        val preorder = listOf(root, l, ll, lr, r)
        val inorder = listOf(ll, l, lr, root, r)
        val postorder = listOf(ll, lr, l, r, root)
        val (name, order, why) = listOf(
            Triple("preorder", preorder, "Preorder is NODE, then left, then right. The root is always first."),
            Triple("inorder", inorder, "Inorder is left, then NODE, then right. You go as deep left as possible first, so the leftmost leaf comes out first."),
            Triple("postorder", postorder, "Postorder is left, then right, then NODE. The root is always LAST, because a node waits for both children.")
        ).random()
        val step = (0..1).random()
        val answer = order[step]
        return q(
            "Walk this tree in $name. Which node is visited ${if (step == 0) "FIRST" else "SECOND"}?",
            answer,
            v,
            "root = $root, left = $l, right = $r, children of $l are $ll and $lr",
            listOf(
                why,
                "Full $name walk: ${order.joinToString(", ")}",
                "So the ${if (step == 0) "first" else "second"} node is $answer"
            ),
            genericWrong = "$why The full $name walk is ${order.joinToString(", ")}, so node number ${step + 1} is $answer.",
            wrong = buildMap<Any, String> {
                listOf("preorder" to preorder, "inorder" to inorder, "postorder" to postorder)
                    .filter { it.first != name }
                    .forEach { (otherName, otherOrder) ->
                        if (otherOrder[step] != answer) put(otherOrder[step],
                            "${otherOrder[step]} is the node $otherName would visit here, not $name. All three walks touch the same nodes; only the ORDER changes, and that order IS the traversal.")
                    }
            },
            codeLines = drawing
        )
    }

    // ---------------- Graphs ----------------
    private fun bfsOrDfs(): Question {
        // A deliberately shallow-and-wide shape: BFS and DFS diverge on the very second step.
        val v = ('A'..'F').toList().shuffled().take(5).map { it.toString() }
        val (a, b, c, d, e) = v
        val edges = listOf(
            "$a -> $b, $c",
            "$b -> $d",
            "$c -> $e"
        )
        val bfs = listOf(a, b, c, d, e)
        val dfs = listOf(a, b, d, c, e)
        val useBfs = Random.nextBoolean()
        val order = if (useBfs) bfs else dfs
        val name = if (useBfs) "BFS" else "DFS"
        val step = (2..3).random()
        val answer = order[step]
        return q(
            "$name from $a. Which node is visited ${if (step == 2) "THIRD" else "FOURTH"}?",
            answer,
            v,
            "edges: ${edges.joinToString("; ")}, start = $a",
            listOf(
                if (useBfs) "BFS uses a QUEUE, so it finishes an entire level before going deeper: $a, then both of its neighbours $b and $c"
                else "DFS uses a STACK, so it dives as deep as it can before backing up: $a, then $b, then straight down to $d",
                "Full $name order: ${order.joinToString(", ")}",
                "So node number ${step + 1} is $answer"
            ),
            genericWrong = if (useBfs)
                "BFS finishes a whole level before going deeper: ${bfs.joinToString(", ")}. Node number ${step + 1} is $answer."
            else
                "DFS dives as deep as it can before backing up: ${dfs.joinToString(", ")}. Node number ${step + 1} is $answer.",
            wrong = buildMap<Any, String> {
                val other = if (useBfs) dfs else bfs
                if (other[step] != answer) put(other[step],
                    "${other[step]} is where ${if (useBfs) "DFS" else "BFS"} would be at this point. ${if (useBfs) "BFS does not dive: it finishes $a's whole level, $b and $c, before touching anything deeper." else "DFS does not sweep the level: it follows $b straight down to $d before it ever comes back for $c."}")
            },
            codeLines = edges
        )
    }

    private fun game(
        id: String,
        skillId: String,
        title: String,
        emoji: String,
        description: String,
        whyItHelps: String,
        isFlagship: Boolean = false,
        generator: () -> Question
    ) = GameDefinition(
        id = id,
        skillId = skillId,
        title = title,
        emoji = emoji,
        load = load(skillId),
        targetSpeedMs = speed(skillId),
        description = description,
        whyItHelps = whyItHelps,
        isFlagship = isFlagship,
        generator = generator
    )

    /**
     * One entry per distinct drill, and one flagship per category.
     *
     * Games that generated the identical question have been merged rather than kept for the sake
     * of a longer list: six symbol games became Symbol Match, English and Story Translator became
     * Translate Both Ways, and Become RAM plus CPU Simulator became the Computer Simulator pair.
     */
    val all: List<GameDefinition> = listOf(
        // ---------------- 🟢 Foundation ----------------
        game(
            "memory_box", "var.memory_box", "Memory Box", "📦",
            "Say what is inside a variable.",
            "A variable is a box, not a word.",
            isFlagship = true,
            generator = ::memoryBox
        ),
        game(
            "hold_that_number", "wm.hold_that_number", "Hold That Number", "🌪",
            "Track several variables at once.",
            "A computed value freezes. It does not follow.",
            isFlagship = true,
            generator = ::holdThatNumber
        ),

        game(
            "old_new_value", "assign.old_new", "Old to New Value", "➡️",
            "Name the OLD value, or the NEW one.",
            "This is what makes total = total + x click.",
            isFlagship = true,
            generator = ::oldToNewValue
        ),

        game(
            "symbol_match", "op.symbol_match", "Symbol Match", "🔣",
            "Put the missing symbol back in the line.",
            "= [ ] ( ) : , and . stop being noise.",
            isFlagship = true,
            generator = ::symbolDrill
        ),

        game(
            "speed_arithmetic", "arith.speed", "Speed Arithmetic", "⚡",
            "Fast maths, including % and //.",
            "Free arithmetic means all focus stays on logic.",
            isFlagship = true,
            generator = ::speedArithmetic
        ),
        game(
            "missing_operator", "arith.missing_operator", "Missing Operator", "❓",
            "The answer is given. Find the operator.",
            "Reasoning backwards, like debugging.",
            generator = ::missingOperator
        ),
        game(
            "complete_equation", "arith.complete_equation", "Complete Equation", "🧩",
            "Fill the missing number.",
            "Undoing an operation.",
            generator = ::completeEquation
        ),

        game(
            "true_or_false", "comp.true_false", "True or False", "⚖️",
            "Resolve a comparison.",
            "Every if and while is this one decision.",
            isFlagship = true,
            generator = ::comparisonQuestion
        ),

        game(
            "truth_table", "bool.truth_table", "Truth Table", "🔀",
            "Two comparisons, joined by and, or, not.",
            "and needs both. or needs one. not flips.",
            isFlagship = true,
            generator = ::truthTable
        ),
        game(
            "short_circuit", "bool.short_circuit", "Short Circuit", "⚡",
            "Does Python even read the right side?",
            "and quits on False. or quits on True.",
            generator = ::shortCircuit
        ),

        // ---------------- 🔵 Collections ----------------
        game(
            "index_vs_value", SkillRegistry.SKILL_INDEX_VS_VALUE, "Index vs Value", "🔀",
            "The question flips at random.",
            "The single biggest beginner mix up.",
            isFlagship = true,
            generator = ::arrayIndexVsValue
        ),
        game(
            "index_hunter", SkillRegistry.SKILL_INDEX, "Index Hunter", "🏹",
            "Given a position, name the value there.",
            "data[3] means: go to 3, grab what is inside.",
            generator = ::arrayIndexToValue
        ),
        game(
            "value_finder", SkillRegistry.SKILL_VALUE, "Value Finder", "🎯",
            "Given a value, name its position.",
            "The reverse lookup. Harder than it looks.",
            generator = ::arrayValueToIndex
        ),

        game(
            "count_race", "len.count_race", "Count Race", "📏",
            "Length, or last index. It alternates.",
            "Length counts from 1. Indexes count from 0.",
            isFlagship = true,
            generator = ::countRace
        ),

        game(
            "range_runner", "range.runner", "Range Runner", "🚶",
            "What range(n) gives, and never gives.",
            "range(5) never includes 5.",
            isFlagship = true,
            generator = ::rangeRunner
        ),
        game(
            "range_generator", "range.generator", "Range Generator", "🎲",
            "A start and a stop, not just a count.",
            "The two argument form real loops use.",
            generator = ::rangeGenerator
        ),

        game(
            "become_python", "loop.become_python", "Become Python", "🤖",
            "Be the interpreter. Where is position?",
            "Python moves position. You never assign it.",
            isFlagship = true,
            generator = ::becomePython
        ),
        game(
            "next_position", "loop.next_position", "Next Position", "▶️",
            "Step the loop, or spot that it is done.",
            "Loops end where you expect.",
            generator = ::nextPosition
        ),
        game(
            "find_numbers_position", "loop.find_numbers_position", "Find numbers[position]", "🔎",
            "Substitute position, then look it up.",
            "The line inside almost every loop.",
            generator = ::findNumbersPosition
        ),

        game(
            "char_hunter", "str.char_hunter", "Char Hunter", "🔤",
            "Index a string like it is a list.",
            "A string IS a list of characters.",
            isFlagship = true,
            generator = ::charHunter
        ),
        game(
            "slicer", "str.slicer", "Slicer", "✂️",
            "word[2:5] takes which letters?",
            "A slice stops BEFORE the end, like range.",
            generator = ::slicer
        ),

        game(
            "method_lab", "list.method_lab", "Method Lab", "🧰",
            "One method runs. Pick the new list.",
            "append, pop, insert, remove, finally sorted out.",
            isFlagship = true,
            generator = ::methodLab
        ),
        game(
            "mutation_trace", "list.mutation_trace", "Mutation Trace", "🧪",
            "Several methods in a row. Track the list.",
            "The list is changed in place, not rebuilt.",
            generator = ::mutationTrace
        ),

        game(
            "key_lookup", "dict.key_lookup", "Key Lookup", "🗝️",
            "Look up by key, not by position.",
            "A dict has no index. It has names.",
            isFlagship = true,
            generator = ::keyLookup
        ),
        game(
            "word_counter", "dict.counter", "Word Counter", "🔢",
            "Count items into a dict, one pass.",
            "A piggy bank per key.",
            generator = ::wordCounter
        ),

        game(
            "locked_box", "tuple.locked_box", "Locked Box", "📌",
            "Which lines does a tuple refuse?",
            "A tuple is frozen. Read yes, write never.",
            isFlagship = true,
            generator = ::lockedBox
        ),
        game(
            "unpack", "tuple.unpack", "Unpack", "🎁",
            "x, y, z = point. And the famous swap.",
            "Right side first is why a, b = b, a works.",
            generator = ::unpack
        ),

        // ---------------- 🟡 Control Flow ----------------
        game(
            "which_branch", "cond.which_branch", "Which Branch Runs", "🚦",
            "if or else. Only one of them runs.",
            "True runs the if and SKIPS the else.",
            isFlagship = true,
            generator = ::whichBranch
        ),
        game(
            "elif_chain", "cond.elif_chain", "Elif Chain", "🪜",
            "Four branches. Several are True.",
            "The first match wins. The rest never run.",
            generator = ::elifChain
        ),

        game(
            "stop_the_loop", "while.stop_the_loop", "Stop the Loop", "🛑",
            "Count the passes. Land on the final value.",
            "The condition is checked BEFORE each pass.",
            isFlagship = true,
            generator = ::stopTheLoop
        ),
        game(
            "forever_or_not", "while.forever", "Forever or Not", "♾️",
            "Does this loop ever stop?",
            "Spot the infinite loop before you run it.",
            generator = ::foreverOrNot
        ),

        game(
            "grid_walker", "nested.grid_walker", "Grid Walker", "🌀",
            "Inner loop runs fully, every outer pass.",
            "rows * cols, and you can see why.",
            isFlagship = true,
            generator = ::gridWalker
        ),
        game(
            "pair_counter", "nested.pair_counter", "Pair Counter", "🔢",
            "The inner loop starts at i + 1.",
            "The triangle behind every pairs problem.",
            generator = ::pairCounter
        ),

        game(
            "call_and_return", "func.call_return", "Call and Return", "📞",
            "Send a value in. Catch what comes out.",
            "return hands the value BACK to the caller.",
            isFlagship = true,
            generator = ::callAndReturn
        ),
        game(
            "parameter_passing", "func.parameters", "Parameter Passing", "🎚️",
            "f(3, 7). Which one is first?",
            "Arguments match by POSITION, not by name.",
            generator = ::parameterPassing
        ),
        game(
            "scope_game", "func.scope", "Scope Game", "🚪",
            "Does this variable still exist out here?",
            "Explains the NameError you keep hitting.",
            generator = ::scopeQuestion
        ),

        // ---------------- 🟣 Thinking ----------------
        game(
            "piggy_bank", "acc.piggy_bank", "Piggy Bank", "🐷",
            "Follow a running total.",
            "total just remembers the last answer.",
            isFlagship = true,
            generator = ::accumulatorChain
        ),
        game(
            "sum_as_you_go", "acc.sum_as_you_go", "Sum As You Go", "🔋",
            "total = total + data[position]. One beat.",
            "Lookup and running total, fused into one rep.",
            generator = ::sumAsYouGo
        ),

        game(
            "replace_everything", "sub.replace_everything", "Replace Everything", "🔍",
            "Expand a line one arrow at a time.",
            "9 + data[2] becomes 9 + 8 becomes 17.",
            isFlagship = true,
            generator = ::substitutionChain
        ),

        game(
            "runs_first", "expr.runs_first", "Which Part Runs First", "🎯",
            "One line, several things happening.",
            "The innermost bracket always goes first.",
            isFlagship = true,
            generator = ::runsFirst
        ),
        game(
            "step_counter", "expr.step_counter", "Step Counter", "🪜",
            "Count the hidden steps inside one line.",
            "One line is never one step.",
            generator = ::stepCounter
        ),
        game(
            "inside_out", "expr.inside_out", "Inside Out", "🧩",
            "window - data[pos - k] + data[pos]. Solve it.",
            "The scariest line in the app, in three steps.",
            generator = ::insideOut
        ),

        game(
            "become_cpu", "sim.cpu", "Become CPU", "⚙️",
            "Run the lines strictly in order.",
            "Stop reading code. Start running it.",
            isFlagship = true,
            generator = ::becomeCpu
        ),
        game(
            "become_ram", "sim.ram", "Become RAM", "🖥",
            "y = x copies. Then things change.",
            "y copied x. It did not follow x.",
            generator = ::becomeRam
        ),

        game(
            "mental_replay", "pred.mental_replay", "Mental Replay", "👁",
            "Code hidden. Only memory is shown.",
            "Reason from state alone, like a debugger.",
            isFlagship = true,
            generator = ::mentalReplay
        ),

        game(
            "translate_both_ways", "trans.both_ways", "Translate Both Ways", "📖",
            "Code to English, English to code. It flips.",
            "If you cannot say it, you cannot debug it.",
            isFlagship = true,
            generator = ::translateBothWays
        ),

        game(
            "bug_hunter", "debug.bug_hunter", "Bug Hunter", "🐞",
            "The total is wrong. Find the culprit.",
            "A wrong value becomes a clue, not a wall.",
            isFlagship = true,
            generator = ::bugHunter
        ),

        // ---------------- 🔴 Algorithms ----------------
        game(
            "window_slider", "algo.window_slider", "Window Slider", "↔️",
            "One value leaves 👋. One enters 👣.",
            "The whole algorithm. No formulas.",
            isFlagship = true,
            generator = ::windowSlider
        ),
        game(
            "window_builder", "algo.window_builder", "Window Builder", "🪟",
            "Build the first window and sum it.",
            "The first window is just an accumulator.",
            generator = ::windowBuilder
        ),

        game(
            "pointer_pinch", "algo.pointer_pinch", "Pointer Pinch", "↔️",
            "Too small, too big, or a hit?",
            "Sorted is what lets a pointer move with confidence.",
            isFlagship = true,
            generator = ::pointerPinch
        ),

        game(
            "prefix_builder", "algo.prefix_builder", "Prefix Builder", "🧾",
            "Build the running totals, then subtract.",
            "Any range sum, in one step, with no loop.",
            isFlagship = true,
            generator = ::prefixBuilder
        ),

        game(
            "count_keeper", "algo.count_keeper", "Count Keeper", "🗺️",
            "Count everything in a single pass.",
            "A dict turns counting into one walk, not many.",
            isFlagship = true,
            generator = ::countKeeper
        ),

        game(
            "halve_it", "algo.halve_it", "Halve It", "🔍",
            "Compare to the middle. Throw away a half.",
            "Sorted plus one comparison kills half the work.",
            isFlagship = true,
            generator = ::halveIt
        ),

        game(
            "tree_walk", "algo.tree_walk", "Tree Walk", "🌳",
            "Preorder, inorder, postorder. Same tree.",
            "Where the node sits in the order IS the traversal.",
            isFlagship = true,
            generator = ::treeWalk
        ),

        game(
            "bfs_or_dfs", "algo.bfs_dfs", "BFS or DFS", "🌐",
            "Level by level, or dive straight down?",
            "A queue goes wide. A stack goes deep.",
            isFlagship = true,
            generator = ::bfsOrDfs
        )
    )

    fun byId(id: String): GameDefinition? = all.find { it.id == id }

    fun firstGameForSkill(skillId: String): GameDefinition? = all.find { it.skillId == skillId }

    private fun categoryOf(game: GameDefinition): String =
        SkillRegistry.byId(game.skillId)?.category ?: "Other"

    /** The face of a category: what a player gets if they tap the category and not a drill. */
    fun flagshipOf(category: String): GameDefinition? =
        all.find { categoryOf(it) == category && it.isFlagship }

    /** Exercises grouped by category, in the order the registry defines the categories. */
    fun groupedByCategory(): LinkedHashMap<String, List<GameDefinition>> {
        val grouped = all.groupBy { categoryOf(it) }
        val result = LinkedHashMap<String, List<GameDefinition>>()
        SkillRegistry.categories.forEach { category ->
            grouped[category.name]?.let { result[category.name] = it }
        }
        return result
    }
}