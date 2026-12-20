package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.ChallengeInstanceEntity
import com.example.core.database.entity.ChallengeRewardEntity
import com.example.core.database.entity.CompetitiveMatchLinkEntity
import com.example.core.database.entity.GameEntity
import com.example.core.database.entity.MatchHistoryEntity
import com.example.core.database.entity.MatchParticipantEntity
import com.example.core.database.entity.PlayerEntity
import com.example.core.database.entity.PlayerGameStatisticsEntity
import com.example.core.database.entity.PlayerStatisticsEntity
import com.example.core.database.entity.PuliMekaMatchEntity
import com.example.core.database.entity.PuliMekaMoveEntity
import com.example.core.database.entity.PuliMekaRulesetEntity
import com.example.core.database.entity.SeriesEntity
import com.example.core.database.entity.SeriesMatchEntity
import com.example.core.database.entity.TournamentEntity
import com.example.core.database.entity.TournamentMatchEntity
import com.example.core.database.entity.TournamentParticipantEntity
import com.example.core.database.entity.TournamentRoundEntity
import com.example.core.database.entity.TournamentStandingEntity
import com.example.core.database.entity.TraditionalMatchEntity
import com.example.core.database.entity.TraditionalMoveEntity
import com.example.core.database.entity.UserSettingsEntity

@Dao
interface BackupDao {

    // Snapshot reads (all 23 tables)
    @Query("SELECT * FROM games ORDER BY implementation_order ASC")
    suspend fun getAllGames(): List<GameEntity>

    @Query("SELECT * FROM puli_meka_rulesets ORDER BY ruleset_id ASC")
    suspend fun getAllPuliMekaRulesets(): List<PuliMekaRulesetEntity>

    @Query("SELECT * FROM players ORDER BY created_at_epoch_ms ASC, player_id ASC")
    suspend fun getAllPlayers(): List<PlayerEntity>

    @Query("SELECT * FROM user_settings ORDER BY player_id ASC")
    suspend fun getAllUserSettings(): List<UserSettingsEntity>

    @Query("SELECT * FROM puli_meka_matches ORDER BY started_at_epoch_ms ASC, match_id ASC")
    suspend fun getAllPuliMekaMatches(): List<PuliMekaMatchEntity>

    @Query("SELECT * FROM puli_meka_moves ORDER BY match_id ASC, move_number ASC")
    suspend fun getAllPuliMekaMoves(): List<PuliMekaMoveEntity>

    @Query("SELECT * FROM traditional_matches ORDER BY started_at_epoch_ms ASC, match_id ASC")
    suspend fun getAllTraditionalMatches(): List<TraditionalMatchEntity>

    @Query("SELECT * FROM traditional_moves ORDER BY match_id ASC, move_number ASC")
    suspend fun getAllTraditionalMoves(): List<TraditionalMoveEntity>

    @Query("SELECT * FROM match_history ORDER BY start_time_epoch_ms ASC, match_id ASC")
    suspend fun getAllMatchHistory(): List<MatchHistoryEntity>

    @Query("SELECT * FROM match_participants ORDER BY match_id ASC, seat_index ASC")
    suspend fun getAllMatchParticipants(): List<MatchParticipantEntity>

    @Query("SELECT * FROM player_statistics ORDER BY player_id ASC")
    suspend fun getAllPlayerStatistics(): List<PlayerStatisticsEntity>

    @Query("SELECT * FROM player_game_statistics ORDER BY player_id ASC, game_id ASC")
    suspend fun getAllPlayerGameStatistics(): List<PlayerGameStatisticsEntity>

    @Query("SELECT * FROM achievements ORDER BY player_id ASC, code ASC")
    suspend fun getAllAchievements(): List<AchievementEntity>

    @Query("SELECT * FROM tournaments ORDER BY created_at_epoch_ms ASC, tournament_id ASC")
    suspend fun getAllTournaments(): List<TournamentEntity>

    @Query("SELECT * FROM tournament_participants ORDER BY tournament_id ASC, seed_number ASC")
    suspend fun getAllTournamentParticipants(): List<TournamentParticipantEntity>

    @Query("SELECT * FROM tournament_rounds ORDER BY tournament_id ASC, bracket_type ASC, round_number ASC")
    suspend fun getAllTournamentRounds(): List<TournamentRoundEntity>

    @Query("SELECT * FROM tournament_matches ORDER BY tournament_id ASC, match_key ASC")
    suspend fun getAllTournamentMatches(): List<TournamentMatchEntity>

    @Query("SELECT * FROM tournament_standings ORDER BY tournament_id ASC, rank ASC, participant_id ASC")
    suspend fun getAllTournamentStandings(): List<TournamentStandingEntity>

    @Query("SELECT * FROM challenge_instances ORDER BY player_id ASC, period_key ASC, definition_id ASC")
    suspend fun getAllChallengeInstances(): List<ChallengeInstanceEntity>

    @Query("SELECT * FROM challenge_rewards ORDER BY player_id ASC, challenge_id ASC")
    suspend fun getAllChallengeRewards(): List<ChallengeRewardEntity>

    @Query("SELECT * FROM series ORDER BY created_at_epoch_ms ASC, series_id ASC")
    suspend fun getAllSeries(): List<SeriesEntity>

    @Query("SELECT * FROM series_matches ORDER BY series_id ASC, game_number ASC")
    suspend fun getAllSeriesMatches(): List<SeriesMatchEntity>

    @Query("SELECT * FROM competitive_match_links ORDER BY game_match_id ASC")
    suspend fun getAllCompetitiveMatchLinks(): List<CompetitiveMatchLinkEntity>

    // FK-safe clears for Full Restore (child tables first)
    @Query("DELETE FROM competitive_match_links")
    suspend fun clearCompetitiveMatchLinks()

    @Query("DELETE FROM series_matches")
    suspend fun clearSeriesMatches()

    @Query("DELETE FROM series")
    suspend fun clearSeries()

    @Query("DELETE FROM challenge_rewards")
    suspend fun clearChallengeRewards()

    @Query("DELETE FROM challenge_instances")
    suspend fun clearChallengeInstances()

    @Query("DELETE FROM tournament_standings")
    suspend fun clearTournamentStandings()

    @Query("DELETE FROM tournament_matches")
    suspend fun clearTournamentMatches()

    @Query("DELETE FROM tournament_rounds")
    suspend fun clearTournamentRounds()

    @Query("DELETE FROM tournament_participants")
    suspend fun clearTournamentParticipants()

    @Query("DELETE FROM tournaments")
    suspend fun clearTournaments()

    @Query("DELETE FROM traditional_moves")
    suspend fun clearTraditionalMoves()

    @Query("DELETE FROM traditional_matches")
    suspend fun clearTraditionalMatches()

    @Query("DELETE FROM puli_meka_moves")
    suspend fun clearPuliMekaMoves()

    @Query("DELETE FROM puli_meka_matches")
    suspend fun clearPuliMekaMatches()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM player_game_statistics")
    suspend fun clearPlayerGameStatistics()

    @Query("DELETE FROM player_statistics")
    suspend fun clearPlayerStatistics()

    @Query("DELETE FROM match_participants")
    suspend fun clearMatchParticipants()

    @Query("DELETE FROM match_history")
    suspend fun clearMatchHistory()

    @Query("DELETE FROM user_settings")
    suspend fun clearUserSettings()

    @Query("DELETE FROM players")
    suspend fun clearPlayers()

    // Full Restore / Merge inserts (IGNORE skips conflicts safely in merge mode)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGamesIgnore(items: List<GameEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPuliMekaRulesetsIgnore(items: List<PuliMekaRulesetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayersReplace(items: List<PlayerEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlayersIgnore(items: List<PlayerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserSettingsReplace(items: List<UserSettingsEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUserSettingsIgnore(items: List<UserSettingsEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPuliMekaMatchesReplace(items: List<PuliMekaMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPuliMekaMatchesIgnore(items: List<PuliMekaMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPuliMekaMovesReplace(items: List<PuliMekaMoveEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPuliMekaMovesIgnore(items: List<PuliMekaMoveEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTraditionalMatchesReplace(items: List<TraditionalMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTraditionalMatchesIgnore(items: List<TraditionalMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTraditionalMovesReplace(items: List<TraditionalMoveEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTraditionalMovesIgnore(items: List<TraditionalMoveEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchHistoryReplace(items: List<MatchHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMatchHistoryIgnore(items: List<MatchHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchParticipantsReplace(items: List<MatchParticipantEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMatchParticipantsIgnore(items: List<MatchParticipantEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayerStatisticsReplace(items: List<PlayerStatisticsEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlayerStatisticsIgnore(items: List<PlayerStatisticsEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayerGameStatisticsReplace(items: List<PlayerGameStatisticsEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlayerGameStatisticsIgnore(items: List<PlayerGameStatisticsEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievementsReplace(items: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementsIgnore(items: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournamentsReplace(items: List<TournamentEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTournamentsIgnore(items: List<TournamentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournamentParticipantsReplace(items: List<TournamentParticipantEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTournamentParticipantsIgnore(items: List<TournamentParticipantEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournamentRoundsReplace(items: List<TournamentRoundEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTournamentRoundsIgnore(items: List<TournamentRoundEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournamentMatchesReplace(items: List<TournamentMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTournamentMatchesIgnore(items: List<TournamentMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournamentStandingsReplace(items: List<TournamentStandingEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTournamentStandingsIgnore(items: List<TournamentStandingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallengeInstancesReplace(items: List<ChallengeInstanceEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChallengeInstancesIgnore(items: List<ChallengeInstanceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallengeRewardsReplace(items: List<ChallengeRewardEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChallengeRewardsIgnore(items: List<ChallengeRewardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeriesReplace(items: List<SeriesEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeriesIgnore(items: List<SeriesEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeriesMatchesReplace(items: List<SeriesMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeriesMatchesIgnore(items: List<SeriesMatchEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompetitiveMatchLinksReplace(items: List<CompetitiveMatchLinkEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompetitiveMatchLinksIgnore(items: List<CompetitiveMatchLinkEntity>)
}
