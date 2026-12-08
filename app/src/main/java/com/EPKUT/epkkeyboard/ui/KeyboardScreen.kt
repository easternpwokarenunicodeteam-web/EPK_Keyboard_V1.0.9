package com.EPKUT.epkkeyboard.ui

import android.content.res.Configuration
import android.media.AudioManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.EPKUT.epkkeyboard.R
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EPKUT.epkkeyboard.ui.theme.EPKFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private val KeyboardDarkBg = Color(0xFF121416)
private val KeyDarkBg = Color(0xFF2C3035)
private val KeyActiveDarkBg = Color(0xFF454B50)
private val ActionKeyDarkBg = Color(0xFF1A1D20)
private val ContentDarkColor = Color.White

private val KeyboardLightBg = Color(0xFFD1D5DB)
private val KeyLightBg = Color(0xFFFFFFFF)
private val KeyActiveLightBg = Color(0xFFB0B5BB)
private val ActionKeyLightBg = Color(0xFFBFC4CC)
private val ContentLightColor = Color.Black

private val OverlayDim = Color(0x99000000)

enum class SymbolsLevel { NONE, MAIN, EXTENDED, NUMPAD }

fun formatForDisplay(text: String?): String {
    if (text.isNullOrEmpty()) return ""
    if (text.startsWith("\u25CC")) return text
    val firstCodePoint = text.codePointAt(0)
    val type = Character.getType(firstCodePoint)
    val isCombiningMark = type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt() ||
            firstCodePoint in 0x0E31..0x0E3A ||
            firstCodePoint in 0x0E47..0x0E4E ||
            firstCodePoint in 0x102D..0x103E ||
            firstCodePoint in 0x1082..0x1086

    return if (isCombiningMark) "\u25CC$text" else text
}

fun getTextToType(data: KeyboardKeyData, currentLanguage: KeyboardLanguage): String {
    return when (data.mainText) {
        "🙏" -> when (currentLanguage) {
            KeyboardLanguage.SGAW_KAREN -> "တၢ်ဘျူး"
            KeyboardLanguage.WESTERN_PWO -> "ဆၧခိးဆၧတၩ"
            KeyboardLanguage.EASTERN_PWO -> "ဆ်ုဂုဏ်ဆ်ုတာလှ်ဆာ်"
            else -> "🙏"
        }
        "✅" -> when (currentLanguage) {
            KeyboardLanguage.SGAW_KAREN -> "မ့ၢ်"
            KeyboardLanguage.EASTERN_PWO -> "မွာဲလှ်ဆာ်"
            KeyboardLanguage.WESTERN_PWO -> "မွဲ"
            else -> "✅️"
        }
        "❌" -> when (currentLanguage) {
            KeyboardLanguage.SGAW_KAREN -> "တမ့ၢ်ဘၣ်"
            KeyboardLanguage.EASTERN_PWO -> "မွာဲအေးဆာ်"
            KeyboardLanguage.WESTERN_PWO -> "မွဲအ့ၬ"
            else -> "❌"
        }
        "☀️" -> when (currentLanguage) {
            KeyboardLanguage.EASTERN_PWO -> "အှ်ဆံင်းလာႋဆာ်"
            KeyboardLanguage.SGAW_KAREN -> "ဂီၤလၢဂ့ၤ"
            KeyboardLanguage.WESTERN_PWO -> "ဂီၩမုၬမုၬ"
            else -> "☀️"
        }
        "🌜" -> when (currentLanguage) {
            KeyboardLanguage.SGAW_KAREN -> "နၤလၢဂ့ၤ"
            KeyboardLanguage.WESTERN_PWO -> "နၩမုၬမုၬ"
            else -> "🌜"
        }
        "❓" -> when (currentLanguage) {
            KeyboardLanguage.EASTERN_PWO -> "မွာဲၯး?"
            else -> "❓"
        }
        "🥰" -> when (currentLanguage) {
            KeyboardLanguage.EASTERN_PWO -> "အှ်ဆံင်းအှ်ခၠါင့်လာႋဆာ်"
            else -> "🥰"
        }
        "😔" -> when (currentLanguage) {
            KeyboardLanguage.EASTERN_PWO -> "ပၠယ်တဝ်လာႋဆာ်"
            else -> "😔"
        }
        "🤩" -> when (currentLanguage) {
            KeyboardLanguage.EASTERN_PWO -> "ဍုဂ်ပါင်လာႋဆာ်"
            else -> "🤩"
        }
        "ါ်/ာ်" -> "ာ်"
        "ESC" -> "" 
        "⇥" -> "" 
        else -> data.mainText
    }
}

@Composable
fun KeyboardScreen(
    onKeyClick: (String, KeyboardLanguage) -> Int,
    onDelete: (count: Int) -> Unit,
    onBackspace: () -> Unit = { onDelete(1) },
    onEnter: () -> Unit,
    onSettingsClick: () -> Unit,
    onPaste: () -> Unit,
    onPlaySound: (effectType: Int) -> Unit = {},
    onMicClick: (KeyboardLanguage) -> Unit,
    onLanguageChanged: (KeyboardLanguage) -> Unit = {},
    suggestions: List<String> = emptyList(),
    onSuggestionClick: (String) -> Unit = {},
    availableLanguages: List<KeyboardLanguage> = listOf(
        KeyboardLanguage.ENGLISH, 
        KeyboardLanguage.BURMESE, 
        KeyboardLanguage.EASTERN_PWO,
        KeyboardLanguage.WESTERN_PWO, 
        KeyboardLanguage.SGAW_KAREN,
    ),
    activeLanguage: KeyboardLanguage = KeyboardLanguage.EASTERN_PWO,
    isListening: Boolean = false
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val screenHeight = configuration.screenHeightDp
    val keyHeight = if (activeLanguage == KeyboardLanguage.THAI) {
        if (isLandscape) (screenHeight * 0.10f).coerceIn(30f, 38f).dp else (screenHeight * 0.056f).coerceIn(40f, 48f).dp
    } else {
        if (isLandscape) (screenHeight * 0.12f).coerceIn(34f, 42f).dp else (screenHeight * 0.065f).coerceIn(46f, 54f).dp
    }
    val spacing = 4.dp

    val languagesToCycle = remember(availableLanguages) {
        availableLanguages.ifEmpty {
            listOf(KeyboardLanguage.ENGLISH, KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO, KeyboardLanguage.WESTERN_PWO, KeyboardLanguage.SGAW_KAREN, KeyboardLanguage.THAI)
        }
    }

    val currentLanguage = activeLanguage
    var isShifted by remember { mutableStateOf(false) }
    var isCapsLock by remember { mutableStateOf(false) }
    var shiftTapCount by remember { mutableIntStateOf(0) }
    var lastShiftTapTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(activeLanguage) {
        isShifted = false
        isCapsLock = false
        shiftTapCount = 0
    }

    fun resetShiftAfterKey() {
        if (isShifted && !isCapsLock) {
            isShifted = false
            shiftTapCount = 0
        }
    }

    var symbolsLevel by remember { mutableStateOf(SymbolsLevel.NONE) }
    var showNumpadOverlay by remember { mutableStateOf(false) }
    var showEmojiOverlay by remember { mutableStateOf(false) }
    var activeAccentPopupData by remember { mutableStateOf<AccentPopupData?>(null) }
    var isDarkMode by remember { mutableStateOf(true) }
    var lastSpaceTapTime by remember { mutableLongStateOf(0L) }

    var lastTappedKeyMainText by remember { mutableStateOf<String?>(null) }
    var lastTappedKeySecondaryText by remember { mutableStateOf<String?>(null) }
    var lastTapTimestamp by remember { mutableLongStateOf(0L) }
    var lastTapInsertedCodePoints by remember { mutableIntStateOf(1) }

    fun resetKeyTapState() {
        lastTappedKeyMainText = null
        lastTappedKeySecondaryText = null
        lastTapTimestamp = 0L
        lastTapInsertedCodePoints = 1
    }

    fun handleKeyTap(key: KeyboardKeyData, isSecondaryAction: Boolean = false) {
        if (key.mainText == " ") {
            onPlaySound(AudioManager.FX_KEYPRESS_SPACEBAR)
        } else {
            onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
        }
        lastSpaceTapTime = 0L
        val now = System.currentTimeMillis()
        val enableDoubleTap = currentLanguage != KeyboardLanguage.ENGLISH && currentLanguage != KeyboardLanguage.THAI
        val hasSecondary = !key.secondaryText.isNullOrEmpty()

        val isDoubleTap = enableDoubleTap &&
                !isSecondaryAction &&
                hasSecondary &&
                key.mainText == lastTappedKeyMainText &&
                (now - lastTapTimestamp) < 600L

        if (isDoubleTap) {
            val secondaryToType = lastTappedKeySecondaryText ?: key.secondaryText ?: ""
            val deleteCount = lastTapInsertedCodePoints
            resetKeyTapState()

            onDelete(deleteCount)

            val secondaryKeyData = KeyboardKeyData(secondaryToType)
            val textToType = getTextToType(secondaryKeyData, currentLanguage)
            onKeyClick(textToType, currentLanguage)
            resetShiftAfterKey()
        } else if (isSecondaryAction) {
            resetKeyTapState()

            val secondaryText = key.secondaryText ?: key.mainText
            val secondaryKeyData = KeyboardKeyData(secondaryText)
            val textToType = getTextToType(secondaryKeyData, currentLanguage)
            onKeyClick(textToType, currentLanguage)
            resetShiftAfterKey()
        } else {
            val textToType = getTextToType(key, currentLanguage)
            val insertedCount = onKeyClick(textToType, currentLanguage)
            resetShiftAfterKey()

            if (enableDoubleTap && hasSecondary) {
                lastTappedKeyMainText = key.mainText
                lastTappedKeySecondaryText = key.secondaryText
                lastTapTimestamp = now
                lastTapInsertedCodePoints = insertedCount
            } else {
                resetKeyTapState()
            }
        }
    }

    val currentKeyboardBg = if (isDarkMode) KeyboardDarkBg else KeyboardLightBg
    val currentKeyBg = if (isDarkMode) KeyDarkBg else KeyLightBg
    val currentActionKeyBg = if (isDarkMode) ActionKeyDarkBg else ActionKeyLightBg
    val currentKeyActiveBg = if (isDarkMode) KeyActiveDarkBg else KeyActiveLightBg
    val currentContentColor = if (isDarkMode) ContentDarkColor else ContentLightColor

    val isBurmeseScript = currentLanguage in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO, KeyboardLanguage.WESTERN_PWO, KeyboardLanguage.SGAW_KAREN)
    val currentFontFamily = if (currentLanguage == KeyboardLanguage.THAI) FontFamily.Default else EPKFontFamily

    fun getTextToType(data: KeyboardKeyData): String = getTextToType(data, currentLanguage)

    val layout = remember(symbolsLevel, currentLanguage, isShifted, isBurmeseScript) {
        when (symbolsLevel) {
            SymbolsLevel.MAIN -> KeyboardLayouts.Symbols
            SymbolsLevel.EXTENDED -> KeyboardLayouts.ExtendedSymbols
            SymbolsLevel.NUMPAD -> if (isBurmeseScript) KeyboardLayouts.BurmeseNumpadFull else KeyboardLayouts.NumpadFull
            SymbolsLevel.NONE -> {
                when (currentLanguage) {
                    KeyboardLanguage.ENGLISH -> if (isShifted) KeyboardLayouts.EnglishShift else KeyboardLayouts.English
                    KeyboardLanguage.BURMESE -> if (isShifted) KeyboardLayouts.BurmeseShift else KeyboardLayouts.Burmese
                    KeyboardLanguage.SGAW_KAREN -> if (isShifted) KeyboardLayouts.SgawKarenShift else KeyboardLayouts.SgawKaren
                    KeyboardLanguage.EASTERN_PWO -> if (isShifted) KeyboardLayouts.EasternPwoShift else KeyboardLayouts.EasternPwo
                    KeyboardLanguage.THAI -> if (isShifted) KeyboardLayouts.ThaiShift else KeyboardLayouts.Thai
                    else -> if (isShifted) KeyboardLayouts.WesternPwoShift else KeyboardLayouts.WesternPwo
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(currentKeyboardBg)
            .wrapContentHeight(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .navigationBarsPadding()
                .padding(bottom = if (isLandscape) 4.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            if (isListening) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(Color(0xFFD32F2F).copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Listening",
                            tint = Color(0xFFD32F2F),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Listening... Speak now",
                            color = if (isDarkMode) Color.White else Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else if ((suggestions.isNotEmpty()) && (symbolsLevel == SymbolsLevel.NONE)) {
                SuggestionBar(
                    suggestions = suggestions,
                    onSuggestionClick = { word ->
                        onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                        onSuggestionClick(word)
                    },
                    isDarkMode = isDarkMode,
                    fontFamily = currentFontFamily
                )
            }

            val activeSymbolsLevel = symbolsLevel
            val enableDoubleTap = currentLanguage != KeyboardLanguage.ENGLISH && currentLanguage != KeyboardLanguage.THAI

            if (activeSymbolsLevel == SymbolsLevel.NONE) {
                val topSymbols = remember(currentLanguage, isShifted) {
                    when (currentLanguage) {
                        KeyboardLanguage.ENGLISH -> if (isShifted) KeyboardLayouts.TopSymbolsEnglishShift else KeyboardLayouts.TopSymbolsEnglish
                        KeyboardLanguage.BURMESE -> if (isShifted) KeyboardLayouts.TopSymbolsBurmeseShift else KeyboardLayouts.TopSymbolsBurmese
                        KeyboardLanguage.SGAW_KAREN -> if (isShifted) KeyboardLayouts.TopSymbolsSgawKarenShift else KeyboardLayouts.TopSymbolsSgawKaren
                        KeyboardLanguage.EASTERN_PWO -> if (isShifted) KeyboardLayouts.TopSymbolsEasternPwoShift else KeyboardLayouts.TopSymbolsEasternPwo
                        KeyboardLanguage.THAI -> if (isShifted) KeyboardLayouts.TopSymbolsThaiShift else KeyboardLayouts.TopSymbolsThai
                        else -> if (isShifted) KeyboardLayouts.TopSymbolsWesternPwoShift else KeyboardLayouts.TopSymbolsWesternPwo
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    topSymbols.forEach { key ->
                        key(key.mainText) {
                            when (key.mainText) {
                                "THEME_TOGGLE" -> KeyboardIconKey(if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, { onPlaySound(AudioManager.FX_KEYPRESS_STANDARD); isDarkMode = !isDarkMode }, Modifier.weight(1f).height(keyHeight), currentActionKeyBg, currentContentColor, currentKeyActiveBg)
                                "▦" -> KeyboardIconKey(Icons.Rounded.Dialpad, { onPlaySound(AudioManager.FX_KEYPRESS_STANDARD); showNumpadOverlay = true }, Modifier.weight(1f).height(keyHeight), currentActionKeyBg, currentContentColor, currentKeyActiveBg)
                                "🙂" -> KeyboardIconKey(Icons.Rounded.EmojiEmotions, { onPlaySound(AudioManager.FX_KEYPRESS_STANDARD); showEmojiOverlay = true }, Modifier.weight(1f).height(keyHeight), currentActionKeyBg, currentContentColor, currentKeyActiveBg)
                                "⚙️" -> KeyboardIconKey(Icons.Rounded.Settings, { onPlaySound(AudioManager.FX_KEYPRESS_STANDARD); onSettingsClick() }, Modifier.weight(1f).height(keyHeight), currentActionKeyBg, currentContentColor, currentKeyActiveBg)
                                "📋" -> KeyboardIconKey(Icons.Rounded.ContentPaste, { onPlaySound(AudioManager.FX_KEYPRESS_STANDARD); onPaste() }, Modifier.weight(1f).height(keyHeight), currentActionKeyBg, currentContentColor, currentKeyActiveBg)
                                else -> KeyboardKey(
                                    data = key,
                                    onClick = { handleKeyTap(key) },
                                    onSecondaryClick = { secondary -> handleKeyTap(KeyboardKeyData(key.mainText, secondary), isSecondaryAction = true) },
                                    onDelete = onDelete,
                                    modifier = Modifier.weight(1f).height(keyHeight),
                                    containerColor = currentActionKeyBg,
                                    contentColor = currentContentColor,
                                    activeColor = currentKeyActiveBg,
                                    keyHeight = keyHeight,
                                    fontFamily = currentFontFamily,
                                    enableDoubleTap = enableDoubleTap,
                                    currentLanguage = currentLanguage
                                )
                            }
                        }
                    }
                }
            }

            if (activeSymbolsLevel != SymbolsLevel.NUMPAD) {
                val lastLetterRowIdx = layout.size - 1
                for (i in 0 until lastLetterRowIdx) {
                    KeyboardRow(layout[i], { handleKeyTap(it) }, { secondary -> handleKeyTap(KeyboardKeyData("", secondary), isSecondaryAction = true) }, { mainText -> activeAccentPopupData = AccentPopupData(mainText, Accents.getAccents(mainText) ?: emptyList()) }, onDelete, Modifier, currentKeyBg, currentContentColor, currentKeyActiveBg, i % 2 == 1, keyHeight, currentFontFamily, enableDoubleTap = enableDoubleTap, currentLanguage = currentLanguage)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val bottomRowKeys = layout[lastLetterRowIdx]
                    val totalSlots = 10f
                    val backspaceWeight = if (activeSymbolsLevel == SymbolsLevel.NONE) 1.5f else (if (bottomRowKeys.size <= 7) 1.5f else 1.2f)
                    val shiftWeight = if (activeSymbolsLevel == SymbolsLevel.NONE) 1.5f else (if (bottomRowKeys.size <= 7) 1.5f else 1.2f)
                    val keyWeight = (totalSlots - backspaceWeight - shiftWeight) / bottomRowKeys.size

                    if (activeSymbolsLevel == SymbolsLevel.NONE) {
                        KeyboardIconKey(
                            Icons.Rounded.ArrowUpward,
                            {
                                onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                                val now = System.currentTimeMillis()
                                if (isCapsLock) {
                                    isCapsLock = false
                                    isShifted = false
                                    shiftTapCount = 0
                                } else {
                                    if (now - lastShiftTapTime < 500L) {
                                        shiftTapCount += 1
                                    } else {
                                        shiftTapCount = 1
                                    }
                                    lastShiftTapTime = now

                                    if (activeLanguage == KeyboardLanguage.ENGLISH && shiftTapCount >= 3) {
                                        isCapsLock = true
                                        isShifted = true
                                        shiftTapCount = 0
                                    } else {
                                        isShifted = !isShifted
                                    }
                                }
                            },
                            Modifier.weight(shiftWeight).height(keyHeight),
                            if (isCapsLock) Color(0xFF0288D1) else if (isShifted) currentKeyActiveBg else currentActionKeyBg,
                            if (isCapsLock) Color.White else currentContentColor,
                            currentKeyActiveBg
                        )
                    } else {
                        val leftActionData = when (activeSymbolsLevel) {
                            SymbolsLevel.MAIN -> KeyboardKeyData("{}_")
                            SymbolsLevel.EXTENDED -> KeyboardKeyData("123")
                            else -> KeyboardKeyData("ABC")
                        }
                        KeyboardKey(
                            data = leftActionData,
                            onClick = {
                                onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                                symbolsLevel = when (symbolsLevel) {
                                    SymbolsLevel.MAIN -> SymbolsLevel.EXTENDED
                                    SymbolsLevel.EXTENDED -> SymbolsLevel.MAIN
                                    else -> SymbolsLevel.NONE
                                }
                                isShifted = false
                                isCapsLock = false
                                shiftTapCount = 0
                            },
                            onSecondaryClick = {},
                            onDelete = onDelete,
                            modifier = Modifier.weight(shiftWeight).height(keyHeight),
                            containerColor = currentActionKeyBg,
                            contentColor = currentContentColor,
                            activeColor = currentKeyActiveBg,
                            keyHeight = keyHeight,
                            fontFamily = currentFontFamily
                        )
                    }

                    bottomRowKeys.forEach { key ->
                        key(key.mainText + (key.secondaryText ?: "")) {
                            KeyboardKey(
                                data = key,
                                onClick = { 
                                    if (key.mainText == "ESC" || key.mainText == "⇥") {
                                        resetKeyTapState()
                                        onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                                        onKeyClick(key.mainText, activeLanguage)
                                    } else {
                                        handleKeyTap(key)
                                    }
                                },
                                onSecondaryClick = { secondary -> handleKeyTap(KeyboardKeyData(key.mainText, secondary), isSecondaryAction = true) },
                                onShowAccents = { mainText -> activeAccentPopupData = AccentPopupData(mainText, Accents.getAccents(mainText) ?: emptyList()) },
                                onDelete = onDelete,
                                modifier = Modifier.weight(keyWeight).height(keyHeight),
                                containerColor = if (activeSymbolsLevel != SymbolsLevel.NONE) currentActionKeyBg else currentKeyBg,
                                contentColor = currentContentColor,
                                activeColor = currentKeyActiveBg,
                                keyHeight = keyHeight,
                                fontFamily = currentFontFamily,
                                enableDoubleTap = enableDoubleTap,
                                currentLanguage = currentLanguage
                            )
                        }
                    }
                    KeyboardIconKey(
                        Icons.AutoMirrored.Rounded.Backspace,
                        { resetKeyTapState(); onPlaySound(AudioManager.FX_KEYPRESS_DELETE); onBackspace() },
                        Modifier.weight(backspaceWeight).height(keyHeight),
                        currentActionKeyBg,
                        currentContentColor,
                        currentKeyActiveBg,
                        true,
                        { resetKeyTapState(); onPlaySound(AudioManager.FX_KEYPRESS_DELETE); onBackspace() }
                    )
                }
            } else {
                val numKeyHeight = if (isLandscape) 46.dp else 56.dp
                val isEPK = activeLanguage == KeyboardLanguage.EASTERN_PWO
                fun getNumFontSize(text: String): TextUnit {
                    val isDigit = text.codePointCount(0, text.length) == 1
                    return if (isDigit) {
                        if (isEPK) (if (isLandscape) 26.sp else 32.sp) else (if (isLandscape) 20.sp else 26.sp)
                    } else {
                        if (isEPK) (if (isLandscape) 15.sp else 18.sp) else (if (isLandscape) 13.sp else 15.sp)
                    }
                }

                for (rowIdx in 0..1) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        layout[rowIdx].forEachIndexed { index, key ->
                            val fontSize = getNumFontSize(key.mainText)
                            KeyboardKey(
                                data = key,
                                onClick = { if (key.mainText == "123") { resetKeyTapState(); onPlaySound(AudioManager.FX_KEYPRESS_STANDARD); symbolsLevel = SymbolsLevel.MAIN } else handleKeyTap(key) },
                                onSecondaryClick = { secondary -> handleKeyTap(KeyboardKeyData(key.mainText, secondary), isSecondaryAction = true) },
                                onDelete = onDelete,
                                modifier = Modifier.weight(if (index == 5) 1.5f else 1f).height(numKeyHeight),
                                containerColor = if (index == 5) currentKeyActiveBg else currentKeyBg,
                                contentColor = currentContentColor,
                                activeColor = currentKeyActiveBg,
                                keyHeight = numKeyHeight,
                                fontFamily = currentFontFamily,
                                fontSize = fontSize,
                                enableDoubleTap = enableDoubleTap,
                                currentLanguage = currentLanguage
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    layout[2].forEach { key ->
                        val fontSize = getNumFontSize(key.mainText)
                        KeyboardKey(
                            data = key,
                            onClick = { handleKeyTap(key) },
                            onSecondaryClick = { secondary -> handleKeyTap(KeyboardKeyData(key.mainText, secondary), isSecondaryAction = true) },
                            onShowAccents = { mainText -> activeAccentPopupData = AccentPopupData(mainText, Accents.getAccents(mainText) ?: emptyList()) },
                            onDelete = onDelete,
                            modifier = Modifier.weight(1f).height(numKeyHeight),
                            containerColor = currentKeyBg,
                            contentColor = currentContentColor,
                            activeColor = currentKeyActiveBg,
                            keyHeight = numKeyHeight,
                            fontFamily = currentFontFamily,
                            fontSize = fontSize,
                            enableDoubleTap = enableDoubleTap,
                            currentLanguage = currentLanguage
                        )
                    }
                    KeyboardIconKey(Icons.AutoMirrored.Rounded.Backspace, { resetKeyTapState(); onPlaySound(AudioManager.FX_KEYPRESS_DELETE); onBackspace() }, Modifier.weight(1.5f).height(numKeyHeight), currentActionKeyBg, currentContentColor, currentKeyActiveBg, true, { resetKeyTapState(); onPlaySound(AudioManager.FX_KEYPRESS_DELETE); onBackspace() })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    layout[3].forEach { key ->
                        val fontSize = getNumFontSize(key.mainText)
                        KeyboardKey(
                            data = key,
                            onClick = { handleKeyTap(key) },
                            onSecondaryClick = { secondary -> handleKeyTap(KeyboardKeyData(key.mainText, secondary), isSecondaryAction = true) },
                            onShowAccents = { mainText -> activeAccentPopupData = AccentPopupData(mainText, Accents.getAccents(mainText) ?: emptyList()) },
                            onDelete = onDelete,
                            modifier = Modifier.weight(1f).height(numKeyHeight),
                            containerColor = currentKeyBg,
                            contentColor = currentContentColor,
                            activeColor = currentKeyActiveBg,
                            keyHeight = numKeyHeight,
                            fontFamily = currentFontFamily,
                            fontSize = fontSize,
                            enableDoubleTap = enableDoubleTap,
                            currentLanguage = currentLanguage
                        )
                    }
                    KeyboardIconKey(Icons.AutoMirrored.Rounded.KeyboardReturn, { resetKeyTapState(); onPlaySound(AudioManager.FX_KEYPRESS_RETURN); onEnter() }, Modifier.weight(1.5f).height(numKeyHeight), currentActionKeyBg, currentContentColor, currentActionKeyBg)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val showVirama = symbolsLevel == SymbolsLevel.NONE && (currentLanguage == KeyboardLanguage.BURMESE || currentLanguage == KeyboardLanguage.EASTERN_PWO)
                val actionWeight = if (showVirama) 1.0f else 1.2f
                val spaceWeight = if (showVirama) 3.6f else 4.0f

                KeyboardIconKey(
                    Icons.Rounded.Language,
                    {
                        resetKeyTapState()
                        onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                        if (languagesToCycle.isNotEmpty()) {
                            val currentIdx = languagesToCycle.indexOf(currentLanguage)
                            val nextIdx = if (currentIdx == -1) 0 else (currentIdx + 1) % languagesToCycle.size
                            onLanguageChanged(languagesToCycle[nextIdx])
                            symbolsLevel = SymbolsLevel.NONE
                            isShifted = false
                            isCapsLock = false
                            shiftTapCount = 0
                        }
                    },
                    Modifier.weight(actionWeight).height(keyHeight),
                    currentKeyboardBg,
                    currentContentColor,
                    currentKeyActiveBg
                )
                
                val symData = when(symbolsLevel) {
                    SymbolsLevel.NONE -> KeyboardKeyData("#12")
                    SymbolsLevel.MAIN -> KeyboardKeyData("{}_")
                    SymbolsLevel.EXTENDED -> KeyboardKeyData("123")
                    else -> KeyboardKeyData("ABC")
                }
                KeyboardKey(
                    data = symData,
                    onClick = {
                        resetKeyTapState()
                        onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                        symbolsLevel = when(symbolsLevel) { SymbolsLevel.NONE -> SymbolsLevel.MAIN; SymbolsLevel.MAIN -> SymbolsLevel.EXTENDED; SymbolsLevel.EXTENDED -> SymbolsLevel.NUMPAD; else -> SymbolsLevel.NONE }
                        isShifted = false
                        isCapsLock = false
                        shiftTapCount = 0
                    },
                    onSecondaryClick = {},
                    onDelete = onDelete,
                    modifier = Modifier.weight(actionWeight).height(keyHeight),
                    containerColor = currentKeyboardBg,
                    contentColor = currentContentColor,
                    activeColor = currentKeyActiveBg,
                    keyHeight = keyHeight,
                    fontFamily = currentFontFamily
                )

                if (showVirama) {
                    KeyboardKey(
                        data = KeyboardKeyData("္", ""),
                        onClick = { handleKeyTap(KeyboardKeyData("္", "")) },
                        onSecondaryClick = {},
                        onDelete = onDelete,
                        modifier = Modifier.weight(actionWeight).height(keyHeight),
                        containerColor = currentKeyBg,
                        contentColor = currentContentColor,
                        activeColor = currentKeyActiveBg,
                        keyHeight = keyHeight,
                        fontFamily = currentFontFamily
                    )
                }

                KeyboardIconKey(
                    icon = Icons.Rounded.Mic,
                    onClick = { resetKeyTapState(); onPlaySound(AudioManager.FX_KEYPRESS_STANDARD); onMicClick(currentLanguage) },
                    modifier = Modifier.weight(actionWeight).height(keyHeight),
                    containerColor = if (isListening) Color(0xFFE53935) else currentKeyboardBg,
                    contentColor = if (isListening) Color.White else currentContentColor,
                    activeColor = currentKeyActiveBg
                )
                
                Box(
                    modifier = Modifier
                        .weight(spaceWeight)
                        .height(keyHeight)
                        .clip(RoundedCornerShape(8.dp))
                        .background(currentKeyBg)
                        .clickable {
                            resetKeyTapState()
                            onPlaySound(AudioManager.FX_KEYPRESS_SPACEBAR)
                            if (symbolsLevel != SymbolsLevel.NONE) {
                                symbolsLevel = SymbolsLevel.NONE
                                isShifted = false
                            } else {
                                val now = System.currentTimeMillis()
                                if (enableDoubleTap && now - lastSpaceTapTime < 350L) {
                                    lastSpaceTapTime = 0L
                                    onDelete(1)
                                    onKeyClick(". ", currentLanguage)
                                } else {
                                    lastSpaceTapTime = now
                                    onKeyClick(" ", currentLanguage)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val spaceText = if (symbolsLevel == SymbolsLevel.MAIN) "#12" else if (symbolsLevel == SymbolsLevel.EXTENDED || symbolsLevel == SymbolsLevel.NUMPAD) "{}_" else "◄ ${currentLanguage.displayName} ►"
                    Text(spaceText, color = currentContentColor, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = currentFontFamily)
                    Icon(Icons.Rounded.Keyboard, null, tint = currentContentColor.copy(alpha = 0.4f), modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(10.dp))
                }
                
                val isNormalPeriod = (currentLanguage == KeyboardLanguage.ENGLISH || currentLanguage == KeyboardLanguage.WESTERN_PWO || currentLanguage == KeyboardLanguage.SGAW_KAREN || currentLanguage == KeyboardLanguage.THAI)
                val secondary = if (isNormalPeriod && symbolsLevel == SymbolsLevel.NONE) "," else ""
                val bottomDot = if (currentLanguage == KeyboardLanguage.EASTERN_PWO && symbolsLevel == SymbolsLevel.NONE) "ႋ" else "."
                KeyboardKey(
                    data = KeyboardKeyData(bottomDot, secondary),
                    onClick = { handleKeyTap(KeyboardKeyData(bottomDot, secondary)) },
                    onSecondaryClick = { secondaryText -> handleKeyTap(KeyboardKeyData(bottomDot, secondaryText), isSecondaryAction = true) },
                    onShowAccents = { mainText -> activeAccentPopupData = AccentPopupData(mainText, Accents.getAccents(mainText) ?: emptyList()) },
                    onDelete = onDelete,
                    modifier = Modifier.weight(actionWeight).height(keyHeight),
                    containerColor = currentKeyboardBg,
                    contentColor = currentContentColor,
                    activeColor = currentKeyActiveBg,
                    keyHeight = keyHeight,
                    fontFamily = currentFontFamily,
                    enableDoubleTap = enableDoubleTap,
                    currentLanguage = currentLanguage
                )
                KeyboardIconKey(Icons.AutoMirrored.Rounded.KeyboardReturn, { resetKeyTapState(); onPlaySound(AudioManager.FX_KEYPRESS_RETURN); onEnter() }, Modifier.weight(actionWeight).height(keyHeight), currentKeyboardBg, currentContentColor, currentActionKeyBg)
            }
        }
        AnimatedVisibility(visible = showNumpadOverlay, enter = fadeIn(), exit = fadeOut()) { Box(modifier = Modifier.matchParentSize().background(OverlayDim).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showNumpadOverlay = false }) }
        AnimatedVisibility(showNumpadOverlay, enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(), exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(), modifier = Modifier.align(Alignment.Center)) { NumpadOverlayContent(Modifier, { onKeyClick(it, currentLanguage) }, onDelete, onBackspace, { showNumpadOverlay = false }, currentLanguage, isDarkMode, currentFontFamily) }
        AnimatedVisibility(visible = showEmojiOverlay, enter = fadeIn(), exit = fadeOut()) { Box(modifier = Modifier.matchParentSize().background(OverlayDim).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showEmojiOverlay = false }) }
        AnimatedVisibility(showEmojiOverlay, enter = slideInVertically(initialOffsetY = { it }) + fadeIn(), exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) { EmojiOverlayContent({ emoji, lang -> onKeyClick(emoji, lang) }, onDelete, onBackspace, { showEmojiOverlay = false }, onPlaySound, isDarkMode) }
        AnimatedVisibility(visible = activeAccentPopupData != null, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(OverlayDim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { activeAccentPopupData = null }
            )
        }
        AnimatedVisibility(visible = activeAccentPopupData != null, enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(), exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(), modifier = Modifier.align(Alignment.Center)) {
            activeAccentPopupData?.let { popupData ->
                AccentPopupContent(
                    accentItems = popupData.items,
                    onSelect = { selectedChar ->
                        onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                        onKeyClick(selectedChar, currentLanguage)
                        resetShiftAfterKey()
                        activeAccentPopupData = null
                    },
                    onDismiss = { activeAccentPopupData = null },
                    isDarkMode = isDarkMode,
                    fontFamily = currentFontFamily
                )
            }
        }
    }
}

@Composable
fun SuggestionBar(
    suggestions: List<String>,
    onSuggestionClick: (String) -> Unit,
    isDarkMode: Boolean,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    if (suggestions.isEmpty()) return

    val barBg = if (isDarkMode) Color(0xFF1B1E22) else Color(0xFFE2E8F0)
    val chipBg = if (isDarkMode) Color(0xFF2C3035) else Color(0xFFFFFFFF)
    val textColor = if (isDarkMode) Color.White else Color.Black

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
        color = barBg,
        shape = RoundedCornerShape(8.dp)
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(suggestions) { suggestion ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSuggestionClick(suggestion) },
                    color = chipBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = suggestion,
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = fontFamily,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KeyboardRow(
    keys: List<KeyboardKeyData>,
    onKeyClick: (KeyboardKeyData) -> Unit,
    onSecondaryClick: (String) -> Unit,
    onShowAccents: ((String) -> Unit)? = null,
    onDelete: (count: Int) -> Unit = {},
    modifier: Modifier = Modifier,
    keyColor: Color = KeyDarkBg,
    contentColor: Color = Color.White,
    activeColor: Color = KeyActiveDarkBg,
    centered: Boolean = false,
    keyHeight: Dp = 52.dp,
    fontFamily: FontFamily = EPKFontFamily,
    enableDoubleTap: Boolean = true,
    currentLanguage: KeyboardLanguage = KeyboardLanguage.ENGLISH
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (centered && keys.size == 9) Spacer(modifier = Modifier.weight(0.5f))
        keys.forEach { key ->
            key(key.mainText + (key.secondaryText ?: "")) {
                KeyboardKey(
                    data = key,
                    onClick = { onKeyClick(key) },
                    onSecondaryClick = onSecondaryClick,
                    onShowAccents = onShowAccents,
                    onDelete = onDelete,
                    modifier = Modifier.weight(1f),
                    containerColor = keyColor,
                    contentColor = contentColor,
                    activeColor = activeColor,
                    keyHeight = keyHeight,
                    fontFamily = fontFamily,
                    enableDoubleTap = enableDoubleTap,
                    currentLanguage = currentLanguage
                )
            }
        }
        if (centered && keys.size == 9) Spacer(modifier = Modifier.weight(0.5f))
    }
}

@Composable
fun KeyboardKey(
    data: KeyboardKeyData,
    onClick: () -> Unit,
    onSecondaryClick: (String) -> Unit,
    onShowAccents: ((String) -> Unit)? = null,
    onDelete: (count: Int) -> Unit = {},
    modifier: Modifier = Modifier,
    containerColor: Color = KeyDarkBg,
    contentColor: Color = Color.White,
    activeColor: Color = KeyActiveDarkBg,
    keyHeight: Dp = 52.dp,
    fontFamily: FontFamily = EPKFontFamily,
    fontSize: TextUnit? = null,
    enableDoubleTap: Boolean = true,
    currentLanguage: KeyboardLanguage = KeyboardLanguage.ENGLISH
) {
    var isPressed by remember(data.mainText) { mutableStateOf(false) }
    var isLongPressTriggered by remember(data.mainText) { mutableStateOf(false) }

    LaunchedEffect(data.mainText) {
        isPressed = false
        isLongPressTriggered = false
    }

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnSecondaryClick by rememberUpdatedState(onSecondaryClick)
    val currentOnShowAccents by rememberUpdatedState(onShowAccents)

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isCompact = isLandscape || keyHeight < 44.dp
    val accents = Accents.getAccents(data.mainText)
    val hasAccents = !accents.isNullOrEmpty() && onShowAccents != null
    val hasSecondary = !data.secondaryText.isNullOrEmpty()

    Box(
        modifier = modifier.height(keyHeight),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(if (isPressed) activeColor else containerColor)
                .pointerInput(data.mainText, enableDoubleTap, hasSecondary, hasAccents) {
                    detectTapGestures(
                        onPress = {
                            try {
                                isPressed = true
                                isLongPressTriggered = false
                                tryAwaitRelease()
                            } finally {
                                isPressed = false
                                isLongPressTriggered = false
                            }
                        },
                        onTap = {
                            if (!isLongPressTriggered) {
                                currentOnClick()
                            }
                            isLongPressTriggered = false
                        },
                        onLongPress = if (hasAccents || hasSecondary) {
                            {
                                isLongPressTriggered = true
                                if (hasAccents) {
                                    currentOnShowAccents?.invoke(data.mainText)
                                } else {
                                    currentOnSecondaryClick(data.secondaryText ?: "")
                                }
                            }
                        } else null
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val mainFontSize = fontSize ?: if (data.mainText in listOf("🙏", "☀️", "🌜", "✅", "❌")) {
                if (isCompact) 22.sp else 26.sp
            } else if (data.mainText == "ESC" || data.mainText == "⇥") {
                if (isCompact) 12.sp else 14.sp
            } else if (data.mainText in listOf("ရှ", "ၩ့", "ၪ့", "ၫ့", "ရွှ", "ရှု", "ရှူ", "ဖျိၩ့")) {
                if (isCompact) 16.sp else 20.sp
            } else if (data.mainText.length >= 3) {
                if (isCompact) 13.sp else 15.sp
            } else if (data.mainText.length > 1) {
                if (isCompact) 14.sp else 17.sp
            } else {
                if (isCompact) 17.sp else 21.sp
            }

            if (hasSecondary) {
                val secText = data.secondaryText
                val secLen = secText.length
                val isSkyBlueIcon = secText in listOf("❓")
                val isGreenIcon = secText in listOf("✅", "☀️", "🌜", "🙏", "🥰", "😔", "🤩")
                val isRedIcon = secText in listOf("❌")
                val secondaryColor = if (isSkyBlueIcon) Color(0xFF29B6F6) else if (isGreenIcon) Color(0xFF81C784) else if (isRedIcon) Color(0xFFE57373) else contentColor.copy(alpha = 0.55f)

                val secFontSize = if (secLen >= 5) {
                    if (isCompact) 5.5.sp else 6.5.sp
                } else if (secLen >= 3) {
                    if (isCompact) 6.5.sp else 7.5.sp
                } else if (secLen == 2) {
                    if (isCompact) 7.5.sp else 8.5.sp
                } else {
                    if (isCompact) 8.sp else 9.5.sp
                }

                Text(
                    text = formatForDisplay(secText),
                    color = secondaryColor,
                    fontSize = secFontSize,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 1.dp, end = 2.dp),
                    fontFamily = fontFamily,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )

                Text(
                    text = formatForDisplay(data.mainText),
                    color = contentColor,
                    fontSize = mainFontSize,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = if (isCompact) 2.dp else 3.dp,
                            start = 2.dp,
                            end = if (secLen >= 2) 4.dp else 2.dp
                        ),
                    maxLines = 1,
                    softWrap = false
                )
            } else {
                Text(
                    text = formatForDisplay(data.mainText),
                    color = contentColor,
                    fontSize = mainFontSize,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        if (isPressed && (data.mainText.length == 1 || data.mainText in listOf("ရှ", "ၩ့", "ၪ့", "ၫ့", "ဖျိၩ့", "မွဲ", "ရွှ", "ရှု", "ရှူ")) && data.mainText != " ") {
            val popupText = if (isLongPressTriggered && !data.secondaryText.isNullOrEmpty()) data.secondaryText else data.mainText
            val popupFontSize = if (popupText.length >= 4) {
                if (isLandscape) 14.sp else 18.sp
            } else if (popupText.length >= 2) {
                if (isLandscape) 18.sp else 22.sp
            } else {
                if (isLandscape) 26.sp else 34.sp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = if (isLandscape) (-46).dp else (-56).dp)
                    .size(
                        width = if (isLandscape) 44.dp else 52.dp,
                        height = if (isLandscape) 48.dp else 58.dp
                    )
                    .shadow(8.dp, RoundedCornerShape(10.dp))
                    .background(activeColor, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    formatForDisplay(popupText),
                    color = contentColor,
                    fontSize = popupFontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun KeyboardIconKey(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = KeyDarkBg,
    contentColor: Color = Color.White,
    activeColor: Color = KeyActiveDarkBg,
    isBackspace: Boolean = false,
    onLongPress: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var isPressed by remember(icon) { mutableStateOf(false) }

    LaunchedEffect(icon) {
        isPressed = false
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isPressed) activeColor else containerColor)
            .pointerInput(icon, onClick, isBackspace, onLongPress) {
                detectTapGestures(
                    onPress = {
                        try {
                            isPressed = true
                            if (isBackspace) {
                                val job = scope.launch {
                                    delay(350.milliseconds)
                                    while (isPressed) {
                                        onLongPress()
                                        delay(50.milliseconds)
                                    }
                                }
                                tryAwaitRelease()
                                job.cancel()
                            } else {
                                tryAwaitRelease()
                            }
                        } finally {
                            isPressed = false
                        }
                    },
                    onTap = { onClick() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = contentColor, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun EmojiOverlayContent(
    onEmojiClick: (String, KeyboardLanguage) -> Unit,
    onDelete: (count: Int) -> Unit = {},
    onBackspace: () -> Unit = { onDelete(1) },
    onClose: () -> Unit,
    onPlaySound: (effectType: Int) -> Unit = {},
    isDarkMode: Boolean
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val bgColor = if (isDarkMode) Color(0xFF1E2124) else Color(0xFFE5E7EB)
    val contentColor = if (isDarkMode) Color.White else Color.Black
    val keyBg = if (isDarkMode) KeyDarkBg else KeyLightBg
    val actionKeyBg = if (isDarkMode) ActionKeyDarkBg else ActionKeyLightBg
    val activeColor = if (isDarkMode) KeyActiveDarkBg else KeyActiveLightBg

    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val categories = KeyboardLayouts.EmojiCategories

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isLandscape) 220.dp else 340.dp)
            .shadow(16.dp, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = if (isLandscape) 4.dp else 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    categories.forEachIndexed { index, cat ->
                        val isSelected = index == selectedCategoryIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isLandscape) 32.dp else 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) activeColor else Color.Transparent)
                                .clickable {
                                    onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                                    selectedCategoryIndex = index
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(cat.icon, fontSize = if (isLandscape) 18.sp else 20.sp)
                        }
                    }
                }
                IconButton(
                    onClick = {
                        onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                        onClose()
                    },
                    modifier = Modifier.size(if (isLandscape) 32.dp else 38.dp)
                ) {
                    Icon(Icons.Rounded.Close, null, tint = contentColor)
                }
            }

            AnimatedContent(
                targetState = selectedCategoryIndex,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { width -> width } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { width -> -width } + fadeOut(tween(200)))
                    } else {
                        (slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { width -> -width } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { width -> width } + fadeOut(tween(200)))
                    }
                },
                label = "EmojiCategoryPageTransition",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { targetIndex ->
                val cat = categories.getOrElse(targetIndex) { categories[0] }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isLandscape) 12 else 8),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    gridItems(cat.emojis) { emoji ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(keyBg)
                                .clickable {
                                    onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                                    onEmojiClick(emoji, KeyboardLanguage.ENGLISH)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (emoji == "karen_flag") {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_karen_flag),
                                    contentDescription = "Karen Flag",
                                    modifier = Modifier
                                        .padding(3.dp)
                                        .fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Text(emoji, fontSize = if (isLandscape) 20.sp else 24.sp)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.5f)
                        .height(if (isLandscape) 36.dp else 44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(actionKeyBg)
                        .clickable {
                            onPlaySound(AudioManager.FX_KEYPRESS_STANDARD)
                            onClose()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("ABC", color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Box(
                    modifier = Modifier
                        .weight(4.0f)
                        .height(if (isLandscape) 36.dp else 44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(keyBg)
                        .clickable {
                            onPlaySound(AudioManager.FX_KEYPRESS_SPACEBAR)
                            onEmojiClick(" ", KeyboardLanguage.ENGLISH)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Space", color = contentColor.copy(alpha = 0.6f), fontSize = 14.sp)
                }

                KeyboardIconKey(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    onClick = {
                        onPlaySound(AudioManager.FX_KEYPRESS_DELETE)
                        onBackspace()
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(if (isLandscape) 36.dp else 44.dp),
                    containerColor = actionKeyBg,
                    contentColor = contentColor,
                    activeColor = activeColor,
                    isBackspace = true,
                    onLongPress = {
                        onPlaySound(AudioManager.FX_KEYPRESS_DELETE)
                        onBackspace()
                    }
                )
            }
        }
    }
}

@Composable
fun NumpadOverlayContent(modifier: Modifier = Modifier, onKeyClick: (String) -> Unit, onDelete: (count: Int) -> Unit = {}, onBackspace: () -> Unit = { onDelete(1) }, onClose: () -> Unit, currentLanguage: KeyboardLanguage, isDarkMode: Boolean, fontFamily: FontFamily = EPKFontFamily) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val bgColor = if (isDarkMode) Color(0xFF1E2124) else Color(0xFFE5E7EB)
    val contentColor = if (isDarkMode) Color.White else Color.Black
    val keyBg = if (isDarkMode) KeyDarkBg else KeyLightBg
    val actionKeyBg = if (isDarkMode) ActionKeyDarkBg else ActionKeyLightBg
    val activeColor = if (isDarkMode) KeyActiveDarkBg else KeyActiveLightBg
    val numHeight = if(isLandscape) 48.dp else 62.dp
    val numpadLayout = when (currentLanguage) { KeyboardLanguage.ENGLISH -> KeyboardLayouts.NumpadEnglish; KeyboardLanguage.THAI -> KeyboardLayouts.NumpadEnglish; KeyboardLanguage.BURMESE -> KeyboardLayouts.NumpadBurmese; KeyboardLanguage.SGAW_KAREN -> KeyboardLayouts.NumpadSgawKaren; KeyboardLanguage.EASTERN_PWO -> KeyboardLayouts.NumpadEasternPwo; else -> KeyboardLayouts.NumpadWesternPwo }
    Surface(modifier = modifier.width(if (currentLanguage != KeyboardLanguage.ENGLISH) (if(isLandscape) 420.dp else 360.dp) else (if(isLandscape) 360.dp else 320.dp)).wrapContentHeight().shadow(24.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)), color = bgColor, tonalElevation = 12.dp) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { 
            numpadLayout.forEach { row -> 
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) { 
                    row.forEach { key -> 
                        when (key.mainText) { 
                            "BACKSPACE" -> KeyboardIconKey(Icons.AutoMirrored.Rounded.Backspace, { onBackspace() }, Modifier.weight(1f).height(numHeight), actionKeyBg, contentColor, activeColor, true, { onBackspace() }) 
                            "CLOSE" -> KeyboardIconKey(Icons.Rounded.KeyboardDoubleArrowDown, onClose, Modifier.weight(1f).height(numHeight), actionKeyBg, contentColor, activeColor) 
                            "" -> Spacer(Modifier.weight(1f).height(numHeight)) 
                            else -> {
                                val isEPK = currentLanguage == KeyboardLanguage.EASTERN_PWO
                                val isDigit = key.mainText.codePointCount(0, key.mainText.length) == 1
                                val fontSize = if (isDigit) {
                                    if (isEPK) (if(isLandscape) 26.sp else 32.sp) else (if(isLandscape) 20.sp else 26.sp)
                                } else {
                                    if (isEPK) (if(isLandscape) 15.sp else 18.sp) else (if(isLandscape) 13.sp else 15.sp)
                                }
                                val typedText = when (key.mainText) {
                                    "🙏" -> if (currentLanguage == KeyboardLanguage.WESTERN_PWO) "ဆၧခိးဆၧတၩ" else "အှ်ဆံင်းလာႋဆာ်"
                                    else -> key.mainText
                                }
                                KeyboardKey(
                                    data = key,
                                    onClick = { onKeyClick(typedText) },
                                    onSecondaryClick = { secondary -> onKeyClick(secondary) },
                                    onDelete = onDelete,
                                    modifier = Modifier.weight(1f).height(numHeight),
                                    containerColor = keyBg,
                                    contentColor = contentColor,
                                    activeColor = activeColor,
                                    keyHeight = numHeight,
                                    fontFamily = fontFamily,
                                    fontSize = fontSize,
                                    enableDoubleTap = currentLanguage != KeyboardLanguage.ENGLISH,
                                    currentLanguage = currentLanguage
                                )
                            }
                        } 
                    } 
                } 
            } 
        }
    }
}

@Composable
fun AccentPopupContent(
    accentItems: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    isDarkMode: Boolean,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    val cardBg = if (isDarkMode) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val buttonBg = if (isDarkMode) Color(0xFF3A3A3C) else Color(0xFFFFFFFF)
    val contentColor = if (isDarkMode) Color.White else Color.Black
    val selectedColor = Color(0xFF2196F3)

    var selectedIndex by remember { mutableIntStateOf(-1) }

    Box(
        modifier = modifier
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        val total = accentItems.size
        if (total > 6) {
            val half = (total + 1) / 2
            val topRow = accentItems.take(half)
            val bottomRow = accentItems.drop(half)

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    topRow.forEachIndexed { idx, item ->
                        val isSel = selectedIndex == idx
                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) selectedColor else buttonBg)
                                .clickable {
                                    selectedIndex = idx
                                    onSelect(item)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatForDisplay(item),
                                color = if (isSel) Color.White else contentColor,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bottomRow.forEachIndexed { idx, item ->
                        val actualIdx = half + idx
                        val isSel = selectedIndex == actualIdx
                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) selectedColor else buttonBg)
                                .clickable {
                                    selectedIndex = actualIdx
                                    onSelect(item)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatForDisplay(item),
                                color = if (isSel) Color.White else contentColor,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                accentItems.forEachIndexed { idx, item ->
                    val isSel = selectedIndex == idx
                    Box(
                        modifier = Modifier
                            .size(width = 46.dp, height = 50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) selectedColor else buttonBg)
                            .clickable {
                                selectedIndex = idx
                                onSelect(item)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatForDisplay(item),
                            color = if (isSel) Color.White else contentColor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }
    }
}
