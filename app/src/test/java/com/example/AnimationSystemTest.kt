package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.core.animation.AnimatedCounterText
import com.example.core.animation.AnimationIntensity
import com.example.core.animation.AnimationPreferences
import com.example.core.animation.LocalAnimationPreferences
import com.example.core.animation.PieceMotionType
import com.example.core.animation.PieceMovementAnimator
import com.example.core.designsystem.DesiAataTheme
import com.example.core.model.AppLanguage
import com.example.core.model.GameId
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.core.model.ThemePreference
import com.example.core.model.UserPreferences
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.alquerque.AlquerqueEngine
import com.example.domain.game.games.ashtachamma.AshtaChammaEngine
import com.example.domain.game.games.chowkabara.ChowkaBaraEngine
import com.example.domain.game.games.navakankari.NavakankariActionType
import com.example.domain.game.games.navakankari.NavakankariEngine
import com.example.domain.game.games.navakankari.NavakankariMove
import com.example.domain.game.games.pachisi.PachisiEngine
import com.example.domain.game.games.pagade.PagadeEngine
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaMoveValidator
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersEngine
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.ProfileUiEvent
import com.example.feature.profile.ProfileUiState
import com.example.feature.pulimeka.play.PuliMekaBoardCanvas
import com.example.feature.traditional.RollMechanism
import com.example.feature.traditional.RollTraySpec
import com.example.feature.traditional.TraditionalEngineStateHolder
import com.example.feature.traditional.TraditionalSessionSnapshot
import com.example.feature.traditional.boards.ActivePawnsStrip
import com.example.feature.traditional.boards.AlquerqueBoardCanvas
import com.example.feature.traditional.boards.AshtaChammaBoardCanvas
import com.example.feature.traditional.boards.ChowkaBaraBoardCanvas
import com.example.feature.traditional.boards.NavakankariBoardCanvas
import com.example.feature.traditional.boards.PachisiBoardCanvas
import com.example.feature.traditional.boards.PagadeBoardCanvas
import com.example.feature.traditional.boards.SnakesAndLaddersBoardCanvas
import com.example.feature.traditional.boards.TraditionalRollTray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnimationSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val twoPlayers = listOf(
        TraditionalPlayerConfig(0, "Aarav", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "Meera", TraditionalColorToken.EMERALD)
    )

    @Test
    fun animationPreferences_scalesDurationsAndFlagsCorrectly() {
        val standard = AnimationPreferences(enabled = true, intensity = AnimationIntensity.STANDARD)
        assertEquals(300, standard.durationMs(300))
        assertEquals(0, standard.durationMs(0))
        assertEquals(0, standard.durationMs(-50))
        assertEquals(1f, standard.motionScale(), 0.001f)
        assertTrue(standard.shouldAnimateParticles)
        assertTrue(standard.shouldUseSpringBounce)
        assertFalse(standard.isReduced)

        val reduced = AnimationPreferences(enabled = true, intensity = AnimationIntensity.REDUCED)
        assertEquals(165, reduced.durationMs(300))
        assertEquals(0.4f, reduced.motionScale(), 0.001f)
        assertFalse(reduced.shouldAnimateParticles)
        assertFalse(reduced.shouldUseSpringBounce)
        assertTrue(reduced.isReduced)

        val disabled = AnimationPreferences(enabled = false, intensity = AnimationIntensity.STANDARD)
        assertEquals(0, disabled.durationMs(300))
        assertEquals(0f, disabled.motionScale(), 0.001f)
        assertFalse(disabled.shouldAnimateParticles)
        assertFalse(disabled.shouldUseSpringBounce)
        assertFalse(disabled.isReduced)
    }

    @Test
    fun pieceMovementAnimator_positionAndLiftRespectMotionTypesAndBounds() {
        val from = Offset(10f, 20f)
        val to = Offset(110f, 220f)

        assertEquals(from, PieceMovementAnimator.positionAt(from, to, -0.5f, PieceMotionType.SLIDE))
        assertEquals(to, PieceMovementAnimator.positionAt(from, to, 1.5f, PieceMotionType.SLIDE))
        assertEquals(to, PieceMovementAnimator.positionAt(from, to, 0.25f, PieceMotionType.DROP_IN))
        assertEquals(
            Offset(60f, 120f),
            PieceMovementAnimator.positionAt(from, to, 0.5f, PieceMotionType.SLIDE)
        )

        val snakeMid = PieceMovementAnimator.positionAt(
            from = from,
            to = to,
            progress = 0.25f,
            motionType = PieceMotionType.SNAKE_SLIDE,
            motionScale = 1f,
            waveAmplitude = 20f
        )
        val linearQuarter = PieceMovementAnimator.positionAt(from, to, 0.25f, PieceMotionType.SLIDE)
        assertTrue("Snake slide should weave laterally off the straight path", snakeMid != linearQuarter)

        assertEquals(0f, PieceMovementAnimator.airLiftAt(0f, PieceMotionType.ARC_JUMP, 400f, 1f), 0.001f)
        assertEquals(0f, PieceMovementAnimator.airLiftAt(1f, PieceMotionType.ARC_JUMP, 400f, 1f), 0.001f)
        assertEquals(0f, PieceMovementAnimator.airLiftAt(0.5f, PieceMotionType.ARC_JUMP, 400f, 0f), 0.001f)

        val slideLift = PieceMovementAnimator.airLiftAt(0.5f, PieceMotionType.SLIDE, 400f, 1f)
        val jumpLift = PieceMovementAnimator.airLiftAt(0.5f, PieceMotionType.ARC_JUMP, 400f, 1f)
        val flyLift = PieceMovementAnimator.airLiftAt(0.5f, PieceMotionType.FLYING, 400f, 1f)
        assertTrue(flyLift > jumpLift && jumpLift > slideLift && slideLift > 0f)
    }

    @Test
    fun pieceMovementAnimator_positionAlongPathHandlesEmptySingleAndMultiWaypoints() {
        assertEquals(Offset.Zero to 0f, PieceMovementAnimator.positionAlongPath(emptyList(), 0.5f))
        val single = Offset(25f, 40f)
        assertEquals(single to 0f, PieceMovementAnimator.positionAlongPath(listOf(single), 0.5f))

        val waypoints = listOf(Offset(0f, 0f), Offset(100f, 0f), Offset(100f, 100f))
        val (midPos, midLift) = PieceMovementAnimator.positionAlongPath(
            waypoints = waypoints,
            progress = 0.5f,
            motionScale = 1f,
            hopHeightPerStep = 12f
        )
        assertEquals(100f, midPos.x, 0.01f)
        assertEquals(0f, midPos.y, 0.01f)
        assertEquals(0f, midLift, 0.01f)

        val (hopPos, hopLift) = PieceMovementAnimator.positionAlongPath(
            waypoints = waypoints,
            progress = 0.25f,
            motionScale = 1f,
            hopHeightPerStep = 12f
        )
        assertEquals(50f, hopPos.x, 0.01f)
        assertEquals(0f, hopPos.y, 0.01f)
        assertTrue(hopLift > 11f)
    }

    @Test
    fun animatedCounterText_snapsImmediatelyWhenAnimationsDisabled() {
        var counter by mutableStateOf("14")
        composeTestRule.setContent {
            DesiAataTheme {
                CompositionLocalProvider(
                    LocalAnimationPreferences provides AnimationPreferences(enabled = false)
                ) {
                    AnimatedCounterText(valueText = counter)
                }
            }
        }
        composeTestRule.onNodeWithText("14").assertIsDisplayed()

        composeTestRule.runOnIdle { counter = "13" }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("13").assertIsDisplayed()
        composeTestRule.onNodeWithText("14").assertDoesNotExist()
    }

    @Test
    fun rapidMoveUndoRestartTriggers_renderSafelyOnPuliMekaAndNavakankari() {
        val puliEngine = PuliMekaEngine(PuliMekaMoveValidator())
        val initialPuli = puliEngine.initializeGame("pm_anim_test")
        val placedMove = PuliMekaMove(
            moveNumber = 1,
            turnNumber = 1,
            player = PuliMekaPlayer.GOAT,
            pieceType = PuliMekaPieceType.GOAT,
            moveType = PuliMekaMoveType.PLACE_GOAT,
            fromNodeId = null,
            toNodeId = "R1_0",
            capturedNodeId = null,
            timestampEpochMs = 1_000L
        )

        var puliOccupancy by mutableStateOf(initialPuli.boardOccupancy)
        var puliLastMove by mutableStateOf<PuliMekaMove?>(null)

        val navEngine = NavakankariEngine()
        val initialNav = navEngine.initializeMatch("nav_anim_test", navEngine.defaultRuleset, twoPlayers, 1_000L)
        var navState by mutableStateOf(initialNav)

        composeTestRule.setContent {
            DesiAataTheme {
                CompositionLocalProvider(
                    LocalAnimationPreferences provides AnimationPreferences(
                        enabled = true,
                        intensity = AnimationIntensity.STANDARD
                    )
                ) {
                    Box(modifier = Modifier.size(320.dp)) {
                        PuliMekaBoardCanvas(
                            topology = PuliMekaStandardBoard.topology,
                            boardOccupancy = puliOccupancy,
                            selectedNodeId = null,
                            legalDestinations = setOf("R1_0", "R1_1"),
                            captureDestinations = emptySet(),
                            lastMove = puliLastMove,
                            interactive = true,
                            onNodeTapped = {}
                        )
                        NavakankariBoardCanvas(
                            state = navState,
                            selectedNodeId = null,
                            legalNodes = setOf("O0", "O1"),
                            captureNodes = emptySet(),
                            interactive = true,
                            onNodeTapped = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // Rapid move -> undo -> restart sequence
        composeTestRule.runOnIdle {
            puliOccupancy = initialPuli.boardOccupancy + ("R1_0" to PuliMekaPieceType.GOAT)
            puliLastMove = placedMove
            navState = initialNav.copy(
                lastMove = NavakankariMove(
                    seatIndex = 0,
                    moveNumber = 1,
                    turnNumber = 1,
                    actionType = NavakankariActionType.PLACE,
                    fromNodeId = null,
                    toNodeId = "O0",
                    timestampEpochMs = 1_001L
                ),
                boardOccupancy = mapOf("O0" to 0)
            )
        }
        composeTestRule.runOnIdle {
            // Undo back to initial state
            puliOccupancy = initialPuli.boardOccupancy
            puliLastMove = null
            navState = initialNav
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("puli_meka_board_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_canvas_NAVAKANKARI").assertIsDisplayed()
    }

    @Test
    fun traditionalRollTray_displaysAuthoritativeDiceAndCowrieResultsInStandardAndDisabledModes() {
        var prefs by mutableStateOf(AnimationPreferences(enabled = true, intensity = AnimationIntensity.STANDARD))
        var spec by mutableStateOf(
            RollTraySpec(
                mechanism = RollMechanism.SIX_SIDED_DIE,
                canRollNow = true,
                rollButtonLabel = "Roll Die",
                lastRollLabel = "5",
                diceValues = listOf(5)
            )
        )

        composeTestRule.setContent {
            DesiAataTheme {
                CompositionLocalProvider(LocalAnimationPreferences provides prefs) {
                    TraditionalRollTray(
                        spec = spec,
                        interactive = true,
                        onRollClick = {},
                        onSelectQueuedRoll = {},
                        onSelectPagadeMode = { _, _ -> },
                        onPassTurn = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Die shows 5").assertIsDisplayed()

        // Switch to cowries with animations disabled: authoritative result updates immediately
        composeTestRule.runOnIdle {
            prefs = AnimationPreferences(enabled = false)
            spec = RollTraySpec(
                mechanism = RollMechanism.FOUR_COWRIES,
                canRollNow = true,
                rollButtonLabel = "Toss Cowries",
                lastRollLabel = "2",
                cowrieShellsUp = listOf(true, false, true, false)
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("Cowrie up").assertCountEquals(2)
        composeTestRule.onAllNodesWithContentDescription("Cowrie down").assertCountEquals(2)
        composeTestRule.onNodeWithTag("play_roll_tray").assertIsDisplayed()
    }

    @Test
    fun profileScreen_rendersGameplayAndAnimationControlsAndFiresIntensityEvent() {
        val capturedEvents = mutableListOf<ProfileUiEvent>()
        val state = ProfileUiState(
            isLoading = false,
            playerProfile = PlayerProfile(
                playerId = "p_test",
                nickname = "Tester",
                avatar = PlayerAvatar.TIGER_CREST,
                createdAtEpochMs = 1_000L,
                updatedAtEpochMs = 1_000L
            ),
            preferences = UserPreferences(
                activePlayerId = "p_test",
                themePreference = ThemePreference.DARK,
                soundEnabled = true,
                hapticsEnabled = true,
                language = AppLanguage.ENGLISH,
                animationsEnabled = true,
                animationIntensity = AnimationIntensity.STANDARD
            )
        )

        composeTestRule.setContent {
            DesiAataTheme {
                ProfileScreen(
                    uiState = state,
                    onEvent = { capturedEvents += it }
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("settings_intensity_REDUCED"))
        composeTestRule.onNodeWithText("Gameplay & Animation").assertIsDisplayed()
        composeTestRule.onNodeWithText("Animations").assertIsDisplayed()
        composeTestRule.onNodeWithTag("animations_toggle_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_intensity_STANDARD").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_intensity_REDUCED").performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            capturedEvents.any {
                it is ProfileUiEvent.SelectAnimationIntensity && it.intensity == AnimationIntensity.REDUCED
            }
        )
    }

    @Test
    fun allEightBoardsAndActivePawnsStrip_composeCleanlyInReducedAndDisabledModes() {
        val puliState = PuliMekaEngine(PuliMekaMoveValidator()).initializeGame("pm_smoke")
        val navEngine = NavakankariEngine()
        val navState = navEngine.initializeMatch("nav_smoke", navEngine.defaultRuleset, twoPlayers, 1_000L)
        val alqEngine = AlquerqueEngine()
        val alqState = alqEngine.initializeMatch("alq_smoke", alqEngine.defaultRuleset, twoPlayers, 1_000L)
        val snlEngine = SnakesAndLaddersEngine()
        val snlState = snlEngine.initializeMatch("snl_smoke", snlEngine.defaultRuleset, twoPlayers, 1_000L)
        val cbEngine = ChowkaBaraEngine()
        val cbState = cbEngine.initializeMatch("cb_smoke", cbEngine.defaultRuleset, twoPlayers, 1_000L)
        val acEngine = AshtaChammaEngine()
        val acState = acEngine.initializeMatch("ac_smoke", acEngine.defaultRuleset, twoPlayers, 1_000L)
        val pacEngine = PachisiEngine()
        val pacState = pacEngine.initializeMatch("pac_smoke", pacEngine.defaultRuleset, twoPlayers, 1_000L)
        val pagEngine = PagadeEngine()
        val pagState = pagEngine.initializeMatch("pag_smoke", pagEngine.defaultRuleset, twoPlayers, 1_000L)

        val cbSnapshot = TraditionalSessionSnapshot(
            matchId = "cb_smoke",
            gameId = GameId.CHOWKA_BARA,
            ruleset = cbEngine.defaultRuleset,
            matchConfig = TraditionalMatchConfig(
                isPracticeMode = true,
                players = twoPlayers
            ),
            holder = TraditionalEngineStateHolder.ChowkaBara(cbState, cbEngine.defaultRuleset),
            legalTokenIndices = setOf(0),
            activeSeatIndex = 0,
            currentPlayerName = "Aarav",
            currentPhaseLabel = "Move",
            turnHint = "Tap a movable token",
            hudMetrics = emptyList(),
            moveCount = 0,
            captureCount = 0,
            isCompleted = false,
            startedAtEpochMs = 1_000L,
            updatedAtEpochMs = 1_000L
        )

        var mode by mutableStateOf(AnimationPreferences(enabled = true, intensity = AnimationIntensity.REDUCED))
        composeTestRule.setContent {
            DesiAataTheme {
                CompositionLocalProvider(LocalAnimationPreferences provides mode) {
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.size(width = 360.dp, height = 420.dp)
                    ) {
                        Box(modifier = Modifier.size(300.dp)) {
                            PuliMekaBoardCanvas(
                                boardOccupancy = puliState.boardOccupancy,
                                selectedNodeId = null,
                                legalDestinations = emptySet(),
                                captureDestinations = emptySet(),
                                lastMove = null,
                                interactive = true,
                                onNodeTapped = {}
                            )
                            NavakankariBoardCanvas(
                                state = navState,
                                selectedNodeId = null,
                                legalNodes = emptySet(),
                                captureNodes = emptySet(),
                                interactive = true,
                                onNodeTapped = {}
                            )
                            AlquerqueBoardCanvas(
                                state = alqState,
                                selectedNodeId = null,
                                legalNodes = emptySet(),
                                captureNodes = emptySet(),
                                interactive = true,
                                onNodeTapped = {}
                            )
                            SnakesAndLaddersBoardCanvas(state = snlState, ruleset = snlEngine.defaultRuleset)
                            ChowkaBaraBoardCanvas(
                                state = cbState,
                                ruleset = cbEngine.defaultRuleset,
                                legalTokenIndices = setOf(0),
                                interactive = true,
                                onTokenTapped = {}
                            )
                            AshtaChammaBoardCanvas(
                                state = acState,
                                ruleset = acEngine.defaultRuleset,
                                legalTokenIndices = emptySet(),
                                interactive = true,
                                onTokenTapped = {}
                            )
                            PachisiBoardCanvas(
                                state = pacState,
                                legalTokenIndices = emptySet(),
                                interactive = true,
                                onTokenTapped = {}
                            )
                            PagadeBoardCanvas(
                                state = pagState,
                                legalTokenIndices = emptySet(),
                                interactive = true,
                                onTokenTapped = {}
                            )
                        }
                        ActivePawnsStrip(
                            snapshot = cbSnapshot,
                            interactive = true,
                            onTokenTapped = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_canvas_CHOWKA_BARA").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pawn_chip_0")
            .assertIsDisplayed()
            .assert(hasContentDescription("Pawn 1, #0, movable"))
        composeTestRule.onNodeWithText("▶ #0", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.runOnIdle { mode = AnimationPreferences(enabled = false) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_canvas_PAGADE").assertIsDisplayed()
    }
}
