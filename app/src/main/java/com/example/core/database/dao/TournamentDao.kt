package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entity.TournamentEntity
import com.example.core.database.entity.TournamentMatchEntity
import com.example.core.database.entity.TournamentParticipantEntity
import com.example.core.database.entity.TournamentRoundEntity
import com.example.core.database.entity.TournamentStandingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TournamentDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTournament(tournament: TournamentEntity)

    @Update
    suspend fun updateTournament(tournament: TournamentEntity)

    @Query("DELETE FROM tournaments WHERE tournament_id = :tournamentId")
    suspend fun deleteTournament(tournamentId: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertParticipants(participants: List<TournamentParticipantEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParticipants(participants: List<TournamentParticipantEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRounds(rounds: List<TournamentRoundEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRounds(rounds: List<TournamentRoundEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMatches(matches: List<TournamentMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatches(matches: List<TournamentMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStandings(standings: List<TournamentStandingEntity>)

    @Query("DELETE FROM tournament_standings WHERE tournament_id = :tournamentId")
    suspend fun deleteStandingsForTournament(tournamentId: String)

    @Query("SELECT * FROM tournaments ORDER BY updated_at_epoch_ms DESC")
    fun observeAllTournaments(): Flow<List<TournamentEntity>>

    @Query("SELECT * FROM tournaments ORDER BY updated_at_epoch_ms DESC")
    suspend fun getAllTournaments(): List<TournamentEntity>

    @Query("SELECT * FROM tournaments WHERE tournament_id = :tournamentId")
    fun observeTournamentById(tournamentId: String): Flow<TournamentEntity?>

    @Query("SELECT * FROM tournaments WHERE tournament_id = :tournamentId")
    suspend fun getTournamentById(tournamentId: String): TournamentEntity?

    @Query("SELECT * FROM tournament_participants WHERE tournament_id = :tournamentId ORDER BY seed_number ASC")
    fun observeParticipants(tournamentId: String): Flow<List<TournamentParticipantEntity>>

    @Query("SELECT * FROM tournament_participants WHERE tournament_id = :tournamentId ORDER BY seed_number ASC")
    suspend fun getParticipants(tournamentId: String): List<TournamentParticipantEntity>

    @Query("SELECT * FROM tournament_participants")
    fun observeAllParticipants(): Flow<List<TournamentParticipantEntity>>

    @Query("SELECT * FROM tournament_participants WHERE player_id = :playerId")
    suspend fun getParticipationsForPlayer(playerId: String): List<TournamentParticipantEntity>

    @Query("SELECT * FROM tournament_rounds WHERE tournament_id = :tournamentId ORDER BY bracket_type ASC, round_number ASC")
    fun observeRounds(tournamentId: String): Flow<List<TournamentRoundEntity>>

    @Query("SELECT * FROM tournament_rounds WHERE tournament_id = :tournamentId ORDER BY bracket_type ASC, round_number ASC")
    suspend fun getRounds(tournamentId: String): List<TournamentRoundEntity>

    @Query("SELECT * FROM tournament_matches WHERE tournament_id = :tournamentId ORDER BY bracket_type ASC, round_number ASC, match_order ASC")
    fun observeMatches(tournamentId: String): Flow<List<TournamentMatchEntity>>

    @Query("SELECT * FROM tournament_matches WHERE tournament_id = :tournamentId ORDER BY bracket_type ASC, round_number ASC, match_order ASC")
    suspend fun getMatches(tournamentId: String): List<TournamentMatchEntity>

    @Query("SELECT * FROM tournament_matches WHERE tournament_match_id = :tournamentMatchId")
    suspend fun getMatchById(tournamentMatchId: String): TournamentMatchEntity?

    @Query("SELECT * FROM tournament_matches")
    fun observeAllMatches(): Flow<List<TournamentMatchEntity>>

    @Query("SELECT * FROM tournament_standings WHERE tournament_id = :tournamentId ORDER BY rank ASC")
    fun observeStandings(tournamentId: String): Flow<List<TournamentStandingEntity>>

    @Query("SELECT * FROM tournament_standings WHERE tournament_id = :tournamentId ORDER BY rank ASC")
    suspend fun getStandings(tournamentId: String): List<TournamentStandingEntity>

    @Query("SELECT * FROM tournament_standings")
    fun observeAllStandings(): Flow<List<TournamentStandingEntity>>

    @Query("SELECT * FROM tournament_matches WHERE linked_game_match_id = :gameMatchId LIMIT 1")
    suspend fun getMatchByLinkedGameMatchId(gameMatchId: String): TournamentMatchEntity?
}
