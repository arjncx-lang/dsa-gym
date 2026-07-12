package com.oneandonly.dsagym.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oneandonly.dsagym.data.model.Profile
import com.oneandonly.dsagym.data.repo.TrainingRepository
import com.oneandonly.dsagym.games.common.GameCatalog
import com.oneandonly.dsagym.games.common.GameMastery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class TrainingUiState(
    val profile: Profile = Profile(),
    val masteryByGameId: Map<String, GameMastery> = emptyMap()
) {
    fun masteryOf(gameId: String): GameMastery = masteryByGameId[gameId] ?: GameMastery.EMPTY

    val totalReps: Int get() = masteryByGameId.values.sumOf { it.attempts }
    val totalCorrect: Int get() = masteryByGameId.values.sumOf { it.correct }
    val accuracy: Int get() = if (totalReps == 0) 0 else (totalCorrect * 100) / totalReps
    val masteredCount: Int get() = masteryByGameId.values.count { it.isMastered }
    val startedCount: Int get() = masteryByGameId.values.count { it.attempts > 0 }
    val totalExercises: Int get() = GameCatalog.all.size

    /** Overall completion across every exercise, so the headline number cannot be gamed by one drill. */
    val overall: Float
        get() {
            if (totalExercises == 0) return 0f
            val sum = GameCatalog.all.sumOf { masteryOf(it.id).progress.toDouble() }
            return (sum / totalExercises).toFloat()
        }

    val levelTitle: String
        get() = when {
            overall >= 0.9f -> "Automatic"
            overall >= 0.6f -> "Fluent"
            overall >= 0.35f -> "Solid"
            overall >= 0.15f -> "Warming up"
            totalReps > 0 -> "Getting started"
            else -> "Not started"
        }

    /** The exercises worth doing next: started but not yet mastered, coldest first. */
    val inProgress: List<String>
        get() = GameCatalog.all
            .filter { masteryOf(it.id).attempts > 0 && !masteryOf(it.id).isMastered }
            .sortedBy { masteryOf(it.id).attempts }
            .map { it.id }
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = TrainingRepository.get(application)

    private val _uiState = MutableStateFlow(TrainingUiState())
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repo.profileFlow(), repo.gameStatsFlow()) { profile, stats ->
                TrainingUiState(
                    profile = profile,
                    masteryByGameId = stats.associate { stat ->
                        stat.gameId to GameMastery(stat.attempts, stat.correct, stat.distinctDays)
                    }
                )
            }.collect { _uiState.value = it }
        }
    }
}
