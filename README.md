<p align="center">
  <img src="docs/logo.png" width="120" alt="DSA Gym logo">
</p>

<h1 align="center">DSA Gym</h1>

<p align="center">
  <b>55 exercises · 33 mental muscles · 5 stages</b><br>
  An Android trainer for the invisible steps between "I read the code" and "I ran the code".
</p>

---

## The idea

Most people learning to code do not fail at algorithms. They fail at the dozen tiny mental
steps that an algorithm silently assumes you already do automatically.

Sliding Window is not hard. But it quietly demands that you can already:

- see a variable as a box in memory, not a word on a page
- read `=` as *work out the right side, then overwrite*
- keep index and value as two things that never blur
- know that `range(5)` never gives you `5`
- expand `window - data[pos - k] + data[pos]` from the inside out, without flinching

Miss any one of those and the algorithm feels impossible, so you conclude you are bad at
algorithms. You are not. You are missing a prerequisite nobody named.

**DSA Gym names them, and then drills them as reps.**

## How it is built

The taxonomy is organised by *cognitive skill*, not by Python topic. Two rules govern it, and
both are enforced by tests rather than by good intentions:

**1. A muscle earns its place by owning a sentence.** Every category answers exactly one
question: *"after mastering this, what can I now do automatically?"* If two categories give the
same answer, they are one muscle wearing two names, and they get merged. A test fails the build
if two categories ever share a payoff.

**2. The correct answer must move.** Every exercise generates its numbers fresh each round. If a
drill could be beaten by tapping the same button every time, it would train recognition of an
option, not the mental step. A test plays 200 rounds of all 55 exercises and fails if any of them
sits still, or if a wrong option is ever a giveaway (a negative number next to positive ones, a
duplicate value that makes an index ambiguous, an operator puzzle with two valid answers).

Each muscle has exactly one **★ main exercise** — the face of that muscle. The rest train the
same muscle from another angle.

## The five stages

| Stage | Muscles |
|---|---|
| 🟢 **Foundation** — reading a single line without guessing | Variable Memory, Working Memory, Assignment, Operator, Arithmetic, Comparison, Boolean |
| 🔵 **Collections** — data with more than one thing in it | Array, Length, Range, Loop, String, List Methods, Dictionary, Tuple |
| 🟡 **Control Flow** — which lines run, and how often | Condition, While, Nested Loop, Function |
| 🟣 **Thinking** — running code in your head instead of reading it | Accumulator, Substitution, Expression, Computer Simulator, Prediction, Translation, Debugger |
| 🔴 **Algorithms** — every muscle above, used together | Sliding Window, Two Pointers, Prefix Sum, Hash Maps, Binary Search, Trees, Graphs |

Wrong answers are never just marked wrong. They replay the **invisible steps** — the reasoning
you were supposed to do — and expand the line one substitution at a time
(`9 + data[2]` → `9 + 8` → `17`).

An exercise is **automatic** at 50 reps, 95% accuracy, spread across 3 separate days. Reps are
the road, so the progress ring tracks reps toward that bar.

## Build it

```bash
git clone https://github.com/arjncx-lang/dsa-gym.git
cd dsa-gym
./gradlew assembleDebug          # APK
./gradlew testDebugUnitTest      # the rules above, enforced
```

Requires the Android SDK (compileSdk 36, minSdk 24). A clone produces an *unsigned* release
build: the signing key is not in this repo, and never will be.

Or just grab the APK from [Releases](../../releases).

## Tech

Kotlin · Jetpack Compose · Material 3 · Room · WorkManager · Navigation Compose

---

<sub>Built with <a href="https://claude.com/claude-code">Claude Code</a>.</sub>

---

## FAQ

- **What is DSA Gym?**
  DSA Gym is a free, open-source Android trainer built in Kotlin to practice data structures and algorithms mental models across 55 endless exercises and 33 cognitive skills.
