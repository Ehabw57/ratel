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

    private val _rangeItems = MutableStateFlow<List<RangeUiItem>>(emptyList())
    val rangeItems: StateFlow<List<RangeUiItem>> = _rangeItems.asStateFlow()

    val currentRange: StateFlow<RangeEntity?> = userRepository.currentRangeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _lastPositionLabel = MutableStateFlow<String?>(null)
    val lastPositionLabel: StateFlow<String?> = _lastPositionLabel.asStateFlow()

    private val _currentMode = MutableStateFlow("ayahs")
    val currentMode: StateFlow<String> = _currentMode.asStateFlow()

    init {
        viewModelScope.launch {
            // Warm up surahs cache in background (SRS 2.3)
            quranRepository.getAllSurahs()

            val ranges = userRepository.getAllRanges()
            if (ranges.isEmpty()) {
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
        }

        viewModelScope.launch {
            userRepository.allRangesFlow.collect { list ->
                val mapped = list.map { r ->
                    val count = quranRepository.countVersesInRange(
                        r.startSurahId, r.startAyahNum, r.endSurahId, r.endAyahNum
                    )
                    RangeUiItem(r, count)
                }
                _rangeItems.value = mapped
            }
        }

        refreshProgressSummary()
    }

    fun refreshProgressSummary() {
        viewModelScope.launch {
            val progress = userRepository.getProgress()
            val curRange = userRepository.getCurrentRange()
            if (progress != null) {
                val isPageAligned = curRange != null && quranRepository.isPageAlignedRange(
                    curRange.startSurahId, curRange.startAyahNum, curRange.endSurahId, curRange.endAyahNum
                )
                val effectiveMode = if (progress.mode == "pages" && isPageAligned) "pages" else "ayahs"
                _currentMode.value = effectiveMode

                val surah = quranRepository.getSurahById(progress.currentSurahId)
                if (surah != null) {
                    _lastPositionLabel.value = "آخر موضع: سورة ${surah.name}، الآية ${progress.currentAyahNum}"
                }
            } else if (curRange != null) {
                val surah = quranRepository.getSurahById(curRange.startSurahId)
                if (surah != null) {
                    _lastPositionLabel.value = "البداية: سورة ${surah.name}، الآية ${curRange.startAyahNum}"
                }
            }
        }
    }

    fun setCurrentRange(id: Long) {
        viewModelScope.launch {
            userRepository.setCurrentRange(id)
            refreshProgressSummary()
        }
    }

    fun deleteRange(id: Long) {
        viewModelScope.launch {
            userRepository.deleteRange(id)
            refreshProgressSummary()
        }
    }
}
