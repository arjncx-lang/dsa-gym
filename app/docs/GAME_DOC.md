# DSA GYM — GAME DOC

**55 exercises · 33 muscles · 5 stages**

---

## CHANGELOG

Every change below is justified by a DIAGNOSIS problem number. Nothing was added for variety.

**CUT — 5 exercises (all duplicates under the OVERLAP RULE)**

| Cut | Trained the same invisible operation as | Problem still covered by |
|---|---|---|
| `Replace Value` (1.2) | Old to New Value — "read the old, overwrite the box" | #2, #3 → Old to New Value ★ |
| `Variable Recall` (1.3) | Hold That Number — "keep two boxes apart" | #1, #16 → Memory Box ★, Hold That Number ★ |
| `Value Chain` (2.2) | Piggy Bank — "run a chain of updates, one line at a time" | #16, #18 → Piggy Bank ★, Become CPU ★ |
| `Replace Memory` (Assignment) | Old to New Value — identical operation, only the operator differed. **Merged**: its operator randomisation now lives inside Old to New Value, which used to always be `+` and was therefore memorisable at the operator level (ANTI-MEMORIZATION RULE) | #2, #3 → Old to New Value ★ |
| `Predict Output` (Prediction) | Piggy Bank / Value Chain — same generator shape: start a variable, apply 2–3 updates, name the final value | #18 → Become CPU ★, Mental Replay ★ |

Prediction Brain keeps its muscle: **Mental Replay** is now its ★ MAIN. Its invisible operation is
distinct from Become CPU's — reason from *state alone*, with the code hidden — so the muscle is not
lost, only its face changes.

**ADDED — 2 exercises**

| Added | Stage · Muscle | DIAGNOSIS problem | Why nothing else covered it |
|---|---|---|---|
| 🔋 **Sum As You Go** | Thinking · Accumulator Brain | **#10** — arithmetic fused with lookup | Piggy Bank accumulates but never looks up. Find numbers[position] looks up but never accumulates. Replace Everything does lookup + arithmetic but never writes back to memory. Nothing made all four steps happen in one beat — which is exactly what every loop body is made of. |
| 🪜 **Step Counter** | Thinking · Expression Brain | **#17** — one line = many invisible steps | Which Part Runs First asks only for the *opening move*. Nothing asked the learner to see the *whole hidden sequence at once* and count it. Until a line is visibly several steps, it stays one unsplittable thing you either get or you don't. |

**FEEDBACK — all 55 exercises (Problem #20)**

Every wrong option now returns one sentence naming the specific misconception that produces
*exactly that option*. A wrong answer is a diagnosis, not a buzzer. This is enforced by a test:
`every wrong option explains itself` plays 100 rounds of all 55 exercises and fails the build if a
single tappable wrong option comes back without an explanation.

The wrong-answer screen now leads with **what your answer meant**, before it shows the right one.

---

## THE TWO NEW EXERCISES

### 🔋 20.2  SUM AS YOU GO
*Thinking · Accumulator Brain · not MAIN (Piggy Bank ★ keeps the muscle's face)*

    What you do:   Look up a value and add it to a running total, in one line.
    Why it helps:  total = total + data[position] is FOUR steps wearing one line's clothes.
    Difficulty:    🟠 hard   ·   target speed 4.5s
    Needs first:   Piggy Bank, Find numbers[position]

    ── Example round ──
    Shown:     data = [4, 12, 7, 19, 3]
               total = 16     position = 2
               total = total + data[position]
    Asked:     total = 16, position = 2. What is total after this line?
    Options:   23   |   18   |   7   |   16   |   2
    Answer:    23
    Steps it teaches:
               - Swap position for its value: data[position] becomes data[2]
               - Look that up: data[2] is 7. Only now is there a number to add
               - Add it onto the total already there: 16 + 7 = 23

    Wrong answers, and what each one means:
               18  →  You added the POSITION instead of the value stored there. data[2]
                      is a lookup: it hands back 7, and 7 is what gets added.
               7   →  That is the value you looked up, but the line does not stop there.
                      It adds that 7 onto the total already in the box: 16 + 7 = 23.
               16  →  That is the total BEFORE the line ran. The line reads it, adds
                      data[2] onto it, and stores the new number back.
               2   →  That is the position. It is a door number, not the thing behind it.

    ── Another round, to show what changes ──
    Shown:     data = [8, 3, 15, 6]
               total = 9      position = 0
               total = total + data[position]
    Asked:     total = 9, position = 0. What is total after this line?
    Options:   17   |   9   |   8   |   0   |   12
    Answer:    17
    Steps it teaches:
               - Swap position for its value: data[position] becomes data[0]
               - Look that up: data[0] is 8. Only now is there a number to add
               - Add it onto the total already there: 9 + 8 = 17

    Expansion:  total = total + data[position]
                total = 9 + data[0]
                total = 9 + 8
                total = 17

Randomises: array size, array values, position, starting total. The four-step operation never moves.

---

### 🪜 22.2  STEP COUNTER
*Thinking · Expression Brain · not MAIN (Which Part Runs First ★ keeps the muscle's face)*

    What you do:   Count the hidden steps inside one line.
    Why it helps:  One line is never one step.
    Difficulty:    🟠 hard   ·   target speed 5.0s
    Needs first:   Which Part Runs First

    ── Example round ──
    Shown:     total = total + data[3]
    Asked:     How many separate steps does Python take to run this ONE line?
    Options:   4   |   3   |   5   |   2
    Answer:    4
    Steps it teaches:
               - A line is not one action. Every lookup, calculation and store is its own step
               - Here they are: read the old total, then look up index 3 in data, then add
                 the two, then store the result back in total
               - That is 4 steps hiding in one line

    Wrong answers, and what each one means:
               3  →  You missed one. It is easy to forget the last step: storing the result
                     back into total is work Python has to do, not something that just happens.
               5  →  You counted a step that is not there. Go through it slowly: read the old
                     total, look up index 3, add the two, store it back.
               2  →  This line looks like one action, but it is 4. Each lookup and each
                     calculation has to happen before the next one can start.

    ── Another round, to show what changes ──
    Shown:     value = data[pos + 2]
    Asked:     How many separate steps does Python take to run this ONE line?
    Options:   3   |   2   |   4   |   1
    Answer:    3
    Steps it teaches:
               - A line is not one action. Every lookup, calculation and store is its own step
               - Here they are: work out pos + 2, then look that index up in data, then store
                 the result in value
               - That is 3 steps hiding in one line

Randomises: which line is shown (6 shapes, from 2 steps to 5), the index, the offset, the operand.
The operation — decompose one line into its ordered hidden steps — never moves.

---

## THE ROSTER AFTER THE EDIT

★ = MAIN exercise, the face of its muscle.

### 🟢 Foundation — reading a single line without guessing

| Muscle | Exercises |
|---|---|
| 📦 Variable Memory | ★ Memory Box |
| 🧠 Working Memory | ★ Hold That Number |
| ✍️ Assignment Brain | ★ Old to New Value *(now randomises the operator)* |
| 🔣 Operator Brain | ★ Symbol Match |
| ➕ Arithmetic Brain | ★ Speed Arithmetic · Missing Operator · Complete Equation |
| ⚖️ Comparison Brain | ★ True or False |
| 🔀 Boolean Brain | ★ Truth Table · Short Circuit |

### 🔵 Collections — data with more than one thing in it

| Muscle | Exercises |
|---|---|
| 📚 Array Brain | ★ Index vs Value · Index Hunter · Value Finder |
| 📏 Length Brain | ★ Count Race |
| 🔁 Range Brain | ★ Range Runner · Range Generator |
| 🔄 Loop Brain | ★ Become Python · Next Position · Find numbers[position] |
| 🔤 String Brain | ★ Char Hunter · Slicer |
| 🧰 List Method Brain | ★ Method Lab · Mutation Trace |
| 🗝️ Dictionary Brain | ★ Key Lookup · Word Counter |
| 📌 Tuple Brain | ★ Locked Box · Unpack |

### 🟡 Control Flow — which lines run, and how often

| Muscle | Exercises |
|---|---|
| 🚦 Condition Brain | ★ Which Branch Runs · Elif Chain |
| ♾️ While Brain | ★ Stop the Loop · Forever or Not |
| 🌀 Nested Loop Brain | ★ Grid Walker · Pair Counter |
| 📞 Function Brain | ★ Call and Return · Parameter Passing · Scope Game |

### 🟣 Thinking — running code in your head instead of reading it

| Muscle | Exercises |
|---|---|
| 🪙 Accumulator Brain | ★ Piggy Bank · **🔋 Sum As You Go** *(new — #10)* |
| 🔍 Substitution Brain | ★ Replace Everything |
| 🧩 Expression Brain | ★ Which Part Runs First · **🪜 Step Counter** *(new — #17)* · Inside Out |
| 🖥️ Computer Simulator | ★ Become CPU · Become RAM |
| 🔮 Prediction Brain | ★ Mental Replay *(promoted — Predict Output cut)* |
| 📖 Translation Brain | ★ Translate Both Ways |
| 🐞 Debugger Brain | ★ Bug Hunter |

### 🔴 Algorithms — every muscle above, used together

| Muscle | Exercises |
|---|---|
| 🪟 Sliding Window | ★ Window Slider · Window Builder |
| ↔️ Two Pointers | ★ Pointer Pinch |
| 🧾 Prefix Sum | ★ Prefix Builder |
| 🗺️ Hash Maps | ★ Count Keeper |
| 🔍 Binary Search | ★ Halve It |
| 🌳 Trees | ★ Tree Walk |
| 🌐 Graphs | ★ BFS or DFS |

---

Mastery is unchanged: **50 reps · 95% accuracy · across 3 separate days.**
Stage order, muscle names, the randomisation mechanic and the ★ MAIN logic are unchanged.
