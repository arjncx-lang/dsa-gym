package com.oneandonly.dsagym

import com.oneandonly.dsagym.domain.skills.BrainMap
import com.oneandonly.dsagym.domain.skills.SkillRegistry
import com.oneandonly.dsagym.games.common.GameCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * These guard the two properties that make a drill worth playing: the question must be
 * answerable, and the correct answer must not sit still.
 */
class GameCatalogTest {

    @Test
    fun `every question is well formed`() {
        GameCatalog.all.forEach { game ->
            repeat(200) {
                val q = game.generator()
                assertTrue("${game.id}: blank prompt", q.prompt.isNotBlank())
                assertTrue("${game.id}: needs 2+ options", q.options.size >= 2)
                assertTrue(
                    "${game.id}: correct answer missing from options. answer=${q.correctAnswer} options=${q.options}",
                    q.options.contains(q.correctAnswer)
                )
                assertEquals(
                    "${game.id}: duplicate options ${q.options}",
                    q.options.size, q.options.distinct().size
                )
                assertTrue("${game.id}: no invisible steps", q.invisibleSteps.isNotEmpty())
                assertTrue("${game.id}: no memory state", q.memoryState.isNotBlank())
            }
        }
    }

    /**
     * A wrong answer has to teach. Every option a player can actually tap, in every round of
     * every game, must come back with a sentence explaining what tapping it meant.
     */
    @Test
    fun `every wrong option explains itself`() {
        GameCatalog.all.forEach { game ->
            repeat(100) {
                val q = game.generator()
                q.options.filter { it != q.correctAnswer }.forEach { wrong ->
                    assertTrue(
                        "${game.id}: option '$wrong' has no explanation",
                        q.noteFor(wrong).isNotBlank()
                    )
                }
            }
        }
    }

    @Test
    fun `correct answer moves between rounds`() {
        GameCatalog.all.forEach { game ->
            val answers = (1..60).map { game.generator().correctAnswer }.toSet()
            assertTrue(
                "${game.id} always answers the same thing: ${answers.first()}",
                answers.size > 1
            )
        }
    }

    @Test
    fun `missing operator has exactly one valid answer`() {
        val game = GameCatalog.byId("missing_operator")!!
        val pattern = Regex("""(\d+) \? (\d+) = (-?\d+)""")

        repeat(500) {
            val q = game.generator()
            val (a, b, result) = pattern.find(q.prompt)!!.destructured
            val ai = a.toInt(); val bi = b.toInt(); val target = result.toInt()

            val valid = listOf("+", "-", "*", "%", "//").filter { op ->
                val computed = when (op) {
                    "+" -> ai + bi
                    "-" -> ai - bi
                    "*" -> ai * bi
                    "%" -> ai % bi
                    else -> ai / bi
                }
                computed == target
            }
            assertEquals("$ai ? $bi = $target has multiple answers: $valid", 1, valid.size)
        }
    }

    @Test
    fun `value finder never repeats a value in the array`() {
        val game = GameCatalog.byId("value_finder")!!
        repeat(500) {
            val array = game.generator().visualArray!!
            assertEquals("duplicate value makes the index ambiguous: $array", array.size, array.distinct().size)
        }
    }

    @Test
    fun `every category has exactly one flagship`() {
        GameCatalog.groupedByCategory().forEach { (category, games) ->
            val flagships = games.filter { it.isFlagship }
            assertEquals(
                "$category must have exactly one flagship, has ${flagships.map { it.title }}",
                1, flagships.size
            )
        }
    }

    @Test
    fun `every skill is playable and every category is on the brain map`() {
        SkillRegistry.all.forEach { skill ->
            assertTrue(
                "${skill.id} is a node nobody can play",
                GameCatalog.all.any { it.skillId == skill.id }
            )
        }
        SkillRegistry.categories.forEach { category ->
            assertTrue(
                "${category.name} has no games",
                GameCatalog.all.any { SkillRegistry.byId(it.skillId)?.category == category.name }
            )
            assertTrue(
                "${category.name} has no BrainMap entry, so it cannot say why it exists",
                BrainMap.byCategory(category.name) != null
            )
        }
    }

    /**
     * The merge rule, enforced. Two categories that promise the same automatic skill are one
     * muscle wearing two names, and belong merged.
     */
    @Test
    fun `no two categories promise the same payoff`() {
        val payoffs = BrainMap.entries.map { it.payoff }
        assertEquals(
            "duplicate payoff means two categories train the same muscle",
            payoffs.size, payoffs.distinct().size
        )
    }

    @Test
    fun `prerequisites point at skills that exist`() {
        SkillRegistry.all.forEach { skill ->
            skill.prerequisiteSkillIds.forEach { prereq ->
                assertTrue(
                    "${skill.id} requires $prereq, which does not exist",
                    SkillRegistry.byId(prereq) != null
                )
            }
        }
    }

    @Test
    fun `numeric options are never negative when the answer is positive`() {
        GameCatalog.all.forEach { game ->
            repeat(100) {
                val q = game.generator()
                val nums = q.options.mapNotNull { it.toIntOrNull() }
                val answer = q.correctAnswer.toIntOrNull() ?: return@repeat
                if (answer >= 0) {
                    assertFalse(
                        "${game.id}: negative throwaway option in $nums",
                        nums.any { it < 0 }
                    )
                }
            }
        }
    }
}
