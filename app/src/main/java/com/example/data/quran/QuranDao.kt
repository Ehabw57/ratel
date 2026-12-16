package com.example.data.quran

import androidx.room.Dao
import androidx.room.Query

@Dao
interface QuranDao {
    @Query("SELECT * FROM surahs ORDER BY id ASC")
    suspend fun getAllSurahs(): List<SurahEntity>

    @Query("SELECT * FROM surahs WHERE id = :surahId")
    suspend fun getSurahById(surahId: Int): SurahEntity?

    @Query("SELECT * FROM verses WHERE surah_id = :surahId ORDER BY number ASC")
    suspend fun getVersesForSurah(surahId: Int): List<VerseEntity>

    @Query("SELECT * FROM verses WHERE id = :verseId")
    suspend fun getVerseById(verseId: Int): VerseEntity?

    @Query("SELECT * FROM verses WHERE surah_id = :surahId AND number = :number")
    suspend fun getVerse(surahId: Int, number: Int): VerseEntity?

    @Query("""
        SELECT * FROM verses 
        WHERE (surah_id > :startSurah OR (surah_id = :startSurah AND number >= :startAyah))
          AND (surah_id < :endSurah OR (surah_id = :endSurah AND number <= :endAyah))
        ORDER BY id ASC
    """)
    suspend fun getVersesInRange(
        startSurah: Int,
        startAyah: Int,
        endSurah: Int,
        endAyah: Int
    ): List<VerseEntity>

    @Query("""
        SELECT COUNT(*) FROM verses
        WHERE (surah_id > :startSurah OR (surah_id = :startSurah AND number >= :startAyah))
          AND (surah_id < :endSurah OR (surah_id = :endSurah AND number <= :endAyah))
    """)
    suspend fun countVersesInRange(
        startSurah: Int,
        startAyah: Int,
        endSurah: Int,
        endAyah: Int
    ): Int

    @Query("SELECT * FROM verses WHERE page = :page ORDER BY id ASC")
    suspend fun getVersesForPage(page: Int): List<VerseEntity>

    @Query("SELECT * FROM verses WHERE page = :page ORDER BY id ASC LIMIT 1")
    suspend fun getFirstVerseOnPage(page: Int): VerseEntity?

    @Query("SELECT * FROM verses WHERE page = :page ORDER BY id DESC LIMIT 1")
    suspend fun getLastVerseOnPage(page: Int): VerseEntity?

    @Query("SELECT * FROM verses WHERE juz = :juz ORDER BY id ASC LIMIT 1")
    suspend fun getFirstVerseInJuz(juz: Int): VerseEntity?

    @Query("SELECT * FROM verses WHERE juz = :juz ORDER BY id DESC LIMIT 1")
    suspend fun getLastVerseInJuz(juz: Int): VerseEntity?
}
