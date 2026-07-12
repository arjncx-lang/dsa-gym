package com.oneandonly.dsagym.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attempts")
data class Attempt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val skillId: String,
    val gameId: String,
    val correct: Boolean,
    val answerTimeMs: Long,
    val assisted: Boolean,
    val epochDay: Long,
    val timestamp: Long
)

@Entity(tableName = "skill_stats")
data class SkillStat(
    @PrimaryKey val skillId: String,
    val rank: String = "LEARNING",
    val heat: Int = 0,
    val totalAttempts: Int = 0,
    val totalCorrect: Int = 0,
    val lastUpdated: Long = 0
)

@Entity(tableName = "mistake_cards")
data class MistakeCard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val skillId: String,
    val gameId: String,
    val promptSnapshot: String,
    /** The memory / data the question referred to. Without this the prompt alone is unanswerable. */
    val memoryState: String,
    val allOptions: String,
    val userAnswer: String,
    val correctAnswer: String,
    val missedStep: String,
    val timesRepeatedCorrectly: Int = 0,
    val lastCorrectEpochDay: Long = -1,
    val dissolved: Boolean = false,
    val createdAt: Long = 0
)

@Entity(tableName = "profile")
data class Profile(
    @PrimaryKey val id: Int = 0,
    val xp: Int = 0,
    val streakDays: Int = 0,
    val lastActiveEpochDay: Long = 0,
    val soundMuted: Boolean = false,
    val totalProblemsSolved: Int = 0,
    val totalSessionsCompleted: Int = 0,
    val themeMode: String = "SYSTEM"
)
