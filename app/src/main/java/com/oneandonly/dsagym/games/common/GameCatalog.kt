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
            codeLines = code,
            memoryBoxes = boxes
        )
    }

    private fun replaceValue(): Question {
        val name = VAR_NAMES.random()
        val emoji = boxEmojis(1).first()
        val steps = (2..3).random()
        val values = List(steps) { (1..30).random() }
        val code = values.map { "$name = $it" }
        val finalValue = values.last()
        return q(
            "After these lines run, what is $name?",
            finalValue,
            distractInts(finalValue, 1..30) + values,
            code.joinToString(" then "),
            listOf(
                "Each line overwrites the box, it does not add to it",
                "Only the last line still counts",
                "$name ends at $finalValue"
            ),
            codeLines = code,
            memoryBoxes = listOf(unknownBox(name, emoji))
        )
    }

    private fun variableRecall(): Question {
        val names = VAR_NAMES.shuffled().take(2)
        val emojis = boxEmojis(2)
        val a = names[0]; val b = names[1]
        val a1 = (1..20).random(); val bVal = (1..20).random(); val a2 = (1..20).random()
        val code = listOf("$a = $a1", "$b = $bVal", "$a = $a2")
        val askA = Random.nextBoolean()
        val target = if (askA) a else b
        val answer = if (askA) a2 else bVal
        return q(
            "What is $target now?",
            answer,
            distractInts(answer, 1..20) + listOf(a1, bVal, a2),
            code.joinToString(", "),
            listOf(
                if (askA) "$a was overwritten by the last line" else "$b was never touched again",
                "Read only the lines that assign $target",
                "$target = $answer"
            ),
            codeLines = code,
            memoryBoxes = listOf(unknownBox(a, emojis[0]), unknownBox(b, emojis[1]))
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
        return q(
            "What is $target now?",
            answer,
            distractInts(answer, 1..30) + listOf(a, b, c, newA),
            code.joinToString(", "),
            listOf(
                if (askC) "c was computed once and frozen at $c" else "a was overwritten to $newA on the last line",
                "Changing a later does not recompute c",
                "$target = $answer"
            ),
            codeLines = code,
            memoryBoxes = listOf(
                unknownBox("a", emojis[0]),
                unknownBox("b", emojis[1]),
                unknownBox("c", emojis[2])
            )
        )
    }

    private fun valueChain(): Question {
        val name = VAR_NAMES.random()
        val emoji = boxEmojis(1).first()
        var value = (2..9).random()
        val code = mutableListOf("$name = $value")
        repeat((2..3).random()) {
            when ((0..2).random()) {
                0 -> { val n = (1..7).random(); value += n; code.add("$name = $name + $n") }
                1 -> { val n = (1..5).random(); value -= n; code.add("$name = $name - $n") }
                else -> { val n = (2..3).random(); value *= n; code.add("$name = $name * $n") }
            }
        }
        return q(
            "What is $name at the end?",
            value,
            distractInts(value, (value - 12)..(value + 12)),
            code.joinToString(" -> "),
            listOf("Run one line at a time", "Update the box after every line", "$name lands on $value"),
            codeLines = code,
            memoryBoxes = listOf(unknownBox(name, emoji))
        )
    }

    // ---------------- Assignment Brain ----------------
    private fun oldToNewValue(): Question {
        val emoji = boxEmojis(1).first()
        val old = (5..40).random()
        val add = (1..15).random()
        val askOld = Random.nextBoolean()
        val code = listOf("total = $old", "total = total + $add")
        val answer = if (askOld) old else old + add
        return q(
            if (askOld) "On the second line, what is the OLD value being read?" else "What is the NEW value of total?",
            answer,
            distractInts(answer, 1..60) + listOf(old, old + add, add),
            "total = $old",
            listOf(
                "The right side is calculated first, using the old total of $old",
                "Only then does total get replaced",
                if (askOld) "The old value is $old" else "The new value is ${old + add}"
            ),
            codeLines = code,
            memoryBoxes = listOf(MemoryBox("total", "$old ➜ ?", emoji))
        )
    }

    private fun assignmentUpdate(): Question {
        val name = VAR_NAMES.random()
        val emoji = boxEmojis(1).first()
        val old = (2..20).random()
        val (opText, n, result) = when ((0..2).random()) {
            0 -> { val n = (1..15).random(); Triple("+", n, old + n) }
            1 -> { val n = (1..10).random(); Triple("-", n, old - n) }
            else -> { val n = (2..4).random(); Triple("*", n, old * n) }
        }
        val code = listOf("$name = $old", "$name = $name $opText $n")
        return q(
            "What value replaces the old $name?",
            result,
            distractInts(result, (result - 10)..(result + 10)) + old,
            "$name = $old",
            listOf("Read the OLD $name, which is $old", "Work out $old $opText $n", "Store $result back into $name"),
            listOf("$name $opText $n", "$old $opText $n", "$result"),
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
            )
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

        return q(
            "$a ? $b = $result. Which operator fits?",
            op,
            ops,
            "$a ? $b = $result",
            listOf("Try each operator on $a and $b", "Only one lands on $result", "$op is the one")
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
        return q(
            "Fill the blank: $prompt",
            answer,
            distractInts(answer, 1..20),
            prompt,
            listOf("Work backwards from $result", "Undo the $op", "The blank is $answer")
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
            )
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
            codeLines = listOf("${s.varName} = ${s.value}", "(${s.left}) $op (${s.right})")
        )
    }

    // ---------------- Array Brain ----------------
    private fun arrayIndexToValue(): Question {
        val size = (4..6).random()
        val array = List(size) { (1..99).random() }
        val emojis = emojisFor(size)
        val idx = array.indices.random()
        return q(
            "What number is AT index $idx?",
            array[idx],
            distractInts(array[idx], 1..99),
            "array = $array",
            listOf("Start counting positions at 0", "Walk to position $idx", "Read the number stored there"),
            listOf("data[$idx]", "${array[idx]}"),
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
            visualArray = array, visualEmojis = emojis
        )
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
            distractInts(answer, 1..10),
            "data = $array",
            listOf(
                if (askLastIndex) "Counting starts at 0, so the last index is one less than the length"
                else "Count every item once",
                "The answer is $answer"
            ),
            visualArray = array, visualEmojis = emojis
        )
    }

    // ---------------- Range Brain ----------------
    private fun rangeRunner(): Question {
        val n = (3..9).random()
        return when ((0..2).random()) {
            0 -> q("range($n) stops BEFORE which number?", n, distractInts(n, 1..12),
                "range($n) gives 0..${n - 1}",
                listOf("range($n) starts at 0", "It never reaches $n itself", "$n is excluded"))
            1 -> q("What is the LAST number range($n) gives?", n - 1, distractInts(n - 1, 0..12),
                "range($n) gives 0..${n - 1}",
                listOf("range($n) starts at 0", "It stops before $n", "So the last one is ${n - 1}"))
            else -> q("How many numbers does range($n) give?", n, distractInts(n, 1..12),
                "range($n) gives 0..${n - 1}",
                listOf("It runs 0 up to ${n - 1}", "That is $n numbers in total"))
        }
    }

    private fun rangeGenerator(): Question {
        val start = (1..5).random(); val end = start + (2..6).random()
        return when ((0..2).random()) {
            0 -> q("range($start, $end) starts at which number?", start, distractInts(start, 0..12),
                "range($start, $end)", listOf("The first argument is the start", "It begins at $start"))
            1 -> q("What is the LAST number range($start, $end) gives?", end - 1, distractInts(end - 1, 0..12),
                "range($start, $end)", listOf("It stops before $end", "So the last one is ${end - 1}"))
            else -> q("How many numbers does range($start, $end) give?", end - start, distractInts(end - start, 1..10),
                "range($start, $end)", listOf("From $start up to ${end - 1}", "That is ${end - start} numbers"))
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
            distractInts(stepsTaken, 0..size),
            "data = $array, position started at 0",
            listOf("Python moves position by 1 after each step, you never assign it", "After $stepsTaken steps position is $stepsTaken"),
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
            else listOf("Take the current position $pos", "Add 1", "New position is ${pos + 1}")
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
                codeLines = listOf("word = \"$word\"")
            )
            else -> q(
                "What is len(word)?",
                word.length,
                distractInts(word.length, 2..9),
                "word = \"$word\"",
                listOf(
                    "len counts characters, starting from 1",
                    "\"$word\" has ${word.length} characters",
                    "So the last index is ${word.length - 1}, one less"
                ),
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
        if (end < word.length) options.add("\"${word.substring(start, end + 1)}\"")
        if (start > 0) options.add("\"${word.substring(start - 1, end)}\"")
        if (end - 1 > start) options.add("\"${word.substring(start, end - 1)}\"")
        if (end + 1 <= word.length && start + 1 < end) options.add("\"${word.substring(start + 1, end)}\"")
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
        // that some real method would have produced. Guessing by shape does not work.
        val options = mutableSetOf(case.result.toString())
        var guard = 0
        while (options.size < 4 && guard++ < 40) options.add(methodCase(data).result.toString())
        return q(
            "What is data after this line?",
            case.result.toString(),
            options.toList(),
            "data = $data",
            listOf(case.why, "Apply it to $data", "data becomes ${case.result}"),
            listOf(case.call, case.result.toString()),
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
                    codeLines = listOf("scores = {$shown}", "\"$key\" in scores")
                )
            }
            else -> q(
                "What is len(scores)?",
                size,
                distractInts(size, 2..7),
                "scores = {$shown}",
                listOf("len counts the KEY VALUE PAIRS, not the values on their own", "There are $size of them"),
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
            distractInts(answer, 0..items.size),
            "items = $items",
            listOf(
                "counts.get(item, 0) reads the running count, or 0 the first time the letter is seen",
                "Each pass adds 1 onto that count and stores it back, exactly like a piggy bank per key",
                "\"$target\" appears $answer times in $items"
            ),
            listOf("counts[\"$target\"]", "$answer"),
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
        val alsoTrue = listOf(90 to "A", 70 to "B", 50 to "C").filter { score >= it.first }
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
        return q(
            if (askMidway) "What is total after $midIndex of the additions?" else "What is total at the end?",
            answer,
            distractInts(answer, (answer - 10)..(answer + 10)) + start,
            code.joinToString(" -> "),
            listOf("total starts at $start", "Each line adds onto whatever total already held", "total reaches $answer"),
            codeLines = code,
            memoryBoxes = listOf(MemoryBox("total", "$start ➜ ?", emoji))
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
            codeLines = code,
            memoryBoxes = listOf(unknownBox("x", emojis[0]), unknownBox("y", emojis[1]))
        )
    }

    // ---------------- Prediction Brain ----------------
    private fun predictOutput(): Question {
        val name = VAR_NAMES.random()
        val emoji = boxEmojis(1).first()
        var value = (1..6).random()
        val code = mutableListOf("$name = $value")
        repeat((2..3).random()) {
            when ((0..1).random()) {
                0 -> { val n = (2..3).random(); value *= n; code.add("$name = $name * $n") }
                else -> { val n = (1..8).random(); value += n; code.add("$name = $name + $n") }
            }
        }
        return q(
            "Predict before running: what is $name?",
            value,
            distractInts(value, (value - 10)..(value + 10)),
            code.joinToString(" -> "),
            listOf("Do not skip ahead, run each line in your head", "$name ends at $value"),
            codeLines = code,
            memoryBoxes = listOf(unknownBox(name, emoji))
        )
    }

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
                )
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
                visualArray = array, visualEmojis = emojis
            )
        } else {
            q(
                "Window sum over indexes $start to ${start + k - 1} is $oldSum. Slide right. What is the new sum?",
                newSum,
                distractInts(newSum, (newSum - 8)..(newSum + 8)) + oldSum,
                "data = $array, old sum $oldSum",
                listOf("$leaving leaves the window", "$entering enters the window", "$oldSum - $leaving + $entering = $newSum"),
                listOf("$oldSum - $leaving + $entering", "$newSum"),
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
        return q(
            "The window is the first $k numbers. What is the window sum?",
            sum,
            distractInts(sum, (sum - 8)..(sum + 8)),
            "data = $array, window size $k",
            listOf("The first window covers indexes 0 to ${k - 1}", "Add just those $k numbers", "Window sum is $sum"),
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
            "replace_value", "var.replace_value", "Replace Value", "🔄",
            "One variable, assigned again and again.",
            "= overwrites. The old value is gone.",
            generator = ::replaceValue
        ),
        game(
            "variable_recall", "var.recall", "Variable Recall", "🧠",
            "Two variables change. Recall the right one.",
            "Stops you mixing up x and y.",
            generator = ::variableRecall
        ),

        game(
            "hold_that_number", "wm.hold_that_number", "Hold That Number", "🌪",
            "Track several variables at once.",
            "A computed value freezes. It does not follow.",
            isFlagship = true,
            generator = ::holdThatNumber
        ),
        game(
            "value_chain", "wm.value_chain", "Value Chain", "🔗",
            "Follow one value through many updates.",
            "Holds a number in your head across lines.",
            generator = ::valueChain
        ),

        game(
            "old_new_value", "assign.old_new", "Old to New Value", "➡️",
            "Name the OLD value, or the NEW one.",
            "This is what makes total = total + x click.",
            isFlagship = true,
            generator = ::oldToNewValue
        ),
        game(
            "replace_memory", "assign.replace_memory", "Replace Memory", "✍️",
            "Find the new value that replaces the old.",
            "Right side first, then overwrite.",
            generator = ::assignmentUpdate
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
            "predict_output", "pred.predict_output", "Predict Output", "🔮",
            "Predict before the reveal.",
            "Predicting builds understanding, not recognition.",
            isFlagship = true,
            generator = ::predictOutput
        ),
        game(
            "mental_replay", "pred.mental_replay", "Mental Replay", "👁",
            "Code hidden. Only memory is shown.",
            "Reason from state alone, like a debugger.",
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