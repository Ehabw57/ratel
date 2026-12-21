package com.example.data.user

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM ranges ORDER BY createdAt DESC")
    fun getAllRangesFlow(): Flow<List<RangeEntity>>

    @Query("SELECT * FROM ranges ORDER BY createdAt DESC")
    suspend fun getAllRanges(): List<RangeEntity>

    @Query("SELECT * FROM ranges WHERE id = :id LIMIT 1")
    suspend fun getRangeById(id: Long): RangeEntity?

    @Query("SELECT * FROM ranges WHERE isCurrent = 1 LIMIT 1")
    suspend fun getCurrentRange(): RangeEntity?

    @Query("SELECT * FROM ranges WHERE isCurrent = 1 LIMIT 1")
    fun getCurrentRangeFlow(): Flow<RangeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRange(range: RangeEntity): Long

    @Query("UPDATE ranges SET isCurrent = 0")
    suspend fun clearCurrentFlags()

    @Query("UPDATE ranges SET isCurrent = 1 WHERE id = :id")
    suspend fun setCurrentRangeById(id: Long)

    @Query("DELETE FROM ranges WHERE id = :id")
    suspend fun deleteRange(id: Long)

    @Query("SELECT * FROM user_progress WHERE id = 1")
    suspend fun getProgress(): UserProgressEntity?

    @Query("SELECT * FROM user_progress WHERE id = 1")
    fun getProgressFlow(): Flow<UserProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProgress(progress: UserProgressEntity)

    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSetting(setting: SettingsEntity)
}
