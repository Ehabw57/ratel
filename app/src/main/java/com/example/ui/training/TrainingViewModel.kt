package com.example.ui.training

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.quran.QuranRepository
import com.example.data.quran.SurahEntity
import com.example.data.quran.VerseEntity
import com.example.data.quran.simpleWords
import com.example.data.quran.uthmaniWords
import com.example.data.user.UserProgressEntity
import com.example.data.user.UserRepository
import com.example.util.Normalization
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

data class PagePair(
    val visibleLastVerse: VerseEntity,
    val targetFirstVerse: VerseEntity
)

data class TrainingState(
    val mode: String = "ayahs", // "ayahs" or "pages"
    val isPagesSupported: Boolean = false,
    val versesInRange: List<VerseEntity> = emptyList(),
    val pagePairs: List<PagePair> = emptyList(),
    val visibleIndex: Int = 0, // index of visible ayah (or pagePair)
    val currentWordIndex: Int = 0, // index of word in target verse
    val typedText: String = "",
    val revealedLettersCount: Int = 0,
    val shakeTrigger: Int = 0,
    val currentSurah: SurahEntity? = null
)

class TrainingViewModel(application: Application) : AndroidViewModel(application) {
    private val quranRepo = QuranRepository(application)
    private val userRepo = UserRepository(application)

    private val _state = MutableStateFlow(TrainingState())
    val state: StateFlow<TrainingState> = _state.asStateFlow()

    fun initTraining(
        modeParam: String = "ayahs",
        startWithShuffle: Boolean = false,
        specificVerse: Pair<Int, Int>? = null
    ) {
        viewModelScope.launch {
            val range = userRepo.getCurrentRange() ?: return@launch
            val verses = quranRepo.getVersesInRange(
                range.startSurahId,
                range.startAyahNum,
                range.endSurahId,
                range.endAyahNum
            )
            if (verses.isEmpty()) return@launch

            val pagesSupported = quranRepo.isPageAlignedRange(
                range.startSurahId,
                range.startAyahNum,
                range.endSurahId,
                range.endAyahNum
            )

            // Build page pairs for Pages mode (FR-17, FR-18)
            val pairs = if (pagesSupported) {
                val grouped = verses.groupBy { it.page }
                val sortedPages = grouped.keys.sorted()
                if (sortedPages.size >= 2) {
                    (0 until sortedPages.size - 1).mapNotNull { idx ->
                        val p1 = grouped[sortedPages[idx]] ?: return@mapNotNull null
                        val p2 = grouped[sortedPages[idx + 1]] ?: return@mapNotNull null
                        PagePair(p1.last(), p2.first())
                    }
                } else emptyList()
            } else emptyList()

            val effectiveMode = if (modeParam == "pages" && pagesSupported && pairs.isNotEmpty()) {
                "pages"
            } else {
                "ayahs"
            }

            var startVisibleIndex = 0
            var startWordIndex = 0

            if (effectiveMode == "pages") {
                if (startWithShuffle && pairs.size > 1) {
                    startVisibleIndex = Random.nextInt(pairs.size)
                } else if (!startWithShuffle) {
                    val progress = userRepo.getProgress()
                    if (progress != null && progress.mode == "pages") {
                        val found = pairs.indexOfFirst {
                            it.visibleLastVerse.surahId == progress.currentSurahId &&
                                it.visibleLastVerse.number == progress.currentAyahNum
                        }
                        if (found != -1) {
                            startVisibleIndex = found
                            val maxW = pairs[found].targetFirstVerse.simpleWords().size
                            startWordIndex = progress.currentWordIndex.coerceIn(0, (maxW - 1).coerceAtLeast(0))
                        }
                    }
                }
            } else {
                val maxVisibleIdx = (verses.size - 2).coerceAtLeast(0)
                if (specificVerse != null) {
                    val found = verses.indexOfFirst {
                        it.surahId == specificVerse.first && it.number == specificVerse.second
                    }
                    if (found != -1) {
                        startVisibleIndex = found.coerceAtMost(maxVisibleIdx)
                    }
                } else if (startWithShuffle) {
                    startVisibleIndex = if (maxVisibleIdx > 0) Random.nextInt(maxVisibleIdx + 1) else 0
                } else {
                    val progress = userRepo.getProgress()
                    if (progress != null && progress.mode == "ayahs") {
                        val found = verses.indexOfFirst {
                            it.surahId == progress.currentSurahId && it.number == progress.currentAyahNum
                        }
                        if (found != -1) {
                            startVisibleIndex = found.coerceAtMost(maxVisibleIdx)
                            val targetVerse = if (verses.size > 1) verses[startVisibleIndex + 1] else verses[0]
                            val maxW = targetVerse.simpleWords().size
                            startWordIndex = progress.currentWordIndex.coerceIn(0, (maxW - 1).coerceAtLeast(0))
                        }
                    }
                }
            }

            val visibleVerse = if (effectiveMode == "pages" && pairs.isNotEmpty()) {
                pairs[startVisibleIndex].visibleLastVerse
            } else {
                verses[startVisibleIndex]
            }
            val surah = quranRepo.getSurahById(visibleVerse.surahId)

            _state.value = TrainingState(
                mode = effectiveMode,
                isPagesSupported = pagesSupported && pairs.isNotEmpty(),
                versesInRange = verses,
                pagePairs = pairs,
                visibleIndex = startVisibleIndex,
                currentWordIndex = startWordIndex,
                typedText = "",
                revealedLettersCount = 0,
                currentSurah = surah
            )
            saveCurrentProgress()
        }
    }

    fun switchMode(newMode: String): Boolean {
        val st = _state.value
        if (newMode == "pages" && !st.isPagesSupported) {
            return false
        }
        if (st.mode == newMode) return true

        val visibleVerse = if (newMode == "pages" && st.pagePairs.isNotEmpty()) {
            st.pagePairs[0].visibleLastVerse
        } else if (st.versesInRange.isNotEmpty()) {
            st.versesInRange[0]
        } else null

        viewModelScope.launch {
            val surah = visibleVerse?.let { quranRepo.getSurahById(it.surahId) }
            _state.value = st.copy(
                mode = newMode,
                visibleIndex = 0,
                currentWordIndex = 0,
                typedText = "",
                revealedLettersCount = 0,
                currentSurah = surah
            )
            saveCurrentProgress()
        }
        return true
    }

    fun shuffle() {
        val st = _state.value
        if (st.mode == "pages") {
            if (st.pagePairs.isEmpty()) return
            val nextIdx = if (st.pagePairs.size > 1) {
                var candidate: Int
                do {
                    candidate = Random.nextInt(st.pagePairs.size)
                } while (candidate == st.visibleIndex)
                candidate
            } else 0
            val v = st.pagePairs[nextIdx].visibleLastVerse
            viewModelScope.launch {
                val surah = quranRepo.getSurahById(v.surahId)
                _state.value = st.copy(
                    visibleIndex = nextIdx,
                    currentWordIndex = 0,
                    typedText = "",
                    revealedLettersCount = 0,
                    currentSurah = surah
                )
                saveCurrentProgress()
            }
        } else {
            val verses = st.versesInRange
            if (verses.isEmpty()) return
            val maxVisibleIdx = (verses.size - 2).coerceAtLeast(0)
            val nextIdx = if (maxVisibleIdx > 0) {
                var candidate: Int
                do {
                    candidate = Random.nextInt(maxVisibleIdx + 1)
                } while (candidate == st.visibleIndex)
                candidate
            } else 0
            val v = verses[nextIdx]
            viewModelScope.launch {
                val surah = quranRepo.getSurahById(v.surahId)
                _state.value = st.copy(
                    visibleIndex = nextIdx,
                    currentWordIndex = 0,
                    typedText = "",
                    revealedLettersCount = 0,
                    currentSurah = surah
                )
                saveCurrentProgress()
            }
        }
    }

    fun onTextChanged(newText: String) {
        val st = _state.value
        val targetVerse = getCurrentVerseForTyping() ?: return
        val words = targetVerse.simpleWords()
        if (st.currentWordIndex >= words.size) return

        // Detect Enter / newline -> complete word (FR-26)
        if (newText.contains("\n")) {
            advanceWord()
            return
        }

        // Detect Space -> reveal one more letter of target word (FR-25)
        if (newText.endsWith(" ") && newText.length > st.typedText.length) {
            revealNextLetter()
            return
        }

        val cleaned = newText.replace(" ", "")
        val targetWord = words[st.currentWordIndex]
        val normalizedTarget = Normalization.normalize(targetWord)
        val normalizedTyped = Normalization.normalize(cleaned)

        if (normalizedTyped.length >= normalizedTarget.length) {
            if (normalizedTyped == normalizedTarget) {
                advanceWord()
            } else {
                _state.value = st.copy(
                    typedText = "",
                    revealedLettersCount = 0,
                    shakeTrigger = st.shakeTrigger + 1
                )
            }
        } else {
            _state.value = st.copy(typedText = cleaned)
        }
    }

    fun revealNextLetter() {
        val st = _state.value
        val targetVerse = getCurrentVerseForTyping() ?: return
        val words = targetVerse.simpleWords()
        if (st.currentWordIndex >= words.size) return

        val normalizedTarget = Normalization.normalize(words[st.currentWordIndex])
        val currentNormalizedTyped = Normalization.normalize(st.typedText)
        val nextCount = (maxOf(st.revealedLettersCount, currentNormalizedTyped.length) + 1)
            .coerceAtMost(normalizedTarget.length)

        val partial = normalizedTarget.substring(0, nextCount)
        if (nextCount >= normalizedTarget.length) {
            advanceWord()
        } else {
            _state.value = st.copy(
                typedText = partial,
                revealedLettersCount = nextCount
            )
        }
    }

    fun completeCurrentWord() {
        advanceWord()
    }

    private fun advanceWord() {
        val st = _state.value
        val targetVerse = getCurrentVerseForTyping() ?: return
        val words = targetVerse.simpleWords()

        if (st.currentWordIndex + 1 < words.size) {
            _state.value = st.copy(
                currentWordIndex = st.currentWordIndex + 1,
                typedText = "",
                revealedLettersCount = 0
            )
            saveCurrentProgress()
        } else {
            // Completed the target ayah -> advance to next pair or wrap silently to 0 (FR-15, FR-19)
            if (st.mode == "pages") {
                if (st.pagePairs.isEmpty()) return
                val nextIdx = if (st.visibleIndex + 1 < st.pagePairs.size) st.visibleIndex + 1 else 0
                val visibleVerse = st.pagePairs[nextIdx].visibleLastVerse
                viewModelScope.launch {
                    val surah = quranRepo.getSurahById(visibleVerse.surahId)
                    _state.value = st.copy(
                        visibleIndex = nextIdx,
                        currentWordIndex = 0,
                        typedText = "",
                        revealedLettersCount = 0,
                        currentSurah = surah
                    )
                    saveCurrentProgress()
                }
            } else {
                val maxVisibleIdx = (st.versesInRange.size - 2).coerceAtLeast(0)
                val nextIdx = if (st.visibleIndex + 1 <= maxVisibleIdx) st.visibleIndex + 1 else 0
                val visibleVerse = st.versesInRange[nextIdx]
                viewModelScope.launch {
                    val surah = quranRepo.getSurahById(visibleVerse.surahId)
                    _state.value = st.copy(
                        visibleIndex = nextIdx,
                        currentWordIndex = 0,
                        typedText = "",
                        revealedLettersCount = 0,
                        currentSurah = surah
                    )
                    saveCurrentProgress()
                }
            }
        }
    }

    fun getCurrentVerseDisplay(): VerseEntity? {
        val st = _state.value
        return if (st.mode == "pages") {
            st.pagePairs.getOrNull(st.visibleIndex)?.visibleLastVerse
        } else {
            st.versesInRange.getOrNull(st.visibleIndex)
        }
    }

    fun getCurrentVerseForTyping(): VerseEntity? {
        val st = _state.value
        return if (st.mode == "pages") {
            st.pagePairs.getOrNull(st.visibleIndex)?.targetFirstVerse
        } else {
            if (st.versesInRange.size > 1) {
                st.versesInRange.getOrNull(st.visibleIndex + 1)
            } else {
                st.versesInRange.firstOrNull()
            }
        }
    }

    private fun saveCurrentProgress() {
        val st = _state.value
        val visibleVerse = getCurrentVerseDisplay() ?: return
        viewModelScope.launch {
            userRepo.saveProgress(
                UserProgressEntity(
                    mode = st.mode,
                    currentSurahId = visibleVerse.surahId,
                    currentAyahNum = visibleVerse.number,
                    currentWordIndex = st.currentWordIndex
                )
            )
        }
    }
}
