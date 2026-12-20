package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entity.PlayerStatisticsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerStatisticsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatistics(statistics: PlayerStatisticsEntity)

    @Update
    suspend fun updateStatistics(statistics: PlayerStatisticsEntity)

    @Query("SELECT * FROM player_statistics WHERE player_id = :playerId")
    fun observeStatistics(playerId: String): Flow<PlayerStatisticsEntity?>

    @Query("SELECT * FROM player_statistics WHERE player_id = :playerId")
    suspend fun getStatistics(playerId: String): PlayerStatisticsEntity?

    @Query("SELECT * FROM player_statistics")
    fun observeAllStatistics(): Flow<List<PlayerStatisticsEntity>>
}
