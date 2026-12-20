package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entity.CompetitiveMatchLinkEntity
import com.example.core.database.entity.SeriesEntity
import com.example.core.database.entity.SeriesMatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CompetitiveDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSeries(series: SeriesEntity)

    @Update
    suspend fun updateSeries(series: SeriesEntity)

    @Query("DELETE FROM series WHERE series_id = :seriesId")
    suspend fun deleteSeries(seriesId: String)

    @Query("SELECT * FROM series ORDER BY updated_at_epoch_ms DESC")
    fun observeAllSeries(): Flow<List<SeriesEntity>>

    @Query("SELECT * FROM series WHERE series_id = :seriesId")
    fun observeSeriesById(seriesId: String): Flow<SeriesEntity?>

    @Query("SELECT * FROM series WHERE series_id = :seriesId")
    suspend fun getSeriesById(seriesId: String): SeriesEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeriesMatchIgnore(match: SeriesMatchEntity): Long

    @Query("SELECT * FROM series_matches WHERE series_id = :seriesId ORDER BY game_number ASC")
    fun observeMatchesForSeries(seriesId: String): Flow<List<SeriesMatchEntity>>

    @Query("SELECT * FROM series_matches WHERE series_id = :seriesId ORDER BY game_number ASC")
    suspend fun getMatchesForSeries(seriesId: String): List<SeriesMatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatchLink(link: CompetitiveMatchLinkEntity)

    @Query("SELECT * FROM competitive_match_links WHERE game_match_id = :gameMatchId")
    suspend fun getMatchLink(gameMatchId: String): CompetitiveMatchLinkEntity?

    @Query("SELECT * FROM competitive_match_links WHERE game_match_id = :gameMatchId")
    fun observeMatchLink(gameMatchId: String): Flow<CompetitiveMatchLinkEntity?>

    @Query("UPDATE competitive_match_links SET result_processed = 1 WHERE game_match_id = :gameMatchId")
    suspend fun markMatchLinkProcessed(gameMatchId: String)
}
