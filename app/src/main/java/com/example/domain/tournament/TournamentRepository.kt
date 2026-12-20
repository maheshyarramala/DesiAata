package com.example.domain.tournament

import kotlinx.coroutines.flow.Flow

interface TournamentRepository {
    fun observeAllTournaments(): Flow<List<TournamentMetadata>>
    fun observeTournamentSnapshot(tournamentId: String): Flow<TournamentSnapshot?>
    suspend fun getTournamentSnapshot(tournamentId: String): TournamentSnapshot?
    suspend fun createTournament(config: TournamentConfiguration): Result<TournamentSnapshot>
    suspend fun launchTournamentMatch(tournamentMatchId: String): Result<LaunchedTournamentMatch>
    suspend fun applyMatchResult(result: TournamentMatchResultInput): Result<TournamentResult>
    suspend fun deleteTournament(tournamentId: String)
}

data class LaunchedTournamentMatch(
    val gameIdKey: String,
    val gameMatchId: String,
    val tournamentId: String,
    val tournamentMatchId: String
)
