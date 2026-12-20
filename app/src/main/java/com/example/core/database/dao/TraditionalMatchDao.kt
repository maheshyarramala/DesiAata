package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.core.database.entity.TraditionalMatchEntity
import com.example.core.database.entity.TraditionalMatchWithMoves
import com.example.core.database.entity.TraditionalMoveEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TraditionalMatchDao {

    @Upsert
    suspend fun upsertMatch(match: TraditionalMatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoves(moves: List<TraditionalMoveEntity>)

    @Query("DELETE FROM traditional_moves WHERE match_id = :matchId")
    suspend fun deleteMovesForMatch(matchId: String)

    @Transaction
    suspend fun saveMatchWithMoves(
        match: TraditionalMatchEntity,
        moves: List<TraditionalMoveEntity>
    ) {
        upsertMatch(match)
        deleteMovesForMatch(match.matchId)
        if (moves.isNotEmpty()) {
            insertMoves(moves)
        }
    }

    @Transaction
    @Query(
        "SELECT * FROM traditional_matches WHERE match_status IN ('IN_PROGRESS', 'PAUSED') ORDER BY updated_at_epoch_ms DESC LIMIT 1"
    )
    fun observeLatestActiveMatch(): Flow<TraditionalMatchWithMoves?>

    @Transaction
    @Query(
        "SELECT * FROM traditional_matches WHERE game_id = :gameId AND match_status IN ('IN_PROGRESS', 'PAUSED') ORDER BY updated_at_epoch_ms DESC LIMIT 1"
    )
    fun observeActiveMatchForGame(gameId: String): Flow<TraditionalMatchWithMoves?>

    @Transaction
    @Query(
        "SELECT * FROM traditional_matches WHERE game_id = :gameId AND match_status IN ('IN_PROGRESS', 'PAUSED') ORDER BY updated_at_epoch_ms DESC LIMIT 1"
    )
    suspend fun getActiveMatchForGame(gameId: String): TraditionalMatchWithMoves?

    @Transaction
    @Query("SELECT * FROM traditional_matches WHERE match_id = :matchId")
    suspend fun getMatchWithMoves(matchId: String): TraditionalMatchWithMoves?

    @Transaction
    @Query("SELECT * FROM traditional_matches WHERE match_id = :matchId")
    fun observeMatchWithMoves(matchId: String): Flow<TraditionalMatchWithMoves?>

    @Transaction
    @Query(
        "SELECT * FROM traditional_matches WHERE game_id = :gameId AND match_status = 'COMPLETED' ORDER BY updated_at_epoch_ms DESC"
    )
    fun observeCompletedMatchesForGame(gameId: String): Flow<List<TraditionalMatchWithMoves>>

    @Query("DELETE FROM traditional_matches WHERE match_id = :matchId")
    suspend fun deleteMatch(matchId: String)
}
