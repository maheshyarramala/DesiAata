package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.audio.DesiAataSoundEngine
import com.example.core.audio.DesiSoundEffect
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.GameId
import com.example.domain.game.games.alquerque.AlquerqueBoard
import com.example.domain.game.games.navakankari.NavakankariBoard
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.tutorial.TutorialAction
import com.example.domain.tutorial.TutorialCatalog
import com.example.domain.tutorial.TutorialRepository
import com.example.domain.tutorial.TutorialStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Bundle6TutorialAndAudioTest {

    @Test
    fun `all 8 games have interactive tutorials referencing valid real board nodes`() {
        val pmNodes = PuliMekaStandardBoard.topology.nodes.map { it.id }.toSet()
        val navaNodes = NavakankariBoard.nodesById.keys
        val alqNodes = AlquerqueBoard.nodesById.keys

        GameId.entries.forEach { gameId ->
            val tutorial = TutorialCatalog.getForGame(gameId)
            assertEquals(gameId, tutorial.gameId)
            assertTrue("${gameId.name} tutorial should have at least 4 steps", tutorial.steps.size >= 4)
            assertTrue("${gameId.name} tutorial should have a non-empty summary", tutorial.rulesetSummary.isNotBlank())

            tutorial.steps.forEach { step ->
                assertTrue(step.title.isNotBlank())
                assertTrue(step.instruction.isNotBlank())
                val validNodes = when (gameId) {
                    GameId.PULI_MEKA -> pmNodes
                    GameId.NAVAKANKARI -> navaNodes
                    GameId.ALQUERQUE -> alqNodes
                    else -> null
                }
                if (validNodes != null) {
                    step.previewPieces.forEach { piece ->
                        assertTrue(
                            "${gameId.name} step '${step.stepIndex}' uses invalid preview node '${piece.nodeId}'",
                            validNodes.contains(piece.nodeId)
                        )
                    }
                    step.highlightedNodeIds.forEach { nodeId ->
                        assertTrue(
                            "${gameId.name} step '${step.stepIndex}' uses invalid highlight node '$nodeId'",
                            validNodes.contains(nodeId)
                        )
                    }
                    val tapAction = step.requiredAction as? TutorialAction.TapNode
                    if (tapAction != null) {
                        assertTrue(
                            "${gameId.name} step '${step.stepIndex}' expects invalid tap node '${tapAction.expectedNodeId}'",
                            validNodes.contains(tapAction.expectedNodeId)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `tutorial repository persists NOT_STARTED IN_PROGRESS and COMPLETED states`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesDataSource(context)
        val repo = TutorialRepository(prefs, UnconfinedTestDispatcher())

        val initial = repo.observeProgress(GameId.PULI_MEKA).first()
        assertEquals(TutorialStatus.NOT_STARTED, initial.status)

        repo.saveProgress(GameId.PULI_MEKA, TutorialStatus.IN_PROGRESS, 2)
        val mid = repo.observeProgress(GameId.PULI_MEKA).first()
        assertEquals(TutorialStatus.IN_PROGRESS, mid.status)
        assertEquals(2, mid.lastCompletedStep)

        repo.saveProgress(GameId.PULI_MEKA, TutorialStatus.COMPLETED, 4)
        val done = repo.observeProgress(GameId.PULI_MEKA).first()
        assertEquals(TutorialStatus.COMPLETED, done.status)
        assertEquals(4, done.lastCompletedStep)

        repo.resetProgress(GameId.PULI_MEKA)
        val reset = repo.observeProgress(GameId.PULI_MEKA).first()
        assertEquals(TutorialStatus.NOT_STARTED, reset.status)
    }

    @Test
    fun `audio volume music onboarding and favorite preferences persist cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesDataSource(context)

        prefs.setSfxVolume(0.42f)
        prefs.setMusicEnabled(true)
        prefs.setMusicVolume(0.28f)
        prefs.setOnboardingCompleted(true)
        prefs.toggleFavoriteGame(GameId.PULI_MEKA.stableKey)
        prefs.toggleFavoriteGame(GameId.NAVAKANKARI.stableKey)

        val current = prefs.userPreferences.first()
        assertEquals(0.42f, current.sfxVolume, 0.01f)
        assertTrue(current.musicEnabled)
        assertEquals(0.28f, current.musicVolume, 0.01f)
        assertTrue(current.hasCompletedOnboarding)
        assertTrue(current.favoriteGameIds.contains(GameId.PULI_MEKA.stableKey))
        assertTrue(current.favoriteGameIds.contains(GameId.NAVAKANKARI.stableKey))

        prefs.toggleFavoriteGame(GameId.PULI_MEKA.stableKey)
        assertFalse(prefs.userPreferences.first().favoriteGameIds.contains(GameId.PULI_MEKA.stableKey))
    }

    @Test
    fun `all 13 bundled raw sound effect resources exist and sound engine respects settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(13, DesiSoundEffect.entries.size)
        DesiSoundEffect.entries.forEach { effect ->
            val stream = context.resources.openRawResource(effect.rawResId)
            assertNotNull(stream)
            val bytes = stream.use { it.readBytes() }
            assertTrue("Sound ${effect.name} should be valid WAV (>44 bytes)", bytes.size > 44)
        }

        val engine = DesiAataSoundEngine(context)
        engine.applySettings(sfxEnabled = false, sfxVolume = 1.5f, musicEnabled = false, musicVolume = -0.5f)
        assertFalse(engine.sfxEnabled)
        assertEquals(1.0f, engine.sfxVolume, 0.001f)
        assertFalse(engine.musicEnabled)
        assertEquals(0.0f, engine.musicVolume, 0.001f)
        engine.release()
    }
}
