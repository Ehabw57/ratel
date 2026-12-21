package com.example.data.user

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ranges")
data class RangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val startSurahId: Int,
    val startAyahNum: Int,
    val endSurahId: Int,
    val endAyahNum: Int,
    val selectionType: String = "FREE", // "FREE", "PAGES", or "JUZ"
    val rangeStartValue: Int = 0,
    val rangeEndValue: Int = 0,
    val isCurrent: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey val id: Int = 1,
    val mode: String, // "ayahs" or "pages"
    val currentSurahId: Int,
    val currentAyahNum: Int,
    val currentWordIndex: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val key: String,
    val value: String
)
