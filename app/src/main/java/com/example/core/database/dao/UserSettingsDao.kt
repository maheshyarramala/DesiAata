package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entity.UserSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserSettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: UserSettingsEntity)

    @Update
    suspend fun updateSettings(settings: UserSettingsEntity)

    @Query("SELECT * FROM user_settings WHERE player_id = :playerId")
    fun observeSettings(playerId: String): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE player_id = :playerId")
    suspend fun getSettings(playerId: String): UserSettingsEntity?
}
