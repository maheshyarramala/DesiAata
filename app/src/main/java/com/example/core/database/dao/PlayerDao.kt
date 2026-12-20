package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.database.entity.PlayerEntity
import com.example.core.database.entity.PlayerWithRelations
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayer(player: PlayerEntity)

    @Update
    suspend fun updatePlayer(player: PlayerEntity)

    @Delete
    suspend fun deletePlayer(player: PlayerEntity)

    @Query("SELECT * FROM players WHERE player_id = :playerId")
    fun observePlayer(playerId: String): Flow<PlayerEntity?>

    @Query("SELECT * FROM players WHERE player_id = :playerId")
    suspend fun getPlayerById(playerId: String): PlayerEntity?

    @Query("SELECT * FROM players ORDER BY created_at_epoch_ms ASC")
    fun observeAllPlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE is_deleted = 0 ORDER BY is_guest ASC, created_at_epoch_ms ASC")
    fun observeActivePlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE is_deleted = 0 ORDER BY is_guest ASC, created_at_epoch_ms ASC")
    suspend fun getActivePlayers(): List<PlayerEntity>

    @Query("DELETE FROM players WHERE player_id = :playerId")
    suspend fun deletePlayerById(playerId: String)

    @Transaction
    @Query("SELECT * FROM players WHERE player_id = :playerId")
    fun observePlayerWithRelations(playerId: String): Flow<PlayerWithRelations?>

    @Transaction
    @Query("SELECT * FROM players WHERE player_id = :playerId")
    suspend fun getPlayerWithRelations(playerId: String): PlayerWithRelations?
}
