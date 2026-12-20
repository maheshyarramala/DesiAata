package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.core.database.entity.MatchParticipantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchParticipantDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParticipants(participants: List<MatchParticipantEntity>)

    @Query("SELECT * FROM match_participants WHERE player_id = :playerId ORDER BY completed_at_epoch_ms DESC")
    fun observeParticipantsForPlayer(playerId: String): Flow<List<MatchParticipantEntity>>

    @Query("SELECT * FROM match_participants WHERE player_id = :playerId ORDER BY completed_at_epoch_ms DESC")
    suspend fun getParticipantsForPlayer(playerId: String): List<MatchParticipantEntity>

    @Query("SELECT * FROM match_participants WHERE match_id = :matchId ORDER BY seat_index ASC")
    suspend fun getParticipantsForMatch(matchId: String): List<MatchParticipantEntity>

    @Query("SELECT * FROM match_participants WHERE match_id = :matchId ORDER BY seat_index ASC")
    fun observeParticipantsForMatch(matchId: String): Flow<List<MatchParticipantEntity>>

    @Query("SELECT * FROM match_participants ORDER BY completed_at_epoch_ms DESC")
    fun observeAllParticipants(): Flow<List<MatchParticipantEntity>>

    @Query(
        "UPDATE match_participants SET player_id = NULL, display_name = 'Former Player' WHERE player_id = :playerId"
    )
    suspend fun anonymizePlayerParticipants(playerId: String)

    @Query("DELETE FROM match_participants WHERE player_id = :playerId")
    suspend fun deleteParticipantsForPlayer(playerId: String)
}
