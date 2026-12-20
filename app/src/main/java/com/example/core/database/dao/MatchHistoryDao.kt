package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.database.entity.MatchHistoryEntity
import com.example.core.database.entity.MatchWithGame
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchHistoryEntity)

    @Update
    suspend fun updateMatch(match: MatchHistoryEntity)

    @Delete
    suspend fun deleteMatch(match: MatchHistoryEntity)

    @Query("SELECT * FROM match_history WHERE player_id = :playerId ORDER BY start_time_epoch_ms DESC")
    fun observeMatchesForPlayer(playerId: String): Flow<List<MatchHistoryEntity>>

    @Query("SELECT * FROM match_history WHERE player_id = :playerId ORDER BY start_time_epoch_ms DESC")
    suspend fun getMatchesForPlayer(playerId: String): List<MatchHistoryEntity>

    @Query("SELECT * FROM match_history WHERE player_id = :playerId ORDER BY start_time_epoch_ms DESC LIMIT :limit")
    fun observeRecentMatches(playerId: String, limit: Int): Flow<List<MatchHistoryEntity>>

    @Transaction
    @Query("SELECT * FROM match_history WHERE player_id = :playerId ORDER BY start_time_epoch_ms DESC")
    fun observeMatchesWithGames(playerId: String): Flow<List<MatchWithGame>>

    @Query("DELETE FROM match_history WHERE player_id = :playerId")
    suspend fun clearMatchesForPlayer(playerId: String)
}
