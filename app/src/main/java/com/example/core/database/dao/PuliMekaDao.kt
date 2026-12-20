package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.core.database.entity.PuliMekaMatchEntity
import com.example.core.database.entity.PuliMekaMatchWithMoves
import com.example.core.database.entity.PuliMekaMoveEntity
import com.example.core.database.entity.PuliMekaRulesetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PuliMekaDao {

    @Upsert
    suspend fun upsertRulesets(rulesets: List<PuliMekaRulesetEntity>)

    @Query("SELECT * FROM puli_meka_rulesets ORDER BY capture_threshold ASC")
    fun observeRulesets(): Flow<List<PuliMekaRulesetEntity>>

    @Query("SELECT * FROM puli_meka_rulesets WHERE ruleset_id = :rulesetId")
    suspend fun getRulesetById(rulesetId: String): PuliMekaRulesetEntity?

    @Upsert
    suspend fun upsertMatch(match: PuliMekaMatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoves(moves: List<PuliMekaMoveEntity>)

    @Query("DELETE FROM puli_meka_moves WHERE match_id = :matchId")
    suspend fun deleteMovesForMatch(matchId: String)

    @Transaction
    suspend fun saveMatchWithMoves(
        match: PuliMekaMatchEntity,
        moves: List<PuliMekaMoveEntity>
    ) {
        upsertMatch(match)
        deleteMovesForMatch(match.matchId)
        if (moves.isNotEmpty()) {
            insertMoves(moves)
        }
    }

    @Transaction
    @Query(
        "SELECT * FROM puli_meka_matches WHERE match_status IN ('IN_PROGRESS', 'PAUSED') ORDER BY updated_at_epoch_ms DESC LIMIT 1"
    )
    fun observeActiveMatch(): Flow<PuliMekaMatchWithMoves?>

    @Transaction
    @Query(
        "SELECT * FROM puli_meka_matches WHERE match_status IN ('IN_PROGRESS', 'PAUSED') ORDER BY updated_at_epoch_ms DESC LIMIT 1"
    )
    suspend fun getActiveMatch(): PuliMekaMatchWithMoves?

    @Transaction
    @Query("SELECT * FROM puli_meka_matches WHERE match_id = :matchId")
    suspend fun getMatchWithMoves(matchId: String): PuliMekaMatchWithMoves?

    @Transaction
    @Query("SELECT * FROM puli_meka_matches WHERE match_id = :matchId")
    fun observeMatchWithMoves(matchId: String): Flow<PuliMekaMatchWithMoves?>

    @Transaction
    @Query(
        "SELECT * FROM puli_meka_matches WHERE match_status = 'COMPLETED' ORDER BY updated_at_epoch_ms DESC"
    )
    fun observeCompletedMatches(): Flow<List<PuliMekaMatchWithMoves>>

    @Query(
        "SELECT * FROM puli_meka_matches WHERE match_status = 'COMPLETED' ORDER BY updated_at_epoch_ms DESC"
    )
    suspend fun getCompletedMatches(): List<PuliMekaMatchEntity>

    @Query("DELETE FROM puli_meka_matches WHERE match_id = :matchId")
    suspend fun deleteMatch(matchId: String)
}
