package com.example.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.quran.QuranRepository
import com.example.data.user.RangeEntity
import com.example.data.user.UserRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class RangeUiItem(
    val entity: RangeEntity,
    val ayahCount: Int
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val userRepository = UserRepository(application)
    private val quranRepository = QuranRepository(application)

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _rangeItems = MutableStateFlow<List<RangeUiItem>>(emptyList())
    val rangeItems: StateFlow<List<RangeUiItem>> = _rangeItems.asStateFlow()

    private val _currentRange = MutableStateFlow<RangeEntity?>(null)
    val currentRange: StateFlow<RangeEntity?> = _currentRange.asStateFlow()

    private val _lastPositionLabel = MutableStateFlow<String?>(null)
    val lastPositionLabel: StateFlow<String?> = _lastPositionLabel.asStateFlow()

    private val _currentMode = MutableStateFlow("ayahs")
    val currentMode: StateFlow<String> = _currentMode.asStateFlow()

    private val countCache = mutableMapOf<String, Int>()

    init {
        viewModelScope.launch {
            // Warm up surahs cache in background (SRS 2.3)
            quranRepository.getAllSurahs()

            val initialRanges = userRepository.getAllRanges()
            if (initialRanges.isEmpty()) {
                userRepository.addOrUpdateRange(
                    id = null,
                    title = "البقرة 250 ← آل عمران 10",
                    startSurah = 2,
                    startAyah = 250,
                    endSurah = 3,
                    endAyah = 10,
                    makeCurrent = true
                )
            }

            // Observe ranges, current range, and progress continuously so Home is always warm
            combine(
                userRepository.allRangesFlow,
                userRepository.currentRangeFlow,
                userRepository.progressFlow
            ) { list, curRange, progress ->
                Triple(list, curRange, progress)
            }.collect { (list, curRange, progress) ->
                val mapped = list.map { r ->
                    val key = "${r.startSurahId}:${r.startAyahNum}-${r.endSurahId}:${r.endAyahNum}"
                    val count = countCache.getOrPut(key) {
                        quranRepository.countVersesInRange(
                            r.startSurahId, r.startAyahNum, r.endSurahId, r.endAyahNum
                        )
                    }
                    RangeUiItem(r, count)
                }
                _rangeItems.value = mapped
                _currentRange.value = curRange
                updateProgressSummary(curRange, progress)
                _isLoaded.value = true
            }
        }
    }

    private suspend fun updateProgressSummary(
        curRange: RangeEntity?,
        progress: com.example.data.user.UserProgressEntity?
    ) {
        if (progress != null) {
            val isPageAligned = curRange != null && quranRepository.isPageAlignedRange(
                curRange.startSurahId, curRange.startAyahNum, curRange.endSurahId, curRange.endAyahNum
            )
            _currentMode.value = if (progress.mode == "pages" && isPageAligned) "pages" else "ayahs"

            val surah = quranRepository.getSurahById(progress.currentSurahId)
            if (surah != null) {
                _lastPositionLabel.value = "آخر موضع: سورة ${surah.name}، الآية ${progress.currentAyahNum}"
            }
        } else if (curRange != null) {
            _currentMode.value = "ayahs"
            val surah = quranRepository.getSurahById(curRange.startSurahId)
            if (surah != null) {
                _lastPositionLabel.value = "البداية: سورة ${surah.name}، الآية ${curRange.startAyahNum}"
            }
        } else {
            _lastPositionLabel.value = null
        }
    }

    fun refreshProgressSummary() {
        viewModelScope.launch {
            updateProgressSummary(_currentRange.value ?: userRepository.getCurrentRange(), userRepository.getProgress())
        }
    }

    fun setCurrentRange(id: Long) {
        viewModelScope.launch {
            userRepository.setCurrentRange(id)
        }
    }

    fun deleteRange(id: Long) {
        viewModelScope.launch {
            userRepository.deleteRange(id)
        }
    }
}
