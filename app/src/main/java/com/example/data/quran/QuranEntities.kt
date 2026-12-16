package com.example.data.quran

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val en_name: String,
    @ColumnInfo(name = "ayahs_count") val ayahsCount: Int
)

@Entity(
    tableName = "verses",
    indices = [
        Index(value = ["page"], name = "idx_verses_page"),
        Index(value = ["juz"], name = "idx_verses_juz"),
        Index(value = ["surah_id", "number"], name = "idx_verses_surah_ayah")
    ]
)
data class VerseEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    val number: Int,
    @ColumnInfo(name = "glyph_number") val glyphNumber: String,
    val text: String,
    @ColumnInfo(name = "simple_text") val simpleText: String,
    val page: Int,
    val juz: Int,
    val rub: Int
)

fun VerseEntity.uthmaniWords(): List<String> = parseWordList(text)

fun VerseEntity.simpleWords(): List<String> = parseWordList(simpleText)

fun VerseEntity.displayText(): String = uthmaniWords().joinToString(" ")

private fun parseWordList(raw: String): List<String> {
    val trimmed = raw.trim()
    if (trimmed.startsWith("[")) {
        val arr = JSONArray(trimmed)
        return List(arr.length()) { idx -> arr.getString(idx) }
    }
    if (trimmed.isEmpty()) return emptyList()
    return trimmed.split(Regex("\\s+"))
}
