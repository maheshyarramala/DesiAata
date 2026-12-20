package com.example.data.backup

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
import com.example.core.model.AppLanguage
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.ThemePreference
import com.example.core.model.UserPreferences
import com.example.domain.ai.AIDifficulty
import com.example.domain.backup.AchievementBackupDto
import com.example.domain.backup.ChallengeInstanceBackupDto
import com.example.domain.backup.ChallengeRewardBackupDto
import com.example.domain.backup.CompetitiveMatchLinkBackupDto
import com.example.domain.backup.GameBackupDto
import com.example.domain.backup.GlobalPreferencesBackupDto
import com.example.domain.backup.MatchHistoryBackupDto
import com.example.domain.backup.MatchParticipantBackupDto
import com.example.domain.backup.PlayerBackupDto
import com.example.domain.backup.PlayerGameStatisticsBackupDto
import com.example.domain.backup.PlayerStatisticsBackupDto
import com.example.domain.backup.PuliMekaMatchBackupDto
import com.example.domain.backup.PuliMekaMoveBackupDto
import com.example.domain.backup.PuliMekaRulesetBackupDto
import com.example.domain.backup.SeriesBackupDto
import com.example.domain.backup.SeriesMatchBackupDto
import com.example.domain.backup.TournamentBackupDto
import com.example.domain.backup.TournamentMatchBackupDto
import com.example.domain.backup.TournamentParticipantBackupDto
import com.example.domain.backup.TournamentRoundBackupDto
import com.example.domain.backup.TournamentStandingBackupDto
import com.example.domain.backup.TraditionalMatchBackupDto
import com.example.domain.backup.TraditionalMoveBackupDto
import com.example.domain.backup.UserSettingsBackupDto
import com.example.domain.competitive.QuickMatchPreferences

fun GameEntity.toBackupDto() = GameBackupDto(
    gameId = gameId,
    displayName = displayName,
    traditionalOrigin = traditionalOrigin,
    shortDescription = shortDescription,
    detailedDescription = detailedDescription,
    minPlayers = minPlayers,
    maxPlayers = maxPlayers,
    playerCountLabel = playerCountLabel,
    category = category,
    artworkId = artworkId,
    rulesetId = rulesetId,
    availabilityStatus = availabilityStatus,
    offlineSupported = offlineSupported,
    aiSupportStatus = aiSupportStatus,
    version = version,
    implementationOrder = implementationOrder,
    isFeatured = isFeatured
)

fun GameBackupDto.toEntity() = GameEntity(
    gameId = gameId,
    displayName = displayName,
    traditionalOrigin = traditionalOrigin,
    shortDescription = shortDescription,
    detailedDescription = detailedDescription,
    minPlayers = minPlayers,
    maxPlayers = maxPlayers,
    playerCountLabel = playerCountLabel,
    category = category,
    artworkId = artworkId,
    rulesetId = rulesetId,
    availabilityStatus = availabilityStatus,
    offlineSupported = offlineSupported,
    aiSupportStatus = aiSupportStatus,
    version = version,
    implementationOrder = implementationOrder,
    isFeatured = isFeatured
)

fun PlayerEntity.toBackupDto() = PlayerBackupDto(
    playerId = playerId,
    nickname = nickname,
    avatarId = avatarId,
    preferredColorToken = preferredColorToken,
    isGuest = isGuest,
    isDeleted = isDeleted,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun PlayerBackupDto.toEntity() = PlayerEntity(
    playerId = playerId,
    nickname = nickname,
    avatarId = avatarId,
    preferredColorToken = preferredColorToken,
    isGuest = isGuest,
    isDeleted = isDeleted,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun UserSettingsEntity.toBackupDto() = UserSettingsBackupDto(
    playerId = playerId,
    themePreference = themePreference,
    soundEnabled = soundEnabled,
    hapticsEnabled = hapticsEnabled,
    languageCode = languageCode,
    animationsEnabled = animationsEnabled,
    confirmExitEnabled = confirmExitEnabled,
    confirmRestartEnabled = confirmRestartEnabled,
    updatedAtEpochMs = updatedAtEpochMs
)

fun UserSettingsBackupDto.toEntity() = UserSettingsEntity(
    playerId = playerId,
    themePreference = themePreference,
    soundEnabled = soundEnabled,
    hapticsEnabled = hapticsEnabled,
    languageCode = languageCode,
    animationsEnabled = animationsEnabled,
    confirmExitEnabled = confirmExitEnabled,
    confirmRestartEnabled = confirmRestartEnabled,
    updatedAtEpochMs = updatedAtEpochMs
)

fun UserPreferences.toGlobalBackupDto(quickMatch: QuickMatchPreferences) = GlobalPreferencesBackupDto(
    activePlayerId = activePlayerId,
    themePreference = themePreference.name,
    soundEnabled = soundEnabled,
    sfxVolume = sfxVolume,
    musicEnabled = musicEnabled,
    musicVolume = musicVolume,
    hapticsEnabled = hapticsEnabled,
    languageCode = language.code,
    animationsEnabled = animationsEnabled,
    confirmExitEnabled = confirmExitEnabled,
    confirmRestartEnabled = confirmRestartEnabled,
    hasCompletedOnboarding = hasCompletedOnboarding,
    favoriteGameIds = favoriteGameIds.sorted(),
    quickMatchGameId = quickMatch.gameId.stableKey,
    quickMatchMode = quickMatch.matchMode.name,
    quickMatchDifficulty = quickMatch.aiDifficulty.name,
    quickMatchRulesetId = quickMatch.rulesetId
)

fun GlobalPreferencesBackupDto.toUserPreferences(): UserPreferences = UserPreferences(
    activePlayerId = activePlayerId,
    themePreference = ThemePreference.fromName(themePreference),
    soundEnabled = soundEnabled,
    hapticsEnabled = hapticsEnabled,
    language = AppLanguage.fromCode(languageCode),
    animationsEnabled = animationsEnabled,
    confirmExitEnabled = confirmExitEnabled,
    confirmRestartEnabled = confirmRestartEnabled,
    sfxVolume = sfxVolume.coerceIn(0f, 1f),
    musicEnabled = musicEnabled,
    musicVolume = musicVolume.coerceIn(0f, 1f),
    hasCompletedOnboarding = hasCompletedOnboarding,
    favoriteGameIds = favoriteGameIds.toSet()
)

fun GlobalPreferencesBackupDto.toQuickMatchPreferences(): QuickMatchPreferences = QuickMatchPreferences(
    gameId = GameId.fromKey(quickMatchGameId) ?: GameId.PULI_MEKA,
    matchMode = MatchMode.entries.firstOrNull { it.name == quickMatchMode } ?: MatchMode.HUMAN_VS_AI,
    aiDifficulty = AIDifficulty.fromStorageKey(quickMatchDifficulty) ?: AIDifficulty.MEDIUM,
    rulesetId = quickMatchRulesetId?.takeIf { it.isNotBlank() }
)

fun PuliMekaRulesetEntity.toBackupDto() = PuliMekaRulesetBackupDto(
    rulesetId = rulesetId,
    version = version,
    displayName = displayName,
    description = description,
    topologyId = topologyId,
    totalGoats = totalGoats,
    captureThreshold = captureThreshold,
    serializedRulesetJson = serializedRulesetJson
)

fun PuliMekaRulesetBackupDto.toEntity() = PuliMekaRulesetEntity(
    rulesetId = rulesetId,
    version = version,
    displayName = displayName,
    description = description,
    topologyId = topologyId,
    totalGoats = totalGoats,
    captureThreshold = captureThreshold,
    serializedRulesetJson = serializedRulesetJson
)

fun PuliMekaMatchEntity.toBackupDto() = PuliMekaMatchBackupDto(
    matchId = matchId,
    rulesetId = rulesetId,
    serializedStateJson = serializedStateJson,
    tigerPlayerName = tigerPlayerName,
    goatPlayerName = goatPlayerName,
    isPracticeMode = isPracticeMode,
    currentTurn = currentTurn,
    currentPhase = currentPhase,
    captureCount = captureCount,
    moveCount = moveCount,
    matchStatus = matchStatus,
    winnerRole = winnerRole,
    winnerReason = winnerReason,
    startedAtEpochMs = startedAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    matchMode = matchMode,
    humanRole = humanRole,
    aiDifficulty = aiDifficulty
)

fun PuliMekaMatchBackupDto.toEntity() = PuliMekaMatchEntity(
    matchId = matchId,
    rulesetId = rulesetId,
    serializedStateJson = serializedStateJson,
    tigerPlayerName = tigerPlayerName,
    goatPlayerName = goatPlayerName,
    isPracticeMode = isPracticeMode,
    currentTurn = currentTurn,
    currentPhase = currentPhase,
    captureCount = captureCount,
    moveCount = moveCount,
    matchStatus = matchStatus,
    winnerRole = winnerRole,
    winnerReason = winnerReason,
    startedAtEpochMs = startedAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    matchMode = matchMode,
    humanRole = humanRole,
    aiDifficulty = aiDifficulty
)

fun PuliMekaMoveEntity.toBackupDto() = PuliMekaMoveBackupDto(
    id = id,
    matchId = matchId,
    moveNumber = moveNumber,
    turnNumber = turnNumber,
    player = player,
    pieceType = pieceType,
    moveType = moveType,
    fromNodeId = fromNodeId,
    toNodeId = toNodeId,
    capturedNodeId = capturedNodeId,
    timestampEpochMs = timestampEpochMs
)

fun PuliMekaMoveBackupDto.toEntity() = PuliMekaMoveEntity(
    id = 0L, // Let Room assign safely to avoid autoGenerate collisions during merge
    matchId = matchId,
    moveNumber = moveNumber,
    turnNumber = turnNumber,
    player = player,
    pieceType = pieceType,
    moveType = moveType,
    fromNodeId = fromNodeId,
    toNodeId = toNodeId,
    capturedNodeId = capturedNodeId,
    timestampEpochMs = timestampEpochMs
)

fun TraditionalMatchEntity.toBackupDto() = TraditionalMatchBackupDto(
    matchId = matchId,
    gameId = gameId,
    rulesetId = rulesetId,
    rulesetVersion = rulesetVersion,
    playerCount = playerCount,
    serializedPlayersJson = serializedPlayersJson,
    serializedRulesetJson = serializedRulesetJson,
    serializedStateJson = serializedStateJson,
    isPracticeMode = isPracticeMode,
    matchMode = matchMode,
    aiDifficulty = aiDifficulty,
    currentPlayerIndex = currentPlayerIndex,
    currentPlayerName = currentPlayerName,
    currentPhase = currentPhase,
    lastRollSummary = lastRollSummary,
    moveCount = moveCount,
    captureCount = captureCount,
    matchStatus = matchStatus,
    winnerSeatIndex = winnerSeatIndex,
    winnerName = winnerName,
    winnerReason = winnerReason,
    startedAtEpochMs = startedAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs
)

fun TraditionalMatchBackupDto.toEntity() = TraditionalMatchEntity(
    matchId = matchId,
    gameId = gameId,
    rulesetId = rulesetId,
    rulesetVersion = rulesetVersion,
    playerCount = playerCount,
    serializedPlayersJson = serializedPlayersJson,
    serializedRulesetJson = serializedRulesetJson,
    serializedStateJson = serializedStateJson,
    isPracticeMode = isPracticeMode,
    matchMode = matchMode,
    aiDifficulty = aiDifficulty,
    currentPlayerIndex = currentPlayerIndex,
    currentPlayerName = currentPlayerName,
    currentPhase = currentPhase,
    lastRollSummary = lastRollSummary,
    moveCount = moveCount,
    captureCount = captureCount,
    matchStatus = matchStatus,
    winnerSeatIndex = winnerSeatIndex,
    winnerName = winnerName,
    winnerReason = winnerReason,
    startedAtEpochMs = startedAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs
)

fun TraditionalMoveEntity.toBackupDto() = TraditionalMoveBackupDto(
    id = id,
    matchId = matchId,
    moveNumber = moveNumber,
    turnNumber = turnNumber,
    seatIndex = seatIndex,
    playerName = playerName,
    actionType = actionType,
    actionSummary = actionSummary,
    rollSummary = rollSummary,
    serializedMoveJson = serializedMoveJson,
    timestampEpochMs = timestampEpochMs
)

fun TraditionalMoveBackupDto.toEntity() = TraditionalMoveEntity(
    id = 0L,
    matchId = matchId,
    moveNumber = moveNumber,
    turnNumber = turnNumber,
    seatIndex = seatIndex,
    playerName = playerName,
    actionType = actionType,
    actionSummary = actionSummary,
    rollSummary = rollSummary,
    serializedMoveJson = serializedMoveJson,
    timestampEpochMs = timestampEpochMs
)

fun MatchHistoryEntity.toBackupDto() = MatchHistoryBackupDto(
    matchId = matchId,
    gameId = gameId,
    playerId = playerId,
    startTimeEpochMs = startTimeEpochMs,
    endTimeEpochMs = endTimeEpochMs,
    durationMs = durationMs,
    playerCount = playerCount,
    outcome = outcome,
    winnerId = winnerId,
    moveCount = moveCount,
    gameEngineVersion = gameEngineVersion,
    matchMode = matchMode,
    aiDifficulty = aiDifficulty
)

fun MatchHistoryBackupDto.toEntity() = MatchHistoryEntity(
    matchId = matchId,
    gameId = gameId,
    playerId = playerId,
    startTimeEpochMs = startTimeEpochMs,
    endTimeEpochMs = endTimeEpochMs,
    durationMs = durationMs,
    playerCount = playerCount,
    outcome = outcome,
    winnerId = winnerId,
    moveCount = moveCount,
    gameEngineVersion = gameEngineVersion,
    matchMode = matchMode,
    aiDifficulty = aiDifficulty
)

fun MatchParticipantEntity.toBackupDto() = MatchParticipantBackupDto(
    matchId = matchId,
    seatIndex = seatIndex,
    playerId = playerId,
    displayName = displayName,
    gameId = gameId,
    isAi = isAi,
    outcome = outcome,
    matchMode = matchMode,
    aiDifficulty = aiDifficulty,
    sourceType = sourceType,
    moveCount = moveCount,
    captureCount = captureCount,
    durationMs = durationMs,
    rulesetId = rulesetId,
    rulesetVersion = rulesetVersion,
    startedAtEpochMs = startedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs
)

fun MatchParticipantBackupDto.toEntity() = MatchParticipantEntity(
    matchId = matchId,
    seatIndex = seatIndex,
    playerId = playerId,
    displayName = displayName,
    gameId = gameId,
    isAi = isAi,
    outcome = outcome,
    matchMode = matchMode,
    aiDifficulty = aiDifficulty,
    sourceType = sourceType,
    moveCount = moveCount,
    captureCount = captureCount,
    durationMs = durationMs,
    rulesetId = rulesetId,
    rulesetVersion = rulesetVersion,
    startedAtEpochMs = startedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs
)

fun PlayerStatisticsEntity.toBackupDto() = PlayerStatisticsBackupDto(
    playerId = playerId,
    totalMatches = totalMatches,
    wins = wins,
    losses = losses,
    draws = draws,
    winPercentage = winPercentage,
    mostPlayedGameId = mostPlayedGameId,
    bestWinStreak = bestWinStreak,
    currentWinStreak = currentWinStreak,
    updatedAtEpochMs = updatedAtEpochMs
)

fun PlayerStatisticsBackupDto.toEntity() = PlayerStatisticsEntity(
    playerId = playerId,
    totalMatches = totalMatches,
    wins = wins,
    losses = losses,
    draws = draws,
    winPercentage = winPercentage,
    mostPlayedGameId = mostPlayedGameId,
    bestWinStreak = bestWinStreak,
    currentWinStreak = currentWinStreak,
    updatedAtEpochMs = updatedAtEpochMs
)

fun PlayerGameStatisticsEntity.toBackupDto() = PlayerGameStatisticsBackupDto(
    playerId = playerId,
    gameId = gameId,
    totalMatches = totalMatches,
    wins = wins,
    losses = losses,
    draws = draws,
    hvhMatches = hvhMatches,
    hvhWins = hvhWins,
    hvaiMatches = hvaiMatches,
    hvaiWins = hvaiWins,
    easyMatches = easyMatches,
    easyWins = easyWins,
    mediumMatches = mediumMatches,
    mediumWins = mediumWins,
    hardMatches = hardMatches,
    hardWins = hardWins,
    expertMatches = expertMatches,
    expertWins = expertWins,
    totalCaptures = totalCaptures,
    totalMoves = totalMoves,
    totalDurationMs = totalDurationMs,
    bestWinStreak = bestWinStreak,
    currentWinStreak = currentWinStreak,
    updatedAtEpochMs = updatedAtEpochMs
)

fun PlayerGameStatisticsBackupDto.toEntity() = PlayerGameStatisticsEntity(
    playerId = playerId,
    gameId = gameId,
    totalMatches = totalMatches,
    wins = wins,
    losses = losses,
    draws = draws,
    hvhMatches = hvhMatches,
    hvhWins = hvhWins,
    hvaiMatches = hvaiMatches,
    hvaiWins = hvaiWins,
    easyMatches = easyMatches,
    easyWins = easyWins,
    mediumMatches = mediumMatches,
    mediumWins = mediumWins,
    hardMatches = hardMatches,
    hardWins = hardWins,
    expertMatches = expertMatches,
    expertWins = expertWins,
    totalCaptures = totalCaptures,
    totalMoves = totalMoves,
    totalDurationMs = totalDurationMs,
    bestWinStreak = bestWinStreak,
    currentWinStreak = currentWinStreak,
    updatedAtEpochMs = updatedAtEpochMs
)

fun AchievementEntity.toBackupDto() = AchievementBackupDto(
    achievementId = achievementId,
    playerId = playerId,
    gameId = gameId,
    code = code,
    title = title,
    description = description,
    category = category,
    iconKey = iconKey,
    targetProgress = targetProgress,
    currentProgress = currentProgress,
    isUnlocked = isUnlocked,
    unlockedAtEpochMs = unlockedAtEpochMs
)

fun AchievementBackupDto.toEntity() = AchievementEntity(
    achievementId = achievementId,
    playerId = playerId,
    gameId = gameId,
    code = code,
    title = title,
    description = description,
    category = category,
    iconKey = iconKey,
    targetProgress = targetProgress,
    currentProgress = currentProgress,
    isUnlocked = isUnlocked,
    unlockedAtEpochMs = unlockedAtEpochMs
)

fun TournamentEntity.toBackupDto() = TournamentBackupDto(
    tournamentId = tournamentId,
    name = name,
    gameId = gameId,
    format = format,
    status = status,
    rulesetId = rulesetId,
    aiDifficulty = aiDifficulty,
    participantCount = participantCount,
    winPoints = winPoints,
    drawPoints = drawPoints,
    lossPoints = lossPoints,
    leagueLegs = leagueLegs,
    grandFinalResetEnabled = grandFinalResetEnabled,
    currentRound = currentRound,
    championParticipantId = championParticipantId,
    runnerUpParticipantId = runnerUpParticipantId,
    scheduledStartEpochMs = scheduledStartEpochMs,
    durationLabel = durationLabel,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs
)

fun TournamentBackupDto.toEntity() = TournamentEntity(
    tournamentId = tournamentId,
    name = name,
    gameId = gameId,
    format = format,
    status = status,
    rulesetId = rulesetId,
    aiDifficulty = aiDifficulty,
    participantCount = participantCount,
    winPoints = winPoints,
    drawPoints = drawPoints,
    lossPoints = lossPoints,
    leagueLegs = leagueLegs,
    grandFinalResetEnabled = grandFinalResetEnabled,
    currentRound = currentRound,
    championParticipantId = championParticipantId,
    runnerUpParticipantId = runnerUpParticipantId,
    scheduledStartEpochMs = scheduledStartEpochMs,
    durationLabel = durationLabel,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs
)

fun TournamentParticipantEntity.toBackupDto() = TournamentParticipantBackupDto(
    tournamentId = tournamentId,
    participantId = participantId,
    displayName = displayName,
    participantType = participantType,
    playerId = playerId,
    avatarId = avatarId,
    colorToken = colorToken,
    aiDifficulty = aiDifficulty,
    seedNumber = seedNumber,
    isEliminated = isEliminated,
    lossesCount = lossesCount
)

fun TournamentParticipantBackupDto.toEntity() = TournamentParticipantEntity(
    tournamentId = tournamentId,
    participantId = participantId,
    displayName = displayName,
    participantType = participantType,
    playerId = playerId,
    avatarId = avatarId,
    colorToken = colorToken,
    aiDifficulty = aiDifficulty,
    seedNumber = seedNumber,
    isEliminated = isEliminated,
    lossesCount = lossesCount
)

fun TournamentRoundEntity.toBackupDto() = TournamentRoundBackupDto(
    tournamentId = tournamentId,
    bracketType = bracketType,
    roundNumber = roundNumber,
    name = name,
    isCompleted = isCompleted
)

fun TournamentRoundBackupDto.toEntity() = TournamentRoundEntity(
    tournamentId = tournamentId,
    bracketType = bracketType,
    roundNumber = roundNumber,
    name = name,
    isCompleted = isCompleted
)

fun TournamentMatchEntity.toBackupDto() = TournamentMatchBackupDto(
    tournamentMatchId = tournamentMatchId,
    tournamentId = tournamentId,
    matchKey = matchKey,
    bracketType = bracketType,
    roundNumber = roundNumber,
    matchOrder = matchOrder,
    participantAId = participantAId,
    participantBId = participantBId,
    status = status,
    isBye = isBye,
    winnerParticipantId = winnerParticipantId,
    loserParticipantId = loserParticipantId,
    isDraw = isDraw,
    resultApplied = resultApplied,
    linkedGameMatchId = linkedGameMatchId,
    nextWinnerMatchKey = nextWinnerMatchKey,
    nextWinnerSlot = nextWinnerSlot,
    nextLoserMatchKey = nextLoserMatchKey,
    nextLoserSlot = nextLoserSlot,
    moveCount = moveCount,
    durationMs = durationMs,
    summaryNote = summaryNote,
    completedAtEpochMs = completedAtEpochMs
)

fun TournamentMatchBackupDto.toEntity() = TournamentMatchEntity(
    tournamentMatchId = tournamentMatchId,
    tournamentId = tournamentId,
    matchKey = matchKey,
    bracketType = bracketType,
    roundNumber = roundNumber,
    matchOrder = matchOrder,
    participantAId = participantAId,
    participantBId = participantBId,
    status = status,
    isBye = isBye,
    winnerParticipantId = winnerParticipantId,
    loserParticipantId = loserParticipantId,
    isDraw = isDraw,
    resultApplied = resultApplied,
    linkedGameMatchId = linkedGameMatchId,
    nextWinnerMatchKey = nextWinnerMatchKey,
    nextWinnerSlot = nextWinnerSlot,
    nextLoserMatchKey = nextLoserMatchKey,
    nextLoserSlot = nextLoserSlot,
    moveCount = moveCount,
    durationMs = durationMs,
    summaryNote = summaryNote,
    completedAtEpochMs = completedAtEpochMs
)

fun TournamentStandingEntity.toBackupDto() = TournamentStandingBackupDto(
    tournamentId = tournamentId,
    participantId = participantId,
    rank = rank,
    matchesPlayed = matchesPlayed,
    wins = wins,
    draws = draws,
    losses = losses,
    points = points,
    winPercentage = winPercentage,
    tieBreakerScore = tieBreakerScore
)

fun TournamentStandingBackupDto.toEntity() = TournamentStandingEntity(
    tournamentId = tournamentId,
    participantId = participantId,
    rank = rank,
    matchesPlayed = matchesPlayed,
    wins = wins,
    draws = draws,
    losses = losses,
    points = points,
    winPercentage = winPercentage,
    tieBreakerScore = tieBreakerScore
)

fun ChallengeInstanceEntity.toBackupDto() = ChallengeInstanceBackupDto(
    challengeId = challengeId,
    definitionId = definitionId,
    playerId = playerId,
    period = period,
    periodKey = periodKey,
    gameId = gameId,
    title = title,
    description = description,
    objectiveType = objectiveType,
    difficulty = difficulty,
    aiDifficulty = aiDifficulty,
    playedRoleTag = playedRoleTag,
    targetCount = targetCount,
    currentProgress = currentProgress,
    pointsValue = pointsValue,
    status = status,
    rewardType = rewardType,
    rewardKey = rewardKey,
    rewardLabel = rewardLabel,
    rewardClaimed = rewardClaimed,
    startsAtEpochMs = startsAtEpochMs,
    expiresAtEpochMs = expiresAtEpochMs,
    completedAtEpochMs = completedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs
)

fun ChallengeInstanceBackupDto.toEntity() = ChallengeInstanceEntity(
    challengeId = challengeId,
    definitionId = definitionId,
    playerId = playerId,
    period = period,
    periodKey = periodKey,
    gameId = gameId,
    title = title,
    description = description,
    objectiveType = objectiveType,
    difficulty = difficulty,
    aiDifficulty = aiDifficulty,
    playedRoleTag = playedRoleTag,
    targetCount = targetCount,
    currentProgress = currentProgress,
    pointsValue = pointsValue,
    status = status,
    rewardType = rewardType,
    rewardKey = rewardKey,
    rewardLabel = rewardLabel,
    rewardClaimed = rewardClaimed,
    startsAtEpochMs = startsAtEpochMs,
    expiresAtEpochMs = expiresAtEpochMs,
    completedAtEpochMs = completedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs
)

fun ChallengeRewardEntity.toBackupDto() = ChallengeRewardBackupDto(
    rewardId = rewardId,
    playerId = playerId,
    challengeId = challengeId,
    rewardType = rewardType,
    rewardKey = rewardKey,
    rewardLabel = rewardLabel,
    pointsAwarded = pointsAwarded,
    claimedAtEpochMs = claimedAtEpochMs
)

fun ChallengeRewardBackupDto.toEntity() = ChallengeRewardEntity(
    rewardId = rewardId,
    playerId = playerId,
    challengeId = challengeId,
    rewardType = rewardType,
    rewardKey = rewardKey,
    rewardLabel = rewardLabel,
    pointsAwarded = pointsAwarded,
    claimedAtEpochMs = claimedAtEpochMs
)

fun SeriesEntity.toBackupDto() = SeriesBackupDto(
    seriesId = seriesId,
    title = title,
    gameId = gameId,
    rulesetId = rulesetId,
    bestOf = bestOf,
    matchMode = matchMode,
    aiDifficulty = aiDifficulty,
    playerAId = playerAId,
    playerAName = playerAName,
    playerBId = playerBId,
    playerBName = playerBName,
    playerBIsAi = playerBIsAi,
    playerAWins = playerAWins,
    playerBWins = playerBWins,
    draws = draws,
    status = status,
    winnerSlot = winnerSlot,
    winnerName = winnerName,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs
)

fun SeriesBackupDto.toEntity() = SeriesEntity(
    seriesId = seriesId,
    title = title,
    gameId = gameId,
    rulesetId = rulesetId,
    bestOf = bestOf,
    matchMode = matchMode,
    aiDifficulty = aiDifficulty,
    playerAId = playerAId,
    playerAName = playerAName,
    playerBId = playerBId,
    playerBName = playerBName,
    playerBIsAi = playerBIsAi,
    playerAWins = playerAWins,
    playerBWins = playerBWins,
    draws = draws,
    status = status,
    winnerSlot = winnerSlot,
    winnerName = winnerName,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    completedAtEpochMs = completedAtEpochMs
)

fun SeriesMatchEntity.toBackupDto() = SeriesMatchBackupDto(
    seriesMatchId = seriesMatchId,
    seriesId = seriesId,
    gameNumber = gameNumber,
    linkedGameMatchId = linkedGameMatchId,
    winnerSlot = winnerSlot,
    isDraw = isDraw,
    moveCount = moveCount,
    completedAtEpochMs = completedAtEpochMs
)

fun SeriesMatchBackupDto.toEntity() = SeriesMatchEntity(
    seriesMatchId = seriesMatchId,
    seriesId = seriesId,
    gameNumber = gameNumber,
    linkedGameMatchId = linkedGameMatchId,
    winnerSlot = winnerSlot,
    isDraw = isDraw,
    moveCount = moveCount,
    completedAtEpochMs = completedAtEpochMs
)

fun CompetitiveMatchLinkEntity.toBackupDto() = CompetitiveMatchLinkBackupDto(
    gameMatchId = gameMatchId,
    gameId = gameId,
    linkType = linkType,
    tournamentId = tournamentId,
    tournamentMatchId = tournamentMatchId,
    participantASlotName = participantASlotName,
    participantBSlotName = participantBSlotName,
    seriesId = seriesId,
    challengeId = challengeId,
    resultProcessed = resultProcessed,
    createdAtEpochMs = createdAtEpochMs
)

fun CompetitiveMatchLinkBackupDto.toEntity() = CompetitiveMatchLinkEntity(
    gameMatchId = gameMatchId,
    gameId = gameId,
    linkType = linkType,
    tournamentId = tournamentId,
    tournamentMatchId = tournamentMatchId,
    participantASlotName = participantASlotName,
    participantBSlotName = participantBSlotName,
    seriesId = seriesId,
    challengeId = challengeId,
    resultProcessed = resultProcessed,
    createdAtEpochMs = createdAtEpochMs
)
