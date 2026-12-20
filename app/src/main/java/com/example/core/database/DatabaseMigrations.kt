package com.example.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    /**
     * Migration from schema v1 to v2:
     * Adds `is_featured` flag and index on `games` so featured catalog curation
     * persists cleanly without destructive migration.
     */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE games ADD COLUMN is_featured INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_games_is_featured ON games(is_featured)"
            )
            db.execSQL(
                "UPDATE games SET is_featured = 1 WHERE game_id = 'PULI_MEKA'"
            )
        }
    }

    /**
     * Migration from schema v2 to v3:
     * Adds `puli_meka_rulesets`, `puli_meka_matches`, and `puli_meka_moves` tables
     * with foreign keys and indexes for Bundle 2 save/resume, replay, and statistics.
     */
    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `puli_meka_rulesets` (
                    `ruleset_id` TEXT NOT NULL,
                    `version` TEXT NOT NULL,
                    `display_name` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `topology_id` TEXT NOT NULL,
                    `total_goats` INTEGER NOT NULL,
                    `capture_threshold` INTEGER NOT NULL,
                    `serialized_ruleset_json` TEXT NOT NULL,
                    PRIMARY KEY(`ruleset_id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `puli_meka_matches` (
                    `match_id` TEXT NOT NULL,
                    `ruleset_id` TEXT NOT NULL,
                    `serialized_state_json` TEXT NOT NULL,
                    `tiger_player_name` TEXT NOT NULL,
                    `goat_player_name` TEXT NOT NULL,
                    `is_practice_mode` INTEGER NOT NULL,
                    `current_turn` TEXT NOT NULL,
                    `current_phase` TEXT NOT NULL,
                    `capture_count` INTEGER NOT NULL,
                    `move_count` INTEGER NOT NULL,
                    `match_status` TEXT NOT NULL,
                    `winner_role` TEXT,
                    `winner_reason` TEXT,
                    `started_at_epoch_ms` INTEGER NOT NULL,
                    `updated_at_epoch_ms` INTEGER NOT NULL,
                    PRIMARY KEY(`match_id`),
                    FOREIGN KEY(`ruleset_id`) REFERENCES `puli_meka_rulesets`(`ruleset_id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_puli_meka_matches_ruleset_id` ON `puli_meka_matches` (`ruleset_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_puli_meka_matches_match_status` ON `puli_meka_matches` (`match_status`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_puli_meka_matches_updated_at_epoch_ms` ON `puli_meka_matches` (`updated_at_epoch_ms`)"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `puli_meka_moves` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `match_id` TEXT NOT NULL,
                    `move_number` INTEGER NOT NULL,
                    `turn_number` INTEGER NOT NULL,
                    `player` TEXT NOT NULL,
                    `piece_type` TEXT NOT NULL,
                    `move_type` TEXT NOT NULL,
                    `from_node_id` TEXT,
                    `to_node_id` TEXT NOT NULL,
                    `captured_node_id` TEXT,
                    `timestamp_epoch_ms` INTEGER NOT NULL,
                    FOREIGN KEY(`match_id`) REFERENCES `puli_meka_matches`(`match_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_puli_meka_moves_match_id` ON `puli_meka_moves` (`match_id`)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_puli_meka_moves_match_id_move_number` ON `puli_meka_moves` (`match_id`, `move_number`)"
            )
            db.execSQL(
                "UPDATE games SET availability_status = 'PLAYABLE', version = '1.0.0', ai_support_status = 'NOT_APPLICABLE' WHERE game_id = 'PULI_MEKA'"
            )
        }
    }

    /**
     * Migration from schema v3 to v4:
     * Adds match_mode, human_role, and ai_difficulty columns to `puli_meka_matches`,
     * match_mode and ai_difficulty columns to `match_history`, and updates Puli Meka
     * AI support metadata cleanly without data loss.
     */
    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE puli_meka_matches ADD COLUMN match_mode TEXT NOT NULL DEFAULT 'HUMAN_VS_HUMAN'"
            )
            db.execSQL(
                "ALTER TABLE puli_meka_matches ADD COLUMN human_role TEXT"
            )
            db.execSQL(
                "ALTER TABLE puli_meka_matches ADD COLUMN ai_difficulty TEXT"
            )
            db.execSQL(
                "ALTER TABLE match_history ADD COLUMN match_mode TEXT NOT NULL DEFAULT 'HUMAN_VS_HUMAN'"
            )
            db.execSQL(
                "ALTER TABLE match_history ADD COLUMN ai_difficulty TEXT"
            )
            db.execSQL(
                "UPDATE games SET ai_support_status = 'AVAILABLE_OFFLINE', player_count_label = '1-2 Players' WHERE game_id = 'PULI_MEKA'"
            )
        }
    }

    /**
     * Migration from schema v4 to v5:
     * Adds `traditional_matches` and `traditional_moves` tables for Bundle 4 games (2-8)
     * and marks them PLAYABLE with accurate offline local pass-and-play metadata while
     * preserving all existing Puli Meka matches, moves, rulesets, and statistics.
     */
    val MIGRATION_4_5: Migration = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `traditional_matches` (
                    `match_id` TEXT NOT NULL,
                    `game_id` TEXT NOT NULL,
                    `ruleset_id` TEXT NOT NULL,
                    `ruleset_version` TEXT NOT NULL,
                    `player_count` INTEGER NOT NULL,
                    `serialized_players_json` TEXT NOT NULL,
                    `serialized_ruleset_json` TEXT NOT NULL,
                    `serialized_state_json` TEXT NOT NULL,
                    `is_practice_mode` INTEGER NOT NULL,
                    `match_mode` TEXT NOT NULL DEFAULT 'HUMAN_VS_HUMAN',
                    `current_player_index` INTEGER NOT NULL,
                    `current_player_name` TEXT NOT NULL,
                    `current_phase` TEXT NOT NULL,
                    `last_roll_summary` TEXT,
                    `move_count` INTEGER NOT NULL,
                    `capture_count` INTEGER NOT NULL,
                    `match_status` TEXT NOT NULL,
                    `winner_seat_index` INTEGER,
                    `winner_name` TEXT,
                    `winner_reason` TEXT,
                    `started_at_epoch_ms` INTEGER NOT NULL,
                    `updated_at_epoch_ms` INTEGER NOT NULL,
                    `completed_at_epoch_ms` INTEGER,
                    PRIMARY KEY(`match_id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_traditional_matches_game_id` ON `traditional_matches` (`game_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_traditional_matches_match_status` ON `traditional_matches` (`match_status`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_traditional_matches_updated_at_epoch_ms` ON `traditional_matches` (`updated_at_epoch_ms`)"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `traditional_moves` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `match_id` TEXT NOT NULL,
                    `move_number` INTEGER NOT NULL,
                    `turn_number` INTEGER NOT NULL,
                    `seat_index` INTEGER NOT NULL,
                    `player_name` TEXT NOT NULL,
                    `action_type` TEXT NOT NULL,
                    `action_summary` TEXT NOT NULL,
                    `roll_summary` TEXT,
                    `serialized_move_json` TEXT NOT NULL,
                    `timestamp_epoch_ms` INTEGER NOT NULL,
                    FOREIGN KEY(`match_id`) REFERENCES `traditional_matches`(`match_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_traditional_moves_match_id` ON `traditional_moves` (`match_id`)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_traditional_moves_match_id_move_number` ON `traditional_moves` (`match_id`, `move_number`)"
            )
            db.execSQL(
                """
                UPDATE games
                SET availability_status = 'PLAYABLE',
                    version = '1.0.0',
                    ai_support_status = 'NOT_APPLICABLE'
                WHERE game_id IN (
                    'CHOWKA_BARA',
                    'ASHTA_CHAMMA',
                    'NAVAKANKARI',
                    'PACHISI',
                    'SNAKES_AND_LADDERS',
                    'PAGADE',
                    'ALQUERQUE'
                )
                """.trimIndent()
            )
        }
    }

    /**
     * Migration from schema v5 to v6:
     * Adds multi-profile fields, expanded gameplay/animation settings, achievement progress columns,
     * `traditional_matches.ai_difficulty`, `match_participants`, and `player_game_statistics`,
     * and updates AI support statuses across Games 2-8 without losing existing data.
     */
    val MIGRATION_5_6: Migration = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE players ADD COLUMN preferred_color_token TEXT NOT NULL DEFAULT 'AMBER_GOLD'"
            )
            db.execSQL(
                "ALTER TABLE players ADD COLUMN is_guest INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "ALTER TABLE players ADD COLUMN is_deleted INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "ALTER TABLE user_settings ADD COLUMN animations_enabled INTEGER NOT NULL DEFAULT 1"
            )
            db.execSQL(
                "ALTER TABLE user_settings ADD COLUMN confirm_exit_enabled INTEGER NOT NULL DEFAULT 1"
            )
            db.execSQL(
                "ALTER TABLE user_settings ADD COLUMN confirm_restart_enabled INTEGER NOT NULL DEFAULT 1"
            )
            db.execSQL(
                "ALTER TABLE traditional_matches ADD COLUMN ai_difficulty TEXT"
            )
            db.execSQL(
                "ALTER TABLE achievements ADD COLUMN category TEXT NOT NULL DEFAULT 'GENERAL'"
            )
            db.execSQL(
                "ALTER TABLE achievements ADD COLUMN icon_key TEXT NOT NULL DEFAULT 'trophy'"
            )
            db.execSQL(
                "ALTER TABLE achievements ADD COLUMN target_progress INTEGER NOT NULL DEFAULT 1"
            )
            db.execSQL(
                "ALTER TABLE achievements ADD COLUMN current_progress INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `match_participants` (
                    `match_id` TEXT NOT NULL,
                    `seat_index` INTEGER NOT NULL,
                    `player_id` TEXT,
                    `display_name` TEXT NOT NULL,
                    `game_id` TEXT NOT NULL,
                    `is_ai` INTEGER NOT NULL,
                    `outcome` TEXT NOT NULL,
                    `match_mode` TEXT NOT NULL,
                    `ai_difficulty` TEXT,
                    `source_type` TEXT NOT NULL,
                    `move_count` INTEGER NOT NULL,
                    `capture_count` INTEGER NOT NULL,
                    `duration_ms` INTEGER NOT NULL,
                    `ruleset_id` TEXT NOT NULL,
                    `ruleset_version` TEXT NOT NULL,
                    `started_at_epoch_ms` INTEGER NOT NULL,
                    `completed_at_epoch_ms` INTEGER NOT NULL,
                    PRIMARY KEY(`match_id`, `seat_index`),
                    FOREIGN KEY(`player_id`) REFERENCES `players`(`player_id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`game_id`) REFERENCES `games`(`game_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_match_participants_player_id` ON `match_participants` (`player_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_match_participants_game_id` ON `match_participants` (`game_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_match_participants_match_id` ON `match_participants` (`match_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_match_participants_completed_at_epoch_ms` ON `match_participants` (`completed_at_epoch_ms`)"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `player_game_statistics` (
                    `player_id` TEXT NOT NULL,
                    `game_id` TEXT NOT NULL,
                    `total_matches` INTEGER NOT NULL,
                    `wins` INTEGER NOT NULL,
                    `losses` INTEGER NOT NULL,
                    `draws` INTEGER NOT NULL,
                    `hvh_matches` INTEGER NOT NULL,
                    `hvh_wins` INTEGER NOT NULL,
                    `hvai_matches` INTEGER NOT NULL,
                    `hvai_wins` INTEGER NOT NULL,
                    `easy_matches` INTEGER NOT NULL,
                    `easy_wins` INTEGER NOT NULL,
                    `medium_matches` INTEGER NOT NULL,
                    `medium_wins` INTEGER NOT NULL,
                    `hard_matches` INTEGER NOT NULL,
                    `hard_wins` INTEGER NOT NULL,
                    `expert_matches` INTEGER NOT NULL,
                    `expert_wins` INTEGER NOT NULL,
                    `total_captures` INTEGER NOT NULL,
                    `total_moves` INTEGER NOT NULL,
                    `total_duration_ms` INTEGER NOT NULL,
                    `best_win_streak` INTEGER NOT NULL,
                    `current_win_streak` INTEGER NOT NULL,
                    `updated_at_epoch_ms` INTEGER NOT NULL,
                    PRIMARY KEY(`player_id`, `game_id`),
                    FOREIGN KEY(`player_id`) REFERENCES `players`(`player_id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`game_id`) REFERENCES `games`(`game_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_player_game_statistics_player_id` ON `player_game_statistics` (`player_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_player_game_statistics_game_id` ON `player_game_statistics` (`game_id`)"
            )
            db.execSQL(
                """
                UPDATE games
                SET ai_support_status = 'AVAILABLE_OFFLINE'
                WHERE game_id IN (
                    'CHOWKA_BARA',
                    'ASHTA_CHAMMA',
                    'NAVAKANKARI',
                    'PACHISI',
                    'PAGADE',
                    'ALQUERQUE'
                )
                """.trimIndent()
            )
            db.execSQL(
                "UPDATE games SET ai_support_status = 'AUTOMATED_OPPONENT' WHERE game_id = 'SNAKES_AND_LADDERS'"
            )
        }
    }

    /**
     * Migration from schema v6 to v7:
     * Adds offline tournament, challenge, reward, best-of series, and competitive match link tables
     * with foreign keys, unique constraints, and indexes while preserving all v6 data untouched.
     */
    val MIGRATION_6_7: Migration = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tournaments` (
                    `tournament_id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `game_id` TEXT NOT NULL,
                    `format` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `ruleset_id` TEXT NOT NULL,
                    `ai_difficulty` TEXT,
                    `participant_count` INTEGER NOT NULL,
                    `win_points` INTEGER NOT NULL,
                    `draw_points` INTEGER NOT NULL,
                    `loss_points` INTEGER NOT NULL,
                    `league_legs` INTEGER NOT NULL,
                    `grand_final_reset_enabled` INTEGER NOT NULL,
                    `current_round` INTEGER NOT NULL,
                    `champion_participant_id` TEXT,
                    `runner_up_participant_id` TEXT,
                    `scheduled_start_epoch_ms` INTEGER NOT NULL,
                    `duration_label` TEXT,
                    `created_at_epoch_ms` INTEGER NOT NULL,
                    `updated_at_epoch_ms` INTEGER NOT NULL,
                    `completed_at_epoch_ms` INTEGER,
                    PRIMARY KEY(`tournament_id`),
                    FOREIGN KEY(`game_id`) REFERENCES `games`(`game_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournaments_game_id` ON `tournaments` (`game_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournaments_status` ON `tournaments` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournaments_created_at_epoch_ms` ON `tournaments` (`created_at_epoch_ms`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tournament_participants` (
                    `tournament_id` TEXT NOT NULL,
                    `participant_id` TEXT NOT NULL,
                    `display_name` TEXT NOT NULL,
                    `participant_type` TEXT NOT NULL,
                    `player_id` TEXT,
                    `avatar_id` TEXT NOT NULL,
                    `color_token` TEXT NOT NULL,
                    `ai_difficulty` TEXT,
                    `seed_number` INTEGER NOT NULL,
                    `is_eliminated` INTEGER NOT NULL,
                    `losses_count` INTEGER NOT NULL,
                    PRIMARY KEY(`tournament_id`, `participant_id`),
                    FOREIGN KEY(`tournament_id`) REFERENCES `tournaments`(`tournament_id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`player_id`) REFERENCES `players`(`player_id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournament_participants_tournament_id` ON `tournament_participants` (`tournament_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournament_participants_player_id` ON `tournament_participants` (`player_id`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tournament_participants_tournament_id_seed_number` ON `tournament_participants` (`tournament_id`, `seed_number`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tournament_rounds` (
                    `tournament_id` TEXT NOT NULL,
                    `bracket_type` TEXT NOT NULL,
                    `round_number` INTEGER NOT NULL,
                    `name` TEXT NOT NULL,
                    `is_completed` INTEGER NOT NULL,
                    PRIMARY KEY(`tournament_id`, `bracket_type`, `round_number`),
                    FOREIGN KEY(`tournament_id`) REFERENCES `tournaments`(`tournament_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournament_rounds_tournament_id` ON `tournament_rounds` (`tournament_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tournament_matches` (
                    `tournament_match_id` TEXT NOT NULL,
                    `tournament_id` TEXT NOT NULL,
                    `match_key` TEXT NOT NULL,
                    `bracket_type` TEXT NOT NULL,
                    `round_number` INTEGER NOT NULL,
                    `match_order` INTEGER NOT NULL,
                    `participant_a_id` TEXT,
                    `participant_b_id` TEXT,
                    `status` TEXT NOT NULL,
                    `is_bye` INTEGER NOT NULL,
                    `winner_participant_id` TEXT,
                    `loser_participant_id` TEXT,
                    `is_draw` INTEGER NOT NULL,
                    `result_applied` INTEGER NOT NULL,
                    `linked_game_match_id` TEXT,
                    `next_winner_match_key` TEXT,
                    `next_winner_slot` TEXT,
                    `next_loser_match_key` TEXT,
                    `next_loser_slot` TEXT,
                    `move_count` INTEGER NOT NULL,
                    `duration_ms` INTEGER NOT NULL,
                    `summary_note` TEXT,
                    `completed_at_epoch_ms` INTEGER,
                    PRIMARY KEY(`tournament_match_id`),
                    FOREIGN KEY(`tournament_id`) REFERENCES `tournaments`(`tournament_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournament_matches_tournament_id` ON `tournament_matches` (`tournament_id`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tournament_matches_tournament_id_match_key` ON `tournament_matches` (`tournament_id`, `match_key`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournament_matches_linked_game_match_id` ON `tournament_matches` (`linked_game_match_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournament_matches_status` ON `tournament_matches` (`status`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tournament_standings` (
                    `tournament_id` TEXT NOT NULL,
                    `participant_id` TEXT NOT NULL,
                    `rank` INTEGER NOT NULL,
                    `matches_played` INTEGER NOT NULL,
                    `wins` INTEGER NOT NULL,
                    `draws` INTEGER NOT NULL,
                    `losses` INTEGER NOT NULL,
                    `points` INTEGER NOT NULL,
                    `win_percentage` REAL NOT NULL,
                    `tie_breaker_score` INTEGER NOT NULL,
                    PRIMARY KEY(`tournament_id`, `participant_id`),
                    FOREIGN KEY(`tournament_id`) REFERENCES `tournaments`(`tournament_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tournament_standings_tournament_id` ON `tournament_standings` (`tournament_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `challenge_instances` (
                    `challenge_id` TEXT NOT NULL,
                    `definition_id` TEXT NOT NULL,
                    `player_id` TEXT NOT NULL,
                    `period` TEXT NOT NULL,
                    `period_key` TEXT NOT NULL,
                    `game_id` TEXT,
                    `title` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `objective_type` TEXT NOT NULL,
                    `difficulty` TEXT NOT NULL,
                    `ai_difficulty` TEXT,
                    `played_role_tag` TEXT,
                    `target_count` INTEGER NOT NULL,
                    `current_progress` INTEGER NOT NULL,
                    `points_value` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `reward_type` TEXT NOT NULL,
                    `reward_key` TEXT NOT NULL,
                    `reward_label` TEXT NOT NULL,
                    `reward_claimed` INTEGER NOT NULL,
                    `starts_at_epoch_ms` INTEGER NOT NULL,
                    `expires_at_epoch_ms` INTEGER NOT NULL,
                    `completed_at_epoch_ms` INTEGER,
                    `created_at_epoch_ms` INTEGER NOT NULL,
                    PRIMARY KEY(`challenge_id`),
                    FOREIGN KEY(`player_id`) REFERENCES `players`(`player_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_challenge_instances_player_id` ON `challenge_instances` (`player_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_challenge_instances_period_key` ON `challenge_instances` (`period_key`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_challenge_instances_player_id_period_key_definition_id` ON `challenge_instances` (`player_id`, `period_key`, `definition_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `challenge_rewards` (
                    `reward_id` TEXT NOT NULL,
                    `player_id` TEXT NOT NULL,
                    `challenge_id` TEXT NOT NULL,
                    `reward_type` TEXT NOT NULL,
                    `reward_key` TEXT NOT NULL,
                    `reward_label` TEXT NOT NULL,
                    `points_awarded` INTEGER NOT NULL,
                    `claimed_at_epoch_ms` INTEGER NOT NULL,
                    PRIMARY KEY(`reward_id`),
                    FOREIGN KEY(`player_id`) REFERENCES `players`(`player_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_challenge_rewards_player_id` ON `challenge_rewards` (`player_id`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_challenge_rewards_player_id_challenge_id` ON `challenge_rewards` (`player_id`, `challenge_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_challenge_rewards_player_id_reward_type_reward_key` ON `challenge_rewards` (`player_id`, `reward_type`, `reward_key`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `series` (
                    `series_id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `game_id` TEXT NOT NULL,
                    `ruleset_id` TEXT NOT NULL,
                    `best_of` INTEGER NOT NULL,
                    `match_mode` TEXT NOT NULL,
                    `ai_difficulty` TEXT,
                    `player_a_id` TEXT,
                    `player_a_name` TEXT NOT NULL,
                    `player_b_id` TEXT,
                    `player_b_name` TEXT NOT NULL,
                    `player_b_is_ai` INTEGER NOT NULL,
                    `player_a_wins` INTEGER NOT NULL,
                    `player_b_wins` INTEGER NOT NULL,
                    `draws` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `winner_slot` TEXT,
                    `winner_name` TEXT,
                    `created_at_epoch_ms` INTEGER NOT NULL,
                    `updated_at_epoch_ms` INTEGER NOT NULL,
                    `completed_at_epoch_ms` INTEGER,
                    PRIMARY KEY(`series_id`),
                    FOREIGN KEY(`game_id`) REFERENCES `games`(`game_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_game_id` ON `series` (`game_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_status` ON `series` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_updated_at_epoch_ms` ON `series` (`updated_at_epoch_ms`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `series_matches` (
                    `series_match_id` TEXT NOT NULL,
                    `series_id` TEXT NOT NULL,
                    `game_number` INTEGER NOT NULL,
                    `linked_game_match_id` TEXT NOT NULL,
                    `winner_slot` TEXT,
                    `is_draw` INTEGER NOT NULL,
                    `move_count` INTEGER NOT NULL,
                    `completed_at_epoch_ms` INTEGER NOT NULL,
                    PRIMARY KEY(`series_match_id`),
                    FOREIGN KEY(`series_id`) REFERENCES `series`(`series_id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_series_matches_series_id` ON `series_matches` (`series_id`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_series_matches_series_id_linked_game_match_id` ON `series_matches` (`series_id`, `linked_game_match_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `competitive_match_links` (
                    `game_match_id` TEXT NOT NULL,
                    `game_id` TEXT NOT NULL,
                    `link_type` TEXT NOT NULL,
                    `tournament_id` TEXT,
                    `tournament_match_id` TEXT,
                    `participant_a_slot_name` TEXT,
                    `participant_b_slot_name` TEXT,
                    `series_id` TEXT,
                    `challenge_id` TEXT,
                    `result_processed` INTEGER NOT NULL,
                    `created_at_epoch_ms` INTEGER NOT NULL,
                    PRIMARY KEY(`game_match_id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_competitive_match_links_tournament_match_id` ON `competitive_match_links` (`tournament_match_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_competitive_match_links_series_id` ON `competitive_match_links` (`series_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_competitive_match_links_challenge_id` ON `competitive_match_links` (`challenge_id`)")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7
    )
}
