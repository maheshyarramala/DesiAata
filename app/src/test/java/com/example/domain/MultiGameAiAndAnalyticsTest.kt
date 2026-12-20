package com.example.domain

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.PlayerStatistics
import com.example.domain.achievements.AchievementCatalog
import com.example.domain.achievements.AchievementEngine
import com.example.domain.achievements.MatchCompletionContext
import com.example.domain.ai.AIConfiguration
import com.example.domain.ai.AIDifficulty
import com.example.domain.ai.AISearchLimits
import com.example.domain.ai.GameAIEngine
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.alquerque.AlquerqueEngine
import com.example.domain.game.games.alquerque.AlquerqueMove
import com.example.domain.game.games.alquerque.AlquerqueRulesetCatalog
import com.example.domain.game.games.alquerque.ai.AlquerqueAI
import com.example.domain.game.games.ashtachamma.AshtaChammaEngine
import com.example.domain.game.games.ashtachamma.AshtaChammaMove
import com.example.domain.game.games.ashtachamma.AshtaChammaRulesetCatalog
import com.example.domain.game.games.ashtachamma.ai.AshtaChammaAI
import com.example.domain.game.games.chowkabara.ChowkaBaraEngine
import com.example.domain.game.games.chowkabara.ChowkaBaraMove
import com.example.domain.game.games.chowkabara.ChowkaBaraRulesetCatalog
import com.example.domain.game.games.chowkabara.ai.ChowkaBaraAI
import com.example.domain.game.games.navakankari.NavakankariEngine
import com.example.domain.game.games.navakankari.NavakankariMove
import com.example.domain.game.games.navakankari.NavakankariRulesetCatalog
import com.example.domain.game.games.navakankari.ai.NavakankariAI
import com.example.domain.game.games.pachisi.PachisiEngine
import com.example.domain.game.games.pachisi.PachisiMove
import com.example.domain.game.games.pachisi.PachisiRulesetCatalog
import com.example.domain.game.games.pachisi.ai.PachisiAI
import com.example.domain.game.games.pagade.PagadeEngine
import com.example.domain.game.games.pagade.PagadeMove
import com.example.domain.game.games.pagade.PagadeRulesetCatalog
import com.example.domain.game.games.pagade.ai.PagadeAI
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaMoveValidator
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.pulimeka.ai.PuliMekaAIAdapter
import com.example.domain.game.games.pulimeka.ai.PuliMekaAIEngine
import com.example.domain.game.games.pulimeka.ai.PuliMekaMoveSelector
import com.example.domain.game.games.pulimeka.ai.PuliMekaPositionEvaluator
import com.example.domain.game.games.pulimeka.ai.PuliMekaSearchEngine
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersEngine
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersMove
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersRulesetCatalog
import com.example.domain.game.games.snakesandladders.ai.SnakesAndLaddersAI
import com.example.domain.statistics.AnalyticsCalculator
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.EnrichedMatchHistoryItem
import com.example.domain.statistics.MatchSourceType
import com.example.domain.statistics.OpponentTypeFilter
import com.example.domain.statistics.OutcomeFilter
import com.example.feature.traditional.TraditionalEngineStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class MultiGameAiAndAnalyticsTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val navakankariEngine = NavakankariEngine()
    private val alquerqueEngine = AlquerqueEngine()
    private val chowkaBaraEngine = ChowkaBaraEngine()
    private val ashtaChammaEngine = AshtaChammaEngine()
    private val pachisiEngine = PachisiEngine()
    private val pagadeEngine = PagadeEngine()
    private val snakesEngine = SnakesAndLaddersEngine()
    private val puliMekaEngine = PuliMekaEngine(PuliMekaMoveValidator())
    private val pmEvaluator = PuliMekaPositionEvaluator(puliMekaEngine)
    private val pmMoveSelector = PuliMekaMoveSelector(puliMekaEngine)
    private val pmSearchEngine = PuliMekaSearchEngine(puliMekaEngine, pmEvaluator, pmMoveSelector)

    private val gameAiEngine = GameAIEngine(
        puliMekaAI = PuliMekaAIAdapter(
            PuliMekaAIEngine(
                engine = puliMekaEngine,
                evaluator = pmEvaluator,
                moveSelector = pmMoveSelector,
                searchEngine = pmSearchEngine,
                defaultDispatcher = dispatcher
            )
        ),
        navakankariAI = NavakankariAI(navakankariEngine, dispatcher),
        alquerqueAI = AlquerqueAI(alquerqueEngine, dispatcher),
        chowkaBaraAI = ChowkaBaraAI(chowkaBaraEngine, dispatcher),
        ashtaChammaAI = AshtaChammaAI(ashtaChammaEngine, dispatcher),
        pachisiAI = PachisiAI(pachisiEngine, dispatcher),
        pagadeAI = PagadeAI(pagadeEngine, dispatcher),
        snakesAndLaddersAI = SnakesAndLaddersAI(snakesEngine, dispatcher)
    )

    private val twoPlayers = listOf(
        TraditionalPlayerConfig(0, "Human", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "AI Opponent", TraditionalColorToken.TERRACOTTA, isAi = true)
    )

    @Test
    fun `all 8 offline AIs return legal actions across difficulty levels`() = runTest(dispatcher) {
        val pmRuleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15
        val pmState = puliMekaEngine.initializeGame(
            matchId = "pm_ai_test",
            ruleset = pmRuleset,
            topology = PuliMekaStandardBoard.topology
        )
        val navaRuleset = NavakankariRulesetCatalog.CLASSIC_NINE_STONES
        val navaState = navakankariEngine.initializeMatch("nava_ai", navaRuleset, twoPlayers, 1_000L)

        val alqRuleset = AlquerqueRulesetCatalog.CLASSIC_MANDATORY_MULTI
        val alqState = alquerqueEngine.initializeMatch("alq_ai", alqRuleset, twoPlayers, 1_000L)

        val cbRuleset = ChowkaBaraRulesetCatalog.CLASSIC_5X5_CAPTURE_GATE
        val cbState = chowkaBaraEngine.initializeMatch("cb_ai", cbRuleset, twoPlayers, 1_000L)

        val acRuleset = AshtaChammaRulesetCatalog.STANDARD_5X5
        val acState = ashtaChammaEngine.initializeMatch("ac_ai", acRuleset, twoPlayers, 1_000L)

        val pacRuleset = PachisiRulesetCatalog.ROYAL_CROSS_SOLO
        val pacState = pachisiEngine.initializeMatch("pac_ai", pacRuleset, twoPlayers, 1_000L)

        val pagRuleset = PagadeRulesetCatalog.KARNATAKA_CLASSIC
        val pagState = pagadeEngine.initializeMatch("pag_ai", pagRuleset, twoPlayers, 1_000L)

        val snkRuleset = SnakesAndLaddersRulesetCatalog.CLASSIC_PARAMAPADA_100
        val snkState = snakesEngine.initializeMatch("snk_ai", snkRuleset, twoPlayers, 1_000L)

        AIDifficulty.entries.forEachIndexed { idx, difficulty ->
            val seed = 100L + idx
            val pmRes = gameAiEngine.selectPuliMekaAction(
                state = pmState,
                ruleset = pmRuleset,
                topology = PuliMekaStandardBoard.topology,
                configuration = AIConfiguration(
                    gameId = GameId.PULI_MEKA,
                    difficulty = difficulty,
                    limits = AISearchLimits.forDifficulty(difficulty, randomSeed = seed).copy(maxDepth = difficulty.difficultyLevel.coerceAtMost(3))
                )
            )
            assertTrue(puliMekaEngine.getLegalMoves(pmState, PuliMekaStandardBoard.topology, pmRuleset).contains(pmRes.selectedAction))

            val navaRes = gameAiEngine.selectTraditionalAction(
                holder = TraditionalEngineStateHolder.Navakankari(navaState, navaRuleset),
                configuration = AIConfiguration(
                    gameId = GameId.NAVAKANKARI,
                    difficulty = difficulty,
                    limits = AISearchLimits.forDifficulty(difficulty, randomSeed = seed).copy(maxDepth = difficulty.difficultyLevel.coerceAtMost(3), maxNodes = 800)
                )
            )
            assertNull(navakankariEngine.validateAction(navaState, navaRes.selectedAction as NavakankariMove, navaRuleset))

            val alqRes = gameAiEngine.selectTraditionalAction(
                holder = TraditionalEngineStateHolder.Alquerque(alqState, alqRuleset),
                configuration = AIConfiguration(
                    gameId = GameId.ALQUERQUE,
                    difficulty = difficulty,
                    limits = AISearchLimits.forDifficulty(difficulty, randomSeed = seed).copy(maxDepth = difficulty.difficultyLevel.coerceAtMost(3), maxNodes = 800)
                )
            )
            assertNull(alquerqueEngine.validateAction(alqState, alqRes.selectedAction as AlquerqueMove, alqRuleset))

            val cbRes = gameAiEngine.selectTraditionalAction(
                holder = TraditionalEngineStateHolder.ChowkaBara(cbState, cbRuleset),
                configuration = AIConfiguration(gameId = GameId.CHOWKA_BARA, difficulty = difficulty, randomSeed = seed)
            )
            assertNull(chowkaBaraEngine.validateAction(cbState, cbRes.selectedAction as ChowkaBaraMove, cbRuleset))

            val acRes = gameAiEngine.selectTraditionalAction(
                holder = TraditionalEngineStateHolder.AshtaChamma(acState, acRuleset),
                configuration = AIConfiguration(gameId = GameId.ASHTA_CHAMMA, difficulty = difficulty, randomSeed = seed)
            )
            assertNull(ashtaChammaEngine.validateAction(acState, acRes.selectedAction as AshtaChammaMove, acRuleset))

            val pacRes = gameAiEngine.selectTraditionalAction(
                holder = TraditionalEngineStateHolder.Pachisi(pacState, pacRuleset),
                configuration = AIConfiguration(gameId = GameId.PACHISI, difficulty = difficulty, randomSeed = seed)
            )
            assertNull(pachisiEngine.validateAction(pacState, pacRes.selectedAction as PachisiMove, pacRuleset))

            val pagRes = gameAiEngine.selectTraditionalAction(
                holder = TraditionalEngineStateHolder.Pagade(pagState, pagRuleset),
                configuration = AIConfiguration(gameId = GameId.PAGADE, difficulty = difficulty, randomSeed = seed)
            )
            assertNull(pagadeEngine.validateAction(pagState, pagRes.selectedAction as PagadeMove, pagRuleset))

            val snkRes = gameAiEngine.selectTraditionalAction(
                holder = TraditionalEngineStateHolder.SnakesAndLadders(snkState, snkRuleset),
                configuration = AIConfiguration(gameId = GameId.SNAKES_AND_LADDERS, difficulty = difficulty, isChanceOnly = true, randomSeed = seed)
            )
            assertNull(snakesEngine.validateAction(snkState, snkRes.selectedAction as SnakesAndLaddersMove, snkRuleset))
        }
    }

    @Test
    fun `SnakesAndLaddersAI rolls fair uniform 1 to 6 dice without bias`() = runTest(dispatcher) {
        val ruleset = SnakesAndLaddersRulesetCatalog.CLASSIC_PARAMAPADA_100
        val state = snakesEngine.initializeMatch("snk_fair", ruleset, twoPlayers, 1_000L)
        val ai = SnakesAndLaddersAI(snakesEngine, dispatcher)
        val counts = IntArray(7)

        repeat(600) { idx ->
            val result = ai.selectAction(
                state = state,
                ruleset = ruleset,
                configuration = AIConfiguration(
                    gameId = GameId.SNAKES_AND_LADDERS,
                    difficulty = AIDifficulty.MEDIUM,
                    isChanceOnly = true,
                    randomSeed = 10_000L + idx
                )
            )
            val roll = result.selectedAction.diceValue
            assertTrue("Roll $roll out of 1..6 bounds", roll in 1..6)
            counts[roll]++
        }

        for (face in 1..6) {
            assertTrue("Face $face count ${counts[face]} indicates unexpected bias", counts[face] in 60..145)
        }
    }

    @Test
    fun `AchievementEngine unlocks valid milestones and strictly excludes Practice Replay and Abandoned`() {
        val engine = AchievementEngine()

        // Practice mode must NOT trigger unlocks
        val practiceOutcome = engine.evaluate(
            playerId = "p1",
            context = MatchCompletionContext(
                matchId = "m_practice",
                gameId = GameId.PULI_MEKA,
                playerId = "p1",
                playerName = "Arya",
                outcome = MatchOutcome.WIN,
                matchMode = MatchMode.HUMAN_VS_AI,
                aiDifficulty = AIDifficulty.EXPERT,
                isPracticeMode = true,
                playedRoleTag = "TIGER"
            ),
            overallStats = PlayerStatistics(totalMatches = 1, wins = 1, bestWinStreak = 1),
            perGameStats = emptyList(),
            existingEntities = emptyList()
        )
        assertTrue(practiceOutcome.newlyUnlocked.isEmpty())
        assertTrue(practiceOutcome.updatedEntities.isEmpty())

        // Replay must NOT trigger unlocks
        val replayOutcome = engine.evaluate(
            playerId = "p1",
            context = MatchCompletionContext(
                matchId = "m_replay",
                gameId = GameId.NAVAKANKARI,
                playerId = "p1",
                playerName = "Arya",
                outcome = MatchOutcome.WIN,
                matchMode = MatchMode.HUMAN_VS_AI,
                aiDifficulty = AIDifficulty.HARD,
                isReplay = true
            ),
            overallStats = PlayerStatistics(totalMatches = 1, wins = 1, bestWinStreak = 1),
            perGameStats = emptyList(),
            existingEntities = emptyList()
        )
        assertTrue(replayOutcome.newlyUnlocked.isEmpty())

        // Abandoned must NOT trigger unlocks
        val abandonedOutcome = engine.evaluate(
            playerId = "p1",
            context = MatchCompletionContext(
                matchId = "m_abandoned",
                gameId = GameId.ALQUERQUE,
                playerId = "p1",
                playerName = "Arya",
                outcome = MatchOutcome.ABANDONED,
                matchMode = MatchMode.HUMAN_VS_HUMAN
            ),
            overallStats = PlayerStatistics(totalMatches = 1, wins = 0, bestWinStreak = 0),
            perGameStats = emptyList(),
            existingEntities = emptyList()
        )
        assertTrue(abandonedOutcome.newlyUnlocked.isEmpty())

        // Real Expert Puli Meka Tiger victory MUST unlock expected milestones
        val validOutcome = engine.evaluate(
            playerId = "p1",
            context = MatchCompletionContext(
                matchId = "m_real",
                gameId = GameId.PULI_MEKA,
                playerId = "p1",
                playerName = "Arya",
                outcome = MatchOutcome.WIN,
                matchMode = MatchMode.HUMAN_VS_AI,
                aiDifficulty = AIDifficulty.EXPERT,
                playedRoleTag = "TIGER",
                completedAtEpochMs = 50_000L
            ),
            overallStats = PlayerStatistics(totalMatches = 1, wins = 1, bestWinStreak = 1),
            perGameStats = listOf(
                com.example.core.database.entity.PlayerGameStatisticsEntity(
                    playerId = "p1",
                    gameId = GameId.PULI_MEKA.stableKey,
                    totalMatches = 1,
                    wins = 1,
                    losses = 0,
                    draws = 0,
                    hvhMatches = 0,
                    hvhWins = 0,
                    hvaiMatches = 1,
                    hvaiWins = 1,
                    easyMatches = 0,
                    easyWins = 0,
                    mediumMatches = 0,
                    mediumWins = 0,
                    hardMatches = 0,
                    hardWins = 0,
                    expertMatches = 1,
                    expertWins = 1,
                    totalCaptures = 5,
                    totalMoves = 24,
                    totalDurationMs = 90_000L,
                    bestWinStreak = 1,
                    currentWinStreak = 1,
                    updatedAtEpochMs = 50_000L
                )
            ),
            existingEntities = emptyList(),
            nowEpochMs = 50_000L
        )

        val unlockedCodes = validOutcome.newlyUnlocked.map { it.code }.toSet()
        assertEquals(27, AchievementCatalog.ALL.size)
        assertTrue(unlockedCodes.contains("FIRST_MATCH_COMPLETE"))
        assertTrue(unlockedCodes.contains("FIRST_VICTORY"))
        assertTrue(unlockedCodes.contains("AI_CHALLENGER_FIRST"))
        assertTrue(unlockedCodes.contains("AI_HARD_VICTORY"))
        assertTrue(unlockedCodes.contains("AI_EXPERT_VICTORY"))
        assertTrue(unlockedCodes.contains("PULI_MEKA_FIRST_WIN"))
        assertTrue(unlockedCodes.contains("PULI_MEKA_TIGER_HUNTER"))
    }

    @Test
    fun `AnalyticsCalculator filters and computes game AI difficulty and streak dashboards`() {
        val calculator = AnalyticsCalculator()
        val tz = TimeZone.getTimeZone("UTC")
        val now = 1_700_000_000_000L
        val oneDayMs = 86_400_000L

        val history = listOf(
            EnrichedMatchHistoryItem(
                matchId = "m1",
                gameId = GameId.PULI_MEKA,
                playerId = "p1",
                playerName = "Kiran",
                opponentSummary = "vs Hard AI",
                outcome = MatchOutcome.WIN,
                matchMode = MatchMode.HUMAN_VS_AI,
                aiDifficulty = AIDifficulty.HARD,
                sourceType = MatchSourceType.PULI_MEKA,
                moveCount = 24,
                captureCount = 5,
                durationMs = 120_000L,
                rulesetId = "puli_meka_standard_3v15",
                rulesetVersion = "1.0.0",
                startedAtEpochMs = now - 20 * oneDayMs,
                completedAtEpochMs = now - 20 * oneDayMs + 120_000L
            ),
            EnrichedMatchHistoryItem(
                matchId = "m2",
                gameId = GameId.NAVAKANKARI,
                playerId = "p1",
                playerName = "Kiran",
                opponentSummary = "vs Easy AI",
                outcome = MatchOutcome.WIN,
                matchMode = MatchMode.HUMAN_VS_AI,
                aiDifficulty = AIDifficulty.EASY,
                sourceType = MatchSourceType.TRADITIONAL,
                moveCount = 30,
                captureCount = 4,
                durationMs = 90_000L,
                rulesetId = "navakankari_9_stones",
                rulesetVersion = "1.0.0",
                startedAtEpochMs = now - 2 * oneDayMs,
                completedAtEpochMs = now - 2 * oneDayMs + 90_000L
            ),
            EnrichedMatchHistoryItem(
                matchId = "m3",
                gameId = GameId.NAVAKANKARI,
                playerId = "p1",
                playerName = "Kiran",
                opponentSummary = "vs Mira",
                outcome = MatchOutcome.LOSS,
                matchMode = MatchMode.HUMAN_VS_HUMAN,
                aiDifficulty = null,
                sourceType = MatchSourceType.TRADITIONAL,
                moveCount = 42,
                captureCount = 6,
                durationMs = 180_000L,
                rulesetId = "navakankari_9_stones",
                rulesetVersion = "1.0.0",
                startedAtEpochMs = now - 10_000L,
                completedAtEpochMs = now
            )
        )

        val last7Days = calculator.filterHistory(
            items = history,
            dateRangeFilter = DateRangeFilter.LAST_7_DAYS,
            opponentTypeFilter = OpponentTypeFilter.ALL,
            outcomeFilter = OutcomeFilter.ALL,
            nowEpochMs = now,
            timeZone = tz
        )
        assertEquals(listOf("m3", "m2"), last7Days.map { it.matchId })

        val aiWinsOnly = calculator.filterHistory(
            items = history,
            opponentTypeFilter = OpponentTypeFilter.HUMAN_VS_AI,
            outcomeFilter = OutcomeFilter.WIN,
            nowEpochMs = now,
            timeZone = tz
        )
        assertEquals(listOf("m2", "m1"), aiWinsOnly.map { it.matchId })

        val dashboard = calculator.calculateDashboard(history, timeZone = tz)
        assertEquals(3, dashboard.totalMatches)
        assertEquals(2, dashboard.wins)
        assertEquals(1, dashboard.losses)
        assertEquals(2, dashboard.bestWinStreak)
        assertEquals(0, dashboard.currentWinStreak)
        assertEquals(GameId.NAVAKANKARI, dashboard.favoriteGameId)
        assertEquals(96, dashboard.totalMoves)
        assertEquals(15, dashboard.totalCaptures)

        val hardPoint = dashboard.difficultyBreakdown.first { it.difficulty == AIDifficulty.HARD }
        assertEquals(1, hardPoint.matches)
        assertEquals(1, hardPoint.wins)
        assertEquals(100f, hardPoint.winPercentage, 0.01f)
    }
}
