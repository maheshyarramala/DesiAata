package com.example.core.database

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.GameEntity
import com.example.core.database.entity.MatchHistoryEntity
import com.example.core.database.entity.PlayerEntity
import com.example.core.database.entity.PlayerStatisticsEntity
import com.example.core.database.entity.UserSettingsEntity
import com.example.data.game.toEntity
import com.example.domain.game.GameRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DesiAataDatabaseTest {

    private lateinit var database: DesiAataDatabase
    private val registry = GameRegistry()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DesiAataDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys=ON;")
                    }
                }
            )
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `insert read update and delete operations work across all entities`() = runTest {
        val player = PlayerEntity(
            playerId = "p1",
            nickname = "Kaveri",
            avatarId = "tiger_crest",
            createdAtEpochMs = 100L,
            updatedAtEpochMs = 100L
        )
        database.playerDao().insertPlayer(player)
        assertEquals("Kaveri", database.playerDao().getPlayerById("p1")?.nickname)

        database.playerDao().updatePlayer(player.copy(nickname = "Kaveri Royal"))
        assertEquals("Kaveri Royal", database.playerDao().getPlayerById("p1")?.nickname)

        val games = registry.getAllGames().map { it.toEntity() }
        database.gameDao().insertGames(games)
        assertEquals(8, database.gameDao().getAllGames().size)

        val match = MatchHistoryEntity(
            matchId = "match_1",
            gameId = "PULI_MEKA",
            playerId = "p1",
            startTimeEpochMs = 1_000L,
            endTimeEpochMs = 2_000L,
            durationMs = 1_000L,
            playerCount = 2,
            outcome = "WIN",
            winnerId = "p1",
            moveCount = 22,
            gameEngineVersion = "0.1.0-foundation"
        )
        database.matchHistoryDao().insertMatch(match)
        assertEquals(1, database.matchHistoryDao().getMatchesForPlayer("p1").size)

        database.playerStatisticsDao().upsertStatistics(
            PlayerStatisticsEntity("p1", 1, 1, 0, 0, 100f, "PULI_MEKA", 1, 1, 2_000L)
        )
        assertEquals(1, database.playerStatisticsDao().getStatistics("p1")?.wins)

        val achievement = AchievementEntity(
            achievementId = "ach_1",
            playerId = "p1",
            gameId = "PULI_MEKA",
            code = "FIRST_WIN",
            title = "First Hunt",
            description = "Win once",
            isUnlocked = true,
            unlockedAtEpochMs = 2_000L
        )
        database.achievementDao().insertAchievementStrict(achievement)
        assertNotNull(database.achievementDao().getAchievementByCode("p1", "FIRST_WIN"))

        val settings = UserSettingsEntity(
            playerId = "p1",
            themePreference = "DARK",
            soundEnabled = true,
            hapticsEnabled = true,
            languageCode = "en",
            updatedAtEpochMs = 2_000L
        )
        database.userSettingsDao().upsertSettings(settings)
        assertEquals("DARK", database.userSettingsDao().getSettings("p1")?.themePreference)

        // Delete player and verify cascade
        database.playerDao().deletePlayer(player.copy(nickname = "Kaveri Royal"))
        assertNull(database.playerDao().getPlayerById("p1"))
        assertTrue(database.matchHistoryDao().getMatchesForPlayer("p1").isEmpty())
        assertNull(database.playerStatisticsDao().getStatistics("p1"))
        assertNull(database.userSettingsDao().getSettings("p1"))
    }

    @Test
    fun `relations return player details and match with game`() = runTest {
        val player = PlayerEntity(
            playerId = "p1",
            nickname = "Arjun",
            avatarId = "lotus_seal",
            createdAtEpochMs = 10L,
            updatedAtEpochMs = 10L
        )
        database.playerDao().insertPlayer(player)
        database.gameDao().insertGames(registry.getAllGames().map { it.toEntity() })
        database.userSettingsDao().upsertSettings(
            UserSettingsEntity(
                playerId = "p1",
                themePreference = "LIGHT",
                soundEnabled = false,
                hapticsEnabled = true,
                languageCode = "en",
                updatedAtEpochMs = 20L
            )
        )
        database.playerStatisticsDao().upsertStatistics(
            PlayerStatisticsEntity("p1", 1, 1, 0, 0, 100f, "PULI_MEKA", 1, 1, 20L)
        )
        database.matchHistoryDao().insertMatch(
            MatchHistoryEntity("m1", "PULI_MEKA", "p1", 10L, 20L, 10L, 2, "WIN", "p1", 14, "0.1.0")
        )

        val playerRelations = database.playerDao().getPlayerWithRelations("p1")
        assertNotNull(playerRelations)
        assertEquals("LIGHT", playerRelations?.settings?.themePreference)
        assertEquals(1, playerRelations?.matches?.size)
        assertEquals(1, playerRelations?.statistics?.wins)

        val matchesWithGames = database.matchHistoryDao().observeMatchesWithGames("p1").first()
        assertEquals(1, matchesWithGames.size)
        assertEquals("Puli Meka", matchesWithGames.first().game.displayName)
    }

    @Test
    fun `unique index and foreign key constraints are enforced`() = runTest {
        val games = registry.getAllGames().map { it.toEntity() }
        database.gameDao().insertGames(games)
        database.playerDao().insertPlayer(
            PlayerEntity(
                playerId = "p1",
                nickname = "Meera",
                avatarId = "tiger_crest",
                createdAtEpochMs = 10L,
                updatedAtEpochMs = 10L
            )
        )

        // Duplicate ruleset_id should fail unique index
        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking {
                database.gameDao().insertGameStrict(
                    GameEntity(
                        gameId = "DUPLICATE_RULESET_GAME",
                        displayName = "Dup",
                        traditionalOrigin = "Test",
                        shortDescription = "Test",
                        detailedDescription = "Test",
                        minPlayers = 2,
                        maxPlayers = 2,
                        playerCountLabel = "2 Players",
                        category = "CLASSIC_BOARD",
                        artworkId = "art",
                        rulesetId = "puli_meka_standard_3v15",
                        availabilityStatus = "PLANNED",
                        offlineSupported = true,
                        aiSupportStatus = "PLANNED_BASIC",
                        version = "0.1.0",
                        implementationOrder = 99,
                        isFeatured = false
                    )
                )
            }
        }

        // Duplicate (player_id, code) achievement should fail unique composite index
        database.achievementDao().insertAchievementStrict(
            AchievementEntity(
                achievementId = "a1",
                playerId = "p1",
                gameId = "PULI_MEKA",
                code = "FIRST_WIN",
                title = "Title",
                description = "Desc",
                isUnlocked = true,
                unlockedAtEpochMs = 10L
            )
        )
        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking {
                database.achievementDao().insertAchievementStrict(
                    AchievementEntity(
                        achievementId = "a2",
                        playerId = "p1",
                        gameId = "PULI_MEKA",
                        code = "FIRST_WIN",
                        title = "Title 2",
                        description = "Desc 2",
                        isUnlocked = true,
                        unlockedAtEpochMs = 20L
                    )
                )
            }
        }

        // Foreign key violation for non-existent player_id in match_history
        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking {
                database.matchHistoryDao().insertMatch(
                    MatchHistoryEntity("bad_m", "PULI_MEKA", "missing_player", 1L, 2L, 1L, 2, "WIN", null, 5, "0.1.0")
                )
            }
        }
    }
}
