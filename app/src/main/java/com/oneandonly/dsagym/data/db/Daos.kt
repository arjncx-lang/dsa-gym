package com.oneandonly.dsagym.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.oneandonly.dsagym.data.model.Attempt
import com.oneandonly.dsagym.data.model.MistakeCard
import com.oneandonly.dsagym.data.model.Profile
import com.oneandonly.dsagym.data.model.SkillStat
import kotlinx.coroutines.flow.Flow

/** Per-game totals, so each exercise can show how many times it has actually been played. */
data class GameStat(
    val gameId: String,
    val attempts: Int,
    val correct: Int,
    val distinctDays: Int
)

@Dao
interface AttemptDao {
    @Insert
    suspend fun insert(attempt: Attempt)

    @Query("SELECT * FROM attempts WHERE skillId = :skillId ORDER BY id DESC LIMIT :limit")
    suspend fun recentForSkill(skillId: String, limit: Int): List<Attempt>

    @Query("SELECT * FROM attempts WHERE skillId = :skillId ORDER BY id DESC LIMIT 50")
    fun recentForSkillFlow(skillId: String): Flow<List<Attempt>>

    @Query(
        """
        SELECT gameId,
               COUNT(*) AS attempts,
               SUM(CASE WHEN correct THEN 1 ELSE 0 END) AS correct,
               COUNT(DISTINCT epochDay) AS distinctDays
        FROM attempts
        GROUP BY gameId
        """
    )
    fun gameStatsFlow(): Flow<List<GameStat>>
}

@Dao
interface SkillStatDao {
    @Upsert
    suspend fun upsert(stat: SkillStat)

    @Query("SELECT * FROM skill_stats")
    fun allFlow(): Flow<List<SkillStat>>

    @Query("SELECT * FROM skill_stats WHERE skillId = :skillId")
    suspend fun get(skillId: String): SkillStat?
}

@Dao
interface MistakeCardDao {
    @Insert
    suspend fun insert(card: MistakeCard)

    @Upsert
    suspend fun upsert(card: MistakeCard)

    @Query("SELECT * FROM mistake_cards WHERE dissolved = 0 ORDER BY createdAt DESC")
    fun activeFlow(): Flow<List<MistakeCard>>

    @Query("SELECT * FROM mistake_cards WHERE id = :id")
    suspend fun get(id: Long): MistakeCard?
}

@Dao
interface ProfileDao {
    @Upsert
    suspend fun upsert(profile: Profile)

    @Query("SELECT * FROM profile WHERE id = 0")
    fun flow(): Flow<Profile?>

    @Query("SELECT * FROM profile WHERE id = 0")
    suspend fun get(): Profile?
}
