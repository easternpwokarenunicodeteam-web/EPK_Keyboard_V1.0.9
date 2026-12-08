package com.EPKUT.epkkeyboard

import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.provider.Settings
import android.util.Log
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.KeyCharacterMap
import android.content.ClipData
import android.content.ClipDescription
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File
import java.io.FileOutputStream
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.*
import androidx.savedstate.*
import com.EPKUT.epkkeyboard.suggestions.EasternPwoKarenSuggestions
import com.EPKUT.epkkeyboard.suggestions.EnglishSuggestions
import com.EPKUT.epkkeyboard.ui.KeyboardLanguage
import com.EPKUT.epkkeyboard.ui.KeyboardScreen
import com.EPKUT.epkkeyboard.ui.theme.EPKKeyboardTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class EPKInputMethodService : InputMethodService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private lateinit var settingsManager: SettingsManager
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val _viewModelStore = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    private var isPrefixWaiting: Boolean = false
    private var prefixWaitingCount: Int = 0
    private var prefixWaitingMarks: String = ""
    private var isVirtualExtraE: Boolean = false
    private var isPrefixMarkTypedBeforeConsonant: Boolean = false
    private var wasPrefixAttachedFromWaiting: Boolean = false
    private var isSendingSyntheticBackspace: Boolean = false
    private var lastCommittedCodePoints: Int = 1
    private var suggestionJob: Job? = null

    private fun isValidESuffixPair(baseC: Char, incomingC: Char?, hasMedial: Boolean = false, beforeText: String = ""): Boolean {
        if (incomingC == null) return false
        if (!isMyanmarConsonant(incomingC.toString())) return false
        val b = baseC
        val inc = incomingC
        if (wasPrefixAttachedFromWaiting && !(b == '\u1005' && inc == '\u1000') && !(b == '\u1019' && inc == '\u1014')) return false

        if (b == '\u1014' && (inc == '\u101C' || inc == '\u1000' || inc == '\u1001' || inc == '\u1015' || inc == '\u1019')) return false
        if (b == '\u1005' && inc == '\u1001') return false
        if (b == '\u1007' && inc == '\u1019') return false
        if (b == '\u1021' && (inc in '\u105A'..'\u105D' || inc == '\u106F' || inc == '\u1070')) return false
        if (b == '\u101B' && inc == '\u101D') return false
        if ((inc == '\u1014' || inc == '\u1015') && beforeText.endsWith("\u1021\u1019\u1031")) return false
        if (beforeText.endsWith("\u1021\u1014\u1031")) return false
        if (beforeText.endsWith("\u1010\u103D\u1031")) return false
        if (beforeText.endsWith("\u1001\u103C\u1031")) return false
        if (b == '\u101E' && inc == '\u101D') return false

        if (hasMedial) {
            val eIdx = beforeText.lastIndexOf('\u1031')
            if (eIdx > 0) {
                val charBeforeE = beforeText[eIdx - 1]
                if (charBeforeE == '\u103B' || charBeforeE == '\u103C' || charBeforeE == '\u103D' || (charBeforeE in '\u105E'..'\u1060') || charBeforeE == '\u1082') {
                    return false
                }
            }
            return true
        }

        return true
    }

    val activeLanguageState = MutableStateFlow(KeyboardLanguage.EASTERN_PWO)
    val suggestionsState = MutableStateFlow<List<String>>(emptyList())
    val isListeningState = MutableStateFlow(false)
    private var speechRecognizer: SpeechRecognizer? = null
    private val keepSoftKeyboardVisibleState = MutableStateFlow(true)
    private val isTapSoundEnabledState = MutableStateFlow(false)
    private var soundPool: SoundPool? = null
    private var clickSoundId: Int = 0
    private var isSoundPoolLoaded: Boolean = false
    private var currentAvailableLanguages: List<KeyboardLanguage> = emptyList()

    private fun startVoiceInput(language: KeyboardLanguage) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(this, VoicePermissionActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            Toast.makeText(this, "Microphone permission required for voice typing", Toast.LENGTH_SHORT).show()
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Voice recognition is not available on this device", Toast.LENGTH_SHORT).show()
            return
        }

        stopVoiceInput()

        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListeningState.value = true
                }

                override fun onBeginningOfSpeech() {
                    isListeningState.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListeningState.value = false
                }

                override fun onError(error: Int) {
                    isListeningState.value = false
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                        SpeechRecognizer.ERROR_NETWORK -> "Network error"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                        SpeechRecognizer.ERROR_NO_MATCH -> null
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
                        SpeechRecognizer.ERROR_SERVER -> "Server error"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
                        else -> "Speech recognition error"
                    }
                    message?.let {
                        Toast.makeText(this@EPKInputMethodService, it, Toast.LENGTH_SHORT).show()
                    }
                    stopVoiceInput()
                }

                override fun onResults(results: Bundle?) {
                    isListeningState.value = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val spokenText = matches[0]
                        if (!spokenText.isNullOrEmpty()) {
                            currentInputConnection?.commitText(spokenText, 1)
                            updateSuggestions()
                        }
                    }
                    stopVoiceInput()
                }

                override fun onPartialResults(partialResults: Bundle?) {}

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val langTag = when (language) {
                KeyboardLanguage.ENGLISH -> "en-US"
                KeyboardLanguage.THAI -> "th-TH"
                KeyboardLanguage.BURMESE -> "my-MM"
                KeyboardLanguage.EASTERN_PWO,
                KeyboardLanguage.WESTERN_PWO,
                KeyboardLanguage.SGAW_KAREN -> "my-MM"
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            }

            recognizer.startListening(intent)
            isListeningState.value = true
        } catch (e: Exception) {
            isListeningState.value = false
            Toast.makeText(this, "Failed to start voice typing: ${e.message}", Toast.LENGTH_SHORT).show()
            stopVoiceInput()
        }
    }

    private fun stopVoiceInput() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
        isListeningState.value = false
    }

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = _viewModelStore

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        settingsManager = SettingsManager(this)
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        lifecycleScope.launch {
            settingsManager.keepSoftKeyboardVisible.collect {
                keepSoftKeyboardVisibleState.value = it
            }
        }
        lifecycleScope.launch {
            settingsManager.isTapSoundEnabled.collect { enabled ->
                isTapSoundEnabledState.value = enabled
                if (enabled) {
                    initSoundPool()
                }
            }
        }
        lifecycleScope.launch {
            settingsManager.selectedLanguages.collect { langs ->
                currentAvailableLanguages = langs
                if (activeLanguageState.value !in langs && langs.isNotEmpty()) {
                    activeLanguageState.value = langs.first()
                    updateSuggestions()
                }
            }
        }
        lifecycleScope.launch {
            activeLanguageState.collect {
                updateSuggestions()
            }
        }
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            
            setViewTreeLifecycleOwner(this@EPKInputMethodService)
            setViewTreeViewModelStoreOwner(this@EPKInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@EPKInputMethodService)

            val content: @Composable () -> Unit = {
                val activeLang by activeLanguageState.collectAsState()
                val suggestions by suggestionsState.collectAsState()
                val isListening by isListeningState.collectAsState()
                val selectedLanguages by settingsManager.selectedLanguages.collectAsState(initial = emptyList())
                val isAppDarkMode by settingsManager.isAppDarkMode.collectAsState(initial = false)

                EPKKeyboardTheme(darkTheme = isAppDarkMode) {
                    KeyboardScreen(
                        activeLanguage = activeLang,
                        suggestions = suggestions,
                        isListening = isListening,
                        onSuggestionClick = { word ->
                            handleSuggestionClick(word)
                        },
                        onKeyClick = { text, lang ->
                            val insertedCount: Int
                            if (text == "karen_flag") {
                                if (!commitKarenFlagImage()) {
                                    copyKarenFlagToClipboard()
                                    currentInputConnection?.commitText("[Karen Flag]", 1)
                                }
                                insertedCount = 1
                                lastCommittedCodePoints = 1
                            } else if (lang == KeyboardLanguage.ENGLISH || lang == KeyboardLanguage.THAI) {
                                currentInputConnection?.commitText(text, 1)
                                insertedCount = if (text.isNotEmpty()) text.codePointCount(0, text.length) else 1
                                lastCommittedCodePoints = insertedCount
                            } else {
                                handleSmartMyanmarTyping(text, lang)
                                insertedCount = lastCommittedCodePoints
                            }
                            updateSuggestions()
                            insertedCount
                        },
                        onDelete = { count ->
                            deleteCodePoints(count)
                            lastCommittedCodePoints = 1
                            updateSuggestions()
                        },
                        onBackspace = {
                            handleBackspace()
                            lastCommittedCodePoints = 1
                            updateSuggestions()
                        },
                        onEnter = {
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            currentInputConnection?.apply {
                                sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                                sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                            }
                            updateSuggestions()
                        },
                        onSettingsClick = {
                            startActivity(Intent(this@EPKInputMethodService, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            })
                        },
                        onPaste = {
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            (getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager)?.primaryClip?.getItemAt(0)?.text?.let {
                                currentInputConnection?.commitText(it, 1)
                            }
                            updateSuggestions()
                        },
                        onPlaySound = { effectType ->
                            playKeyClickSound(effectType)
                        },
                        onMicClick = { lang ->
                            if (isListeningState.value) {
                                stopVoiceInput()
                            } else {
                                startVoiceInput(lang)
                            }
                        },
                        onLanguageChanged = { lang ->
                            activeLanguageState.value = lang
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            prefixWaitingMarks = ""
                            updateSuggestions()
                            Toast.makeText(this@EPKInputMethodService, "Language: ${lang.displayName}", Toast.LENGTH_SHORT).show()
                        },
                        availableLanguages = selectedLanguages
                    )
                }
            }
            setContent(content)
        }
    }

    private fun initSoundPool() {
        if (soundPool != null) return
        try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(audioAttributes)
                .build()
            soundPool?.setOnLoadCompleteListener { _, _, status ->
                if (status == 0) {
                    isSoundPoolLoaded = true
                }
            }
            clickSoundId = soundPool?.load(this, R.raw.key_click, 1) ?: 0
        } catch (e: Exception) {
            Log.e("EPKInputMethodService", "Error initializing SoundPool", e)
        }
    }

    private fun releaseSoundPool() {
        try {
            soundPool?.release()
            soundPool = null
            isSoundPoolLoaded = false
        } catch (e: Exception) {
            Log.e("EPKInputMethodService", "Error releasing SoundPool", e)
        }
    }

    private fun playFallbackClickSound() {
        if (soundPool == null) {
            initSoundPool()
        }
        if (isSoundPoolLoaded && clickSoundId != 0) {
            soundPool?.play(clickSoundId, 0.5f, 0.5f, 1, 0, 1.0f)
        }
    }

    private fun playKeyClickSound(effectType: Int = AudioManager.FX_KEYPRESS_STANDARD) {
        if (!isTapSoundEnabledState.value) return

        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        val isSystemSoundEffectsEnabled = try {
            Settings.System.getInt(contentResolver, Settings.System.SOUND_EFFECTS_ENABLED, 1) != 0
        } catch (_: Exception) {
            true
        }

        val systemVolume = audioManager?.getStreamVolume(AudioManager.STREAM_SYSTEM) ?: 0

        if (isSystemSoundEffectsEnabled && systemVolume > 0 && audioManager != null) {
            try {
                audioManager.playSoundEffect(effectType, 0.5f)
            } catch (_: Exception) {
                playFallbackClickSound()
            }
        } else {
            playFallbackClickSound()
        }
    }

    private fun getOrCreateKarenFlagFile(): File? {
        val imageFile = File(cacheDir, "karen_flag.png")
        if (!imageFile.exists() || imageFile.length() == 0L) {
            try {
                val bitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_karen_flag)
                    ?: return null
                FileOutputStream(imageFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            } catch (e: Exception) {
                Log.e("EPKInputMethodService", "Error decoding/saving Karen flag image", e)
                return null
            }
        }
        return imageFile
    }

    private fun copyKarenFlagToClipboard() {
        try {
            val imageFile = getOrCreateKarenFlagFile() ?: return
            val contentUri: Uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                imageFile
            )
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newUri(contentResolver, "Karen Flag", contentUri)
            clipboard?.setPrimaryClip(clip)
            Toast.makeText(this, "Karen flag image copied to clipboard! Long-press to paste.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("EPKInputMethodService", "Error copying Karen flag to clipboard", e)
        }
    }

    private fun commitKarenFlagImage(): Boolean {
        val ic = currentInputConnection ?: return false
        val editorInfo = currentInputEditorInfo ?: return false

        val mimeTypes = EditorInfoCompat.getContentMimeTypes(editorInfo)
        var hasImageSupport = false
        for (mimeType in mimeTypes) {
            if (ClipDescription.compareMimeTypes(mimeType, "image/png") ||
                ClipDescription.compareMimeTypes(mimeType, "image/*") ||
                ClipDescription.compareMimeTypes(mimeType, "image/jpeg")
            ) {
                hasImageSupport = true
                break
            }
        }

        val imageFile = getOrCreateKarenFlagFile() ?: return false

        if (!hasImageSupport) {
            return false
        }

        return try {
            val contentUri: Uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                imageFile
            )

            try {
                grantUriPermission(
                    editorInfo.packageName,
                    contentUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                Log.w("EPKInputMethodService", "Could not grantUriPermission to ${editorInfo.packageName}", e)
            }

            val inputContentInfo = InputContentInfoCompat(
                contentUri,
                ClipDescription("Karen Flag", arrayOf("image/png")),
                null
            )

            val flags = InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION

            InputConnectionCompat.commitContent(ic, editorInfo, inputContentInfo, flags, null)
        } catch (e: Exception) {
            Log.e("EPKInputMethodService", "Error committing Karen flag content", e)
            false
        }
    }

    private fun cycleNextLanguage() {
        val langs = currentAvailableLanguages.ifEmpty {
            listOf(KeyboardLanguage.ENGLISH, KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO, KeyboardLanguage.WESTERN_PWO, KeyboardLanguage.SGAW_KAREN, KeyboardLanguage.THAI)
        }
        val currentIdx = langs.indexOf(activeLanguageState.value)
        val nextIdx = if (currentIdx == -1) 0 else (currentIdx + 1) % langs.size
        val nextLang = langs[nextIdx]

        activeLanguageState.value = nextLang
        isPrefixWaiting = false
        prefixWaitingCount = 0

        Toast.makeText(this, "Language: ${nextLang.displayName}", Toast.LENGTH_SHORT).show()
        playKeyClickSound()
    }

    override fun onEvaluateInputViewShown(): Boolean {
        val config = resources.configuration
        if (config.keyboard != Configuration.KEYBOARD_NOKEYS) {
            return keepSoftKeyboardVisibleState.value
        }
        return super.onEvaluateInputViewShown()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateInputViewShown()
    }

    private fun isMyanmarPrefixMark(c: Char): Boolean {
        return c == '\u1031' || c == '\u1082'
    }

    private fun isMyanmarMedial(c: Char): Boolean {
        val rank = getMyanmarRank(c)
        return rank in 3..6
    }

    private fun getUnattachedWaitingRunAndDeleteLen(before: String, incomingConsonant: String? = null, lang: KeyboardLanguage = activeLanguageState.value): Pair<String, Int> {
        if (!isPrefixWaiting && !before.endsWith('\u1031') && !before.endsWith('\u1082')) {
            return Pair("", 0)
        }
        val asatIdx = before.lastIndexOf('\u103A')
        if (asatIdx >= 0 && asatIdx < before.length - 1) {
            val charBeforeAsat = if (asatIdx >= 1) before[asatIdx - 1] else null
            val isMedialBeforeAsat = charBeforeAsat != null && (isMyanmarMedial(charBeforeAsat) || getMyanmarRank(charBeforeAsat) in 3..6)
            if (!isMedialBeforeAsat) {
                val afterAsat = before.substring(asatIdx + 1)
                if (afterAsat.all { it == '\u1031' || it == '\u1082' || isMyanmarMedial(it) }) {
                    return Pair(afterAsat, afterAsat.length)
                }
            }
        }

        var trailingPrefixMarks = ""
        var i = before.length - 1

        var foundE = false
        while (i >= 0) {
            val c = before[i]
            if (c == '\u1031' || c == '\u1082') {
                foundE = true
                trailingPrefixMarks = c + trailingPrefixMarks
                i--
            } else if (!foundE && isPrefixWaiting && (isMyanmarMedial(c) || prefixWaitingMarks.contains(c))) {
                trailingPrefixMarks = c + trailingPrefixMarks
                i--
            } else {
                break
            }
        }

        // If before ends with ZWNJ + E (e.g. က‌ေ), do not reorder E away from ZWNJ
        if (i >= 0 && before[i] == '\u200C') {
            return Pair("", 0)
        }

        if (trailingPrefixMarks.isEmpty()) {
            val virtualRun = if (isPrefixWaiting) prefixWaitingMarks else ""
            return Pair(virtualRun, 0)
        }

        if (before.isEmpty()) return Pair("", 0)

        if (i >= 0 && before[i] == '\u103A') {
            val charBeforeAsat = if (i >= 1) before[i - 1] else null
            val isMedialBeforeAsat = charBeforeAsat != null && (isMyanmarMedial(charBeforeAsat) || getMyanmarRank(charBeforeAsat) in 3..6)
            val maxEToKeep = if (isMedialBeforeAsat) 1 else 0
            var keptE = 0
            val unattachedFromTrailing = StringBuilder()
            for (pm in trailingPrefixMarks) {
                if (pm == '\u1031' || pm == '\u1082') {
                    if (keptE < maxEToKeep) {
                        keptE++
                    } else {
                        unattachedFromTrailing.append(pm)
                    }
                } else {
                    unattachedFromTrailing.append(pm)
                }
            }
            val deleteLen = unattachedFromTrailing.length
            return Pair(unattachedFromTrailing.toString(), deleteLen)
        }

        val charBeforeRun = if (i >= 0) before[i] else null
        val rankBefore = if (charBeforeRun != null) getMyanmarRank(charBeforeRun) else 0

        if (rankBefore !in 1..6) {
            return Pair(trailingPrefixMarks, trailingPrefixMarks.length)
        }

        var cIdx = i
        while (cIdx >= 0) {
            if (isMyanmarConsonant(before[cIdx].toString())) break
            cIdx--
        }

        if (cIdx < 0) {
            return Pair(trailingPrefixMarks, trailingPrefixMarks.length)
        }

        var hasBaseConsonantMedial = false
        for (k in cIdx + 1..i) {
            val c = before[k]
            if (c == '\u103B' || c == '\u103C' || c in '\u105E'..'\u1060' || c == '\u1082' || c == '\u103D' || c == '\u103E') {
                hasBaseConsonantMedial = true
                break
            }
        }

        val baseConsonant = before[cIdx]

        var hasEBeforeConsonant = false
        if (cIdx >= 1) {
            var k = cIdx - 1
            while (k >= 0 && isMyanmarPrefixMark(before[k])) {
                if (before[k] == '\u1031') {
                    val hasConsonantBeforeK = before.take(k).any { isMyanmarConsonant(it.toString()) }
                    if (!hasConsonantBeforeK) {
                        hasEBeforeConsonant = true
                        break
                    }
                }
                k--
            }
        }

        val totalECount = trailingPrefixMarks.count { it == '\u1031' || it == '\u1082' } + 
            (if (trailingPrefixMarks.isEmpty() && isPrefixWaiting) prefixWaitingMarks.count { it == '\u1031' || it == '\u1082' } else 0)
        val incomingC = incomingConsonant?.getOrNull(0)
        val isStandaloneBasePrefix = baseConsonant == '\u1019' || baseConsonant == '\u1021' || (lang == KeyboardLanguage.EASTERN_PWO && (baseConsonant in '\u105A'..'\u105C' || baseConsonant == '\u106F' || baseConsonant == '\u1070'))
        val hasTrailingConsonantMedials = cIdx < i - 1 && (cIdx + 1 until i).any { isMyanmarMedial(before[it]) }
        val allowTrailingMedials = incomingC == '\u101D' || incomingC == '\u1014' || isStandaloneBasePrefix || isPrefixMarkTypedBeforeConsonant
        val isESuffixTarget = (!hasTrailingConsonantMedials || allowTrailingMedials) && isValidESuffixPair(baseC = baseConsonant, incomingC = incomingC, hasMedial = hasBaseConsonantMedial, beforeText = before)

        val maxEToKeep = if (hasEBeforeConsonant || totalECount > 1) {
            1
        } else if (isESuffixTarget) {
            0
        } else {
            1
        }

        var keptE = 0
        val unattachedFromTrailing = StringBuilder()
        for (pm in trailingPrefixMarks) {
            when (pm) {
                '\u1031' -> {
                    if (keptE < maxEToKeep) {
                        keptE++
                    } else {
                        unattachedFromTrailing.append(pm)
                    }
                }
                else -> unattachedFromTrailing.append(pm)
            }
        }

        val deleteLen = unattachedFromTrailing.length
        val virtualRun = if (unattachedFromTrailing.isEmpty() && isPrefixWaiting && maxEToKeep == 0) prefixWaitingMarks else ""
        val unattached = unattachedFromTrailing.toString() + virtualRun

        return Pair(unattached, deleteLen)
    }

    /**
     * Handles standard Myanmar script typing logic (Unicode logical order).
     * Automatically reorders characters typed in visual order (e.g., typing 'ေ' first) 
     * to their correct Unicode positions.
     */
    fun handleSmartMyanmarTyping(text: String, lang: KeyboardLanguage = activeLanguageState.value) {
        val ic = currentInputConnection ?: return
        if (text.isEmpty()) return

        val isWesternPwoOrSgaw = lang == KeyboardLanguage.WESTERN_PWO || lang == KeyboardLanguage.SGAW_KAREN

        if (text.length > 1) {
            val textLenBefore = ic.getTextBeforeCursor(50, 0)?.length ?: 0
            val fixedText = if (isWesternPwoOrSgaw) text.replace('\u102C', '\u102B') else fixPhaAa(text)
            for (c in fixedText) {
                handleSmartMyanmarTyping(c.toString(), lang)
            }
            val textAfter = ic.getTextBeforeCursor(50, 0)?.toString() ?: ""
            val diffLen = (textAfter.length - textLenBefore).coerceAtLeast(0)
            val defaultCount = if (fixedText.isNotEmpty()) fixedText.codePointCount(0, fixedText.length) else 1
            val calculated = if (diffLen > 0) textAfter.takeLast(diffLen).codePointCount(0, diffLen) else defaultCount
            lastCommittedCodePoints = if (calculated <= 0) defaultCount else calculated
            return
        }

        val textLenBefore = ic.getTextBeforeCursor(20, 0)?.length ?: 0
        val sanitizedText = if (isWesternPwoOrSgaw) text.replace('\u102C', '\u102B') else fixPhaAa(text)

        val beforeForPrefix = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
        val lastChar = if (beforeForPrefix.isNotEmpty()) beforeForPrefix.last() else null
        val isAtSyllableStart = lastChar == null || lastChar == ' ' || lastChar == '၊' || lastChar == '။' || lastChar == '\u1038'

        val isPrefixMark = sanitizedText[0] == '\u1031' || sanitizedText[0] == '\u1082' || ((isPrefixWaiting || isAtSyllableStart) && isMyanmarMedial(sanitizedText[0]))

        if (isPrefixMark) {
            val beforeText = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
            val lastC = beforeText.lastOrNull()
            if (lastC != null && (isMyanmarConsonant(lastC.toString()) || (!isPrefixWaiting && isMyanmarMedial(lastC)))) {
                isPrefixWaiting = false
                prefixWaitingMarks = ""
                isPrefixMarkTypedBeforeConsonant = false
                ic.commitText(sanitizedText, 1)
                lastCommittedCodePoints = 1
                return
            }

            isPrefixWaiting = true
            prefixWaitingMarks += sanitizedText
            if (lastC == null || !isMyanmarConsonant(lastC.toString())) {
                isPrefixMarkTypedBeforeConsonant = true
            } else {
                isPrefixMarkTypedBeforeConsonant = false
            }
            ic.commitText(sanitizedText, 1)
            lastCommittedCodePoints = 1
            return
        }

        ic.beginBatchEdit()
        try {
            // Rule 1: Consonant typed - Pull any "waiting" prefix marks (ေ, ြ) to follow the consonant.
            if (isMyanmarConsonant(sanitizedText)) {
                val before = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                val (waitingRun, deleteLen) = getUnattachedWaitingRunAndDeleteLen(before, sanitizedText, lang)

                if (waitingRun.isNotEmpty()) {
                    val eCount = waitingRun.count { it == '\u1031' }
                    val eToUse = if (eCount > 0) 1 else 0
                    val extraE = (eCount - eToUse).coerceAtLeast(0)

                    var usedE = 0
                    val filteredWaitingRun = StringBuilder()
                    for (c in waitingRun) {
                        if (c == '\u1031') {
                            if (usedE < eToUse) {
                                filteredWaitingRun.append(c)
                                usedE++
                            }
                        } else {
                            filteredWaitingRun.append(c)
                        }
                    }

                    val combined = sanitizedText + filteredWaitingRun.toString()
                    val sorted = combined.toCharArray()
                        .sortedBy { getMyanmarRank(it) }
                        .joinToString("")

                    ic.deleteSurroundingText(deleteLen, 0)
                    ic.commitText(sorted, 1)

                    if (extraE > 0) {
                        isPrefixWaiting = true
                        prefixWaitingMarks = "\u1031".repeat(extraE)
                        isVirtualExtraE = true
                        wasPrefixAttachedFromWaiting = false
                    } else {
                        isPrefixWaiting = false
                        prefixWaitingMarks = ""
                        isVirtualExtraE = false
                        isPrefixMarkTypedBeforeConsonant = false
                        wasPrefixAttachedFromWaiting = true
                    }
                    return
                }
                ic.commitText(sanitizedText, 1)
                isPrefixWaiting = false
                prefixWaitingMarks = ""
                isVirtualExtraE = false
                wasPrefixAttachedFromWaiting = false
                return
            } 
            // Rule 2: Mark typed - Bubble to correct position according to Unicode rank.
            else {
                var insertedText = sanitizedText
                val beforeForAA = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                if (isWesternPwoOrSgaw) {
                    if (insertedText.contains('\u102C')) {
                        insertedText = insertedText.replace('\u102C', '\u102B')
                    }
                } else if (lang == KeyboardLanguage.EASTERN_PWO) {
                    if (insertedText.contains('\u102C') && shouldUseTallAA(beforeForAA, lang)) {
                        insertedText = insertedText.replace('\u102C', '\u102B')
                    } else if (insertedText.contains('\u102B') && !shouldUseTallAA(beforeForAA, lang)) {
                        insertedText = insertedText.replace('\u102B', '\u102C')
                    }
                } else if (insertedText.contains('\u102C') && shouldUseTallAA(beforeForAA, lang)) {
                    insertedText = insertedText.replace('\u102C', '\u102B')
                }

                if (insertedText.isNotEmpty() && isMyanmarMedial(insertedText[0])) {
                    val before = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                    if (before.length >= 2) {
                        val lastChar = before.last()
                        val secondLastChar = before[before.length - 2]

                        // Check if before ends with c1 + c1Medials + 'ေ' + c2 where c1 == c2 and c1Medials != medial (e.g. "ကျေက" + "ြ" -> "ကျကြေ")
                        if (isMyanmarConsonant(lastChar.toString()) && secondLastChar == '\u1031' && before.length >= 3) {
                            var k = before.length - 3
                            var c1Medials = ""
                            while (k >= 0 && (isMyanmarMedial(before[k]) || getMyanmarRank(before[k]) in 3..6)) {
                                c1Medials = before[k] + c1Medials
                                k--
                            }
                            if (k >= 0 && isMyanmarConsonant(before[k].toString()) && c1Medials.isNotEmpty()) {
                                val c1 = before[k]
                                val c2 = lastChar
                                val medial = insertedText
                                if (c1 == c2 && c1Medials.isNotEmpty()) {
                                    ic.deleteSurroundingText(2, 0)
                                    ic.commitText("$c2$medial\u1031", 1)
                                    if (!isVirtualExtraE) {
                                        isPrefixWaiting = false
                                        prefixWaitingCount = 0
                                        prefixWaitingMarks = ""
                                    }
                                    return
                                }
                            }
                        }
                        // Check if before ends with c1 + medials + c2 + 'ေ' (e.g. "ကြမေ", "ကျမေ")
                        if (lastChar == '\u1031' && isMyanmarConsonant(secondLastChar.toString()) && before.length >= 3) {
                            var k = before.length - 3
                            var medialCount = 0
                            while (k >= 0 && (isMyanmarMedial(before[k]) || getMyanmarRank(before[k]) in 3..6)) {
                                medialCount++
                                k--
                            }
                            if (k >= 0 && isMyanmarConsonant(before[k].toString()) && medialCount > 0) {
                                val c2 = secondLastChar
                                val medial = insertedText
                                ic.deleteSurroundingText(2, 0)
                                ic.commitText("$c2$medial\u1031", 1)
                                if (!isVirtualExtraE) {
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                }
                                return
                            }
                        }

                        // Case A: before ends with consonant + 'ေ' OR Asat + 'ေ' (e.g. "မပေ", "ဆင်ေ", "ကပေ")
                        if (lastChar == '\u1031' && (isMyanmarConsonant(secondLastChar.toString()) || secondLastChar == '\u103A')) {
                            val charBeforeConsonant = if (before.length >= 3) before[before.length - 3] else null
                            val isPrefixOrAsat = charBeforeConsonant == null || 
                                isMyanmarConsonant(charBeforeConsonant.toString()) ||
                                secondLastChar == '\u103A' || isPrefixWaiting

                            if (isPrefixWaiting) {
                                prefixWaitingMarks += insertedText
                                ic.commitText(insertedText, 1)
                                return
                            }

                            if (isPrefixOrAsat) {
                                ic.deleteSurroundingText(1, 0)
                                ic.commitText("$insertedText\u1031", 1)
                                if (!isVirtualExtraE) {
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                }
                                return
                            }
                        }

                        // Case B: before ends with 'ေ' + consonant (e.g. "ေပ" or "ဆင်မေပ" or "မှေခ")
                        if (isMyanmarConsonant(lastChar.toString()) && secondLastChar == '\u1031' && !hasConsonantAndMedialBeforeE(before.dropLast(1))) {
                            var k = before.length - 3
                            while (k >= 0 && (isMyanmarMedial(before[k]) || getMyanmarRank(before[k]) in 3..6)) {
                                k--
                            }
                            val baseCharBeforeE = if (k >= 0) before[k] else null
                            val isBaseCharBeforeEAsat = if (k >= 1) before[k - 1] == '\u103A' else false
                            val hasMedialsBeforeE = k < before.length - 3
                            val isC2AungOrSame = (baseCharBeforeE == '\u1021' && lastChar == '\u1021') || (baseCharBeforeE != null && baseCharBeforeE == lastChar)
                            val isKarenSecondConsonant = lastChar in '\u105A'..'\u105D' || lastChar == '\u106F' || lastChar == '\u1070'
                            val isPrefixConsonant = baseCharBeforeE == '\u1019' || baseCharBeforeE == '\u1021' ||
                                (lang == KeyboardLanguage.EASTERN_PWO && (baseCharBeforeE in '\u105A'..'\u105C' || baseCharBeforeE == '\u106F' || baseCharBeforeE == '\u1070')) ||
                                hasMedialsBeforeE || isBaseCharBeforeEAsat
                            val isBlockedSuffixPair =
                                (baseCharBeforeE == '\u1014' && (lastChar == '\u101C' || lastChar == '\u1000' || lastChar == '\u1001' || lastChar == '\u1015' || lastChar == '\u1019')) ||
                                (baseCharBeforeE == '\u1005' && lastChar == '\u1001') ||
                                (baseCharBeforeE == '\u1007' && lastChar == '\u1019') ||
                                (baseCharBeforeE == '\u101B' && lastChar == '\u101D') ||
                                (baseCharBeforeE == '\u101E' && lastChar == '\u101D') ||
                                before.dropLast(1).endsWith("\u1021\u1014\u1031") ||
                                ((lastChar == '\u1014' || lastChar == '\u1015') && before.dropLast(1).endsWith("\u1021\u1019\u1031"))
                            val isEAttachedToPrefix = !isC2AungOrSame && !isBlockedSuffixPair && !(baseCharBeforeE == '\u1021' && isKarenSecondConsonant) && (baseCharBeforeE == null || isPrefixConsonant)

                            if (isEAttachedToPrefix) {
                                val secondConsonant = lastChar
                                ic.deleteSurroundingText(2, 0)
                                ic.commitText("$secondConsonant$insertedText\u1031", 1)
                                if (!isVirtualExtraE) {
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                }
                                return
                            }
                        }
                    }
                }

                if (sanitizedText == "\u1031" || sanitizedText == "\u1082") {
                    ic.commitText(sanitizedText, 1)
                    isPrefixWaiting = false
                    prefixWaitingCount = 0
                    prefixWaitingMarks = ""
                    isVirtualExtraE = false
                    wasPrefixAttachedFromWaiting = false
                    return
                }

                if (sanitizedText == "\u102E" || sanitizedText == "\u102D") {
                    val before = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                    if ((before.endsWith("\u1031") || before.endsWith("\u1082")) && before.length >= 3) {
                        var c2End = before.length - 2
                        while (c2End >= 0 && (isMyanmarMedial(before[c2End]) || getMyanmarRank(before[c2End]) in 3..6)) {
                            c2End--
                        }
                        if (c2End >= 0 && isMyanmarConsonant(before[c2End].toString())) {
                            val c2Idx = c2End
                            val c2 = before[c2Idx]
                            val c2Medials = before.substring(c2Idx + 1, before.length - 1)

                            var c1End = c2Idx - 1
                            while (c1End >= 0 && (isMyanmarMedial(before[c1End]) || getMyanmarRank(before[c1End]) in 3..6)) {
                                c1End--
                            }
                            var c1Idx = c1End
                            while (c1Idx >= 0 && !isMyanmarConsonant(before[c1Idx].toString())) {
                                c1Idx--
                            }
                            if (c1Idx >= 0) {
                                val c1Medials = before.substring(c1Idx + 1, c2Idx)
                                val deleteLen = before.length - (c1Idx + 1)
                                ic.deleteSurroundingText(deleteLen, 0)
                                ic.commitText("$c1Medials\u1031$c2$c2Medials$sanitizedText", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                prefixWaitingMarks = ""
                                return
                            }
                        }
                    }
                }

                if (sanitizedText == "\u1032") {
                    val before = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                    if (before.endsWith("\u1031")) {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(sanitizedText, 1)
                        isPrefixWaiting = false
                        prefixWaitingCount = 0
                        return
                    }
                    val lastC = before.lastOrNull()
                    if (lastC == '\u102C' || lastC == '\u102B') {
                        val baseC = getBaseConsonant(before)
                        if (isAiFirstConsonant(baseC)) {
                            val aaChar = lastC.toString()
                            ic.deleteSurroundingText(1, 0)
                            ic.commitText("\u1032$aaChar", 1)
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            prefixWaitingMarks = ""
                            return
                        } else {
                            ic.commitText(sanitizedText, 1)
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            prefixWaitingMarks = ""
                            return
                        }
                    }
                }

                if (insertedText == "\u102C" || insertedText == "\u102B") {
                    val before = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                    insertedText = if (isWesternPwoOrSgaw || shouldUseTallAA(before, lang)) {
                        "\u102B"
                    } else {
                        "\u102C"
                    }

                    if (before.endsWith("\u1032")) {
                        val baseC = getBaseConsonant(before)
                        if (isAiFirstConsonant(baseC)) {
                            ic.commitText(insertedText, 1)
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            prefixWaitingMarks = ""
                            return
                        } else {
                            ic.deleteSurroundingText(1, 0)
                            ic.commitText("$insertedText\u1032", 1)
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            prefixWaitingMarks = ""
                            return
                        }
                    }

                    val hasEEnd = before.endsWith("\u1031")
                    val eBeforeC2Idx = if (!hasEEnd && before.length >= 2) {
                        var k = before.length - 1
                        while (k >= 0 && (isMyanmarMedial(before[k]) || getMyanmarRank(before[k]) in 2..6)) {
                            k--
                        }
                        if (k >= 0 && isMyanmarConsonant(before[k].toString())) {
                            val c2Start = k
                            val c2Char = before[c2Start]
                            val c2Med = before.substring(c2Start + 1)
                            val isC2Pyaw = (c2Char == '\u1015' && c2Med == "\u103C")

                            var c1End = c2Start - 2
                            while (c1End >= 0 && (isMyanmarMedial(before[c1End]) || getMyanmarRank(before[c1End]) in 2..6 || before[c1End] == '\u1031')) {
                                c1End--
                            }
                            var c1Idx = c1End
                            while (c1Idx >= 0) {
                                if (isMyanmarConsonant(before[c1Idx].toString())) break
                                c1Idx--
                            }
                            val isSame = if (c1Idx >= 0) {
                                val c1Char = before[c1Idx]
                                val c1Med = before.substring(c1Idx + 1, c2Start - 1)
                                (c1Char == c2Char && c1Med == c2Med)
                            } else false

                            val charBeforeE = if (c1Idx >= 0) before[c1Idx] else null
                            val isNayBaseE = charBeforeE != null && charBeforeE != '\u1021' && c2Char != '\u1021' && !isSame
                            val isC2Aung = (c2Char == '\u1021')
                            if ((c2Med.isEmpty() || isC2Pyaw || isSame || isC2Aung) && c2Start >= 1 && before[c2Start - 1] == '\u1031' && !isNayBaseE) {
                                c2Start
                            } else -1
                        } else -1
                    } else -1

                    if (hasEEnd || eBeforeC2Idx != -1) {
                        var idx = if (hasEEnd) before.length - 2 else before.length - 1
                        while (idx >= 0 && (isMyanmarMedial(before[idx]) || getMyanmarRank(before[idx]) in 2..6)) {
                            idx--
                        }
                        if (idx >= 0 && isMyanmarConsonant(before[idx].toString())) {
                            val c2Idx = idx
                            val c2 = before[c2Idx]
                            val c2Medials = if (hasEEnd) before.substring(c2Idx + 1, before.length - 1) else before.substring(c2Idx + 1)
                            val isC2PyawCluster = (c2 == '\u1015' && (c2Medials == "\u103C" || c2Medials == "\u103B" || c2Medials == "\u1060"))

                            var c1End = if (hasEEnd) c2Idx - 1 else c2Idx - 2
                            while (c1End >= 0 && (isMyanmarMedial(before[c1End]) || getMyanmarRank(before[c1End]) in 2..6 || before[c1End] == '\u1031')) {
                                c1End--
                            }
                            var c1Idx = c1End
                            while (c1Idx >= 0) {
                                if (isMyanmarConsonant(before[c1Idx].toString())) break
                                c1Idx--
                            }
                            val c1 = if (c1Idx >= 0) before[c1Idx] else null
                            val c1Medials = if (c1Idx >= 0) before.substring(c1Idx + 1, if (hasEEnd) c2Idx else c2Idx - 1) else ""

                            if (c2 == '\u1021' || (c2 in '\u1023'..'\u102A')) {
                                val isEBeforeC2 = c2Idx >= 1 && before[c2Idx - 1] == '\u1031'
                                if (!hasEEnd && isEBeforeC2 && c1 == '\u1021' && c2 == '\u1021' && c1Medials.isEmpty()) {
                                    ic.commitText(insertedText, 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                    return
                                }
                                val startIdx = if (!hasEEnd && isEBeforeC2) c2Idx - 1 else c2Idx
                                val deleteLen = before.length - startIdx
                                ic.deleteSurroundingText(deleteLen, 0)
                                ic.commitText("$c2$c2Medials\u1031$insertedText", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                prefixWaitingMarks = ""
                                return
                            }

                            if (c1Idx >= 0 && c1 != null) {
                                val isSameCluster = (c1 == c2 && c1Medials == c2Medials)

                                val isC1Prefix = c1 == '\u1019' || c1 == '\u1021' || c1 == '\u105A' || c1 == '\u105B' || c1 == '\u106F' || c1 == '\u1070'
                                if (isSameCluster) {
                                    val deleteLen = before.length - c1Idx
                                    ic.deleteSurroundingText(deleteLen, 0)
                                    if (c1Medials.isEmpty()) {
                                        ic.commitText("$c1$c2\u1031$insertedText", 1)
                                    } else {
                                        ic.commitText("$c1$c1Medials\u1031$c2$c2Medials$insertedText", 1)
                                    }
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                    return
                                } else if (isC2PyawCluster && isC1Prefix) {
                                    val deleteLen = before.length - c1Idx
                                    ic.deleteSurroundingText(deleteLen, 0)
                                    ic.commitText("$c1$c1Medials$c2$c2Medials\u1031$insertedText", 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                    return
                                } else if (hasEEnd && c1Medials.isNotEmpty() && !isC1Prefix) {
                                    ic.commitText(insertedText, 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                    return
                                } else if (hasEEnd) {
                                    if (insertedText == "\u102C" || insertedText == "\u102B") {
                                        ic.commitText(insertedText, 1)
                                    } else {
                                        val deleteLen = before.length - c2Idx
                                        ic.deleteSurroundingText(deleteLen, 0)
                                        ic.commitText("$c2$c2Medials\u1031$insertedText", 1)
                                    }
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                    return
                                } else if (eBeforeC2Idx != -1) {
                                    val isEBeforeC2 = c2Idx >= 1 && before[c2Idx - 1] == '\u1031'
                                    val startIdx = if (isEBeforeC2) c2Idx - 1 else c2Idx
                                    val deleteLen = before.length - startIdx
                                    ic.deleteSurroundingText(deleteLen, 0)
                                    ic.commitText("$c2$c2Medials\u1031$insertedText", 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                    return
                                } else {
                                    ic.commitText(insertedText, 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    prefixWaitingMarks = ""
                                    return
                                }
                            }

                            val deleteLen = before.length - c2Idx
                            ic.deleteSurroundingText(deleteLen, 0)
                            ic.commitText("$c2$c2Medials\u1031$insertedText", 1)
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            prefixWaitingMarks = ""
                            return
                        }
                    }
                }

                if (insertedText == "\u103A") {
                    val before = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                    if (before.length >= 4) {
                        val c3 = before.last()
                        if (isMyanmarConsonant(c3.toString())) {
                            // Case 1: c1 + medials + ေ + c2 + c3 (e.g. "ကျေနပ")
                            if (isMyanmarConsonant(before[before.length - 2].toString()) && before[before.length - 3] == '\u1031') {
                                val c2Idx = before.length - 2
                                val c2 = before[c2Idx]
                                var c1End = c2Idx - 2
                                while (c1End >= 0 && (isMyanmarMedial(before[c1End]) || getMyanmarRank(before[c1End]) in 3..6)) {
                                    c1End--
                                }
                                if (c1End >= 0 && isMyanmarConsonant(before[c1End].toString())) {
                                    val deleteLen = before.length - c2Idx
                                    ic.deleteSurroundingText(deleteLen, 0)
                                    ic.commitText("$c2$c3\u103A", 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    return
                                }
                            }
                            // Case 2: c1 + medials + c2 + ေ + c3 (e.g. "ကျနေပ")
                            else if (before[before.length - 2] == '\u1031' && isMyanmarConsonant(before[before.length - 3].toString())) {
                                val c2Idx = before.length - 3
                                val c2 = before[c2Idx]
                                var c1End = c2Idx - 1
                                while (c1End >= 0 && (isMyanmarMedial(before[c1End]) || getMyanmarRank(before[c1End]) in 3..6)) {
                                    c1End--
                                }
                                if (c1End >= 0 && isMyanmarConsonant(before[c1End].toString())) {
                                    val deleteLen = before.length - c2Idx
                                    ic.deleteSurroundingText(deleteLen, 0)
                                    ic.commitText("\u1031$c2$c3\u103A", 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    return
                                }
                            }
                            // Case 3: c1 + c2 + ွ + ေ + c3 (e.g. "ရတွေက" + "်" -> "ရေတွက်")
                            else if (before.length >= 5 && before[before.length - 2] == '\u1031' && before[before.length - 3] == '\u103D' && before[before.length - 4] == '\u1010' && before[before.length - 5] == '\u101B' && c3 == '\u1000') {
                                ic.deleteSurroundingText(4, 0)
                                ic.commitText("\u1031\u1010\u103D\u1000\u103A", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                return
                            }
                        }
                    }

                    if (before.endsWith("\u1031")) {
                        var medialLength = 0
                        var idx = before.length - 2
                        while (idx >= 0) {
                            val c = before[idx]
                            val rank = getMyanmarRank(c)
                            if (rank in 3..6) {
                                medialLength++
                                idx--
                            } else break
                        }

                        if (idx >= 0 && isMyanmarConsonant(before[idx].toString())) {
                            if (medialLength > 0) {
                                ic.deleteSurroundingText(1, 0)
                                ic.commitText("\u103A\u1031", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                return
                            } else if (idx >= 1 && isMyanmarConsonant(before[idx - 1].toString())) {
                                val finalConsonant = before[idx]
                                ic.deleteSurroundingText(2, 0)
                                ic.commitText("\u1031$finalConsonant\u103A", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                return
                            }
                        }
                    } else if (before.length >= 3 && isMyanmarConsonant(before.last().toString())) {
                        var k = before.length - 2
                        while (k >= 0 && (isMyanmarMedial(before[k]) || getMyanmarRank(before[k]) in 3..6)) {
                            k--
                        }
                        if (k >= 0 && before[k] == '\u1031') {
                            val c2 = before.last()
                            val c2Medials = before.substring(k + 1, before.length - 1)
                            var c1Idx = k - 1
                            while (c1Idx >= 0 && !isMyanmarConsonant(before[c1Idx].toString())) {
                                c1Idx--
                            }
                            if (c1Idx >= 0) {
                                val deleteLen = before.length - k
                                ic.deleteSurroundingText(deleteLen, 0)
                                ic.commitText("\u1031$c2$c2Medials\u103A", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                prefixWaitingMarks = ""
                                return
                            }
                        }
                    } else {
                        val lastChar = before.lastOrNull()
                        if (lastChar == '\u102C' || lastChar == '\u102B') {
                            var medialLength = 0
                            var idx = before.length - 2
                            while (idx >= 0) {
                                val c = before[idx]
                                val rank = getMyanmarRank(c)
                                if (rank in 3..6) {
                                    medialLength++
                                    idx--
                                } else break
                            }

                            if (idx >= 0 && isMyanmarConsonant(before[idx].toString())) {
                                val finalConsonant = before[idx]
                                val finalConsonantIdx = idx
                                if (finalConsonantIdx >= 1 && before[finalConsonantIdx - 1] == '\u1031') {
                                    val charBeforeE = if (finalConsonantIdx >= 2) before[finalConsonantIdx - 2] else null
                                    if (charBeforeE != null && (isMyanmarConsonant(charBeforeE.toString()) || charBeforeE == '\u103A')) {
                                        ic.commitText(insertedText, 1)
                                        isPrefixWaiting = false
                                        prefixWaitingCount = 0
                                        return
                                    }
                                    val medialsText = before.substring(finalConsonantIdx + 1, before.length - 1)
                                    val deleteLen = 1 + 1 + medialLength + 1
                                    ic.deleteSurroundingText(deleteLen, 0)
                                    ic.commitText("$finalConsonant$medialsText\u1031$lastChar\u103A", 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    return
                                }
                            }
                        }
                    }
                }

                if (insertedText == "\u1038" || insertedText == "\u1037") {
                    val before = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                    val lastChar = before.lastOrNull()
                    if (lastChar == '\u102C' || lastChar == '\u102B') {
                        var medialLength = 0
                        var idx = before.length - 2
                        while (idx >= 0) {
                            val c = before[idx]
                            val rank = getMyanmarRank(c)
                            if (rank in 3..6) {
                                medialLength++
                                idx--
                            } else break
                        }

                        if (idx >= 0 && isMyanmarConsonant(before[idx].toString())) {
                            val finalConsonant = before[idx]
                            val finalConsonantIdx = idx
                            if (finalConsonantIdx >= 1 && before[finalConsonantIdx - 1] == '\u1031') {
                                val charBeforeE = if (finalConsonantIdx >= 2) before[finalConsonantIdx - 2] else null
                                if (charBeforeE != null && (isMyanmarConsonant(charBeforeE.toString()) || (insertedText == "\u1038" && lastChar == '\u102C' && isMyanmarMedial(charBeforeE)) || charBeforeE == '\u103A' || finalConsonant == '\u101C')) {
                                    ic.commitText(insertedText, 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    return
                                }
                                val medialsText = before.substring(finalConsonantIdx + 1, before.length - 1)
                                val deleteLen = 1 + 1 + medialLength + 1
                                ic.deleteSurroundingText(deleteLen, 0)
                                ic.commitText("$finalConsonant$medialsText\u1031$lastChar$insertedText", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                return
                            }
                        }
                    } else if (lastChar != null) {
                        var medialLength = 0
                        var idx = before.length - 1
                        while (idx >= 0) {
                            val c = before[idx]
                            val rank = getMyanmarRank(c)
                            if (rank in 3..6) {
                                medialLength++
                                idx--
                            } else break
                        }

                        if (idx >= 0 && isMyanmarConsonant(before[idx].toString())) {
                            val finalConsonant = before[idx]
                            val finalConsonantIdx = idx
                            if (finalConsonantIdx >= 1 && before[finalConsonantIdx - 1] == '\u1031') {
                                val charBeforeE = if (finalConsonantIdx >= 2) before[finalConsonantIdx - 2] else null
                                val isNayBaseE = (charBeforeE == '\u1014' || charBeforeE == '\u101B' || charBeforeE == '\u101C' || (charBeforeE != null && isMyanmarConsonant(charBeforeE.toString()) && finalConsonant == '\u1019')) && finalConsonant != '\u1015' && finalConsonant != '\u101E'
                                val isC1EWithC2 = charBeforeE != null && isMyanmarConsonant(charBeforeE.toString()) && finalConsonant != '\u101E'
                                if (!isNayBaseE && !isC1EWithC2) {
                                    val medialsText = before.substring(finalConsonantIdx + 1)
                                    val deleteLen = 1 + 1 + medialLength
                                    ic.deleteSurroundingText(deleteLen, 0)
                                    ic.commitText("$finalConsonant$medialsText\u1031$insertedText", 1)
                                    isPrefixWaiting = false
                                    prefixWaitingCount = 0
                                    return
                                }
                            }
                        }
                    }
                }

                val charToInsert = insertedText[0]
                val currRank = getMyanmarRank(charToInsert)

                val shouldCheckBubbling = (currRank in 2..6) || (currRank in 8..11) || (currRank == 13)

                if (shouldCheckBubbling) {
                    val before = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""
                    var backCount = 0
                    for (j in before.length - 1 downTo 0) {
                        val prevChar = before[j]
                        val prevRank = getMyanmarRank(prevChar)
                        
                        if (currRank in 2..11) {
                            if (prevRank <= currRank || prevRank >= 13) break
                        } else {
                            if (prevRank <= 13 || prevRank >= 15) break
                        }
                        
                        backCount++
                    }
                    
                    if (backCount > 0) {
                        val segment = before.takeLast(backCount)
                        ic.deleteSurroundingText(backCount, 0)
                        ic.commitText(insertedText, 1)
                        ic.commitText(segment, 1)
                        updatePrefixWaitingState()
                        return
                    }
                }
                ic.commitText(insertedText, 1)
                updatePrefixWaitingState()
                return
            }
        } finally {
            ic.endBatchEdit()
            val textAfter = ic.getTextBeforeCursor(20, 0)?.toString() ?: ""
            val diffLen = (textAfter.length - textLenBefore).coerceAtLeast(0)
            val defaultCount = if (sanitizedText.isNotEmpty()) sanitizedText.codePointCount(0, sanitizedText.length) else 1
            val calculated = if (diffLen > 0) textAfter.takeLast(diffLen).codePointCount(0, diffLen) else defaultCount
            lastCommittedCodePoints = if (calculated <= 0) defaultCount else calculated
        }
    }

    private fun updatePrefixWaitingState() {
        val ic = currentInputConnection ?: return
        val newBefore = ic.getTextBeforeCursor(10, 0)?.toString() ?: ""

        isVirtualExtraE = false
        if (hasConsonantAndMedialBeforeE(newBefore)) {
            isPrefixWaiting = false
            prefixWaitingCount = 0
            prefixWaitingMarks = ""
            return
        }

        var i = newBefore.length - 1
        var run = ""
        while (i >= 0 && (newBefore[i] == '\u1031' || newBefore[i] == '\u1082' || isMyanmarMedial(newBefore[i]))) {
            run = newBefore[i] + run
            i--
        }

        if (run.isNotEmpty() && run.contains('\u1031')) {
            isPrefixWaiting = true
            prefixWaitingMarks = run
            prefixWaitingCount = run.length
            return
        }

        isPrefixWaiting = false
        prefixWaitingCount = 0
        prefixWaitingMarks = ""
    }

    private fun hasConsonantAndMedialBeforeE(text: String): Boolean {
        if (!text.endsWith('\u1031')) return false
        var foundMedial = false
        for (i in text.length - 2 downTo 0) {
            val c = text[i]
            val rank = getMyanmarRank(c)
            if (rank in 3..6) {
                foundMedial = true
            } else if (rank == 1) {
                return foundMedial
            } else break
        }
        return false
    }

    private fun getMyanmarRank(c: Char): Int {
        val code = c.code
        if (code < 0x1000 || code > 0x109F) return 100

        return when (c) {
            in '\u1000'..'\u1021', in '\u1023'..'\u1027', '\u1029', '\u102A', '\u103F',
            in '\u104E'..'\u1055', in '\u105A'..'\u105D', '\u1061', in '\u1065'..'\u1066',
            in '\u106E'..'\u1070', in '\u1075'..'\u1081', '\u108E', '\u1022' -> 1
            
            '\u1039' -> 2
            
            '\u103B' -> 3
            '\u103C', in '\u105E'..'\u1060', '\u1082' -> 4
            '\u103D' -> 5
            '\u103E' -> 6
            
            '\u1031' -> 7
            
            '\u102D', '\u102E' -> 8
            '\u102F', '\u1030' -> 9
            '\u1032' -> 10
            in '\u102B'..'\u102C', in '\u1067'..'\u1068', in '\u1083'..'\u1086', in '\u1090'..'\u1097' -> 11
            '\u1036' -> 12
            
            '\u1037', in '\u1062'..'\u1064' -> 13
            '\u103A' -> 14
            '\u1038', in '\u1069'..'\u106D', in '\u1087'..'\u108D', '\u108F', '\u109D' -> 15

            else -> 100
        }
    }

    private fun fixPhaAa(text: String): String {
        if (!text.contains('\u102B') || !text.contains('\u1016')) return text
        val sb = StringBuilder(text.length)
        var lastPhaIdx = -100
        for (i in text.indices) {
            val c = text[i]
            if (c == '\u1016') {
                lastPhaIdx = i
            }
            if (c == '\u102B') {
                if (lastPhaIdx >= 0) {
                    var allMedials = true
                    for (j in lastPhaIdx + 1 until i) {
                        val mid = text[j]
                        val isMedialOrVirama = mid == '\u1031' || mid == '\u1039' || mid == '\u103B' || mid == '\u103C' || mid == '\u103D' || mid == '\u103E' || (mid in '\u105E'..'\u1060')
                        if (!isMedialOrVirama) {
                            allMedials = false
                            break
                        }
                    }
                    if (allMedials) {
                        sb.append('\u102C')
                        continue
                    }
                }
            }
            sb.append(c)
        }
        return sb.toString()
    }

    private fun shouldUseTallAA(before: String, lang: KeyboardLanguage = activeLanguageState.value): Boolean {
        if (lang == KeyboardLanguage.WESTERN_PWO || lang == KeyboardLanguage.SGAW_KAREN) {
            return true
        }

        if (lang == KeyboardLanguage.EASTERN_PWO) {
            var k = before.length - 1
            while (k >= 0 && before[k] == '\u1031') {
                k--
            }
            while (k >= 0 && (before[k] == '\u103D' || before[k] == '\u103E')) {
                k--
            }
            if (k >= 1 && (before[k] == '\u1004' || before[k] == '\u105C') && before[k - 1] == '\u1039') {
                val baseIdx = k - 2
                if (baseIdx >= 0) {
                    val baseConsonant = before[baseIdx]
                    val tallAABases = charArrayOf('\u1015', '\u1004', '\u105C', '\u1002', '\u101D', '\u1012', '\u1001')
                    return baseConsonant in tallAABases
                }
            }
        }

        var foundMedialRaOrYa = false
        var i = before.length - 1
        while (i >= 0) {
            val c = before[i]
            if (c == '\u103B' || c == '\u103C') {
                foundMedialRaOrYa = true
            }
            if (isMyanmarConsonant(c.toString())) {
                if (i > 0 && before[i - 1] == '\u1039') {
                    i -= 2
                    continue
                }
                if (c == '\u1016') {
                    return false
                }
                val tallAAConsonants = charArrayOf('\u1001', '\u1002', '\u1004', '\u1012', '\u101D', '\u105A', '\u105C', '\u1015')
                if (c in tallAAConsonants) {
                    return !foundMedialRaOrYa
                }
                return false
            }
            if (c.code < 0x1000 || c.code > 0x109F) break
            i--
        }
        return false
    }

    private fun getBaseConsonant(before: String): Char? {
        var i = before.length - 1
        while (i >= 0) {
            val c = before[i]
            if (isMyanmarConsonant(c.toString())) {
                if (i > 0 && before[i - 1] == '\u1039') {
                    i -= 2
                    continue
                }
                return c
            }
            if (c.code < 0x1000 || c.code > 0x109F || c == ' ' || c == '၊' || c == '။') break
            i--
        }
        return null
    }

    private fun isAiFirstConsonant(baseC: Char?): Boolean {
        if (baseC == null) return false
        return baseC == '\u1001' || baseC == '\u1002' || baseC == '\u1004' ||
               baseC == '\u1012' || baseC == '\u1015' || baseC == '\u101D' || baseC == '\u105C'
    }

    private fun isMyanmarConsonant(s: String): Boolean {
        val c = s.getOrNull(0) ?: return false
        return getMyanmarRank(c) == 1
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        isPrefixWaiting = false
        prefixWaitingCount = 0
        wasPrefixAttachedFromWaiting = false
        updateSuggestions()
        if (lifecycleRegistry.currentState == Lifecycle.State.CREATED || lifecycleRegistry.currentState == Lifecycle.State.INITIALIZED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopVoiceInput()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        wasPrefixAttachedFromWaiting = false
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (oldSelStart != newSelStart || oldSelEnd != newSelEnd) {
            if (!isVirtualExtraE) {
                isPrefixWaiting = false
                prefixWaitingCount = 0
                prefixWaitingMarks = ""
            }
            updateSuggestions()
        }
    }

    fun getCurrentWordBeforeCursor(): String {
        val ic = currentInputConnection ?: return ""
        val textBefore = ic.getTextBeforeCursor(30, 0)?.toString() ?: return ""
        if (textBefore.isEmpty()) return ""

        val lastDelimiterIndex = textBefore.indexOfLast { c ->
            c.isWhitespace() || c == '?' || c == '!' || c == '.' || c == ',' || c == ';' || c == ':' || c == '"' || c == '(' || c == ')' || c == '[' || c == ']' || c == '၊' || c == '။'
        }

        return if (lastDelimiterIndex == -1) {
            textBefore
        } else {
            textBefore.substring(lastDelimiterIndex + 1)
        }
    }

    fun updateSuggestions() {
        val currentWord = getCurrentWordBeforeCursor()
        val activeLang = activeLanguageState.value
        suggestionJob?.cancel()
        suggestionJob = lifecycleScope.launch(Dispatchers.Default) {
            val suggestions = when (activeLang) {
                KeyboardLanguage.EASTERN_PWO -> EasternPwoKarenSuggestions.getSuggestionsForInput(currentWord)
                KeyboardLanguage.ENGLISH -> EnglishSuggestions.getSuggestionsForInput(currentWord)
                else -> emptyList()
            }
            if (isActive) {
                suggestionsState.value = suggestions
            }
        }
    }

    fun handleSuggestionClick(suggestion: String) {
        val ic = currentInputConnection ?: return
        ic.beginBatchEdit()
        try {
            val currentWord = getCurrentWordBeforeCursor()
            if (currentWord.isNotEmpty()) {
                ic.deleteSurroundingText(currentWord.length, 0)
            }
            ic.commitText(suggestion + " ", 1)
            isPrefixWaiting = false
            prefixWaitingCount = 0
            playKeyClickSound()
            updateSuggestions()
        } finally {
            ic.endBatchEdit()
        }
    }

    private fun getCharLengthForCodePoints(text: String, codePointCount: Int): Int {
        if (text.isEmpty() || codePointCount <= 0) return 0
        var charsFound = 0
        var codePointsFound = 0
        var i = text.length
        while (i > 0 && codePointsFound < codePointCount) {
            val codePoint = text.codePointBefore(i)
            val charCount = Character.charCount(codePoint)
            charsFound += charCount
            codePointsFound++
            i -= charCount
        }
        return charsFound
    }

    fun deleteCodePoints(count: Int) {
        if (isPrefixWaiting || prefixWaitingCount > 0) {
            isPrefixWaiting = false
            prefixWaitingCount = 0
            prefixWaitingMarks = ""
            isVirtualExtraE = false
            if (count <= 1) return
        }

        if (count <= 0) return

        val ic = currentInputConnection ?: return
        ic.finishComposingText()

        val before = ic.getTextBeforeCursor(20, 0)?.toString() ?: ""
        val charLength = if (before.isNotEmpty()) {
            getCharLengthForCodePoints(before, count)
        } else {
            count
        }

        if (charLength <= 0) return

        ic.beginBatchEdit()
        try {
            val deleted = ic.deleteSurroundingTextInCodePoints(count, 0)
            if (!deleted) {
                ic.deleteSurroundingText(charLength, 0)
            }
        } catch (_: Exception) {
            ic.deleteSurroundingText(charLength, 0)
        } finally {
            ic.endBatchEdit()
        }
    }

    fun handleBackspace(): Boolean {
        val ic = currentInputConnection ?: return false

        // If prefix mark is waiting (e.g. ေ in Myanmar/Karen typing), clear it first
        if (isPrefixWaiting || prefixWaitingCount > 0) {
            isPrefixWaiting = false
            prefixWaitingCount = 0
            prefixWaitingMarks = ""
            isVirtualExtraE = false
            playKeyClickSound(AudioManager.FX_KEYPRESS_DELETE)
            return true
        }

        isPrefixWaiting = false
        prefixWaitingCount = 0
        prefixWaitingMarks = ""
        isVirtualExtraE = false

        ic.finishComposingText()

        // If text is selected in the editor, clear the selected text
        val selectedText = ic.getSelectedText(0)
        if (!selectedText.isNullOrEmpty()) {
            ic.commitText("", 1)
            playKeyClickSound(AudioManager.FX_KEYPRESS_DELETE)
            return true
        }

        // Send synthetic KEYCODE_DEL backspace event via system sendDownUpKeyEvents.
        // Using sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) is the standard Android IME mechanism for backspace.
        // It populates the KeyEvent with proper system uptimeMillis, FLAG_SOFT_KEYBOARD, and KeyCharacterMap.VIRTUAL_KEYBOARD.
        // This ensures text editors (including custom Note apps like Samsung Notes, Xiaomi Notes, Huawei Notes, Google Keep, WebViews, etc.)
        // perform native backspace handling, updating BOTH text content AND the visual cursor position / caret.
        isSendingSyntheticBackspace = true
        try {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        } catch (_: Exception) {
            // Fallback if sendDownUpKeyEvents fails
            val deleted = ic.deleteSurroundingTextInCodePoints(1, 0)
            if (!deleted) {
                ic.deleteSurroundingText(1, 0)
            }
        } finally {
            isSendingSyntheticBackspace = false
        }

        playKeyClickSound(AudioManager.FX_KEYPRESS_DELETE)
        return false
    }

    /**
     * Handles key events received from external USB physical keyboards (via OTG) or Bluetooth keyboards.
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event == null) return super.onKeyDown(keyCode, event)

        // If this is a synthetic key event sent by our own handleBackspace() or soft keyboard,
        // pass it directly to the target application
        if (isSendingSyntheticBackspace ||
            event.deviceId == KeyCharacterMap.VIRTUAL_KEYBOARD ||
            (event.flags and KeyEvent.FLAG_SOFT_KEYBOARD) != 0) {
            return super.onKeyDown(keyCode, event)
        }

        val ic = currentInputConnection ?: return super.onKeyDown(keyCode, event)

        // Language switching shortcut on physical OTG / Bluetooth keyboard:
        // Only Ctrl + Shift (or Shift + Ctrl) or hardware Globe key
        if ((event.isCtrlPressed && (keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT)) ||
            (event.isShiftPressed && (keyCode == KeyEvent.KEYCODE_CTRL_LEFT || keyCode == KeyEvent.KEYCODE_CTRL_RIGHT))) {
            cycleNextLanguage()
            return true
        }

        if (keyCode == KeyEvent.KEYCODE_LANGUAGE_SWITCH) {
            cycleNextLanguage()
            return true
        }

        // Pass system shortcuts (Ctrl+A, Ctrl+C, Ctrl+V, Ctrl+X, Ctrl+Z, Alt+Tab, Cmd/Win key, etc.)
        // to underlying application when Ctrl, Alt, or Meta key is pressed
        if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) {
            return super.onKeyDown(keyCode, event)
        }

        // Handle physical Backspace
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            handleBackspace()
            updateSuggestions()
            return true
        }

        // Handle physical Forward Delete
        if (keyCode == KeyEvent.KEYCODE_FORWARD_DEL) {
            isPrefixWaiting = false
            prefixWaitingCount = 0
            prefixWaitingMarks = ""
            val selectedText = ic.getSelectedText(0)
            if (!selectedText.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                val deleted = ic.deleteSurroundingText(0, 1)
                if (!deleted) {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_FORWARD_DEL))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_FORWARD_DEL))
                }
            }
            playKeyClickSound(AudioManager.FX_KEYPRESS_DELETE)
            updateSuggestions()
            return true
        }

        // Handle physical Enter
        if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            isPrefixWaiting = false
            prefixWaitingCount = 0
            prefixWaitingMarks = ""
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            playKeyClickSound(AudioManager.FX_KEYPRESS_RETURN)
            updateSuggestions()
            return true
        }

        // Handle physical Space
        if (keyCode == KeyEvent.KEYCODE_SPACE) {
            isPrefixWaiting = false
            prefixWaitingCount = 0
            prefixWaitingMarks = ""
            ic.commitText(" ", 1)
            playKeyClickSound(AudioManager.FX_KEYPRESS_SPACEBAR)
            updateSuggestions()
            return true
        }

        // Handle physical Tab
        if (keyCode == KeyEvent.KEYCODE_TAB) {
            ic.commitText("\t", 1)
            playKeyClickSound()
            return true
        }

        // Handle Navigation keys (Arrows, Home, End, PgUp, PgDn) -> Pass to app to move cursor/select text
        if (isNavigationKey(keyCode)) {
            if (!isVirtualExtraE) {
                isPrefixWaiting = false
                prefixWaitingCount = 0
                prefixWaitingMarks = ""
            }
            updateSuggestions()
            return super.onKeyDown(keyCode, event)
        }

        // Printable characters from physical keyboard
        val unicodeChar = event.getUnicodeChar(event.metaState)
        if (unicodeChar != 0 && !event.isSystem) {
            val c = unicodeChar.toChar()
            if (c == '\u0008' || c == '\u007F') {
                handleBackspace()
                updateSuggestions()
                return true
            }
            if (c != '\u0000' && c != '\n' && c != '\r' && c != '\t') {
                val activeLang = activeLanguageState.value
                if (activeLang == KeyboardLanguage.ENGLISH || activeLang == KeyboardLanguage.THAI) {
                    val mappedText = mapPhysicalKeyToLanguage(c, event, activeLang)
                    ic.commitText(mappedText, 1)
                } else {
                    val mappedText = mapPhysicalKeyToLanguage(c, event, activeLang)
                    handleSmartMyanmarTyping(mappedText)
                }
                playKeyClickSound()
                updateSuggestions()
                return true
            }
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (event == null) return super.onKeyUp(keyCode, event)
        // Pass synthetic backspace, system shortcuts, modifier keys, or navigation keys up to super
        if (isSendingSyntheticBackspace || event.isCtrlPressed || event.isAltPressed || event.isMetaPressed ||
            isNavigationKey(keyCode) || keyCode == KeyEvent.KEYCODE_DEL ||
            keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT ||
            keyCode == KeyEvent.KEYCODE_CTRL_LEFT || keyCode == KeyEvent.KEYCODE_CTRL_RIGHT ||
            keyCode == KeyEvent.KEYCODE_ALT_LEFT || keyCode == KeyEvent.KEYCODE_ALT_RIGHT) {
            return super.onKeyUp(keyCode, event)
        }
        if (isHandledKey(keyCode)) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun isNavigationKey(keyCode: Int): Boolean {
        return keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
               keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
               keyCode == KeyEvent.KEYCODE_DPAD_UP ||
               keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
               keyCode == KeyEvent.KEYCODE_MOVE_HOME ||
               keyCode == KeyEvent.KEYCODE_MOVE_END ||
               keyCode == KeyEvent.KEYCODE_PAGE_UP ||
               keyCode == KeyEvent.KEYCODE_PAGE_DOWN
    }

    private fun isHandledKey(keyCode: Int): Boolean {
        return keyCode == KeyEvent.KEYCODE_DEL ||
               keyCode == KeyEvent.KEYCODE_FORWARD_DEL ||
               keyCode == KeyEvent.KEYCODE_ENTER ||
               keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
               keyCode == KeyEvent.KEYCODE_SPACE ||
               keyCode == KeyEvent.KEYCODE_TAB ||
               keyCode == KeyEvent.KEYCODE_LANGUAGE_SWITCH ||
               (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) ||
               (keyCode >= KeyEvent.KEYCODE_A && keyCode <= KeyEvent.KEYCODE_Z) ||
               keyCode == KeyEvent.KEYCODE_COMMA ||
               keyCode == KeyEvent.KEYCODE_PERIOD ||
               keyCode == KeyEvent.KEYCODE_SLASH ||
               keyCode == KeyEvent.KEYCODE_SEMICOLON ||
               keyCode == KeyEvent.KEYCODE_APOSTROPHE ||
               keyCode == KeyEvent.KEYCODE_LEFT_BRACKET ||
               keyCode == KeyEvent.KEYCODE_RIGHT_BRACKET ||
               keyCode == KeyEvent.KEYCODE_GRAVE ||
               keyCode == KeyEvent.KEYCODE_MINUS ||
               keyCode == KeyEvent.KEYCODE_EQUALS ||
               keyCode == KeyEvent.KEYCODE_BACKSLASH
    }

    fun mapPhysicalKeyToLanguage(
        c: Char, 
        event: KeyEvent?, 
        lang: KeyboardLanguage, 
        isShiftPressed: Boolean = try { event?.isShiftPressed == true } catch (_: Throwable) { false }
    ): String {
        if (c.code in 0x1000..0x109F) return c.toString()

        val isCapsLock = try { event?.isCapsLockOn == true } catch (_: Throwable) { false }
        val isShift = isShiftPressed xor isCapsLock

        val keyCode = try { event?.keyCode } catch (_: Throwable) { null }
        if (keyCode == KeyEvent.KEYCODE_SEMICOLON) {
            return when (lang) {
                KeyboardLanguage.ENGLISH -> if (isShift) ":" else ";"
                KeyboardLanguage.SGAW_KAREN -> if (isShift) "ဒီး" else "း"
                KeyboardLanguage.THAI -> if (isShift) "ซ" else "ว"
                else -> if (isShift) "ဂ" else "း"
            }
        }

        return when (lang) {
            KeyboardLanguage.ENGLISH -> mapEnglishPhysicalKey(c, isShift)
            KeyboardLanguage.BURMESE -> mapBurmesePhysicalKey(c, isShift)
            KeyboardLanguage.EASTERN_PWO -> mapEasternPwoPhysicalKey(c, isShift)
            KeyboardLanguage.WESTERN_PWO -> mapWesternPwoPhysicalKey(c, isShift)
            KeyboardLanguage.SGAW_KAREN -> mapSgawKarenPhysicalKey(c, isShift)
            KeyboardLanguage.THAI -> mapThaiPhysicalKey(c, isShift)
        }
    }

    // ==========================================
    // 1. ENGLISH PHYSICAL KEYBOARD MAPPING
    // ==========================================
    private fun mapEnglishPhysicalKey(c: Char, isShift: Boolean): String {
        return if (isShift) c.uppercaseChar().toString() else c.lowercaseChar().toString()
    }

    // ==========================================
    // 2. BURMESE PHYSICAL KEYBOARD MAPPING
    // ==========================================
    private fun mapBurmesePhysicalKey(c: Char, isShift: Boolean): String {
        val lower = c.lowercaseChar()

        if (c in '0'..'9' || c in listOf('!', '@', '#', '$', '%', '^', '&', '*', '(', ')')) {
            if (isShift) {
                return when (c) {
                    '1', '!' -> "!" ; '2', '@' -> "@" ; '3', '#' -> "#" ; '4', '$' -> "$" ; '5', '%' -> "%"
                    '6', '^' -> "^" ; '7', '&' -> "ရ" ; '8', '*' -> "*" ; '9', '(' -> "(" ; '0', ')' -> ")"
                    else -> c.toString()
                }
            } else {
                return when (c) {
                    '1', '!' -> "၁" ; '2', '@' -> "၂" ; '3', '#' -> "၃" ; '4', '$' -> "၄" ; '5', '%' -> "၅"
                    '6', '^' -> "၆" ; '7', '&' -> "၇" ; '8', '*' -> "၈" ; '9', '(' -> "၉" ; '0', ')' -> "၀"
                    else -> c.toString()
                }
            }
        }

        return when (lower) {
            'q' -> if (isShift) "ဈ" else "ဆ"
            'w' -> if (isShift) "ဝ" else "တ"
            'e' -> if (isShift) "ဣ" else "န"
            'r' -> if (isShift) "၎င်း" else "မ"
            't' -> if (isShift) "ဤ" else "အ"
            'y' -> if (isShift) "၌" else "ပ"
            'u' -> if (isShift) "ဿ" else "က"
            'i' -> if (isShift) "၍" else "င"
            'o' -> if (isShift) "ဥ" else "သ"
            'p' -> if (isShift) "ဧ" else "စ"
            '[', '{' -> if (isShift) "ဧ" else "ဟ"
            ']', '}' -> if (isShift) "ဂ" else "ရ"
            '\\', '|' -> if (isShift) "ၑ" else "၏"
            '\'', '"' -> if (isShift) "္" else "်"

            'a' -> if (isShift) "ဗ" else "ေ"
            's' -> if (isShift) "ှ" else "ျ"
            'd' -> if (isShift) "ီ" else "ိ"
            'f' -> if (isShift) "္" else "်"
            'g' -> if (isShift) "ွ" else "ါ"
            'h' -> if (isShift) "ံ" else "့"
            'j' -> if (isShift) "ဲ" else "ြ"
            'k' -> if (isShift) "ဒ" else "ု"
            'l' -> if (isShift) "ဓ" else "ူ"
            ';', ':' -> if (isShift) "ဂ" else "း"

            'z' -> if (isShift) "ဇ" else "ဖ"
            'x' -> if (isShift) "ဌ" else "ထ"
            'c' -> if (isShift) "ဃ" else "ခ"
            'v' -> if (isShift) "ဠ" else "လ"
            'b' -> if (isShift) "၊" else "ဘ"
            'n' -> if (isShift) "ဉ" else "ည"
            'm' -> if (isShift) "ၜ" else "ာ"
            ',', '<' -> if (isShift) "၊" else ","
            '.', '>' -> if (isShift) "။" else "."
            '/', '?' -> if (isShift) "?" else "/"
            '`', '~' -> if (isShift) "~" else "`"
            '-', '_' -> if (isShift) "_" else "-"
            '=', '+' -> if (isShift) "+" else "="

            else -> c.toString()
        }
    }

    // ==========================================
    // 3. EASTERN PWO KAREN PHYSICAL KEYBOARD MAPPING
    // ==========================================
    private fun mapEasternPwoPhysicalKey(c: Char, isShift: Boolean): String {
        val lower = c.lowercaseChar()

        if (c in '0'..'9' || c in listOf('!', '@', '#', '$', '%', '^', '&', '*', '(', ')')) {
            if (isShift) {
                return when (c) {
                    '1', '!' -> "!" ; '2', '@' -> "@" ; '3', '#' -> "#" ; '4', '$' -> "$" ; '5', '%' -> "%"
                    '6', '^' -> "^" ; '7', '&' -> "&" ; '8', '*' -> "*" ; '9', '(' -> "(" ; '0', ')' -> ")"
                    else -> c.toString()
                }
            } else {
                return when (c) {
                    '1', '!' -> "၁" ; '2', '@' -> "၂" ; '3', '#' -> "၃" ; '4', '$' -> "၄" ; '5', '%' -> "၅"
                    '6', '^' -> "၆" ; '7', '&' -> "၇" ; '8', '*' -> "၈" ; '9', '(' -> "၉" ; '0', ')' -> "၀"
                    else -> c.toString()
                }
            }
        }

        return when (lower) {
            'q' -> if (isShift) "ဈ" else "ဆ"
            'w' -> if (isShift) "ဝ" else "တ"
            'e' -> if (isShift) "ၞ" else "န"
            'r' -> if (isShift) "ၟ" else "မ"
            't' -> if (isShift) "ဍ" else "အ"
            'y' -> if (isShift) "ရ" else "ပ"
            'u' -> if (isShift) "ဥ" else "က"
            'i' -> if (isShift) "ၚ" else "င"
            'o' -> if (isShift) "ဴ" else "သ"
            'p' -> if (isShift) "ဏ" else "စ"
            '[', '{' -> if (isShift) "ၯ" else "ဟ"
            ']', '}' -> if (isShift) "ၰ" else "☆"
            '\'', '"' -> if (isShift) "္" else "်"
            '\\', '|' -> if (isShift) "|" else "\\"

            'a' -> if (isShift) "ဗ" else "ေ"
            's' -> if (isShift) "ှ" else "ျ"
            'd' -> if (isShift) "ီ" else "ိ"
            'f' -> if (isShift) "္" else "်"
            'g' -> if (isShift) "ွ" else "ါ"
            'h' -> if (isShift) "ံ" else "့"
            'j' -> if (isShift) "ဲ" else "ြ"
            'k' -> if (isShift) "ဒ" else "ု"
            'l' -> if (isShift) "ဓ" else "ူ"
            ';', ':' -> if (isShift) "ဂ" else "း"

            'z' -> if (isShift) "ဇ" else "ဖ"
            'x' -> if (isShift) "ဌ" else "ထ"
            'c' -> if (isShift) "ဃ" else "ခ"
            'v' -> if (isShift) "ၠ" else "လ"
            'b' -> if (isShift) "ယ" else "ဘ"
            'n' -> if (isShift) "ဉ" else "ည"
            'm' -> if (isShift) "ၜ" else "ာ"
            ',', '<' -> if (isShift) "၊" else ","
            '.', '>' -> if (isShift) "။" else "ႋ"
            '/', '?' -> if (isShift) "?" else "/"
            '`', '~' -> if (isShift) "~" else "`"
            '-', '_' -> if (isShift) "_" else "-"
            '=', '+' -> if (isShift) "+" else "="

            else -> c.toString()
        }
    }

    // ==========================================
    // 4. WESTERN PWO KAREN PHYSICAL KEYBOARD MAPPING
    // ==========================================
    private fun mapWesternPwoPhysicalKey(c: Char, isShift: Boolean): String {
        val lower = c.lowercaseChar()

        if (c in '0'..'9' || c in listOf('!', '@', '#', '$', '%', '^', '&', '*', '(', ')')) {
            if (isShift) {
                return when (c) {
                    '1', '!' -> "!" ; '2', '@' -> "@" ; '3', '#' -> "#" ; '4', '$' -> "$" ; '5', '%' -> "%"
                    '6', '^' -> "^" ; '7', '&' -> "ရ" ; '8', '*' -> "*" ; '9', '(' -> "(" ; '0', ')' -> ")"
                    else -> c.toString()
                }
            } else {
                return when (c) {
                    '1', '!' -> "၁" ; '2', '@' -> "၂" ; '3', '#' -> "၃" ; '4', '$' -> "၄" ; '5', '%' -> "၅"
                    '6', '^' -> "၆" ; '7', '&' -> "၇" ; '8', '*' -> "၈" ; '9', '(' -> "၉" ; '0', ')' -> "၀"
                    else -> c.toString()
                }
            }
        }

        return when (lower) {
            'q' -> if (isShift) "ၩ" else "ဆ"
            'w' -> if (isShift) "ၪ" else "တ"
            'e' -> if (isShift) "ၫ" else "န"
            'r' -> if (isShift) "ၬ" else "မ"
            't' -> if (isShift) "ၭ" else "အ"
            'y' -> if (isShift) "ၩ့" else "ပ"
            'u' -> if (isShift) "ၪ့" else "က"
            'i' -> if (isShift) "ၫ့" else "င"
            'o' -> if (isShift) "ၧ" else "ၥ"
            'p' -> if (isShift) "ၨ" else "စ"
            '[', '{' -> if (isShift) "ဧ" else "ဟ"

            'a' -> if (isShift) "ၡ" else "ၦ"
            's' -> if (isShift) "ှ" else "ျ"
            'd' -> if (isShift) "ီ" else "ိ"
            'f' -> if (isShift) "ဝ" else "ၠ"
            'g' -> if (isShift) "ွ" else "ါ"
            'h' -> if (isShift) "ံ" else "့"
            'j' -> if (isShift) "ဲ" else "ြ"
            'k' -> if (isShift) "ဒ" else "ု"
            'l' -> if (isShift) "လီၫ" else "ူ"
            ';', ':' -> if (isShift) "ဂ" else "း"

            'z' -> if (isShift) "ဇ" else "ဖ"
            'x' -> if (isShift) "ှူ" else "ထ"
            'c' -> if (isShift) "ဗု" else "ခ"
            'v' -> if (isShift) "ရွှ" else "လ"
            'b' -> if (isShift) "ယ" else "ဘ"
            'n' -> if (isShift) "၊" else "ည"
            'm' -> if (isShift) "။" else "ဎ"
            ',', '<' -> if (isShift) "<" else ","
            '.', '>' -> if (isShift) ">" else "."
            '/', '?' -> if (isShift) "?" else "/"

            '~' -> "ွ့"
            '`' -> if (isShift) "ွ့" else "ဖျိၩ"
            '_' -> "ဒ္ဓ"
            '-' -> if (isShift) "ဒ္ဓ" else "-"
            '=', '+' -> if (isShift) "+" else "="

            else -> c.toString()
        }
    }

    // ==========================================
    // 5. SGAW KAREN PHYSICAL KEYBOARD MAPPING
    // ==========================================
    private fun mapSgawKarenPhysicalKey(c: Char, isShift: Boolean): String {
        val lower = c.lowercaseChar()

        if (c in '0'..'9' || c in listOf('!', '@', '#', '$', '%', '^', '&', '*', '(', ')')) {
            if (isShift) {
                return when (c) {
                    '1', '!' -> "!" ; '2', '@' -> "@" ; '3', '#' -> "#" ; '4', '$' -> "$" ; '5', '%' -> "%"
                    '6', '^' -> "^" ; '7', '&' -> "ရ" ; '8', '*' -> "ဂ" ; '9', '(' -> "(" ; '0', ')' -> ")"
                    else -> c.toString()
                }
            } else {
                return when (c) {
                    '1', '!' -> "၁" ; '2', '@' -> "၂" ; '3', '#' -> "၃" ; '4', '$' -> "၄" ; '5', '%' -> "၅"
                    '6', '^' -> "၆" ; '7', '&' -> "၇" ; '8', '*' -> "၈" ; '9', '(' -> "၉" ; '0', ')' -> "၀"
                    else -> c.toString()
                }
            }
        }

        return when (lower) {
            'q' -> if (isShift) "ၡ" else "ဆ"
            'w' -> if (isShift) "ဝ" else "တ"
            'e' -> if (isShift) "ၢၢ်" else "န"
            'r' -> if (isShift) "ၤ" else "မ"
            't' -> if (isShift) "ၢၥ်" else "အ"
            'y' -> if (isShift) "ၢၣ်" else "ပ"
            'u' -> if (isShift) "ွ့" else "က"
            'i' -> if (isShift) "." else "င"
            'o' -> if (isShift) "ှု" else "သ"
            'p' -> if (isShift) "ၦ" else "စ"
            '[', '{' -> if (isShift) "ဧ" else "ဟ"
            ']', '}' -> if (isShift) "*" else "ၜ"

            'a' -> if (isShift) "မ်" else "ဒ်"
            's' -> if (isShift) "ှ" else "ျ"
            'd' -> if (isShift) "ီ" else "ိ"
            'f' -> if (isShift) "ၠ" else "်"
            'g' -> if (isShift) "ွ" else "ါ"
            'h' -> if (isShift) "ံ" else "့"
            'j' -> if (isShift) "ဲ" else "ြ"
            'k' -> if (isShift) "ဒ" else "ု"
            'l' -> if (isShift) "လီၤ" else "ူ"
            ';', ':' -> if (isShift || c == ':') "ဒီး" else "း"
            '\\', '|' -> if (isShift) "\"" else "'"
            '\'','\"' -> if (isShift) "။" else "၊"

            'z' -> if (isShift) "ဇ" else "ဖ"
            'x' -> if (isShift) "ၢ" else "ထ"
            'c' -> if (isShift) "ဃ" else "ခ"
            'v' -> if (isShift) "ျ့" else "လ"
            'b' -> if (isShift) "ှ့" else "ဘ"
            'n' -> if (isShift) "ၥ" else "ည"
            'm' -> if (isShift) "န့ၣ်" else "ၥ်"
            ',', '<' -> if (isShift) "ယ" else ","
            '.', '>' -> if (isShift) "ၢ်" else "ၣ်"
            '/', '?' -> if (isShift) "?" else "/"
            '`', '~' -> if (isShift) "နၤ" else "အဲၣ်"
            '-', '_' -> if (isShift) "_" else "-"
            '=', '+' -> if (isShift) "+" else "="

            else -> c.toString()
        }
    }

    // ==========================================
    // 6. THAI PHYSICAL KEYBOARD MAPPING
    // ==========================================
    private fun mapThaiPhysicalKey(c: Char, isShift: Boolean): String {
        if (c.code in 0x0E00..0x0E7F) return c.toString()
        val lower = c.lowercaseChar()
        return when (lower) {
            'q' -> if (isShift) "๐" else "ๆ"
            'w' -> if (isShift) "\"" else "ไ"
            'e' -> if (isShift) "ฎ" else "ำ"
            'r' -> if (isShift) "ฑ" else "พ"
            't' -> if (isShift) "ธ" else "ะ"
            'y' -> if (isShift) "๊" else "ั"
            'u' -> if (isShift) "๋" else "ี"
            'i' -> if (isShift) "ณ" else "ร"
            'o' -> if (isShift) "ฯ" else "น"
            'p' -> if (isShift) "ญ" else "ย"
            '[' -> if (isShift) "ฐ" else "บ"
            ']' -> if (isShift) "," else "ล"
            'a' -> if (isShift) "ฤ" else "ฟ"
            's' -> if (isShift) "ฆ" else "ห"
            'd' -> if (isShift) "ฏ" else "ก"
            'f' -> if (isShift) "โ" else "ด"
            'g' -> if (isShift) "ฌ" else "เ"
            'h' -> if (isShift) "็" else "้"
            'j' -> if (isShift) "์" else "่"
            'k' -> if (isShift) "ษ" else "า"
            'l' -> if (isShift) "ศ" else "ส"
            ';' -> if (isShift) "ซ" else "ว"
            '\'' -> if (isShift) "." else "ง"
            'z' -> if (isShift) "(" else "ผ"
            'x' -> if (isShift) ")" else "ป"
            'c' -> if (isShift) "ฉ" else "แ"
            'v' -> if (isShift) "ฮ" else "อ"
            'b' -> if (isShift) "ฺ" else "ิ"
            'n' -> if (isShift) "ํ" else "ื"
            'm' -> if (isShift) "?" else "ท"
            ',' -> if (isShift) "ฒ" else "ม"
            '.' -> if (isShift) "ฬ" else "ใ"
            '/' -> if (isShift) "ฦ" else "ฝ"
            '1', '!' -> if (isShift) "๑" else "1"
            '2', '@' -> if (isShift) "๒" else "/"
            '3', '#' -> if (isShift) "๓" else "-"
            '4', '$' -> if (isShift) "๔" else "ภ"
            '5', '%' -> if (isShift) "ู" else "ถ"
            '6', '^' -> if (isShift) "ํ" else "ุ"
            '7', '&' -> if (isShift) "๕" else "ึ"
            '8', '*' -> if (isShift) "๖" else "ค"
            '9', '(' -> if (isShift) "๗" else "ต"
            '0', ')' -> if (isShift) "๘" else "จ"
            '-', '_' -> if (isShift) "๙" else "ข"
            '=', '+' -> if (isShift) "ํ" else "ช"
            else -> c.toString()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopVoiceInput()
        releaseSoundPool()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        _viewModelStore.clear()
    }
}
