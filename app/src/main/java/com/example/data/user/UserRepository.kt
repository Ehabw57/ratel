package com.example.data.user

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class UserRepository(context: Context) {
    private val dao = UserDatabase.getDatabase(context).userDao()

    val allRangesFlow: Flow<List<RangeEntity>> = dao.getAllRangesFlow()
    val currentRangeFlow: Flow<RangeEntity?> = dao.getCurrentRangeFlow()

    suspend fun getAllRanges(): List<RangeEntity> = withContext(Dispatchers.IO) {
        dao.getAllRanges()
    }

    suspend fun getRangeById(id: Long): RangeEntity? = withContext(Dispatchers.IO) {
        dao.getRangeById(id)
    }

    suspend fun getCurrentRange(): RangeEntity? = withContext(Dispatchers.IO) {
        dao.getCurrentRange()
    }

    suspend fun addOrUpdateRange(
        id: Long?,
        title: String,
        startSurah: Int,
        startAyah: Int,
        endSurah: Int,
        endAyah: Int,
        makeCurrent: Boolean,
        selectionType: String = "FREE",
        rangeStartValue: Int = 0,
        rangeEndValue: Int = 0
    ): Long = withContext(Dispatchers.IO) {
        // Check duplicate rule (FR-05): if a range with same start & end already exists (excluding current id if editing)
        val existing = dao.getAllRanges()
        val duplicate = existing.find { 
            it.startSurahId == startSurah && it.startAyahNum == startAyah &&
            it.endSurahId == endSurah && it.endAyahNum == endAyah &&
            (id == null || it.id != id)
        }
        if (duplicate != null) {
            // If duplicate found, just select it or return its id
            if (makeCurrent) {
                dao.clearCurrentFlags()
                dao.setCurrentRangeById(duplicate.id)
            }
            return@withContext duplicate.id
        }

        if (makeCurrent) {
            dao.clearCurrentFlags()
        }

        val rangeId = if (id == null || id == 0L) {
            dao.insertRange(
                RangeEntity(
                    title = title,
                    startSurahId = startSurah,
                    startAyahNum = startAyah,
                    endSurahId = endSurah,
                    endAyahNum = endAyah,
                    selectionType = selectionType,
                    rangeStartValue = rangeStartValue,
                    rangeEndValue = rangeEndValue,
                    isCurrent = makeCurrent
                )
            )
        } else {
            // Update existing
            val updated = RangeEntity(
                id = id,
                title = title,
                startSurahId = startSurah,
                startAyahNum = startAyah,
                endSurahId = endSurah,
                endAyahNum = endAyah,
                selectionType = selectionType,
                rangeStartValue = rangeStartValue,
                rangeEndValue = rangeEndValue,
                isCurrent = makeCurrent
            )
            dao.insertRange(updated)
            id
        }

        // Ensure at least one current range exists
        if (dao.getCurrentRange() == null) {
            val all = dao.getAllRanges()
            if (all.isNotEmpty()) {
                dao.setCurrentRangeById(all.first().id)
            }
        }

        rangeId
    }

    suspend fun setCurrentRange(id: Long) = withContext(Dispatchers.IO) {
        dao.clearCurrentFlags()
        dao.setCurrentRangeById(id)
    }

    suspend fun deleteRange(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteRange(id)
        val current = dao.getCurrentRange()
        if (current == null) {
            val remaining = dao.getAllRanges()
            if (remaining.isNotEmpty()) {
                dao.setCurrentRangeById(remaining.first().id)
            }
        }
    }

    val progressFlow: Flow<UserProgressEntity?> = dao.getProgressFlow()

    suspend fun getProgress(): UserProgressEntity? = withContext(Dispatchers.IO) {
        dao.getProgress()
    }

    suspend fun saveProgress(progress: UserProgressEntity) = withContext(Dispatchers.IO) {
        dao.saveProgress(progress)
    }

    suspend fun getSetting(key: String, default: String): String = withContext(Dispatchers.IO) {
        dao.getSetting(key) ?: default
    }

    suspend fun saveSetting(key: String, value: String) = withContext(Dispatchers.IO) {
        dao.saveSetting(SettingsEntity(key, value))
    }
}
