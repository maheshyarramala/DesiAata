package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entity.ChallengeInstanceEntity
import com.example.core.database.entity.ChallengeRewardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChallengeDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChallengesIgnore(challenges: List<ChallengeInstanceEntity>)

    @Update
    suspend fun updateChallenge(challenge: ChallengeInstanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenges(challenges: List<ChallengeInstanceEntity>)

    @Query("SELECT * FROM challenge_instances WHERE player_id = :playerId ORDER BY period ASC, difficulty ASC, starts_at_epoch_ms DESC")
    fun observeChallengesForPlayer(playerId: String): Flow<List<ChallengeInstanceEntity>>

    @Query("SELECT * FROM challenge_instances WHERE player_id = :playerId ORDER BY period ASC, starts_at_epoch_ms DESC")
    suspend fun getChallengesForPlayer(playerId: String): List<ChallengeInstanceEntity>

    @Query("SELECT * FROM challenge_instances WHERE player_id = :playerId AND period_key = :periodKey")
    suspend fun getChallengesForPeriod(playerId: String, periodKey: String): List<ChallengeInstanceEntity>

    @Query("SELECT * FROM challenge_instances WHERE challenge_id = :challengeId")
    suspend fun getChallengeById(challengeId: String): ChallengeInstanceEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRewardIgnore(reward: ChallengeRewardEntity): Long

    @Query("SELECT * FROM challenge_rewards WHERE player_id = :playerId ORDER BY claimed_at_epoch_ms DESC")
    fun observeRewardsForPlayer(playerId: String): Flow<List<ChallengeRewardEntity>>

    @Query("SELECT * FROM challenge_rewards ORDER BY claimed_at_epoch_ms DESC")
    fun observeAllRewards(): Flow<List<ChallengeRewardEntity>>

    @Query("SELECT * FROM challenge_rewards WHERE player_id = :playerId AND challenge_id = :challengeId LIMIT 1")
    suspend fun getRewardForChallenge(playerId: String, challengeId: String): ChallengeRewardEntity?

    @Query("SELECT COALESCE(SUM(points_awarded), 0) FROM challenge_rewards WHERE player_id = :playerId")
    suspend fun getTotalChallengePoints(playerId: String): Int
}
