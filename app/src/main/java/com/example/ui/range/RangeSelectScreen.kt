package com.example.ui.range

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.data.quran.SurahEntity
import com.example.util.Normalization
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RangeSelectScreen(
    viewModel: RangeSelectViewModel,
    rangeId: Long?,
    pagesOnlyMode: Boolean = false,
    onBack: (switchToPages: Boolean) -> Unit
) {
    val selectionType by viewModel.selectionType.collectAsState()
    val surahs by viewModel.surahs.collectAsState()
    val startSurah by viewModel.startSurah.collectAsState()
    val startAyah by viewModel.startAyah.collectAsState()
    val endSurah by viewModel.endSurah.collectAsState()
    val endAyah by viewModel.endAyah.collectAsState()
    val startPage by viewModel.startPage.collectAsState()
    val endPage by viewModel.endPage.collectAsState()
    val startJuz by viewModel.startJuz.collectAsState()
    val endJuz by viewModel.endJuz.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val loadedRangeId by viewModel.loadedRangeId.collectAsState()

    val isEditingExisting = !pagesOnlyMode && rangeId != null && rangeId != 0L
    val isWaitingForEditLoad = isEditingExisting && loadedRangeId != rangeId

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(rangeId, pagesOnlyMode) {
        if (pagesOnlyMode) {
            viewModel.setSelectionType(RangeSelectionType.PAGES)
        } else if (rangeId != null && rangeId != 0L) {
            viewModel.loadRangeForEditing(rangeId)
        }
    }

    val currentStartSurahObj = surahs.find { it.id == startSurah }
    val currentEndSurahObj = surahs.find { it.id == endSurah }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            pagesOnlyMode -> "تحديد الصفحات أو الأجزاء"
                            rangeId == null || rangeId == 0L -> "إنشاء نطاق جديد"
                            else -> "تعديل النطاق"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onBack(false) },
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        if (!isWaitingForEditLoad) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            // FR-09: In pagesOnlyMode, allow only Pages or Juz
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                if (!pagesOnlyMode) {
                    SegmentedButton(
                        selected = selectionType == RangeSelectionType.FREE,
                        onClick = { viewModel.setSelectionType(RangeSelectionType.FREE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
                    ) {
                        Text("نطاق حر")
                    }
                }
                val pageIdx = if (pagesOnlyMode) 0 else 1
                val totalCount = if (pagesOnlyMode) 2 else 3
                SegmentedButton(
                    selected = selectionType == RangeSelectionType.PAGES,
                    onClick = { viewModel.setSelectionType(RangeSelectionType.PAGES) },
                    shape = SegmentedButtonDefaults.itemShape(index = pageIdx, count = totalCount)
                ) {
                    Text("صفحات")
                }
                val juzIdx = if (pagesOnlyMode) 1 else 2
                SegmentedButton(
                    selected = selectionType == RangeSelectionType.JUZ,
                    onClick = { viewModel.setSelectionType(RangeSelectionType.JUZ) },
                    shape = SegmentedButtonDefaults.itemShape(index = juzIdx, count = totalCount)
                ) {
                    Text("أجزاء")
                }
            }

            when (selectionType) {
                RangeSelectionType.FREE -> {
                    Text(
                        text = "بداية النطاق",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    SurahDropdown(
                        label = "سورة البداية",
                        surahs = surahs,
                        selectedId = startSurah,
                        onSelected = { viewModel.setStartSurah(it) },
                        testTag = "start_surah_dropdown"
                    )

                    NumberInputField(
                        label = "رقم آية البداية",
                        maxVal = currentStartSurahObj?.ayahsCount ?: 286,
                        value = startAyah,
                        onValueChange = { viewModel.setStartAyah(it) },
                        clampAndSelectOnOverflow = true,
                        testTag = "start_ayah_input"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "نهاية النطاق",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    SurahDropdown(
                        label = "سورة النهاية",
                        surahs = surahs,
                        selectedId = endSurah,
                        onSelected = { viewModel.setEndSurah(it) },
                        testTag = "end_surah_dropdown"
                    )

                    NumberInputField(
                        label = "رقم آية النهاية",
                        maxVal = currentEndSurahObj?.ayahsCount ?: 286,
                        value = endAyah,
                        onValueChange = { viewModel.setEndAyah(it) },
                        clampAndSelectOnOverflow = true,
                        testTag = "end_ayah_input"
                    )
                }

                RangeSelectionType.PAGES -> {
                    Text(
                        text = "اختيار الصفحات (1 - 604)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    NumberInputField(
                        label = "من صفحة",
                        maxVal = 604,
                        value = startPage,
                        onValueChange = { viewModel.setStartPage(it) },
                        clampAndSelectOnOverflow = true,
                        testTag = "start_page_input"
                    )
                    NumberInputField(
                        label = "إلى صفحة",
                        maxVal = 604,
                        value = endPage,
                        onValueChange = { viewModel.setEndPage(it) },
                        clampAndSelectOnOverflow = true,
                        testTag = "end_page_input"
                    )
                }

                RangeSelectionType.JUZ -> {
                    Text(
                        text = "اختيار الأجزاء (1 - 30)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    NumberInputField(
                        label = "من جزء",
                        maxVal = 30,
                        value = startJuz,
                        onValueChange = { viewModel.setStartJuz(it) },
                        clampAndSelectOnOverflow = false,
                        testTag = "start_juz_input"
                    )
                    NumberInputField(
                        label = "إلى جزء",
                        maxVal = 30,
                        value = endJuz,
                        onValueChange = { viewModel.setEndJuz(it) },
                        clampAndSelectOnOverflow = false,
                        testTag = "end_juz_input"
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("range_error_text")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    focusManager.clearFocus()
                    scope.launch {
                        viewModel.saveRange(onSuccess = { switchToPages -> onBack(switchToPages) })
                    }
                },
                enabled = errorMessage == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_range_btn"),
                shape = CircleShape
            ) {
                Text("حفظ النطاق", style = MaterialTheme.typography.labelLarge)
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahDropdown(
    label: String,
    surahs: List<SurahEntity>,
    selectedId: Int,
    onSelected: (Int) -> Unit,
    testTag: String
) {
    var showSheet by remember { mutableStateOf(false) }
    val selectedSurah = surahs.find { it.id == selectedId }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        OutlinedTextField(
            value = selectedSurah?.let { "\u200F${it.id} - ${it.name}" } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "اختر السورة"
                )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        // Transparent click target over the read-only field for instant, reliable ripple & tap
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { showSheet = true }
        )
    }

    if (showSheet) {
        var searchQuery by remember { mutableStateOf("") }
        val filteredSurahs = remember(surahs, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) {
                surahs
            } else {
                val normalizedQuery = Normalization.normalize(q)
                surahs.filter { surah ->
                    surah.id.toString().contains(q) ||
                        Normalization.normalize(surah.name).contains(normalizedQuery)
                }
            }
        }

        val initialIndex = remember(surahs, selectedId) {
            surahs.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
        }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث باسم السورة أو رقمها") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTag}_search")
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredSurahs, key = { it.id }) { surah ->
                        val isSelected = surah.id == selectedId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelected(surah.id)
                                    showSheet = false
                                }
                                .testTag("${testTag}_item_${surah.id}"),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = if (isSelected) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.widthIn(min = 38.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = surah.id.toString(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }

                                    Text(
                                        text = surah.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "محددة",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NumberInputField(
    label: String,
    maxVal: Int,
    value: Int,
    onValueChange: (Int) -> Unit,
    clampAndSelectOnOverflow: Boolean = false,
    testTag: String
) {
    var fieldValue by remember {
        val initial = value.toString()
        mutableStateOf(
            TextFieldValue(
                text = initial,
                selection = TextRange(initial.length)
            )
        )
    }
    var isFocused by remember { mutableStateOf(false) }
    var selectAllOnFocusTap by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        val currentParsed = fieldValue.text.toIntOrNull()
        if (currentParsed != value && !(isFocused && fieldValue.text.isEmpty())) {
            val str = value.toString()
            fieldValue = TextFieldValue(
                text = str,
                selection = if (isFocused) TextRange(0, str.length) else TextRange(str.length)
            )
        }
    }

    LaunchedEffect(selectAllOnFocusTap) {
        if (selectAllOnFocusTap) {
            delay(180)
            selectAllOnFocusTap = false
        }
    }

    OutlinedTextField(
        value = fieldValue,
        onValueChange = { incoming ->
            // Re-apply full selection if Compose's tap handler tries to collapse selection on initial focus gain
            if (selectAllOnFocusTap && incoming.text == fieldValue.text) {
                fieldValue = incoming.copy(selection = TextRange(0, incoming.text.length))
                selectAllOnFocusTap = false
                return@OutlinedTextField
            }
            selectAllOnFocusTap = false

            // Normalize any Arabic-Indic digits to ASCII and filter digits only
            val normalizedDigits = buildString {
                for (ch in incoming.text) {
                    when (ch) {
                        in '0'..'9' -> append(ch)
                        in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                    }
                }
            }

            if (normalizedDigits.isEmpty()) {
                fieldValue = incoming.copy(text = "", selection = TextRange(0))
                return@OutlinedTextField
            }

            val parsed = normalizedDigits.toIntOrNull()
            if (parsed != null) {
                when {
                    parsed in 1..maxVal -> {
                        val cleanText = parsed.toString()
                        val newSelection = if (cleanText.length == normalizedDigits.length) {
                            TextRange(
                                incoming.selection.start.coerceIn(0, cleanText.length),
                                incoming.selection.end.coerceIn(0, cleanText.length)
                            )
                        } else {
                            TextRange(cleanText.length)
                        }
                        fieldValue = incoming.copy(text = cleanText, selection = newSelection)
                        onValueChange(parsed)
                    }
                    parsed > maxVal && clampAndSelectOnOverflow -> {
                        val maxText = maxVal.toString()
                        fieldValue = TextFieldValue(
                            text = maxText,
                            selection = TextRange(0, maxText.length)
                        )
                        onValueChange(maxVal)
                    }
                }
            }
        },
        label = { Text("$label (1 - $maxVal)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focusState ->
                if (focusState.isFocused && !isFocused) {
                    isFocused = true
                    selectAllOnFocusTap = true
                    fieldValue = fieldValue.copy(
                        selection = TextRange(0, fieldValue.text.length)
                    )
                } else if (!focusState.isFocused && isFocused) {
                    isFocused = false
                    selectAllOnFocusTap = false
                    if (fieldValue.text.isEmpty()) {
                        val str = value.toString()
                        fieldValue = TextFieldValue(
                            text = str,
                            selection = TextRange(str.length)
                        )
                    }
                }
            }
            .testTag(testTag)
    )
}
