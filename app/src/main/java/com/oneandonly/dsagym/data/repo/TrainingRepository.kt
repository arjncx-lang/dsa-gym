package com.oneandonly.dsagym.data.repo

import android.content.Context
import com.oneandonly.dsagym.data.db.AppDatabase
import com.oneandonly.dsagym.data.model.Attempt
import com.oneandonly.dsagym.data.model.MistakeCard
import com.oneandonly.dsagym.data.model.Profile
import com.oneandonly.dsagym.data.model.SkillStat
import com.oneandonly.dsagym.domain.mastery.BrainHeatCalculator
import com.oneandonly.dsagym.domain.mastery.MasteryCalculator
import com.oneandonly.dsagym.domain.skills.SkillRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

class TrainingRepository(context: Context) {

    private val db = AppDatabase.get(context)
    private val attemptDao = db.attemptDao()
    private val skillStatDao = db.skillStatDao()
    private val mistakeCardDao = db.mistakeCardDao()
    private val profileDao = db.profileDao()

    fun skillStatsFlow(): Flow<List<SkillStat>> = skillStatDao.allFlow()

    fun gameStatsFlow(): Flow<List<com.oneandonly.dsagym.data.db.GameStat>> = attemptDao.gameStatsFlow()

    fun mistakeCardsFlow(): Flow<List<MistakeCard>> = mistakeCardDao.activeFlow()

    fun profileFlow(): Flow<Profile> = profileDao.flow().map { it ?: Profile() }

    suspend fun recordAttempt(
        skillId: String,
        gameId: String,
        correct: Boolean,
        answerTimeMs: Long,
        assisted: Boolean
    ) {
        val now = System.currentTimeMillis()
        val epochDay = TimeUnit.MILLISECONDS.toDays(now)
        attemptDao.insert(
            Attempt(
                skillId = skillId,
                gameId = gameId,
                correct = correct,
                answerTimeMs = answerTimeMs,
                assisted = assisted,
                epochDay = epochDay,
                timestamp = now
            )
        )
        recomputeSkillStat(skillId, now)
        if (correct) {
            addXp(5)
            incrementProblemsSolved()
        } else {
            addXp(1)
        }
        touchStreak(epochDay)
    }

    /** Call when a bounded session (e.g. 10 questions) finishes. Awards a completion bonus. */
    suspend fun completeSession() {
        val profile = profileDao.get() ?: Profile()
        profileDao.upsert(
            profile.copy(
                xp = profile.xp + 15,
                totalSessionsCompleted = profile.totalSessionsCompleted + 1
            )
        )
    }

    private suspend fun incrementProblemsSolved() {
        val profile = profileDao.get() ?: Profile()
        profileDao.upsert(profile.copy(totalProblemsSolved = profile.totalProblemsSolved + 1))
    }

    private suspend fun recomputeSkillStat(skillId: String, now: Long) {
        val skill = SkillRegistry.byId(skillId) ?: return
        val recent = attemptDao.recentForSkill(skillId, limit = 50)
        val rank = MasteryCalculator.calculate(recent, skill.targetSpeedMs)
        val heat = BrainHeatCalculator.calculate(recent, now)
        val previous = skillStatDao.get(skillId)
        skillStatDao.upsert(
            SkillStat(
                skillId = skillId,
                rank = rank.name,
                heat = heat,
                totalAttempts = (previous?.totalAttempts ?: 0) + 1,
                totalCorrect = (previous?.totalCorrect ?: 0) + if (recent.firstOrNull()?.correct == true) 1 else 0,
                lastUpdated = now
            )
        )
    }

    suspend fun addMistakeCard(
        skillId: String,
        gameId: String,
        promptSnapshot: String,
        memoryState: String,
        allOptions: List<String>,
        userAnswer: String,
        correctAnswer: String,
        missedStep: String
    ) {
        mistakeCardDao.insert(
            MistakeCard(
                skillId = skillId,
                gameId = gameId,
                promptSnapshot = promptSnapshot,
                memoryState = memoryState,
                allOptions = allOptions.joinToString("|"),
                userAnswer = userAnswer,
                correctAnswer = correctAnswer,
                missedStep = missedStep,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /** Returns true if the card dissolved (answered correctly on 3 distinct days). */
    suspend fun answerMistakeCard(cardId: Long, correct: Boolean): Boolean {
        val card = mistakeCardDao.get(cardId) ?: return false
        if (!correct) return false
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        if (card.lastCorrectEpochDay == todayEpochDay) return false // already counted today
        val newCount = card.timesRepeatedCorrectly + 1
        val dissolved = newCount >= 3
        mistakeCardDao.upsert(
            card.copy(
                timesRepeatedCorrectly = newCount,
                lastCorrectEpochDay = todayEpochDay,
                dissolved = dissolved
            )
        )
        return dissolved
    }

    private suspend fun addXp(amount: Int) {
        val profile = profileDao.get() ?: Profile()
        profileDao.upsert(profile.copy(xp = profile.xp + amount))
    }

    private suspend fun touchStreak(todayEpochDay: Long) {
        val profile = profileDao.get() ?: Profile()
        val newStreak = when (todayEpochDay - profile.lastActiveEpochDay) {
            0L -> profile.streakDays.coerceAtLeast(1)
            1L -> profile.streakDays + 1
            else -> 1
        }
        profileDao.upsert(profile.copy(streakDays = newStreak, lastActiveEpochDay = todayEpochDay))
    }

    suspend fun setSoundMuted(muted: Boolean) {
        val profile = profileDao.get() ?: Profile()
        profileDao.upsert(profile.copy(soundMuted = muted))
    }

    suspend fun setThemeMode(mode: String) {
        val profile = profileDao.get() ?: Profile()
        profileDao.upsert(profile.copy(themeMode = mode))
    }

    companion object {
        @Volatile private var instance: TrainingRepository? = null

        fun get(context: Context): TrainingRepository {
            return instance ?: synchronized(this) {
                instance ?: TrainingRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
