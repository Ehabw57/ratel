package com.example.ui.range

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.quran.QuranRepository
import com.example.data.quran.SurahEntity
import com.example.data.user.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class RangeSelectionType {
    FREE,
    PAGES,
    JUZ
}

class RangeSelectViewModel(application: Application) : AndroidViewModel(application) {
    private val quranRepo = QuranRepository(application)
    private val userRepo = UserRepository(application)

    private val _selectionType = MutableStateFlow(RangeSelectionType.FREE)
    val selectionType: StateFlow<RangeSelectionType> = _selectionType.asStateFlow()

    private val _surahs = MutableStateFlow<List<SurahEntity>>(emptyList())
    val surahs: StateFlow<List<SurahEntity>> = _surahs.asStateFlow()

    private val _startSurah = MutableStateFlow(1)
    val startSurah: StateFlow<Int> = _startSurah.asStateFlow()

    private val _startAyah = MutableStateFlow(1)
    val startAyah: StateFlow<Int> = _startAyah.asStateFlow()

    private val _endSurah = MutableStateFlow(1)
    val endSurah: StateFlow<Int> = _endSurah.asStateFlow()

    private val _endAyah = MutableStateFlow(7)
    val endAyah: StateFlow<Int> = _endAyah.asStateFlow()

    private val _startPage = MutableStateFlow(1)
    val startPage: StateFlow<Int> = _startPage.asStateFlow()

    private val _endPage = MutableStateFlow(20)
    val endPage: StateFlow<Int> = _endPage.asStateFlow()

    private val _startJuz = MutableStateFlow(1)
    val startJuz: StateFlow<Int> = _startJuz.asStateFlow()

    private val _endJuz = MutableStateFlow(1)
    val endJuz: StateFlow<Int> = _endJuz.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var editingRangeId: Long? = null

    init {
        loadSurahs()
    }

    private fun loadSurahs() {
        viewModelScope.launch {
            val list = quranRepo.getAllSurahs()
            _surahs.value = list
            if (list.isNotEmpty() && editingRangeId == null) {
                val first = list.first()
                _startSurah.value = first.id
                _endSurah.value = first.id
                _endAyah.value = first.ayahsCount
            }
        }
    }

    fun setSelectionType(type: RangeSelectionType) {
        _selectionType.value = type
        validate()
    }

    fun loadRangeForEditing(rangeId: Long) {
        viewModelScope.launch {
            val ranges = userRepo.getAllRanges()
            val r = ranges.find { it.id == rangeId } ?: return@launch
            editingRangeId = r.id
            _startSurah.value = r.startSurahId
            _startAyah.value = r.startAyahNum
            _endSurah.value = r.endSurahId
            _endAyah.value = r.endAyahNum
            _selectionType.value = RangeSelectionType.FREE
            validate()
        }
    }

    fun setStartSurah(surahId: Int) {
        _startSurah.value = surahId
        viewModelScope.launch {
            val s = quranRepo.getSurahById(surahId)
            if (s != null && _startAyah.value > s.ayahsCount) {
                _startAyah.value = s.ayahsCount
            }
            validate()
        }
    }

    fun setStartAyah(ayah: Int) {
        _startAyah.value = ayah
        validate()
    }

    fun setEndSurah(surahId: Int) {
        _endSurah.value = surahId
        viewModelScope.launch {
            val s = quranRepo.getSurahById(surahId)
            if (s != null && _endAyah.value > s.ayahsCount) {
                _endAyah.value = s.ayahsCount
            }
            validate()
        }
    }

    fun setEndAyah(ayah: Int) {
        _endAyah.value = ayah
        validate()
    }

    fun setStartPage(page: Int) {
        _startPage.value = page.coerceIn(1, 604)
        validate()
    }

    fun setEndPage(page: Int) {
        _endPage.value = page.coerceIn(1, 604)
        validate()
    }

    fun setStartJuz(juz: Int) {
        _startJuz.value = juz.coerceIn(1, 30)
        validate()
    }

    fun setEndJuz(juz: Int) {
        _endJuz.value = juz.coerceIn(1, 30)
        validate()
    }

    private fun validate() {
        _errorMessage.value = when (_selectionType.value) {
            RangeSelectionType.FREE -> {
                val sS = _startSurah.value
                val sA = _startAyah.value
                val eS = _endSurah.value
                val eA = _endAyah.value
                if (sS > eS || (sS == eS && sA > eA)) {
                    "بداية النطاق لا يمكن أن تكون بعد نهايته"
                } else null
            }
            RangeSelectionType.PAGES -> {
                if (_startPage.value > _endPage.value) {
                    "صفحة البداية لا يمكن أن تكون بعد صفحة النهاية"
                } else null
            }
            RangeSelectionType.JUZ -> {
                if (_startJuz.value > _endJuz.value) {
                    "جزء البداية لا يمكن أن يكون بعد جزء النهاية"
                } else null
            }
        }
    }

    suspend fun saveRange(onSuccess: (SwitchToPages: Boolean) -> Unit) {
        validate()
        if (_errorMessage.value != null) return

        when (_selectionType.value) {
            RangeSelectionType.FREE -> {
                val sS = _startSurah.value
                val sA = _startAyah.value
                val eS = _endSurah.value
                val eA = _endAyah.value

                val startSurahObj = quranRepo.getSurahById(sS)
                val endSurahObj = quranRepo.getSurahById(eS)
                val title = "${startSurahObj?.name ?: ""} $sA ← ${endSurahObj?.name ?: ""} $eA"

                userRepo.addOrUpdateRange(
                    id = editingRangeId,
                    title = title,
                    startSurah = sS,
                    startAyah = sA,
                    endSurah = eS,
                    endAyah = eA,
                    makeCurrent = true
                )
                onSuccess(false)
            }
            RangeSelectionType.PAGES -> {
                val sp = _startPage.value
                val ep = _endPage.value
                val firstVerse = quranRepo.getFirstVerseOnPage(sp) ?: return
                val lastVerse = quranRepo.getLastVerseOnPage(ep) ?: return
                val title = "صفحة $sp ← صفحة $ep"

                userRepo.addOrUpdateRange(
                    id = editingRangeId,
                    title = title,
                    startSurah = firstVerse.surahId,
                    startAyah = firstVerse.number,
                    endSurah = lastVerse.surahId,
                    endAyah = lastVerse.number,
                    makeCurrent = true
                )
                onSuccess(true)
            }
            RangeSelectionType.JUZ -> {
                val sj = _startJuz.value
                val ej = _endJuz.value
                val firstVerse = quranRepo.getFirstVerseInJuz(sj) ?: return
                val lastVerse = quranRepo.getLastVerseInJuz(ej) ?: return
                val title = "الجزء $sj ← الجزء $ej"

                userRepo.addOrUpdateRange(
                    id = editingRangeId,
                    title = title,
                    startSurah = firstVerse.surahId,
                    startAyah = firstVerse.number,
                    endSurah = lastVerse.surahId,
                    endAyah = lastVerse.number,
                    makeCurrent = true
                )
                onSuccess(true)
            }
        }
    }
}
