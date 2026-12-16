package com.example.ui.training

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.quran.displayText
import com.example.data.quran.simpleWords
import com.example.data.quran.uthmaniWords
import com.example.ui.theme.GoldHighlightDark
import com.example.ui.theme.GoldHighlightLight
import com.example.ui.theme.SurahNamesFontFamily
import com.example.ui.theme.UthmanicFontFamily
import com.example.util.Normalization
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun TrainingScreen(
    viewModel: TrainingViewModel,
    initialMode: String,
    startWithShuffle: Boolean,
    specificVerse: Pair<Int, Int>?,
    isDarkTheme: Boolean = false,
    onNavigateToPagesPicker: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    LaunchedEffect(initialMode, startWithShuffle, specificVerse) {
        viewModel.initTraining(initialMode, startWithShuffle, specificVerse)
        delay(200)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    val visibleVerse = viewModel.getCurrentVerseDisplay()
    val typingVerse = viewModel.getCurrentVerseForTyping()
    val uthmaniTargetWords = remember(typingVerse?.id) { typingVerse?.uthmaniWords() ?: emptyList() }
    val simpleTargetWords = remember(typingVerse?.id) { typingVerse?.simpleWords() ?: emptyList() }

    // Subtle horizontal shake animation on error (FR-23)
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(state.shakeTrigger) {
        if (state.shakeTrigger > 0) {
            for (target in listOf(12f, -12f, 8f, -8f, 0f)) {
                shakeOffset.animateTo(target, animationSpec = tween(35))
            }
        }
    }

    // Pulsing alpha for current word underline (FR-30)
    val infiniteTransition = rememberInfiniteTransition(label = "cursorPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val density = LocalDensity.current
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var lastMeasuredLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var layoutTick by remember { mutableIntStateOf(0) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outline
    val secondaryContainerColor = MaterialTheme.colorScheme.secondaryContainer
    val onSecondaryContainerColor = MaterialTheme.colorScheme.onSecondaryContainer
    val goldColor = if (isDarkTheme) GoldHighlightDark else GoldHighlightLight

    // Subtle gold-to-normal highlight animation when a word is revealed
    val revealColorAnim = remember { Animatable(onSurfaceColor) }
    var lastAnimatedWordKey by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(state.visibleIndex, state.currentWordIndex, onSurfaceColor) {
        if (state.currentWordIndex > 0) {
            val key = Pair(state.visibleIndex, state.currentWordIndex)
            if (lastAnimatedWordKey != key) {
                lastAnimatedWordKey = key
                revealColorAnim.snapTo(goldColor)
                revealColorAnim.animateTo(
                    targetValue = onSurfaceColor,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            } else {
                revealColorAnim.snapTo(onSurfaceColor)
            }
        } else {
            lastAnimatedWordKey = null
            revealColorAnim.snapTo(onSurfaceColor)
        }
    }

    val currentSimpleWord = simpleTargetWords.getOrNull(state.currentWordIndex) ?: ""
    val currentNormalizedLen = Normalization.normalize(currentSimpleWord).length

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("training_back_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "العودة للرئيسية",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Centered Surah Name (with SurahNamesFontFamily) & Page/Juz (FR-32)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    val surahName = state.currentSurah?.name ?: ""
                    Text(
                        text = surahName,
                        fontFamily = SurahNamesFontFamily,
                        fontSize = 24.sp,
                        lineHeight = 32.sp,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("training_surah_name")
                    )
                    Text(
                        text = "صفحة ${visibleVerse?.page ?: 1} · الجزء ${visibleVerse?.juz ?: 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Mode Toggle Pill: آيات / صفحات (FR-11, FR-12, FR-32)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val isAyahs = state.mode == "ayahs"
                        Surface(
                            color = if (isAyahs) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.switchMode("ayahs") }
                        ) {
                            Text(
                                text = "آيات",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isAyahs) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        val isPages = state.mode == "pages"
                        Surface(
                            color = if (isPages) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    val switched = viewModel.switchMode("pages")
                                    if (!switched) {
                                        onNavigateToPagesPicker()
                                    }
                                }
                        ) {
                            Text(
                                text = "صفحات",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPages) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .alpha(if (state.isPagesSupported) 1f else 0.55f)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Letter count indicator above the input dock (FR-29) without breaking Mushaf text flow
                if (currentNormalizedLen > 0) {
                    Surface(
                        color = secondaryContainerColor,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "عدد حروف الكلمة الحالية: $currentNormalizedLen",
                            style = MaterialTheme.typography.labelMedium,
                            color = onSecondaryContainerColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                // Floating Pill Input Dock (FR-20, FR-25, FR-26, FR-27, FR-33)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.typedText,
                            onValueChange = { viewModel.onTextChanged(it) },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown) {
                                        when (keyEvent.key) {
                                            Key.Spacebar -> {
                                                viewModel.revealNextLetter()
                                                true
                                            }
                                            Key.Enter, Key.NumPadEnter -> {
                                                viewModel.completeCurrentWord()
                                                true
                                            }
                                            else -> false
                                        }
                                    } else false
                                }
                                .testTag("training_input_field"),
                            placeholder = {
                                Text(
                                    "اكتب الكلمة التالية...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    viewModel.completeCurrentWord()
                                    try { focusRequester.requestFocus() } catch (_: Exception) {}
                                }
                            ),
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )

                        FilledTonalIconButton(
                            onClick = {
                                viewModel.shuffle()
                                try { focusRequester.requestFocus() } catch (_: Exception) {}
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("training_shuffle_btn"),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(
                                Icons.Default.Shuffle,
                                contentDescription = "آية عشوائية",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // Middle Connected Mushaf Area (FR-13): visible ayah + glyphNumber + target ayah inline with zero line break
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onSizeChanged { viewportHeightPx = it.height }
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            if (visibleVerse != null) {
                val latestTypedText by rememberUpdatedState(state.typedText)
                val latestPulseAlpha by rememberUpdatedState(pulseAlpha)

                val inlineContent = remember(
                    typingVerse?.id,
                    state.currentWordIndex
                ) {
                    buildMap {
                        uthmaniTargetWords.forEachIndexed { idx, uthmaniWord ->
                            if (idx >= state.currentWordIndex) {
                                val simpleLen = Normalization.normalize(
                                    simpleTargetWords.getOrNull(idx) ?: uthmaniWord
                                ).length.coerceAtLeast(2)
                                val widthSp = (simpleLen * 11 + 18).coerceIn(44, 140).sp
                                val isCurrent = idx == state.currentWordIndex

                                put(
                                    "word_$idx",
                                    InlineTextContent(
                                        Placeholder(
                                            width = widthSp,
                                            height = 38.sp,
                                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                                        )
                                    ) {
                                        if (isCurrent) {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                                                    .drawBehind {
                                                        val strokePx = 2.5.dp.toPx()
                                                        drawLine(
                                                            color = primaryColor.copy(alpha = latestPulseAlpha),
                                                            start = Offset(0f, size.height),
                                                            end = Offset(size.width, size.height),
                                                            strokeWidth = strokePx
                                                        )
                                                    }
                                                    .testTag("current_word_box"),
                                                color = secondaryContainerColor,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = latestTypedText,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = onSecondaryContainerColor,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .drawBehind {
                                                        val strokePx = 1.5.dp.toPx()
                                                        drawLine(
                                                            color = outlineColor,
                                                            start = Offset(0f, size.height - 6.dp.toPx()),
                                                            end = Offset(size.width, size.height - 6.dp.toPx()),
                                                            strokeWidth = strokePx
                                                        )
                                                    }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                val (connectedAnnotated, activeWordCharOffset) = remember(
                    visibleVerse.id,
                    typingVerse?.id,
                    state.currentWordIndex,
                    revealColorAnim.value,
                    onSurfaceColor,
                    primaryColor
                ) {
                    var targetOffset: Int? = null
                    val annotated = buildAnnotatedString {
                        withStyle(SpanStyle(color = onSurfaceColor)) {
                            append(visibleVerse.displayText())
                            append(" ")
                        }
                        withStyle(SpanStyle(color = primaryColor)) {
                            append(visibleVerse.glyphNumber)
                        }
                        if (uthmaniTargetWords.isNotEmpty()) {
                            append(" ")
                            uthmaniTargetWords.forEachIndexed { idx, uthmaniWord ->
                                if (idx < state.currentWordIndex) {
                                    val wordColor = if (idx == state.currentWordIndex - 1) {
                                        revealColorAnim.value
                                    } else {
                                        onSurfaceColor
                                    }
                                    withStyle(SpanStyle(color = wordColor)) {
                                        append(uthmaniWord)
                                    }
                                } else {
                                    if (idx == state.currentWordIndex) {
                                        targetOffset = length
                                    }
                                    appendInlineContent("word_$idx", "[w]")
                                }
                                if (idx < uthmaniTargetWords.lastIndex) {
                                    append(" ")
                                }
                            }
                        }
                    }
                    annotated to targetOffset
                }

                // Keep the active word box centered inside the visible viewport above the keyboard
                LaunchedEffect(
                    state.visibleIndex,
                    state.currentWordIndex,
                    state.shakeTrigger,
                    viewportHeightPx,
                    layoutTick
                ) {
                    val layout = lastMeasuredLayout ?: return@LaunchedEffect
                    val offset = activeWordCharOffset ?: return@LaunchedEffect
                    if (viewportHeightPx <= 0 || layout.layoutInput.text.isEmpty()) return@LaunchedEffect

                    val clampedOffset = offset.coerceIn(0, layout.layoutInput.text.length - 1)
                    val line = layout.getLineForOffset(clampedOffset)
                    val topPadPx = with(density) { 16.dp.toPx() }
                    val wordTop = topPadPx + layout.getLineTop(line)
                    val wordBottom = topPadPx + layout.getLineBottom(line)
                    val margin = minOf(viewportHeightPx * 0.22f, with(density) { 36.dp.toPx() })
                    val visibleTop = scrollState.value + margin
                    val visibleBottom = scrollState.value + viewportHeightPx - margin

                    if (wordBottom <= viewportHeightPx - margin) {
                        if (scrollState.value != 0) {
                            scrollState.animateScrollTo(0)
                        }
                    } else if (wordTop < visibleTop || wordBottom > visibleBottom) {
                        val wordCenter = (wordTop + wordBottom) / 2f
                        val target = (wordCenter - viewportHeightPx * 0.45f)
                            .roundToInt()
                            .coerceIn(0, scrollState.maxValue)
                        scrollState.animateScrollTo(target)
                    }
                }

                Text(
                    text = connectedAnnotated,
                    inlineContent = inlineContent,
                    fontFamily = UthmanicFontFamily,
                    fontSize = 26.sp,
                    lineHeight = 52.sp,
                    textAlign = TextAlign.Center,
                    onTextLayout = { result ->
                        val prev = lastMeasuredLayout
                        val changed = prev == null ||
                            prev.layoutInput.text.text != result.layoutInput.text.text ||
                            prev.size != result.size ||
                            prev.lineCount != result.lineCount
                        lastMeasuredLayout = result
                        if (changed) {
                            layoutTick++
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visible_ayah_text")
                )
            }
        }
    }
}
