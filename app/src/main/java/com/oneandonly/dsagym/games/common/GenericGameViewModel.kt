package com.oneandonly.dsagym.games.common

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import com.oneandonly.dsagym.audio.Haptics
import com.oneandonly.dsagym.audio.SoundPlayer
import com.oneandonly.dsagym.data.repo.TrainingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

const val SESSION_LENGTH = 10

data class GameUiState(
    val question: Question,
    val combo: Int = 0,
    val sessionSolved: Int = 0,
    val sessionAttempted: Int = 0,
    val soundMuted: Boolean = false,
    val feedback: AnswerFeedback? = null,
    val showInvisibleSteps: Boolean = false,
    val showExpand: Boolean = false,
    val sessionComplete: Boolean = false
)

data class AnswerFeedback(
    val memoryState: String,
    val missedStep: String,
    val correctAnswer: String,
    /** What the answer the player actually tapped means. A wrong answer is a diagnosis. */
    val yourAnswer: String,
    val whyYourAnswerIsWrong: String
)

class GenericGameViewModel(
    application: Application,
    private val game: GameDefinition
) : AndroidViewModel(application) {

    private val repo = TrainingRepository.get(application)
    private val soundPlayer = SoundPlayer()
    private var questionStartMs = System.currentTimeMillis()
    private var usedAssist = false

    private val _uiState = MutableStateFlow(GameUiState(question = game.generator()))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repo.profileFlow().collect { profile ->
                _uiState.value = _uiState.value.copy(soundMuted = profile.soundMuted)
            }
        }
    }

    fun onOpenGhost() {
        usedAssist = true
        _uiState.value = _uiState.value.copy(showInvisibleSteps = true)
    }

    fun onCloseGhost() {
        _uiState.value = _uiState.value.copy(showInvisibleSteps = false)
    }

    fun onOpenExpand() {
        usedAssist = true
        _uiState.value = _uiState.value.copy(showExpand = true)
    }

    fun onCloseExpand() {
        _uiState.value = _uiState.value.copy(showExpand = false)
    }

    fun onMuteToggle() {
        viewModelScope.launch { repo.setSoundMuted(!_uiState.value.soundMuted) }
    }

    fun onAnswer(selected: String) {
        val state = _uiState.value
        val q = state.question
        val correct = selected == q.correctAnswer
        val answerTimeMs = System.currentTimeMillis() - questionStartMs
        val context = getApplication<Application>()

        if (correct) {
            Haptics.correct(context)
            soundPlayer.playCorrect(state.soundMuted)
        } else {
            Haptics.wrong(context)
            soundPlayer.playWrong(state.soundMuted)
        }

        val newAttempted = state.sessionAttempted + 1
        val sessionJustCompleted = newAttempted >= SESSION_LENGTH

        viewModelScope.launch {
            repo.recordAttempt(
                skillId = game.skillId,
                gameId = game.id,
                correct = correct,
                answerTimeMs = answerTimeMs,
                assisted = usedAssist
            )
            if (!correct) {
                repo.addMistakeCard(
                    skillId = game.skillId,
                    gameId = game.id,
                    promptSnapshot = q.prompt,
                    memoryState = q.memoryState,
                    allOptions = q.options,
                    userAnswer = selected,
                    correctAnswer = q.correctAnswer,
                    missedStep = q.invisibleSteps.first()
                )
            }
            if (sessionJustCompleted) {
                repo.completeSession()
            }
        }

        if (correct) {
            _uiState.value = state.copy(
                question = if (sessionJustCompleted) state.question else game.generator(),
                combo = state.combo + 1,
                sessionSolved = state.sessionSolved + 1,
                sessionAttempted = newAttempted,
                feedback = null,
                sessionComplete = sessionJustCompleted
            )
            questionStartMs = System.currentTimeMillis()
            usedAssist = false
        } else {
            _uiState.value = state.copy(
                combo = 0,
                sessionAttempted = newAttempted,
                feedback = if (sessionJustCompleted) null else AnswerFeedback(
                    memoryState = q.memoryState,
                    missedStep = q.invisibleSteps.first(),
                    correctAnswer = q.correctAnswer,
                    yourAnswer = selected,
                    whyYourAnswerIsWrong = q.noteFor(selected)
                ),
                sessionComplete = sessionJustCompleted
            )
        }
    }

    fun dismissFeedback() {
        val state = _uiState.value
        if (state.sessionAttempted >= SESSION_LENGTH) {
            _uiState.value = state.copy(feedback = null, sessionComplete = true)
        } else {
            _uiState.value = state.copy(feedback = null, question = game.generator())
        }
        questionStartMs = System.currentTimeMillis()
        usedAssist = false
    }

    fun startNewSession() {
        _uiState.value = GameUiState(question = game.generator(), soundMuted = _uiState.value.soundMuted)
        questionStartMs = System.currentTimeMillis()
        usedAssist = false
    }
}

class GenericGameViewModelFactory(
    private val application: Application,
    private val game: GameDefinition
) : ViewModelProvider.NewInstanceFactory() {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return GenericGameViewModel(application, game) as T
    }
}

@Composable
fun rememberGenericGameViewModel(application: Application, game: GameDefinition): GenericGameViewModel {
    return viewModel(factory = GenericGameViewModelFactory(application, game))
}
