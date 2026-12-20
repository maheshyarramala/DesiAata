package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entity.AchievementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AchievementDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAchievementStrict(achievement: AchievementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(achievements: List<AchievementEntity>)

    @Update
    suspend fun updateAchievement(achievement: AchievementEntity)

    @Delete
    suspend fun deleteAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM achievements WHERE player_id = :playerId ORDER BY achievement_id ASC")
    fun observeAchievementsForPlayer(playerId: String): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE player_id = :playerId ORDER BY achievement_id ASC")
    suspend fun getAchievementsForPlayer(playerId: String): List<AchievementEntity>

    @Query("SELECT * FROM achievements WHERE player_id = :playerId AND code = :code")
    suspend fun getAchievementByCode(playerId: String, code: String): AchievementEntity?

    @Query("DELETE FROM achievements WHERE player_id = :playerId")
    suspend fun deleteAchievementsForPlayer(playerId: String)
}
