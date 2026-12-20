package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.core.database.entity.PlayerGameStatisticsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerGameStatisticsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: PlayerGameStatisticsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(stats: List<PlayerGameStatisticsEntity>)

    @Query("SELECT * FROM player_game_statistics WHERE player_id = :playerId")
    fun observeStatsForPlayer(playerId: String): Flow<List<PlayerGameStatisticsEntity>>

    @Query("SELECT * FROM player_game_statistics WHERE player_id = :playerId")
    suspend fun getStatsForPlayer(playerId: String): List<PlayerGameStatisticsEntity>

    @Query("SELECT * FROM player_game_statistics WHERE player_id = :playerId AND game_id = :gameId")
    suspend fun getStatsForPlayerGame(playerId: String, gameId: String): PlayerGameStatisticsEntity?

    @Query("SELECT * FROM player_game_statistics")
    fun observeAllGameStats(): Flow<List<PlayerGameStatisticsEntity>>

    @Query("DELETE FROM player_game_statistics WHERE player_id = :playerId")
    suspend fun clearStatsForPlayer(playerId: String)
}
