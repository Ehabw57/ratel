package com.example.data.quran

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuranRepository(context: Context) {
    private val dao = QuranDatabase.getDatabase(context).quranDao()

    @Volatile
    private var cachedSurahs: List<SurahEntity>? = null

    suspend fun getAllSurahs(): List<SurahEntity> = withContext(Dispatchers.IO) {
        cachedSurahs?.let { return@withContext it }
        val surahs = dao.getAllSurahs()
        cachedSurahs = surahs
        surahs
    }

    suspend fun getSurahById(id: Int): SurahEntity? = withContext(Dispatchers.IO) {
        getAllSurahs().find { it.id == id } ?: dao.getSurahById(id)
    }

    suspend fun getVersesInRange(startSurah: Int, startAyah: Int, endSurah: Int, endAyah: Int): List<VerseEntity> =
        withContext(Dispatchers.IO) {
            dao.getVersesInRange(startSurah, startAyah, endSurah, endAyah)
        }

    suspend fun countVersesInRange(startSurah: Int, startAyah: Int, endSurah: Int, endAyah: Int): Int =
        withContext(Dispatchers.IO) {
            dao.countVersesInRange(startSurah, startAyah, endSurah, endAyah)
        }

    suspend fun getVerse(surahId: Int, number: Int): VerseEntity? = withContext(Dispatchers.IO) {
        dao.getVerse(surahId, number)
    }

    suspend fun getVerseById(verseId: Int): VerseEntity? = withContext(Dispatchers.IO) {
        dao.getVerseById(verseId)
    }

    suspend fun getVersesForPage(page: Int): List<VerseEntity> = withContext(Dispatchers.IO) {
        dao.getVersesForPage(page)
    }

    suspend fun getFirstVerseOnPage(page: Int): VerseEntity? = withContext(Dispatchers.IO) {
        dao.getFirstVerseOnPage(page)
    }

    suspend fun getLastVerseOnPage(page: Int): VerseEntity? = withContext(Dispatchers.IO) {
        dao.getLastVerseOnPage(page)
    }

    suspend fun getFirstVerseInJuz(juz: Int): VerseEntity? = withContext(Dispatchers.IO) {
        dao.getFirstVerseInJuz(juz)
    }

    suspend fun getLastVerseInJuz(juz: Int): VerseEntity? = withContext(Dispatchers.IO) {
        dao.getLastVerseInJuz(juz)
    }

    suspend fun isPageAlignedRange(startSurah: Int, startAyah: Int, endSurah: Int, endAyah: Int): Boolean =
        withContext(Dispatchers.IO) {
            val startVerse = dao.getVerse(startSurah, startAyah) ?: return@withContext false
            val endVerse = dao.getVerse(endSurah, endAyah) ?: return@withContext false
            val firstOnStartPage = dao.getFirstVerseOnPage(startVerse.page) ?: return@withContext false
            val lastOnEndPage = dao.getLastVerseOnPage(endVerse.page) ?: return@withContext false
            startVerse.id == firstOnStartPage.id && endVerse.id == lastOnEndPage.id && startVerse.page < endVerse.page
        }
}
