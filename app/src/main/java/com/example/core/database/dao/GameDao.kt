package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entity.GameEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGames(games: List<GameEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGameStrict(game: GameEntity)

    @Update
    suspend fun updateGame(game: GameEntity)

    @Delete
    suspend fun deleteGame(game: GameEntity)

    @Query("SELECT * FROM games ORDER BY implementation_order ASC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games ORDER BY implementation_order ASC")
    suspend fun getAllGames(): List<GameEntity>

    @Query("SELECT * FROM games WHERE game_id = :gameId")
    fun observeGame(gameId: String): Flow<GameEntity?>

    @Query("SELECT * FROM games WHERE game_id = :gameId")
    suspend fun getGameById(gameId: String): GameEntity?

    @Query("SELECT * FROM games WHERE is_featured = 1 ORDER BY implementation_order ASC LIMIT 1")
    fun observeFeaturedGame(): Flow<GameEntity?>
}
