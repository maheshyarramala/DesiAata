package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.DesiAataDatabase
import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.ChallengeInstanceEntity
import com.example.core.database.entity.ChallengeRewardEntity
import com.example.core.database.entity.CompetitiveMatchLinkEntity
import com.example.core.database.entity.MatchHistoryEntity
import com.example.core.database.entity.MatchParticipantEntity
import com.example.core.database.entity.PlayerEntity
import com.example.core.database.entity.PlayerGameStatisticsEntity
import com.example.core.database.entity.PlayerStatisticsEntity
import com.example.core.database.entity.PuliMekaMatchEntity
import com.example.core.database.entity.PuliMekaMoveEntity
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
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.ThemePreference
import com.example.data.backup.BackupArchiveReader
import com.example.data.backup.BackupArchiveWriter
import com.example.data.backup.BackupConflictResolver
import com.example.data.backup.BackupEncryptionManager
import com.example.data.backup.BackupFormatMigrator
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupReminderScheduler
import com.example.data.backup.BackupRestoreCoordinator
import com.example.data.backup.BackupValidator
import com.example.data.backup.OfflineBackupRepository
import com.example.data.game.LocalGameRepository
import com.example.data.player.OfflinePlayerRepository
import com.example.data.pulimeka.OfflinePuliMekaMatchRepository
import com.example.domain.ai.AIDifficulty
import com.example.domain.backup.BackupCompatibilityStatus
import com.example.domain.backup.BackupConstants
import com.example.domain.backup.BackupError
import com.example.domain.backup.BackupManifest
import com.example.domain.backup.BackupResult
import com.example.domain.backup.RestoreMode
import com.example.domain.competitive.QuickMatchPreferences
import com.example.domain.game.GameRegistry
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaMoveValidator
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Bundle8BackupTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: DesiAataDatabase
    private lateinit var prefs: PreferencesDataSource
    private lateinit var encryptionManager: BackupEncryptionManager
    private lateinit var migrator: BackupFormatMigrator
    private lateinit var writer: BackupArchiveWriter
    private lateinit var reader: BackupArchiveReader
    private lateinit var validator: BackupValidator
    private lateinit var backupManager: BackupManager
    private lateinit var restoreCoordinator: BackupRestoreCoordinator
    private lateinit var repository: OfflineBackupRepository
    private val json = Json { encodeDefaults = true; prettyPrint = false }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        // Clear backup dirs between tests
        File(context.filesDir, "backups").deleteRecursively()
        File(context.cacheDir, "backup_temp").deleteRecursively()

        db = Room.inMemoryDatabaseBuilder(context, DesiAataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesDataSource(context)
        encryptionManager = BackupEncryptionManager()
        migrator = BackupFormatMigrator()
        writer = BackupArchiveWriter(encryptionManager)
        reader = BackupArchiveReader(encryptionManager)
        validator = BackupValidator(encryptionManager, migrator)
        backupManager = BackupManager(db, db.backupDao(), prefs)

        val gameRepo = LocalGameRepository(db.gameDao(), GameRegistry(), testDispatcher)
        val playerRepo = OfflinePlayerRepository(
            database = db,
            playerDao = db.playerDao(),
            statisticsDao = db.playerStatisticsDao(),
            userSettingsDao = db.userSettingsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            preferencesDataSource = prefs,
            ioDispatcher = testDispatcher
        )
        val calc = com.example.domain.statistics.StatisticsCalculator()
        val achievementRepo = com.example.data.achievements.OfflineAchievementRepository(
            achievementDao = db.achievementDao(),
            matchHistoryDao = db.matchHistoryDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            statisticsCalculator = calc,
            achievementEngine = com.example.domain.achievements.AchievementEngine(),
            ioDispatcher = testDispatcher
        )
        val statsRepo = com.example.data.statistics.OfflineStatisticsRepository(
            database = db,
            matchHistoryDao = db.matchHistoryDao(),
            playerStatisticsDao = db.playerStatisticsDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerDao = db.playerDao(),
            puliMekaDao = db.puliMekaDao(),
            traditionalMatchDao = db.traditionalMatchDao(),
            calculator = calc,
            leaderboardCalculator = com.example.domain.statistics.LeaderboardCalculator(calc),
            tournamentDao = db.tournamentDao(),
            challengeDao = db.challengeDao(),
            achievementRepository = achievementRepo,
            achievementUnlockNotifier = com.example.domain.achievements.AchievementUnlockNotifier(),
            ioDispatcher = testDispatcher
        )
        val puliRepo = OfflinePuliMekaMatchRepository(
            puliMekaDao = db.puliMekaDao(),
            gameRepository = gameRepo,
            playerRepository = playerRepo,
            statisticsRepository = statsRepo,
            ioDispatcher = testDispatcher
        )

        restoreCoordinator = BackupRestoreCoordinator(
            database = db,
            backupDao = db.backupDao(),
            backupManager = backupManager,
            conflictResolver = BackupConflictResolver(),
            preferencesDataSource = prefs,
            gameRepository = gameRepo,
            puliMekaMatchRepository = puliRepo,
            playerRepository = playerRepo
        )
        repository = OfflineBackupRepository(
            context = context,
            backupManager = backupManager,
            archiveWriter = writer,
            archiveReader = reader,
            validator = validator,
            restoreCoordinator = restoreCoordinator,
            preferencesDataSource = prefs,
            reminderScheduler = BackupReminderScheduler(context),
            ioDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        kotlinx.coroutines.runBlocking {
            prefs.setTutorialProgressRaw("PULI_MEKA", "")
        }
        db.close()
    }

    @Test
    fun `empty database backup and full restore round-trip succeeds`() = runTest {
        val created = repository.createLocalBackup(password = null)
        assertTrue(created is BackupResult.Success)
        val info = (created as BackupResult.Success).data
        assertFalse(info.encrypted)

        val preview = repository.inspectBackupFromFile(info.internalPath)
        assertTrue(preview is BackupResult.Success)
        assertEquals(BackupCompatibilityStatus.FULLY_COMPATIBLE, (preview as BackupResult.Success).data.compatibilityStatus)

        val restored = repository.restoreBackupFromFile(info.internalPath, RestoreMode.FULL_RESTORE)
        assertTrue(restored is BackupResult.Success)
        // Ensures default profile exists after empty restore
        assertTrue(db.backupDao().getAllPlayers().isNotEmpty())
    }

    @Test
    fun `deterministic archive output matches byte-for-byte for identical snapshot`() = runTest {
        seedAllTablesAndPrefs()
        val snap = backupManager.captureConsistentSnapshot("1.0.0", createdAtEpochMs = 1_750_000_000_000L)
        val out1 = ByteArrayOutputStream().also {
            writer.write(snap, it, BuildConfig.APPLICATION_ID, "1.0.0", 1, password = null)
        }.toByteArray()
        val out2 = ByteArrayOutputStream().also {
            writer.write(snap, it, BuildConfig.APPLICATION_ID, "1.0.0", 1, password = null)
        }.toByteArray()
        assertArrayEquals(out1, out2)
    }

    @Test
    fun `full backup and restore preserves all 23 tables all 8 games tutorials and preferences`() = runTest {
        seedAllTablesAndPrefs()

        val created = repository.createLocalBackup(password = null)
        assertTrue(created is BackupResult.Success)
        val path = (created as BackupResult.Success).data.internalPath

        // Wipe DB and change preferences before restore
        db.clearAllTables()
        prefs.setThemePreference(ThemePreference.LIGHT)
        prefs.setTutorialProgressRaw("PULI_MEKA", "NOT_STARTED")
        assertEquals(0, db.backupDao().getAllPlayers().size)

        val restore = repository.restoreBackupFromFile(path, RestoreMode.FULL_RESTORE)
        assertTrue("Restore failed: $restore", restore is BackupResult.Success)
        val summary = (restore as BackupResult.Success).data
        assertNotNull(summary.safetyBackupFileName)
        assertEquals(2, summary.profilesRestored)
        assertEquals(8, summary.matchesRestored) // 1 Puli Meka + 7 traditional games
        assertEquals(1, summary.tournamentsRestored)
        assertEquals(1, summary.challengesRestored)
        assertEquals(1, summary.achievementsRestored)

        // Verify all tables & preferences came back intact
        assertEquals(2, db.backupDao().getAllPlayers().size)
        assertEquals(2, db.backupDao().getAllUserSettings().size)
        assertEquals(1, db.backupDao().getAllPuliMekaMatches().size)
        assertEquals(1, db.backupDao().getAllPuliMekaMoves().size)
        assertEquals(7, db.backupDao().getAllTraditionalMatches().size)
        assertEquals(7, db.backupDao().getAllTraditionalMoves().size)
        assertEquals(1, db.backupDao().getAllMatchHistory().size)
        assertEquals(2, db.backupDao().getAllMatchParticipants().size)
        assertEquals(1, db.backupDao().getAllPlayerStatistics().size)
        assertEquals(1, db.backupDao().getAllPlayerGameStatistics().size)
        assertEquals(1, db.backupDao().getAllAchievements().size)
        assertEquals(1, db.backupDao().getAllTournaments().size)
        assertEquals(2, db.backupDao().getAllTournamentParticipants().size)
        assertEquals(1, db.backupDao().getAllTournamentRounds().size)
        assertEquals(1, db.backupDao().getAllTournamentMatches().size)
        assertEquals(2, db.backupDao().getAllTournamentStandings().size)
        assertEquals(1, db.backupDao().getAllChallengeInstances().size)
        assertEquals(1, db.backupDao().getAllChallengeRewards().size)
        assertEquals(1, db.backupDao().getAllSeries().size)
        assertEquals(1, db.backupDao().getAllSeriesMatches().size)
        assertEquals(1, db.backupDao().getAllCompetitiveMatchLinks().size)

        // Global preferences & tutorials restored
        assertEquals(ThemePreference.DARK, prefs.userPreferences.first().themePreference)
        assertEquals("COMPLETED", prefs.observeTutorialProgressRaw().first()["PULI_MEKA"])
        assertEquals(GameId.NAVAKANKARI, prefs.getQuickMatchPreferences().gameId)
        assertEquals(1, repository.listSafetyBackups().size)
    }

    @Test
    fun `encrypted AES-256-GCM backup round-trip succeeds and rejects wrong password`() = runTest {
        seedAllTablesAndPrefs()
        val created = repository.createLocalBackup(password = "Desi@2026!")
        assertTrue(created is BackupResult.Success)
        val path = (created as BackupResult.Success).data.internalPath
        assertTrue(created.data.encrypted)

        // Preview without password asks for password
        val lockedPreview = repository.inspectBackupFromFile(path, password = null)
        assertTrue(lockedPreview is BackupResult.Success)
        assertEquals(
            BackupCompatibilityStatus.PASSWORD_REQUIRED,
            (lockedPreview as BackupResult.Success).data.compatibilityStatus
        )

        // Wrong password rejected before decryption
        val wrong = repository.inspectBackupFromFile(path, password = "wrong-password")
        assertTrue(wrong is BackupResult.Failure)
        assertTrue((wrong as BackupResult.Failure).error is BackupError.WrongPassword)

        // Correct password validates and restores
        db.clearAllTables()
        val restored = repository.restoreBackupFromFile(path, RestoreMode.FULL_RESTORE, password = "Desi@2026!")
        assertTrue(restored is BackupResult.Success)
        assertEquals(2, db.backupDao().getAllPlayers().size)
        assertEquals(7, db.backupDao().getAllTraditionalMatches().size)
    }

    @Test
    fun `merge import skips duplicates keeps device preferences and inserts new records`() = runTest {
        seedAllTablesAndPrefs()
        val backupFile = (repository.createLocalBackup(password = null) as BackupResult.Success).data.internalPath

        // Keep existing player p1 with modified nickname + add local-only player p3 + change theme to LIGHT
        db.backupDao().insertPlayersReplace(
            listOf(
                PlayerEntity("p1", "Asha Local", "TIGER_CREST", "AMBER_GOLD", false, false, 100L, 999L),
                PlayerEntity("p3", "Meera Local", "PEACOCK", "TEAL", false, false, 300L, 300L)
            )
        )
        // Delete p2 and tournament t1 so Merge Import adds them back while keeping p1 & p3
        db.backupDao().clearTournamentStandings()
        db.backupDao().clearTournamentMatches()
        db.backupDao().clearTournamentRounds()
        db.backupDao().clearTournamentParticipants()
        db.backupDao().clearTournaments()
        prefs.setThemePreference(ThemePreference.LIGHT)

        val merged = repository.restoreBackupFromFile(backupFile, RestoreMode.MERGE_IMPORT)
        assertTrue("Merge failed: $merged", merged is BackupResult.Success)
        val summary = (merged as BackupResult.Success).data
        assertTrue(summary.skippedDuplicates > 0)
        assertEquals(1, summary.tournamentsRestored)

        val players = db.backupDao().getAllPlayers().associateBy { it.playerId }
        assertEquals("Asha Local", players["p1"]?.nickname) // existing record preserved!
        assertNotNull(players["p2"]) // kept/merged
        assertNotNull(players["p3"]) // local-only untouched!
        assertEquals(ThemePreference.LIGHT, prefs.userPreferences.first().themePreference) // global pref preserved!
    }

    @Test
    fun `security checks reject corrupted zip missing manifest path traversal unexpected entry and bombs`() {
        // Corrupted ZIP
        val garbage = reader.readOuterArchive(ByteArrayInputStream("not-a-zip".toByteArray()))
        assertTrue(garbage is BackupResult.Failure)

        // Missing manifest
        val noManifestZip = buildZip(mapOf("profiles.json" to """{"players":[]}"""))
        val noManifest = reader.readOuterArchive(ByteArrayInputStream(noManifestZip))
        assertTrue(noManifest is BackupResult.Failure)
        assertTrue((noManifest as BackupResult.Failure).error is BackupError.MissingManifest)

        // Path traversal
        val traversalZip = buildZip(mapOf("../evil.json" to "{}"))
        val traversal = reader.readOuterArchive(ByteArrayInputStream(traversalZip))
        assertTrue(traversal is BackupResult.Failure)
        assertTrue((traversal as BackupResult.Failure).error is BackupError.SecurityViolation)

        // Unexpected entry name
        val unexpectedZip = buildZip(mapOf("rogue.txt" to "hi"))
        val unexpected = reader.readOuterArchive(ByteArrayInputStream(unexpectedZip))
        assertTrue(unexpected is BackupResult.Failure)
        assertTrue((unexpected as BackupResult.Failure).error is BackupError.SecurityViolation)

        // Too many entries (> 32)
        val manyEntries = (1..35).associate { "entry_$it.json" to "{}" }
        val tooMany = reader.readOuterArchive(ByteArrayInputStream(buildZip(manyEntries)))
        assertTrue(tooMany is BackupResult.Failure)
        assertTrue((tooMany as BackupResult.Failure).error is BackupError.SecurityViolation)

        // Oversized archive bytes hint
        val oversized = reader.readOuterArchive(ByteArrayInputStream(ByteArray(1)), BackupConstants.MAX_ARCHIVE_BYTES + 1)
        assertTrue(oversized is BackupResult.Failure)
        assertTrue((oversized as BackupResult.Failure).error is BackupError.SecurityViolation)
    }

    @Test
    fun `validator rejects checksum mismatch invalid json future version duplicate ids missing fk and malformed game state`() = runTest {
        seedAllTablesAndPrefs()
        val snap = backupManager.captureConsistentSnapshot("1.0.0", 1_750_000_000_000L)
        val validBytes = ByteArrayOutputStream().also {
            writer.write(snap, it, BuildConfig.APPLICATION_ID, "1.0.0", 1, null)
        }.toByteArray()
        val outer = (reader.readOuterArchive(ByteArrayInputStream(validBytes)) as BackupResult.Success).data

        // Checksum mismatch
        val tamperedEntries = outer.dataEntries.toMutableMap().apply {
            this[BackupConstants.ENTRY_PROFILES] = """{"players":[]}""".toByteArray()
        }
        val badChecksum = validator.validateAndParse(outer.manifest, tamperedEntries)
        assertTrue(badChecksum is BackupResult.Failure)
        assertTrue((badChecksum as BackupResult.Failure).error is BackupError.ChecksumMismatch)

        // Future format version
        val futureManifest = outer.manifest.copy(backupFormatVersion = BackupConstants.BACKUP_FORMAT_VERSION + 5)
        val futureRes = validator.validateAndParse(futureManifest, outer.dataEntries)
        assertTrue(futureRes is BackupResult.Failure)
        assertTrue((futureRes as BackupResult.Failure).error is BackupError.UnsupportedFutureVersion)

        // Future game-state version
        val futureGameState = outer.manifest.copy(gameStateVersions = mapOf("PULI_MEKA" to 99))
        val futureGsRes = validator.validateAndParse(futureGameState, outer.dataEntries)
        assertTrue(futureGsRes is BackupResult.Failure)
        assertTrue((futureGsRes as BackupResult.Failure).error is BackupError.UnsupportedFutureVersion)

        // Invalid JSON (with updated checksum to reach parser)
        val badJsonEntries = outer.dataEntries.toMutableMap().apply {
            this[BackupConstants.ENTRY_PROFILES] = "{broken json".toByteArray()
        }
        val badJsonRes = validator.validateAndParse(rehashManifest(outer.manifest, badJsonEntries), badJsonEntries)
        assertTrue(badJsonRes is BackupResult.Failure)
        assertTrue((badJsonRes as BackupResult.Failure).error is BackupError.ValidationFailed)

        // Missing FK reference (userSettings references missing player)
        val orphanSettings = outer.dataEntries.toMutableMap().apply {
            this[BackupConstants.ENTRY_PROFILES] = """{"players":[]}""".toByteArray()
        }
        val orphanRes = validator.validateAndParse(rehashManifest(outer.manifest, orphanSettings), orphanSettings)
        assertTrue(orphanRes is BackupResult.Failure)
        assertTrue((orphanRes as BackupResult.Failure).error is BackupError.ValidationFailed)

        // Duplicate player ID
        val dupPlayersJson = """{"players":[
            {"playerId":"dup","nickname":"A","avatarId":"TIGER_CREST","createdAtEpochMs":1,"updatedAtEpochMs":1},
            {"playerId":"dup","nickname":"B","avatarId":"LOTUS","createdAtEpochMs":2,"updatedAtEpochMs":2}
        ]}"""
        val dupEntries = outer.dataEntries.toMutableMap().apply {
            this[BackupConstants.ENTRY_PROFILES] = dupPlayersJson.toByteArray()
            this[BackupConstants.ENTRY_SETTINGS] = """{"userSettings":[],"globalPreferences":null}""".toByteArray()
            this[BackupConstants.ENTRY_MATCH_HISTORY] = """{"matchHistory":[],"matchParticipants":[]}""".toByteArray()
            this[BackupConstants.ENTRY_STATISTICS] = """{"playerStatistics":[],"playerGameStatistics":[]}""".toByteArray()
            this[BackupConstants.ENTRY_ACHIEVEMENTS] = """{"achievements":[]}""".toByteArray()
            this[BackupConstants.ENTRY_CHALLENGES] = """{"instances":[],"rewards":[]}""".toByteArray()
        }
        val dupRes = validator.validateAndParse(rehashManifest(outer.manifest, dupEntries), dupEntries)
        assertTrue(dupRes is BackupResult.Failure)
        assertTrue((dupRes as BackupResult.Failure).error.message.contains("Duplicate", ignoreCase = true))

        // Malformed serialized game state JSON
        val badGameStateJson = outer.dataEntries[BackupConstants.ENTRY_GAME_PROGRESS]!!
            .toString(Charsets.UTF_8)
            .replace("""\"state\":1""", "not-json")
        val badGsEntries = outer.dataEntries.toMutableMap().apply {
            this[BackupConstants.ENTRY_GAME_PROGRESS] = badGameStateJson.toByteArray()
        }
        val badGsRes = validator.validateAndParse(rehashManifest(outer.manifest, badGsEntries), badGsEntries)
        assertTrue("Expected malformed game state failure, got: $badGsRes", badGsRes is BackupResult.Failure)
    }

    @Test
    fun `older schema v6 backup safely migrates missing competitive sections`() = runTest {
        seedAllTablesAndPrefs()
        val snap = backupManager.captureConsistentSnapshot("0.9.0", 1_700_000_000_000L)
        val validBytes = ByteArrayOutputStream().also {
            writer.write(snap, it, BuildConfig.APPLICATION_ID, "0.9.0", 1, null)
        }.toByteArray()
        val outer = (reader.readOuterArchive(ByteArrayInputStream(validBytes)) as BackupResult.Success).data

        val v6Entries = outer.dataEntries.toMutableMap().apply {
            remove(BackupConstants.ENTRY_TOURNAMENTS)
            remove(BackupConstants.ENTRY_CHALLENGES)
            remove(BackupConstants.ENTRY_COMPETITIVE)
            remove(BackupConstants.ENTRY_TUTORIALS)
        }
        val v6Manifest = rehashManifest(
            outer.manifest.copy(databaseSchemaVersion = 6),
            v6Entries
        )
        val result = validator.validateAndParse(v6Manifest, v6Entries)
        assertTrue("Migration failed: $result", result is BackupResult.Success)
        val validated = (result as BackupResult.Success).data
        assertEquals(BackupCompatibilityStatus.MIGRATION_REQUIRED, validated.compatibilityStatus)
        assertTrue(validated.warnings.isNotEmpty())
        assertEquals(0, validated.snapshot.tournaments.tournaments.size)
        assertEquals(0, validated.snapshot.challenges.instances.size)
    }

    private fun rehashManifest(base: BackupManifest, entries: Map<String, ByteArray>): BackupManifest =
        base.copy(fileChecksumsSha256 = entries.mapValues { (_, bytes) -> encryptionManager.computeSha256Hex(bytes) })

    private fun buildZip(entries: Map<String, String>): ByteArray =
        ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zip ->
                entries.forEach { (name, content) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(content.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
            }
            baos.toByteArray()
        }

    private suspend fun seedAllTablesAndPrefs() {
        val gameRepo = LocalGameRepository(db.gameDao(), GameRegistry(), testDispatcher)
        val playerRepo = OfflinePlayerRepository(
            database = db,
            playerDao = db.playerDao(),
            statisticsDao = db.playerStatisticsDao(),
            userSettingsDao = db.userSettingsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            preferencesDataSource = prefs,
            ioDispatcher = testDispatcher
        )
        val calc = com.example.domain.statistics.StatisticsCalculator()
        val achievementRepo = com.example.data.achievements.OfflineAchievementRepository(
            achievementDao = db.achievementDao(),
            matchHistoryDao = db.matchHistoryDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            statisticsCalculator = calc,
            achievementEngine = com.example.domain.achievements.AchievementEngine(),
            ioDispatcher = testDispatcher
        )
        val statsRepo = com.example.data.statistics.OfflineStatisticsRepository(
            database = db,
            matchHistoryDao = db.matchHistoryDao(),
            playerStatisticsDao = db.playerStatisticsDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerDao = db.playerDao(),
            puliMekaDao = db.puliMekaDao(),
            traditionalMatchDao = db.traditionalMatchDao(),
            calculator = calc,
            leaderboardCalculator = com.example.domain.statistics.LeaderboardCalculator(calc),
            tournamentDao = db.tournamentDao(),
            challengeDao = db.challengeDao(),
            achievementRepository = achievementRepo,
            achievementUnlockNotifier = com.example.domain.achievements.AchievementUnlockNotifier(),
            ioDispatcher = testDispatcher
        )
        val puliRepo = OfflinePuliMekaMatchRepository(
            puliMekaDao = db.puliMekaDao(),
            gameRepository = gameRepo,
            playerRepository = playerRepo,
            statisticsRepository = statsRepo,
            ioDispatcher = testDispatcher
        )
        gameRepo.ensureCatalogSeeded()
        puliRepo.ensureRulesetsSeeded()

        val dao = db.backupDao()
        dao.insertPlayersReplace(
            listOf(
                PlayerEntity("p1", "Asha", "TIGER_CREST", "AMBER_GOLD", false, false, 100L, 100L),
                PlayerEntity("p2", "Vikram", "LOTUS", "ROYAL_BLUE", false, false, 200L, 200L)
            )
        )
        dao.insertUserSettingsReplace(
            listOf(
                UserSettingsEntity("p1", "DARK", true, true, "en", true, true, true, 100L),
                UserSettingsEntity("p2", "SYSTEM", false, true, "en", true, true, true, 200L)
            )
        )
        dao.insertPuliMekaMatchesReplace(
            listOf(
                PuliMekaMatchEntity(
                    matchId = "pm1",
                    rulesetId = "puli_meka_standard_3v15",
                    serializedStateJson = """{"state":1}""",
                    tigerPlayerName = "Asha",
                    goatPlayerName = "Vikram",
                    isPracticeMode = false,
                    currentTurn = "TIGER",
                    currentPhase = "PLACEMENT",
                    captureCount = 1,
                    moveCount = 6,
                    matchStatus = "PAUSED",
                    winnerRole = null,
                    winnerReason = null,
                    startedAtEpochMs = 100L,
                    updatedAtEpochMs = 200L,
                    matchMode = "HUMAN_VS_HUMAN"
                )
            )
        )
        dao.insertPuliMekaMovesReplace(
            listOf(
                PuliMekaMoveEntity(1L, "pm1", 1, 1, "GOAT", "GOAT", "PLACE", null, "n1", null, 105L)
            )
        )

        val tradGames = GameId.entries.filter { it != GameId.PULI_MEKA }
        dao.insertTraditionalMatchesReplace(
            tradGames.mapIndexed { idx, gid ->
                TraditionalMatchEntity(
                    matchId = "tm_${gid.name}",
                    gameId = gid.name,
                    rulesetId = "${gid.stableKey}_std",
                    rulesetVersion = "1.0.0",
                    playerCount = 2,
                    serializedPlayersJson = """[{"seat":0,"name":"Asha"},{"seat":1,"name":"Vikram"}]""",
                    serializedRulesetJson = """{"ruleset":"std"}""",
                    serializedStateJson = """{"state":1,"game":"${gid.name}"}""",
                    isPracticeMode = false,
                    matchMode = if (gid == GameId.SNAKES_AND_LADDERS) "HUMAN_VS_HUMAN" else "HUMAN_VS_AI",
                    aiDifficulty = if (gid == GameId.SNAKES_AND_LADDERS) null else "MEDIUM",
                    currentPlayerIndex = 0,
                    currentPlayerName = "Asha",
                    currentPhase = "PLAYING",
                    lastRollSummary = null,
                    moveCount = idx + 1,
                    captureCount = 0,
                    matchStatus = if (idx % 2 == 0) "IN_PROGRESS" else "COMPLETED",
                    winnerSeatIndex = if (idx % 2 == 1) 0 else null,
                    winnerName = if (idx % 2 == 1) "Asha" else null,
                    winnerReason = null,
                    startedAtEpochMs = 100L + idx,
                    updatedAtEpochMs = 200L + idx,
                    completedAtEpochMs = if (idx % 2 == 1) 300L + idx else null
                )
            }
        )
        dao.insertTraditionalMovesReplace(
            tradGames.mapIndexed { idx, gid ->
                TraditionalMoveEntity(
                    id = (idx + 1).toLong(),
                    matchId = "tm_${gid.name}",
                    moveNumber = 1,
                    turnNumber = 1,
                    seatIndex = 0,
                    playerName = "Asha",
                    actionType = "MOVE",
                    actionSummary = "Opening move",
                    rollSummary = null,
                    serializedMoveJson = """{"m":1}""",
                    timestampEpochMs = 110L + idx
                )
            }
        )

        dao.insertMatchHistoryReplace(
            listOf(
                MatchHistoryEntity("mh1", "PULI_MEKA", "p1", 100L, 400L, 300L, 2, "WIN", "p1", 12, "1.0.0", "HUMAN_VS_AI", "MEDIUM")
            )
        )
        dao.insertMatchParticipantsReplace(
            listOf(
                MatchParticipantEntity("mh1", 0, "p1", "Asha", "PULI_MEKA", false, "WIN", "HUMAN_VS_AI", "MEDIUM", "PULI_MEKA", 12, 2, 300L, "puli_meka_standard_3v15", "1.0.0", 100L, 400L),
                MatchParticipantEntity("mh1", 1, null, "AI", "PULI_MEKA", true, "LOSS", "HUMAN_VS_AI", "MEDIUM", "PULI_MEKA", 12, 0, 300L, "puli_meka_standard_3v15", "1.0.0", 100L, 400L)
            )
        )
        dao.insertPlayerStatisticsReplace(
            listOf(PlayerStatisticsEntity("p1", 1, 1, 0, 0, 100f, "PULI_MEKA", 1, 1, 400L))
        )
        dao.insertPlayerGameStatisticsReplace(
            listOf(PlayerGameStatisticsEntity("p1", "PULI_MEKA", 1, 1, 0, 0, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 0, 0, 2, 12, 300L, 1, 1, 400L))
        )
        dao.insertAchievementsReplace(
            listOf(AchievementEntity("a1", "p1", "PULI_MEKA", "FIRST_WIN", "First Win", "Win once", "GENERAL", "trophy", 1, 1, true, 400L))
        )
        dao.insertTournamentsReplace(
            listOf(TournamentEntity("t1", "Family Cup", "PULI_MEKA", "SINGLE_ELIMINATION", "IN_PROGRESS", "puli_meka_standard_3v15", null, 2, 3, 1, 0, 1, true, 1, null, null, 100L, null, 100L, 100L, null))
        )
        dao.insertTournamentParticipantsReplace(
            listOf(
                TournamentParticipantEntity("t1", "tp1", "Asha", "LOCAL_PROFILE", "p1", "TIGER_CREST", "AMBER_GOLD", null, 1, false, 0),
                TournamentParticipantEntity("t1", "tp2", "Vikram", "LOCAL_PROFILE", "p2", "LOTUS", "ROYAL_BLUE", null, 2, false, 0)
            )
        )
        dao.insertTournamentRoundsReplace(
            listOf(TournamentRoundEntity("t1", "WINNERS", 1, "Final", false))
        )
        dao.insertTournamentMatchesReplace(
            listOf(TournamentMatchEntity("t1_W1_M0", "t1", "W1_M0", "WINNERS", 1, 0, "tp1", "tp2", "READY", false, null, null, false, false, null, null, null, null, null, 0, 0L, null, null))
        )
        dao.insertTournamentStandingsReplace(
            listOf(
                TournamentStandingEntity("t1", "tp1", 1, 0, 0, 0, 0, 0, 0f, 0),
                TournamentStandingEntity("t1", "tp2", 2, 0, 0, 0, 0, 0, 0f, 0)
            )
        )
        dao.insertChallengeInstancesReplace(
            listOf(ChallengeInstanceEntity("c1", "d1", "p1", "DAILY", "DAY_2025-03-15", null, "Daily Win", "Win 1", "WIN_MATCHES", "EASY", null, null, 1, 1, 50, "COMPLETED", "PROFILE_BADGE", "b1", "Badge", true, 100L, 900L, 400L, 100L))
        )
        dao.insertChallengeRewardsReplace(
            listOf(ChallengeRewardEntity("cr1", "p1", "c1", "PROFILE_BADGE", "b1", "Badge", 50, 410L))
        )
        dao.insertSeriesReplace(
            listOf(SeriesEntity("s1", "Bo3", "ALQUERQUE", "alquerque_std", 3, "HUMAN_VS_HUMAN", null, "p1", "Asha", "p2", "Vikram", false, 1, 0, 0, "IN_PROGRESS", null, null, 100L, 200L, null))
        )
        dao.insertSeriesMatchesReplace(
            listOf(SeriesMatchEntity("sm1", "s1", 1, "tm_ALQUERQUE", "A", false, 15, 200L))
        )
        dao.insertCompetitiveMatchLinksReplace(
            listOf(CompetitiveMatchLinkEntity("tm_ALQUERQUE", "ALQUERQUE", "SERIES", null, null, null, null, "s1", null, true, 100L))
        )

        prefs.setActivePlayerId("p1")
        prefs.setThemePreference(ThemePreference.DARK)
        prefs.setTutorialProgressRaw("PULI_MEKA", "COMPLETED")
        prefs.saveQuickMatchPreferences(QuickMatchPreferences(GameId.NAVAKANKARI, MatchMode.HUMAN_VS_AI, AIDifficulty.HARD))
    }
}
