package com.oneandonly.dsagym.ui.exercises

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.oneandonly.dsagym.domain.skills.BrainMap
import com.oneandonly.dsagym.domain.skills.SkillGroup
import com.oneandonly.dsagym.domain.skills.SkillRegistry
import com.oneandonly.dsagym.games.common.GameCatalog
import com.oneandonly.dsagym.games.common.GameDefinition
import com.oneandonly.dsagym.games.common.GameMastery
import com.oneandonly.dsagym.ui.common.ProgressRing
import com.oneandonly.dsagym.ui.common.levelColor
import com.oneandonly.dsagym.ui.home.HomeViewModel

@Composable
fun ExercisesScreen(
    application: Application,
    onPlayGame: (String) -> Unit
) {
    val viewModel: HomeViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(application)
    )
    val state by viewModel.uiState.collectAsState()
    val categories = GameCatalog.groupedByCategory()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    "Exercises",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${GameCatalog.all.size} exercises · ${categories.size} muscles · " +
                        "${SkillGroup.entries.size} stages. Each drill is endless.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // Categories arrive in registry order, which is already grouped, so the group header is
        // emitted the first time a category from a new group shows up.
        var lastGroup: SkillGroup? = null
        // The item lambdas run later, during composition, so the number has to be a val captured
        // per category. Reading a loop var inside them would give every card the final count.
        categories.entries.forEachIndexed { categoryIndex, (category, games) ->
            val group = SkillRegistry.groupOf(category)
            val categoryNumber = categoryIndex + 1

            if (group != lastGroup) {
                lastGroup = group
                item(key = "group-${group.name}") { GroupHeader(group) }
            }

            item(key = "category-$category") {
                CategoryHeader(number = categoryNumber, category = category)
            }

            games.forEachIndexed { gameIndex, game ->
                item(key = game.id) {
                    ExerciseCard(
                        number = "$categoryNumber.${gameIndex + 1}",
                        game = game,
                        mastery = state.masteryOf(game.id),
                        onPlay = { onPlayGame(game.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(group: SkillGroup) {
    Column(modifier = Modifier.padding(top = 28.dp, bottom = 4.dp)) {
        Text(
            "${group.emoji}  ${group.title.uppercase()}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            group.blurb,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/** The payoff line is the promise of the category, so it sits right under its name. */
@Composable
private fun CategoryHeader(number: Int, category: String) {
    Column(modifier = Modifier.padding(top = 16.dp, bottom = 2.dp)) {
        Text(
            "$number  ${SkillRegistry.categoryEmoji(category)}  ${category.uppercase()}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BrainMap.byCategory(category)?.let { entry ->
            Text(
                entry.payoff,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Composable
private fun ExerciseCard(
    number: String,
    game: GameDefinition,
    mastery: GameMastery,
    onPlay: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onPlay),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                game.emoji,
                fontSize = 20.sp,
                modifier = Modifier.width(34.dp)
            )

            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        number,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        game.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    if (game.isFlagship) {
                        FlagshipBadge(modifier = Modifier.padding(start = 8.dp))
                    }
                }
                Text(
                    game.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    game.whyItHelps,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    if (mastery.attempts == 0) "Not started"
                    else "${mastery.attempts} reps · ${mastery.accuracy}% · ${mastery.statusLine}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mastery.attempts == 0) MaterialTheme.colorScheme.onSurfaceVariant
                    else levelColor(mastery.level),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            ProgressRing(progress = mastery.progress, level = mastery.level)
        }
    }
}

/** Marks the one drill that is the face of its category. */
@Composable
private fun FlagshipBadge(modifier: Modifier = Modifier) {
    Text(
        "★ MAIN",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}