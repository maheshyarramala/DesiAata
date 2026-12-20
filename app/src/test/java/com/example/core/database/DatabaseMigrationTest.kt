package com.example.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        DesiAataDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun `migrate 1 to 2 preserves data and marks Puli Meka featured`() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                """
                INSERT INTO games (
                    game_id, display_name, traditional_origin, short_description, detailed_description,
                    min_players, max_players, player_count_label, category, artwork_id, ruleset_id,
                    availability_status, offline_supported, ai_support_status, version, implementation_order
                ) VALUES (
                    'PULI_MEKA', 'Puli Meka', 'South India', 'Hunt', 'Details',
                    2, 2, '2 Players', 'STRATEGY_HUNT', 'art_puli_meka', 'puli_meka_standard_3v15',
                    'NEXT_IN_DEVELOPMENT', 1, 'PLANNED_BASIC_AND_ADVANCED', '0.1.0-foundation', 1
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO games (
                    game_id, display_name, traditional_origin, short_description, detailed_description,
                    min_players, max_players, player_count_label, category, artwork_id, ruleset_id,
                    availability_status, offline_supported, ai_support_status, version, implementation_order
                ) VALUES (
                    'PACHISI', 'Pachisi', 'India', 'Cross race', 'Details',
                    2, 4, '2 or 4 Players', 'CLASSIC_BOARD', 'art_pachisi', 'pachisi_royal_cross',
                    'PLANNED', 1, 'PLANNED_BASIC', '0.1.0-foundation', 5
                )
                """.trimIndent()
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            TEST_DB,
            2,
            true,
            DatabaseMigrations.MIGRATION_1_2
        )

        migratedDb.query("SELECT game_id, is_featured FROM games ORDER BY implementation_order ASC").use { cursor ->
            assertEquals(2, cursor.count)
            cursor.moveToFirst()
            assertEquals("PULI_MEKA", cursor.getString(0))
            assertEquals(1, cursor.getInt(1))
            cursor.moveToNext()
            assertEquals("PACHISI", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
        }
        migratedDb.close()
    }

    companion object {
        private const val TEST_DB = "desiaata-migration-test.db"
    }
}
