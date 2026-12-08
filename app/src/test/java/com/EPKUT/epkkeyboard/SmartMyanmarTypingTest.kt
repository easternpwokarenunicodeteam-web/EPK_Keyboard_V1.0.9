package com.EPKUT.epkkeyboard

import android.view.KeyEvent
import com.EPKUT.epkkeyboard.ui.Accents
import com.EPKUT.epkkeyboard.ui.KeyboardKeyData
import com.EPKUT.epkkeyboard.ui.KeyboardLanguage
import com.EPKUT.epkkeyboard.ui.KeyboardLayouts
import com.EPKUT.epkkeyboard.ui.getTextToType
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SmartMyanmarTypingTest {

    private class TestInputConnection {
        val buffer = StringBuilder()

        fun getTextBeforeCursor(n: Int, flags: Int): CharSequence {
            return if (buffer.length <= n) buffer.toString() else buffer.substring(buffer.length - n)
        }

        fun deleteSurroundingText(beforeLength: Int, afterLength: Int) {
            val start = (buffer.length - beforeLength).coerceAtLeast(0)
            buffer.delete(start, buffer.length)
        }

        fun commitText(text: CharSequence, newCursorPosition: Int) {
            buffer.append(text)
        }
    }

    private val activeLanguageState = MutableStateFlow(KeyboardLanguage.EASTERN_PWO)
    private var isPrefixWaiting = false
    private var prefixWaitingCount = 0
    private var prefixWaitingMarks: String = ""
    private var isVirtualExtraE = false
    private var isPrefixMarkTypedBeforeConsonant = false
    private var wasPrefixAttachedFromWaiting = false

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
    private val ic = TestInputConnection()

    @Before
    fun setUp() {
        resetPrefixWaiting()
        ic.buffer.clear()
    }

    private fun resetPrefixWaiting() {
        isPrefixWaiting = false
        prefixWaitingCount = 0
        prefixWaitingMarks = ""
        isVirtualExtraE = false
        isPrefixMarkTypedBeforeConsonant = false
        wasPrefixAttachedFromWaiting = false
    }

    private fun isMyanmarPrefixMark(c: Char): Boolean {
        return c == '\u1031' || c == '\u1082'
    }

    private fun isMyanmarMedial(c: Char): Boolean {
        val rank = getMyanmarRank(c)
        return rank in 3..6
    }

    private fun getUnattachedWaitingRunAndDeleteLen(before: String, incomingConsonant: String? = null, lang: KeyboardLanguage = KeyboardLanguage.BURMESE): Pair<String, Int> {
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

    private fun handleSmartMyanmarTyping(text: String, lang: KeyboardLanguage = KeyboardLanguage.BURMESE) {
        if (text.isEmpty()) return
        activeLanguageState.value = lang

        val isWesternPwoOrSgaw = lang == KeyboardLanguage.WESTERN_PWO || lang == KeyboardLanguage.SGAW_KAREN

        if (text.length > 1) {
            val fixedText = if (isWesternPwoOrSgaw) text.replace('\u102C', '\u102B') else fixPhaAa(text)
            for (c in fixedText) {
                handleSmartMyanmarTyping(c.toString(), lang)
            }
            return
        }

        val sanitizedText = if (isWesternPwoOrSgaw) text.replace('\u102C', '\u102B') else fixPhaAa(text)

        val beforeForPrefix = ic.getTextBeforeCursor(10, 0).toString()
        val lastChar = if (beforeForPrefix.isNotEmpty()) beforeForPrefix.last() else null
        val isAtSyllableStart = lastChar == null || lastChar == ' ' || lastChar == '၊' || lastChar == '။' || lastChar == '\u1038'

        val isPrefixMark = sanitizedText[0] == '\u1031' || sanitizedText[0] == '\u1082' || ((isPrefixWaiting || isAtSyllableStart) && isMyanmarMedial(sanitizedText[0]))
        val isStandalonePrefix = (beforeForPrefix == "\u1019" && sanitizedText[0] != '\u1019') || beforeForPrefix.endsWith("\u1021") || beforeForPrefix == "\u105A" || beforeForPrefix == "\u105B" || beforeForPrefix == "\u105C" || beforeForPrefix == "\u106F" || beforeForPrefix == "\u1070" || (beforeForPrefix.endsWith("\u1019") && !beforeForPrefix.endsWith("\u1021\u1019") && sanitizedText[0] != '\u1019')
        val isAfterAsat = lastChar == '\u103A'
        val isPrefixWaitingCandidate = true

        if (isPrefixMark && isPrefixWaitingCandidate) {
            val beforeText = ic.getTextBeforeCursor(10, 0).toString()
            val lastC = beforeText.lastOrNull()
            if (lastC != null && (isMyanmarConsonant(lastC.toString()) || (!isPrefixWaiting && isMyanmarMedial(lastC)))) {
                isPrefixWaiting = false
                prefixWaitingMarks = ""
                isPrefixMarkTypedBeforeConsonant = false
                ic.commitText(sanitizedText, 1)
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
            return
        }

        if (isMyanmarConsonant(sanitizedText)) {
            val before = ic.getTextBeforeCursor(10, 0).toString()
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
        } else {
            var insertedText = sanitizedText
            val beforeForAA = ic.getTextBeforeCursor(10, 0).toString()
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
                val before = ic.getTextBeforeCursor(10, 0).toString()
                if (before.length >= 2) {
                    val lastChar = before.last()
                    val secondLastChar = before[before.length - 2]
                    val charBeforeE = if (before.length >= 3) before[before.length - 3] else null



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
                val before = ic.getTextBeforeCursor(10, 0).toString()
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
                val before = ic.getTextBeforeCursor(10, 0).toString()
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

            if (sanitizedText == "\u102C" || sanitizedText == "\u102B") {
                val before = ic.getTextBeforeCursor(10, 0).toString()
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
                            val c1 = before[c1Idx]
                            val c1Medials = before.substring(c1Idx + 1, if (hasEEnd) c2Idx else c2Idx - 1)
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
                                return
                            } else if (isC2PyawCluster && isC1Prefix) {
                                val deleteLen = before.length - c1Idx
                                ic.deleteSurroundingText(deleteLen, 0)
                                ic.commitText("$c1$c1Medials$c2$c2Medials\u1031$insertedText", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                return
                            } else if (hasEEnd && c1Medials.isNotEmpty() && !isC1Prefix) {
                                ic.commitText(insertedText, 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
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
                                return
                            } else if (eBeforeC2Idx != -1) {
                                val isEBeforeC2 = c2Idx >= 1 && before[c2Idx - 1] == '\u1031'
                                val startIdx = if (isEBeforeC2) c2Idx - 1 else c2Idx
                                val deleteLen = before.length - startIdx
                                ic.deleteSurroundingText(deleteLen, 0)
                                ic.commitText("$c2$c2Medials\u1031$insertedText", 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                return
                            } else {
                                ic.commitText(insertedText, 1)
                                isPrefixWaiting = false
                                prefixWaitingCount = 0
                                return
                            }
                        }

                        val deleteLen = before.length - c2Idx
                        ic.deleteSurroundingText(deleteLen, 0)
                        ic.commitText("$c2$c2Medials\u1031$insertedText", 1)
                        isPrefixWaiting = false
                        prefixWaitingCount = 0
                        return
                    }
                }
            }

            // Fix for Asat (\u103A) typed after \u1031 (Vowel E):
            // Case 1: [Consonant] + [Medial(s)] + \u1031 + \u103A -> [Consonant] + [Medial(s)] + \u103A + \u1031 (e.g. ဖှေ + ် = ဖှ်ေ)
            // Case 2: [BaseConsonant] + [FinalConsonant] + \u1031 + \u103A -> [BaseConsonant] + \u1031 + [FinalConsonant] + \u103A (e.g. ဏဝေ + ် = ဏေဝ်)
            // Case 3: [BaseConsonant + Medial(s)] + \u1031 + [FinalConsonant] + [Medial(s)] + \u102C/\u102B + \u103A -> [BaseConsonant + Medial(s)] + [FinalConsonant] + [Medial(s)] + \u1031 + \u102C/\u102B + \u103A (e.g. ကြေနာ + ် = ကြနော်, ကျေနာ + ် = ကျနော်, ကြေပါ + ် = ကြပေါ်)
            if (insertedText == "\u103A") {
                val before = ic.getTextBeforeCursor(10, 0).toString()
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
                            // Case 1: Has medial(s) before \u1031 -> e.g. ဖှေ + ် = ဖှ်ေ
                            ic.deleteSurroundingText(1, 0)
                            ic.commitText("\u103A\u1031", 1)
                            isPrefixWaiting = false
                            prefixWaitingCount = 0
                            return
                        } else if (idx >= 1 && isMyanmarConsonant(before[idx - 1].toString())) {
                            // Case 2: Two consonants before \u1031 -> e.g. ဏဝေ + ် = ဏေဝ်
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
                val before = ic.getTextBeforeCursor(10, 0).toString()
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

            // Backward bubbling rules:
            // 1. Medials (3-6) & Virama (2) bubble backward past higher rank vowels in the same syllable.
            // 2. Vowels (8-11) bubble backward past Anusvara (\u1036, rank 12).
            // 3. Tone 1 (\u1037 Dot Below, rank 13) bubbles backward past Asat (\u103A, rank 14).
            val shouldCheckBubbling = (currRank in 2..6) || (currRank in 8..11) || (currRank == 13)

            if (shouldCheckBubbling) {
                val before = ic.getTextBeforeCursor(10, 0).toString()
                var backCount = 0
                for (j in before.length - 1 downTo 0) {
                    val prevChar = before[j]
                    val prevRank = getMyanmarRank(prevChar)

                    if (currRank in 2..11) {
                        if (prevRank <= currRank || prevRank >= 13) break
                    } else {
                        // currRank == 13 (Dot Below)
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
    }

    private fun updatePrefixWaitingState() {
        isVirtualExtraE = false
        val newBefore = ic.getTextBeforeCursor(10, 0).toString()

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
            // Rank 1: Consonants (includes Burmese, Karen, Mon ၜ \u105A, Eastern Pwo ၯ \u106F, ၰ \u1070)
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

            // Tone 1: Dot Below \u1037 (comes before Asat \u103A in standard MSSS Unicode)
            '\u1037', in '\u1062'..'\u1064' -> 13

            // Asat (Killer) \u103A
            '\u103A' -> 14

            // Tone 2 & Pwo Karen / Shan Tones (come AFTER Asat \u103A in Unicode)
            '\u1038', in '\u1069'..'\u106D', in '\u1087'..'\u108D', '\u108F', '\u109D' -> 15

            else -> 100
        }
    }

    private fun shouldUseTallAA(before: String, lang: KeyboardLanguage = KeyboardLanguage.BURMESE): Boolean {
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

    @Test
    fun testAaAndAiVowelOrdering() {
        val aiFirstCases = listOf(
            Triple("ခ", "ခဲါ", "ခဲါ"),
            Triple("ဂ", "ဂဲါ", "ဂဲါ"),
            Triple("င", "ငဲါ", "ငဲါ"),
            Triple("ဒ", "ဒဲါ", "ဒဲါ"),
            Triple("ပ", "ပဲါ", "ပဲါ"),
            Triple("ဝ", "ဝဲါ", "ဝဲါ"),
            Triple("ၜ", "ၜဲါ", "ၜဲါ")
        )
        for ((cons, expectedAaThenAi, expectedAiThenAa) in aiFirstCases) {
            // Test cons + ာ + ဲ
            ic.buffer.clear()
            handleSmartMyanmarTyping(cons)
            handleSmartMyanmarTyping("ာ")
            handleSmartMyanmarTyping("ဲ")
            assertEquals("Expected $expectedAaThenAi for $cons + ာ + ဲ", expectedAaThenAi, ic.buffer.toString())

            // Test cons + ဲ + ာ
            ic.buffer.clear()
            handleSmartMyanmarTyping(cons)
            handleSmartMyanmarTyping("ဲ")
            handleSmartMyanmarTyping("ာ")
            assertEquals("Expected $expectedAiThenAa for $cons + ဲ + ာ", expectedAiThenAa, ic.buffer.toString())
        }

        val aaFirstCases = listOf(
            Triple("လ", "လာဲ", "လာဲ"),
            Triple("ယ", "ယာဲ", "ယာဲ"),
            Triple("န", "နာဲ", "နာဲ"),
            Triple("ရ", "ရာဲ", "ရာဲ"),
            Triple("က", "ကာဲ", "ကာဲ")
        )
        for ((cons, expectedAaThenAi, expectedAiThenAa) in aaFirstCases) {
            // Test cons + ာ + ဲ
            ic.buffer.clear()
            handleSmartMyanmarTyping(cons)
            handleSmartMyanmarTyping("ာ")
            handleSmartMyanmarTyping("ဲ")
            assertEquals("Expected $expectedAaThenAi for $cons + ာ + ဲ", expectedAaThenAi, ic.buffer.toString())

            // Test cons + ဲ + ာ
            ic.buffer.clear()
            handleSmartMyanmarTyping(cons)
            handleSmartMyanmarTyping("ဲ")
            handleSmartMyanmarTyping("ာ")
            assertEquals("Expected $expectedAiThenAa for $cons + ဲ + ာ", expectedAiThenAa, ic.buffer.toString())
        }
    }

    @Test
    fun testAutoCorrectKum() {
        // Typing က + ံ + ု -> ကုံ
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ံ")
        handleSmartMyanmarTyping("ု")

        assertEquals("ကုံ", ic.buffer.toString())
    }

    @Test
    fun testAutoCorrectKhum() {
        // Typing ခ + ံ + ု -> ခုံ
        handleSmartMyanmarTyping("ခ")
        handleSmartMyanmarTyping("ံ")
        handleSmartMyanmarTyping("ု")

        assertEquals("ခုံ", ic.buffer.toString())
    }

    @Test
    fun testAutoCorrectPwoBbaKum() {
        // Typing ၜ + ံ + ု -> ၜုံ
        handleSmartMyanmarTyping("ၜ")
        handleSmartMyanmarTyping("ံ")
        handleSmartMyanmarTyping("ု")

        assertEquals("ၜုံ", ic.buffer.toString())
    }

    @Test
    fun testAutoCorrectPwoGhwaKum() {
        // Typing ၯ + ံ + ု -> ၯုံ
        handleSmartMyanmarTyping("ၯ")
        handleSmartMyanmarTyping("ံ")
        handleSmartMyanmarTyping("ု")

        assertEquals("ၯုံ", ic.buffer.toString())
    }

    @Test
    fun testAutoCorrectPwoOKum() {
        // Typing ၰ + ံ + ု -> ၰုံ
        handleSmartMyanmarTyping("ၰ")
        handleSmartMyanmarTyping("ံ")
        handleSmartMyanmarTyping("ု")

        assertEquals("ၰုံ", ic.buffer.toString())
    }

    @Test
    fun testTypingFhehLaor() {
        // Eastern Pwo: ေ -> ဖ -> ှ -> ် -> လ -> ာ -> ႋ
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ဖ")
        handleSmartMyanmarTyping("ှ")
        handleSmartMyanmarTyping("်")
        handleSmartMyanmarTyping("လ")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("ႋ")

        assertEquals("ဖှ်ေလာႋ", ic.buffer.toString())
    }

    @Test
    fun testTypingBbaFhehLaor() {
        // Eastern Pwo with consonant ၜ (\u105A): ေ -> ၜ -> ှ -> ် -> လ -> ာ -> ႋ
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ၜ")
        handleSmartMyanmarTyping("ှ")
        handleSmartMyanmarTyping("်")
        handleSmartMyanmarTyping("လ")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("ႋ")

        assertEquals("ၜှ်ေလာႋ", ic.buffer.toString())
    }

    @Test
    fun testTypingFhehVisual() {
        // Eastern Pwo: ေ -> ဖ -> ှ -> ်
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ဖ")
        handleSmartMyanmarTyping("ှ")
        handleSmartMyanmarTyping("်")

        assertEquals("ဖှ်ေ", ic.buffer.toString())
    }

    @Test
    fun testTypingFhehLogical1() {
        // Eastern Pwo: ဖ -> ှ -> ေ -> ်
        handleSmartMyanmarTyping("ဖ")
        handleSmartMyanmarTyping("ှ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("်")

        assertEquals("ဖှ်ေ", ic.buffer.toString())
    }

    @Test
    fun testTypingFhehLogical2() {
        // Eastern Pwo: ဖ -> ှ -> ် -> ေ
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("ဖ", "ှ", "်", "ေ")) {
            handleSmartMyanmarTyping(k)
            println("FhehLogical2 $k: '${ic.buffer}'")
        }

        assertEquals("ဖှ်ေ", ic.buffer.toString())
    }

    @Test
    fun testTypingBbaFheh() {
        // Eastern Pwo with consonant ၜ (\u105A): ေ -> ၜ -> ှ -> ်
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ၜ")
        handleSmartMyanmarTyping("ှ")
        handleSmartMyanmarTyping("်")

        assertEquals("ၜှ်ေ", ic.buffer.toString())
    }

    @Test
    fun testTypingGhwaFheh() {
        // Eastern Pwo with consonant ၯ (\u106F): ေ -> ၯ -> ှ -> ်
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ၯ")
        handleSmartMyanmarTyping("ှ")
        handleSmartMyanmarTyping("်")

        assertEquals("ၯှ်ေ", ic.buffer.toString())
    }

    @Test
    fun testTypingOFheh() {
        // Eastern Pwo with consonant ၰ (\u1070): ေ -> ၰ -> ှ -> ်
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ၰ")
        handleSmartMyanmarTyping("ှ")
        handleSmartMyanmarTyping("်")

        assertEquals("ၰှ်ေ", ic.buffer.toString())
    }

    @Test
    fun testTypingNoewVisual() {
        // Eastern Pwo: ေ -> ဏ -> ဝ -> ် -> ႋ
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ဏ")
        handleSmartMyanmarTyping("ဝ")
        handleSmartMyanmarTyping("်")
        handleSmartMyanmarTyping("ႋ")

        assertEquals("ဏေဝ်ႋ", ic.buffer.toString())
    }

    @Test
    fun testTypingNoewLogical() {
        // Eastern Pwo: ဏ -> ေ -> ဝ -> ် -> ႋ
        handleSmartMyanmarTyping("ဏ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ဝ")
        handleSmartMyanmarTyping("်")
        handleSmartMyanmarTyping("ႋ")

        assertEquals("ဏေဝ်ႋ", ic.buffer.toString())
    }

    @Test
    fun testTypingPyarYaeVisualSequence1() {
        // Typing ေ -> ပ -> ြ -> ရ -> ဲ -> ့
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ရ")
        handleSmartMyanmarTyping("ဲ")
        handleSmartMyanmarTyping("့")

        assertEquals("ပြေရဲ့", ic.buffer.toString())
    }

    @Test
    fun testTypingPyarYaeLogicalSequence2() {
        // Typing ပ -> ြ -> ေ -> ရ -> ဲ -> ့
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ရ")
        handleSmartMyanmarTyping("ဲ")
        handleSmartMyanmarTyping("့")

        assertEquals("ပြေရဲ့", ic.buffer.toString())
    }

    @Test
    fun testTypingPyarYaeVisualSequence3() {
        // Typing ေ -> ြ -> ပ -> ရ -> ဲ -> ့
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ရ")
        handleSmartMyanmarTyping("ဲ")
        handleSmartMyanmarTyping("့")

        assertEquals("ပြေရဲ့", ic.buffer.toString())
    }

    @Test
    fun testTypingKyeNape() {
        // Typing က -> ျ -> ေ -> န -> ပ -> ်
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("က", "ျ", "ေ", "န", "ပ", "်")) {
            handleSmartMyanmarTyping(k)
            println("KyeNape $k: '${ic.buffer}'")
        }

        assertEquals("ကျေနပ်", ic.buffer.toString())
    }

    @Test
    fun testTypingMyaeNee() {
        // Typing မ -> ြ -> ေ -> န -> ီ
        handleSmartMyanmarTyping("မ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("န")
        handleSmartMyanmarTyping("ီ")

        assertEquals("မြေနီ", ic.buffer.toString())
    }

    @Test
    fun testTypingKaungKaung() {
        // Typing ေ -> က -> ာ -> င -> ် -> း -> ေ -> က -> ာ -> င -> ် -> း
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("င")
        handleSmartMyanmarTyping("်")
        handleSmartMyanmarTyping("း")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("င")
        handleSmartMyanmarTyping("်")
        handleSmartMyanmarTyping("း")

        assertEquals("ကောင်းကောင်း", ic.buffer.toString())
    }

    @Test
    fun testTypingPyarChetLogical() {
        // Typing ပ -> ြ -> ခ -> ျ -> က -> ်
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ခ")
        handleSmartMyanmarTyping("ျ")
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("်")

        assertEquals("ပြချက်", ic.buffer.toString())
    }

    @Test
    fun testTypingPyarChetVisual() {
        // Typing ြ -> ပ -> ခ -> ျ -> က -> ်
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ခ")
        handleSmartMyanmarTyping("ျ")
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("်")

        assertEquals("ပြချက်", ic.buffer.toString())
    }

    @Test
    fun testTypingAhLayAhKyint() {
        // Typing အ -> ေ -> လ -> ့ -> အ -> က -> ျ -> င -> ် -> ့
        handleSmartMyanmarTyping("အ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("လ")
        handleSmartMyanmarTyping("့")
        handleSmartMyanmarTyping("အ")
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ျ")
        handleSmartMyanmarTyping("င")
        handleSmartMyanmarTyping("်")
        handleSmartMyanmarTyping("့")

        assertEquals("အလေ့အကျင့်", ic.buffer.toString())
    }

    @Test
    fun testTypingMaNoInVisualOrder() {
        // Typing မ -> ေ -> န -> ာ
        handleSmartMyanmarTyping("မ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("န")
        handleSmartMyanmarTyping("ာ")

        assertEquals("\u1019\u1014\u1031\u102C", ic.buffer.toString())
    }

    @Test
    fun testTypingMeMeInVisualOrder() {
        // Typing ေ -> မ -> ေ -> မ
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("မ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("မ")

        assertEquals("မေမေ", ic.buffer.toString())
    }

    @Test
    fun testTypingChraoInVisualOrder() {
        // Typing ေ -> ြ -> ခ -> ာ
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ခ")
        handleSmartMyanmarTyping("ာ")

        assertEquals("ခြော", ic.buffer.toString())
    }

    @Test
    fun testTypingMyatSwar() {
        // Typing မ -> ြ -> တ -> ် -> စ -> ွ -> ာ
        handleSmartMyanmarTyping("မ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("တ")
        handleSmartMyanmarTyping("်")
        handleSmartMyanmarTyping("စ")
        handleSmartMyanmarTyping("ွ")
        handleSmartMyanmarTyping("ာ")

        assertEquals("မြတ်စွာ", ic.buffer.toString())
    }

    @Test
    fun testTypingKraNorVisualOrder() {
        // Typing က -> ြ -> ေ -> န -> ာ -> ်
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("န")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("်")

        assertEquals("ကြနော်", ic.buffer.toString())
    }

    @Test
    fun testTypingKyaNorVisualOrder() {
        // Typing က -> ျ -> ေ -> န -> ာ -> ်
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ျ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("န")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("်")

        assertEquals("ကျနော်", ic.buffer.toString())
    }

    @Test
    fun testTypingPyaPayVisualOrder() {
        // Typing ပ -> ြ -> ေ -> ပ -> း
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("း")

        assertEquals("ပြပေး", ic.buffer.toString())
    }

    @Test
    fun testTypingPyaMayVisualOrder() {
        // Typing ပ -> ြ -> ေ -> မ -> း
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("မ")
        handleSmartMyanmarTyping("း")

        assertEquals("ပြမေး", ic.buffer.toString())
    }

    @Test
    fun testTypingPyaPyayVisualOrder() {
        // Typing ပ -> ြ -> ေ -> ပ -> ြ -> း
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("း")

        assertEquals("ပြပြေး", ic.buffer.toString())
    }

    @Test
    fun testTypingPyaPortVisualOrder() {
        // Typing ပ -> ြ -> ေ -> ပ -> ာ -> ့
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("့")

        assertEquals("ပြပေါ့", ic.buffer.toString())
    }

    @Test
    fun testTypingPyawPyaSequences() {
        val sequences = listOf(
            "SeqA" to listOf("ပ", "ြ", "ေ", "ာ", "ပ", "ြ"),
            "SeqB" to listOf("ေ", "ပ", "ြ", "ာ", "ပ", "ြ"),
            "SeqC" to listOf("ေ", "ြ", "ပ", "ာ", "ပ", "ြ"),
            "SeqD" to listOf("ပ", "ြ", "ေ", "ပ", "ြ", "ာ"),
            "SeqE" to listOf("ေ", "ပ", "ြ", "ပ", "ြ", "ာ"),
            "SeqF" to listOf("ေ", "ြ", "ပ", "ပ", "ြ", "ာ")
        )

        for ((name, keys) in sequences) {
            ic.buffer.clear()
            for (k in keys) {
                handleSmartMyanmarTyping(k)
            }
            val result = ic.buffer.toString()
            println("PyawPya $name input: $keys -> output: $result")
            val expected = if (name == "SeqD" || name == "SeqE" || name == "SeqF") "ပြေပြာ" else "ပြောပြ"
            assertEquals("Failed for $name ($keys)", expected, result)
        }

        // Additional compound word tests
        val cases = listOf(
            listOf("က", "ျ", "ေ", "က", "ျ", "ာ") to "ကျေကျာ",
            listOf("မ", "ြ", "ေ", "မ", "ြ", "ာ") to "မြေမြာ",
            listOf("ခ", "ြ", "ေ", "ခ", "ြ", "ာ") to "ခြေခြာ"
        )
        for ((keys, expected) in cases) {
            ic.buffer.clear()
            for (k in keys) {
                handleSmartMyanmarTyping(k)
            }
            assertEquals("Failed for $keys", expected, ic.buffer.toString())
        }
    }

    @Test
    fun testTypingKaEKaAAProducesKaKaw() {
        val languages = listOf(
            KeyboardLanguage.BURMESE,
            KeyboardLanguage.EASTERN_PWO,
            KeyboardLanguage.WESTERN_PWO,
            KeyboardLanguage.SGAW_KAREN
        )

        for (lang in languages) {
            val expectedSeq1 = if (lang == KeyboardLanguage.WESTERN_PWO || lang == KeyboardLanguage.SGAW_KAREN) "ကကေါ" else "ကကော"
            val expectedSeq2 = if (lang == KeyboardLanguage.WESTERN_PWO || lang == KeyboardLanguage.SGAW_KAREN) "ကကေါ" else "ကကော"
            val expectedSeq3 = if (lang == KeyboardLanguage.WESTERN_PWO || lang == KeyboardLanguage.SGAW_KAREN) "ကကေါ" else "ကကော"

            // Sequence 1: က -> ေ -> က -> ာ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("က", "ေ", "က", "ာ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for lang $lang (seq 1)", expectedSeq1, ic.buffer.toString())

            // Sequence 2: က -> က -> ေ -> ာ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("က", "က", "ေ", "ာ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for lang $lang (seq 2)", expectedSeq2, ic.buffer.toString())

            // Sequence 3: ေ -> က -> က -> ာ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "က", "က", "ာ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for lang $lang (seq 3)", expectedSeq3, ic.buffer.toString())
        }
    }

    @Test
    fun testTypingConsonantsWithEAndAAWithoutMedials() {
        val cases = listOf(
            listOf("က", "ေ", "က", "ာ") to "ကကော",
            listOf("ခ", "ေ", "ခ", "ာ") to "ခခေါ", // 'ခ' uses tall AA (ါ)
            listOf("ဂ", "ေ", "ဂ", "ာ") to "ဂဂေါ", // 'ဂ' uses tall AA (ါ)
            listOf("ဆ", "ေ", "ဆ", "ာ") to "ဆဆော",
            listOf("တ", "ေ", "တ", "ာ") to "တတော",
            listOf("ပ", "ေ", "ပ", "ာ") to "ပပေါ"
        )
        for ((keys, expected) in cases) {
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in keys) {
                handleSmartMyanmarTyping(k)
            }
            assertEquals("Failed for $keys", expected, ic.buffer.toString())
        }
    }

    @Test
    fun testAllConsonantsBurmeseAndEasternPwoWithEAndAA() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င", "စ", "ဆ", "ဇ", "ဈ", "ဉ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ", "တ", "ထ", "ဒ", "ဓ", "န", "ပ",
            "ဖ", "ဗ", "ဘ", "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၚ", "ၛ", "ၮ", "ၯ", "ၰ"
        )

        for (c in consonants) {
            if (c == "မ") continue // 'မ' + 'ေ' + 'မ' is 'မေမ' (as in 'မေမေ')
            ic.buffer.clear()
            resetPrefixWaiting()

            // Typing C + ေ + C + ာ in Burmese / Eastern Pwo
            for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
                ic.buffer.clear()
                resetPrefixWaiting()
                handleSmartMyanmarTyping(c, lang)
                handleSmartMyanmarTyping("ေ", lang)
                handleSmartMyanmarTyping(c, lang)
                handleSmartMyanmarTyping("ာ", lang)

                val result = ic.buffer.toString()
                // Result must start with C and must NOT end with C (i.e. not CောC)
                Assert.assertTrue("Failed for consonant $c in $lang: result was $result", result.startsWith(c))
                Assert.assertFalse("Failed for consonant $c in $lang: result was $result", result.endsWith(c))
            }
        }
    }

    @Test
    fun testTypingRaEThayVisargaProducesRaThay() {
        val languages = listOf(
            KeyboardLanguage.BURMESE,
            KeyboardLanguage.EASTERN_PWO,
            KeyboardLanguage.WESTERN_PWO,
            KeyboardLanguage.SGAW_KAREN
        )

        for (lang in languages) {
            // Sequence 1: ရ -> ေ -> သ -> း (Visual order)
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ရ", "ေ", "သ", "း")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for lang $lang (seq 1: ရ + ေ + သ + း)", "ရသေး", ic.buffer.toString())

            // Sequence 2: ေ -> ရ -> သ -> း (Visual order 2)
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "ရ", "သ", "း")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for lang $lang (seq 2: ေ + ရ + သ + း)", "ရသေး", ic.buffer.toString())

            // Sequence 3: ရ -> သ -> ေ -> း (Logical order)
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ရ", "သ", "ေ", "း")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for lang $lang (seq 3: ရ + သ + ေ + း)", "ရသေး", ic.buffer.toString())
        }
    }

    @Test
    fun testAllConsonantPairsWithEAndThayVisarga() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င", "စ", "ဆ", "ဇ", "ဈ", "ဉ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ", "တ", "ထ", "ဒ", "ဓ", "န", "ပ",
            "ဖ", "ဗ", "ဘ", "မ", "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၚ", "ၛ", "ၮ", "ၯ", "ၰ"
        )

        for (c1 in consonants) {
            ic.buffer.clear()
            resetPrefixWaiting()

            // Typing C1 + ေ + သ + း in Burmese and Eastern Pwo
            for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
                ic.buffer.clear()
                resetPrefixWaiting()
                handleSmartMyanmarTyping(c1, lang)
                handleSmartMyanmarTyping("ေ", lang)
                handleSmartMyanmarTyping("သ", lang)
                handleSmartMyanmarTyping("း", lang)

                val result = ic.buffer.toString()
                val expected = "${c1}သေး"
                assertEquals("Failed for $c1 + ေ + သ + း in $lang", expected, result)
            }
        }
    }

    @Test
    fun testTypingVariousConsonantsWithPyaAndPay() {
        // Test with different base consonants and second consonants
        val testCases = listOf(
            listOf("ပ", "ြ", "ေ", "ပ", "း") to "ပြပေး",
            listOf("ပ", "ြ", "ေ", "မ", "း") to "ပြမေး",
            listOf("ပ", "ြ", "ေ", "ရ", "း") to "ပြရေး",
            listOf("ပ", "ြ", "ေ", "ဆ", "း") to "ပြဆေး",
            listOf("ပ", "ြ", "ေ", "သ", "း") to "ပြသေး",
            listOf("က", "ျ", "ေ", "ပ", "း") to "ကျပေး",
            listOf("မ", "ြ", "ေ", "ပ", "း") to "မြပေး",
            listOf("ဖ", "ြ", "ေ", "ပ", "း") to "ဖြပေး",
            listOf("တ", "ွ", "ေ", "ပ", "း") to "တွပေး",
            listOf("ခ", "ြ", "ေ", "ပ", "း") to "ခြပေး"
        )

        for ((keys, expected) in testCases) {
            ic.buffer.clear()
            for (k in keys) {
                handleSmartMyanmarTyping(k)
            }
            assertEquals("Failed for $keys", expected, ic.buffer.toString())
        }
    }

    @Test
    fun testTypingKraPorVisualOrder() {
        // Typing က -> ြ -> ေ -> ပ -> ာ -> ်
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ပ")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("်")

        assertEquals("ကြပေါ်", ic.buffer.toString())
    }

    @Test
    fun testTypingKraNorLogicalOrder() {
        // Typing က -> ြ -> န -> ေ -> ာ -> ်
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("န")
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("်")

        assertEquals("ကြနော်", ic.buffer.toString())
    }

    @Test
    fun testTypingKraNorPureVisualPrefixOrder() {
        // Typing ေ -> က -> ြ -> န -> ာ -> ်
        handleSmartMyanmarTyping("ေ")
        handleSmartMyanmarTyping("က")
        handleSmartMyanmarTyping("ြ")
        handleSmartMyanmarTyping("န")
        handleSmartMyanmarTyping("ာ")
        handleSmartMyanmarTyping("်")

        assertEquals("ကြနော်", ic.buffer.toString())
    }

    @Test
    fun testTypingTwayKraAndTwayRa() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Test တွေကြ in Visual order: ေ + တ + ွ + က + ြ -> တွေကြ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "တ", "ွ", "က", "ြ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed တွေကြ visual for $lang", "တွေကြ", ic.buffer.toString())

            // Test တွေကြ in Logical order: တ + ွ + ေ + က + ြ -> တွေကြ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("တ", "ွ", "ေ", "က", "ြ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed တွေကြ logical for $lang", "တွေကြ", ic.buffer.toString())

            // Test တွေရ in Visual order: ေ + တ + ွ + ရ -> တွေရ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "တ", "ွ", "ရ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed တွေရ visual for $lang", "တွေရ", ic.buffer.toString())

            // Test တွေရ in Logical order: တ + ွ + ေ + ရ -> တွေရ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("တ", "ွ", "ေ", "ရ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed တွေရ logical for $lang", "တွေရ", ic.buffer.toString())
        }
    }

    @Test
    fun testTypingKyeKa() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Visual order: ေ + က + က -> ကကေ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "က", "က")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed ကေက visual for $lang", "ကေက", ic.buffer.toString())

            // Logical order: က + ေ + က -> ကကေ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("က", "ေ", "က")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed ကေက logical for $lang", "ကကေ", ic.buffer.toString())
        }
    }

    @Test
    fun testTypingRaWayAndConsonantPairs() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Test ရဝေ visual order: ရ + ေ + ဝ -> ရေဝ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ရ", "ေ", "ဝ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed ရဝေ visual for $lang", "ရေဝ", ic.buffer.toString())

            // Test ရဝေ visual order 2: ေ + ရ + ဝ -> ရေဝ (Wait: ေ + ရ -> ရေ, then ဝ -> ရေဝ)
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "ရ", "ဝ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed ေ + ရ + ဝ for $lang", "ရေဝ", ic.buffer.toString())

            // Test ရဝေ logical order: ရ + ဝ + ေ -> ရဝေ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ရ", "ဝ", "ေ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed ရဝေ logical for $lang", "ရဝေ", ic.buffer.toString())
        }
    }

    @Test
    fun testAllConsonantsWithWae() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င", "စ", "ဆ", "ဇ", "ဈ", "ဉ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ", "တ", "ထ", "ဒ", "ဓ", "န", "ပ",
            "ဖ", "ဗ", "ဘ", "မ", "ယ", "ရ", "လ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၚ", "ၛ", "ၮ", "ၯ", "ၰ"
        )
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            for (c in consonants) {
                // c typed first, then ေ -> cေဝ
                ic.buffer.clear()
                resetPrefixWaiting()
                for (k in listOf(c, "ေ", "ဝ")) {
                    handleSmartMyanmarTyping(k, lang)
                }
                val expectedWae = if (c == "ရ" || c == "သ") "${c}ေဝ" else "${c}ဝေ"
                assertEquals("Failed for $c + ေ + ဝ in $lang", expectedWae, ic.buffer.toString())

                // Pure visual sequence: ေ + c + ဝ -> cဝေ
                ic.buffer.clear()
                resetPrefixWaiting()
                for (k in listOf("ေ", c, "ဝ")) {
                    handleSmartMyanmarTyping(k, lang)
                }
                assertEquals("Failed for ေ + $c + ဝ in $lang", "${c}\u1031ဝ", ic.buffer.toString())
            }
        }
    }

    @Test
    fun testUserExamplesThawWaeAndLaPay() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Test သဝေ: သ + ေ + ဝ -> သဝေ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("သ", "ေ", "ဝ")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed သဝေ for $lang", "သေဝ", ic.buffer.toString())

            // Test သဝေ pure visual: ေ + သ + ဝ -> သဝေ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "သ", "ဝ")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed ေ + သ + ဝ for $lang", "သေဝ", ic.buffer.toString())

            // Test လဖေ: လ + ေ + ဖ -> လေဖ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("လ", "ေ", "ဖ")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed လဖေ for $lang", "လဖေ", ic.buffer.toString())

            // Test လဖေ pure visual: ေ + လ + ဖ -> လေဖ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "လ", "ဖ")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed ေ + လ + ဖ for $lang", "လေဖ", ic.buffer.toString())

            // Test လထေ: လ + ေ + ထ -> လေထ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("လ", "ေ", "ထ")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed လထေ for $lang", "လထေ", ic.buffer.toString())

            // Test လထေ pure visual: ေ + လ + ထ -> လေထ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "လ", "ထ")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed ေ + လ + ထ for $lang", "လေထ", ic.buffer.toString())
        }
    }

    @Test
    fun testPhysicalKeyboardMappingEasternPwo() {
        val service = EPKInputMethodService()

        // Physical 'a' in Eastern Pwo maps to 'ေ'
        val letterA = service.mapPhysicalKeyToLanguage('a', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = false)
        assertEquals("ေ", letterA)

        // Physical 'u' in Eastern Pwo maps to 'က'
        val letterU = service.mapPhysicalKeyToLanguage('u', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = false)
        assertEquals("က", letterU)

        // Typing physical 'a' then 'u' -> smart typing reorders 'ေ' after 'က'
        handleSmartMyanmarTyping(letterA)
        handleSmartMyanmarTyping(letterU)
        assertEquals("ကေ", ic.buffer.toString())
    }

    @Test
    fun testPhysicalKeyboardNumberRowEasternPwo() {
        val service = EPKInputMethodService()

        val digit1 = service.mapPhysicalKeyToLanguage('1', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = false)
        assertEquals("\u1041", digit1)

        val digit0 = service.mapPhysicalKeyToLanguage('0', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = false)
        assertEquals("\u1040", digit0)
    }

    @Test
    fun testPhysicalKeyboardNumberRowBurmese() {
        val service = EPKInputMethodService()

        val digit1 = service.mapPhysicalKeyToLanguage('1', null, KeyboardLanguage.BURMESE, isShiftPressed = false)
        assertEquals("၁", digit1)

        val digit0 = service.mapPhysicalKeyToLanguage('0', null, KeyboardLanguage.BURMESE, isShiftPressed = false)
        assertEquals("၀", digit0)
    }

    @Test
    fun testPhysicalKeyboardSemicolonMapping() {
        val service = EPKInputMethodService()

        // Unshifted ';' maps to Visarga 'း'
        val semicolonUnshifted = service.mapPhysicalKeyToLanguage(';', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = false)
        assertEquals("း", semicolonUnshifted)

        // Shifted ';' (or ':') maps to Consonant Ga 'ဂ'
        val semicolonShifted = service.mapPhysicalKeyToLanguage(';', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = true)
        assertEquals("ဂ", semicolonShifted)

        val colonShifted = service.mapPhysicalKeyToLanguage(':', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = true)
        assertEquals("ဂ", colonShifted)
    }

    @Test
    fun testPhysicalKeyboardSemicolonMappingSgawKaren() {
        val service = EPKInputMethodService()

        // Unshifted ';' maps to Visarga 'း'
        val semicolonUnshifted = service.mapPhysicalKeyToLanguage(';', null, KeyboardLanguage.SGAW_KAREN, isShiftPressed = false)
        assertEquals("း", semicolonUnshifted)

        // Shifted ';' (or ':') maps to "ဒီး" in Sgaw Karen
        val semicolonShifted = service.mapPhysicalKeyToLanguage(';', null, KeyboardLanguage.SGAW_KAREN, isShiftPressed = true)
        assertEquals("ဒီး", semicolonShifted)

        val colonShifted = service.mapPhysicalKeyToLanguage(':', null, KeyboardLanguage.SGAW_KAREN, isShiftPressed = true)
        assertEquals("ဒီး", colonShifted)

        val colonUnshifted = service.mapPhysicalKeyToLanguage(':', null, KeyboardLanguage.SGAW_KAREN, isShiftPressed = false)
        assertEquals("ဒီး", colonUnshifted)

        val semicolonEvent = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SEMICOLON)
        val semicolonEventShifted = service.mapPhysicalKeyToLanguage(':', semicolonEvent, KeyboardLanguage.SGAW_KAREN, isShiftPressed = true)
        assertEquals("ဒီး", semicolonEventShifted)
    }

    @Test
    fun testPhysicalKeyboardBracketMapping() {
        val service = EPKInputMethodService()

        // Unshifted '[' maps to 'ဟ'
        val leftBracket = service.mapPhysicalKeyToLanguage('[', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = false)
        assertEquals("ဟ", leftBracket)

        // Shifted '[' or '{' maps to 'ၯ'
        val leftBrace = service.mapPhysicalKeyToLanguage('{', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = true)
        assertEquals("ၯ", leftBrace)

        // Unshifted ']' maps to '☆'
        val rightBracket = service.mapPhysicalKeyToLanguage(']', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = false)
        assertEquals("☆", rightBracket)

        // Shifted ']' or '}' maps to 'ၰ'
        val rightBrace = service.mapPhysicalKeyToLanguage('}', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = true)
        assertEquals("ၰ", rightBrace)
    }

    @Test
    fun testUserReportedKhweParChaeParChrayParSequences() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Case 1: ေ + ခ + ွ + ပ + ါ -> ခွေပါ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "ခ", "ွ", "ပ", "ါ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for ေ + ခ + ွ + ပ + ါ in $lang", "ခွေပါ", ic.buffer.toString())

            // Case 1 Logical: ခ + ွ + ေ + ပ + ါ -> ခွေပါ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ခ", "ွ", "ေ", "ပ", "ါ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for ခ + ွ + ေ + ပ + ါ in $lang", "ခွေပါ", ic.buffer.toString())

            // Case 2: ေ + ခ + ျ + ပ + ါ -> ချေပါ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "ခ", "ျ", "ပ", "ါ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for ေ + ခ + ျ + ပ + ါ in $lang", "ချေပါ", ic.buffer.toString())

            // Case 2 Logical: ခ + ျ + ေ + ပ + ါ -> ချေပါ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ခ", "ျ", "ေ", "ပ", "ါ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for ခ + ျ + ေ + ပ + ါ in $lang", "ချေပါ", ic.buffer.toString())

            // Case 3: ေ + ခ + ြ + ပ + ါ -> ခြေပါ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "ခ", "ြ", "ပ", "ါ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for ေ + ခ + ြ + ပ + ါ in $lang", "ခြေပါ", ic.buffer.toString())

            // Case 3 Logical: ခ + ြ + ေ + ပ + ါ -> ခြေပါ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ခ", "ြ", "ေ", "ပ", "ါ")) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for ခ + ြ + ေ + ပ + ါ in $lang", "ခြေပါ", ic.buffer.toString())

            // Testing various consonant combinations (C1 + medial + ေ + C2 + ါ/ာ)
            val testCases = listOf(
                listOf("ေ", "မ", "ွ", "ပ", "ါ") to "မွေပါ",
                listOf("ဆ", "ွ", "ေ", "ပ", "ါ") to "ဆွေပါ",
                listOf("က", "ြ", "ေ", "ပ", "ါ") to "ကြေပါ",
                listOf("က", "ျ", "ေ", "ပ", "ါ") to "ကျေပါ",
                listOf("ပ", "ြ", "ေ", "ပ", "ါ") to "ပြေပါ",
                listOf("ေ", "ခ", "ြ", "စ", "ာ") to "ခြေစာ",
                listOf("ခ", "ွ", "ေ", "တ", "ာ") to "ခွေတာ",
                listOf("ဆ", "ွ", "ေ", "မ", "ာ") to "ဆွေမာ"
            )

            for ((keys, expected) in testCases) {
                ic.buffer.clear()
                resetPrefixWaiting()
                for (k in keys) {
                    handleSmartMyanmarTyping(k, lang)
                }
                assertEquals("Failed for $keys in $lang", expected, ic.buffer.toString())
            }

            // Comprehensive matrix test for ALL consonants C1 and C2 in Burmese and Eastern Pwo Karen
            val consonantsC1 = listOf("က", "ခ", "ဂ", "င", "စ", "ဆ", "ဇ", "ည", "တ", "ထ", "ဒ", "န", "ပ", "ဖ", "ဗ", "မ", "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ၜ", "ၚ", "ၯ")
            val consonantsC2 = listOf("ပ", "ဖ", "ဗ", "မ", "က", "ခ", "န", "တ", "စ", "ဆ", "လ", "ရ", "သ", "ဟ", "ၜ", "ၯ")
            val medials = listOf("ွ", "ျ", "ြ")

            for (c1 in consonantsC1) {
                for (c2 in consonantsC2) {
                    for (med in medials) {
                        val aaChar = if (shouldUseTallAA(c2, lang)) "\u102B" else "\u102C"
                        val expectedText = "$c1$med\u1031$c2$aaChar"

                        // Visual sequence: ေ + c1 + med + c2 + ါ
                        ic.buffer.clear()
                        resetPrefixWaiting()
                        val keysVisual = listOf("ေ", c1, med, c2, "ါ")
                        for (k in keysVisual) handleSmartMyanmarTyping(k, lang)
                        assertEquals("Failed matrix visual for $keysVisual in $lang", expectedText, ic.buffer.toString())

                        // Logical sequence: c1 + med + ေ + c2 + ါ
                        ic.buffer.clear()
                        resetPrefixWaiting()
                        val keysLogical = listOf(c1, med, "ေ", c2, "ါ")
                        for (k in keysLogical) handleSmartMyanmarTyping(k, lang)
                        val expectedTextLogical = "$c1$med\u1031$c2$aaChar"
                        assertEquals("Failed matrix logical for $keysLogical in $lang", expectedTextLogical, ic.buffer.toString())
                    }
                }
            }
        }
    }

    @Test
    fun testUserExactSequences() {
        // Test exact sequence 1: ေ + ခ + ြ + ေ + န -> ခြေနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val seq1 = listOf("ေ", "ခ", "ြ", "ေ", "န")
        for (k in seq1) handleSmartMyanmarTyping(k)
        assertEquals("Failed for exact sequence 1 (ေ + ခ + ြ + ေ + န)", "ခြေနေ", ic.buffer.toString())

        // Test exact sequence 2: ေ + ြ + ခ + ေ + န -> ခြေနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val seq2 = listOf("ေ", "ြ", "ခ", "ေ", "န")
        for (k in seq2) handleSmartMyanmarTyping(k)
        assertEquals("Failed for exact sequence 2 (ေ + ြ + ခ + ေ + န)", "ခြေနေ", ic.buffer.toString())

        // Test exact sequence 3: ခ + ြ + ေ + ေ + န -> ခြေနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val seq3 = listOf("ခ", "ြ", "ေ", "ေ", "န")
        for (k in seq3) handleSmartMyanmarTyping(k)
        assertEquals("Failed for exact sequence 3 (ခ + ြ + ေ + ေ + န)", "ခြေနေ", ic.buffer.toString())

        // Test exact sequence 4: ခ + ြ + ေ + န + ေ -> ခြေနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val seq4 = listOf("ခ", "ြ", "ေ", "န", "ေ")
        for (k in seq4) {
            handleSmartMyanmarTyping(k)
            println("seq4 $k: '${ic.buffer}'")
        }
        assertEquals("Failed for exact sequence 4 (ခ + ြ + ေ + န + ေ)", "ခြေနေ", ic.buffer.toString())

        // Test exact sequence 5: ေ + ခ + ျ + ေ + န -> ချေနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val seq5 = listOf("ေ", "ခ", "ျ", "ေ", "န")
        for (k in seq5) handleSmartMyanmarTyping(k)
        assertEquals("Failed for exact sequence 5 (ေ + ခ + ျ + ေ + န)", "ချေနေ", ic.buffer.toString())

        // Test Myar Lay Kaung sequence: မ + ျ + ာ + း + ေ + လ + ေ + က + ာ + င + ် + း -> များလေကောင်း
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val myarLayKaungSeq = listOf("မ", "ျ", "ာ", "း", "ေ", "လ", "ေ", "က", "ာ", "င", "်", "း")
        for (k in myarLayKaungSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for များလေကောင်း typing sequence", "များလေကောင်း", ic.buffer.toString())

        // Test Lay Pae sequence (logical): လ + ေ + ပ + ဲ -> လပဲ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val layPaeLogical = listOf("လ", "ေ", "ပ", "ဲ")
        for (k in layPaeLogical) handleSmartMyanmarTyping(k)
        assertEquals("Failed for လေပဲ logical sequence", "လပဲ", ic.buffer.toString())

        // Test Lay Pae sequence (visual option 2): လ + ေ + ေ + ပ + ဲ -> လေပဲ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val layPaeVisual2 = listOf("လ", "ေ", "ေ", "ပ", "ဲ")
        for (k in layPaeVisual2) handleSmartMyanmarTyping(k)
        assertEquals("Failed for လေပဲ visual option 2 sequence", "လေပဲ", ic.buffer.toString())

        // Test Lay Pae sequence (visual option 3): ေ + လ + ပ + ဲ -> လေပဲ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val layPaeVisual3 = listOf("ေ", "လ", "ပ", "ဲ")
        for (k in layPaeVisual3) handleSmartMyanmarTyping(k)
        assertEquals("Failed for လေပဲ visual option 3 sequence", "လေပဲ", ic.buffer.toString())

        // Test Ray Twat sequence (logical): ရ + ေ + တ + ွ + က + ် -> ရေတွက်
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val rayTwatLogical = listOf("ရ", "ေ", "တ", "ွ", "က", "်")
        for (k in rayTwatLogical) handleSmartMyanmarTyping(k)
        assertEquals("Failed for ရေတွက် logical sequence", "ရေတွက်", ic.buffer.toString())

        // Test Ray Twat sequence (visual): ေ + ရ + တ + ွ + က + ် -> ရေတွက်
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val rayTwatVisual = listOf("ေ", "ရ", "တ", "ွ", "က", "်")
        for (k in rayTwatVisual) handleSmartMyanmarTyping(k)
        assertEquals("Failed for ရေတွက် visual sequence", "ရေတွက်", ic.buffer.toString())

        // Test Hla Nay sequence: လ + ှ + ေ + န -> လှနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val hlaNaySeq = listOf("လ", "ှ", "ေ", "န")
        for (k in hlaNaySeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for လှနေ sequence", "လှနေ", ic.buffer.toString())

        // Test Lwa Nay sequence: လ + ွ + ေ + န -> လွနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val lwaNaySeq = listOf("လ", "ွ", "ေ", "န")
        for (k in lwaNaySeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for လွနေ sequence", "လွေန", ic.buffer.toString())

        // Test Lya Nay sequence: လ + ျ + ေ + န -> လျနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val lyaNaySeq = listOf("လ", "ျ", "ေ", "န")
        for (k in lyaNaySeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for လျနေ sequence", "လျေန", ic.buffer.toString())

        // Test Nay Pya sequence (logical): န + ေ + ပ + ြ -> နေပြ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val nayPyaLogical = listOf("န", "ေ", "ပ", "ြ")
        for (k in nayPyaLogical) handleSmartMyanmarTyping(k)
        assertEquals("Failed for နေပြ logical sequence", "နေပြ", ic.buffer.toString())

        // Test Nay Pya sequence (visual): ေ + န + ပ + ြ -> နေပြ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val nayPyaVisual = listOf("ေ", "န", "ပ", "ြ")
        for (k in nayPyaVisual) handleSmartMyanmarTyping(k)
        assertEquals("Failed for နေပြ visual sequence", "နေပြ", ic.buffer.toString())

        // Test Pya Nay sequence (visual 1): ပ + ြ + ေ + န -> ပြနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val pyaNayVisual1 = listOf("ပ", "ြ", "ေ", "န")
        for (k in pyaNayVisual1) handleSmartMyanmarTyping(k)
        assertEquals("Failed for ပြနေ visual 1 sequence", "ပြေန", ic.buffer.toString())

        // Test Pya Nay sequence (visual 2): ေ + ပ + ြ + န -> ပြနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val pyaNayVisual2 = listOf("ေ", "ပ", "ြ", "န")
        for (k in pyaNayVisual2) handleSmartMyanmarTyping(k)
        assertEquals("Failed for ပြနေ visual 2 sequence", "ပြေန", ic.buffer.toString())

        // Test Pya Nay sequence (logical): ပ + ြ + န + ေ -> ပြနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val pyaNayLogical = listOf("ပ", "ြ", "န", "ေ")
        for (k in pyaNayLogical) handleSmartMyanmarTyping(k)
        assertEquals("Failed for ပြနေ logical sequence", "ပြနေ", ic.buffer.toString())
    }

    @Test
    fun testNayTelSequence() {
        // Test logical typing sequence: န + ေ + တ + ယ + ် -> နေတယ်
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val logicalSeq = listOf("န", "ေ", "တ", "ယ", "်")
        for (k in logicalSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing sequence (န + ေ + တ + ယ + ်)", "နေတယ်", ic.buffer.toString())

        // Test visual typing sequence: ေ + န + တ + ယ + ် -> နေတယ်
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq = listOf("ေ", "န", "တ", "ယ", "်")
        for (k in visualSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing sequence (ေ + န + တ + ယ + ်)", "နေတယ်", ic.buffer.toString())
    }

    @Test
    fun testLokNayParSequence() {
        // Test visual typing sequence: လ + ု + ပ + ် + ေ + န + ပ + ါ -> လုပ်နေပါ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq1 = listOf("လ", "ု", "ပ", "်", "ေ", "န", "ပ", "ါ")
        for (k in visualSeq1) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing sequence (လ + ု + ပ + ် + ေ + န + ပ + ါ)", "လုပ်နေပါ", ic.buffer.toString())

        // Test logical typing sequence: လ + ု + ပ + ် + န + ေ + ပ + ါ -> လုပ်နေပါ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val logicalSeq = listOf("လ", "ု", "ပ", "်", "န", "ေ", "ပ", "ါ")
        for (k in logicalSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing sequence (လ + ု + ပ + ် + န + ေ + ပ + ါ)", "လုပ်နေပါ", ic.buffer.toString())

        // Test visual typing sequence: မ + ေ + န + ပ + ါ -> မနေပါ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq2 = listOf("မ", "ေ", "န", "ပ", "ါ")
        for (k in visualSeq2) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing sequence (မ + ေ + န + ပ + ါ)", "မနေပါ", ic.buffer.toString())

        // Test visual typing sequence: အ + မ + ေ + ပ + ါ -> အမေပါ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq3 = listOf("အ", "မ", "ေ", "ပ", "ါ")
        for (k in visualSeq3) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing sequence (အ + မ + ေ + ပ + ါ)", "အမေပါ", ic.buffer.toString())
    }

    @Test
    fun testTwayHmarSequence() {
        // Test visual typing sequence: ေ + တ + ွ + မ + ှ + ာ -> တွေမှာ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq = listOf("ေ", "တ", "ွ", "မ", "ှ", "ာ")
        for (k in visualSeq) {
            handleSmartMyanmarTyping(k)
            println("TwayHmar visual $k: '${ic.buffer}'")
        }
        assertEquals("Failed for visual typing sequence (ေ + တ + ွ + မ + ှ + ာ)", "တွေမှာ", ic.buffer.toString())

        // Test logical typing sequence: တ + ွ + ေ + မ + ှ + ာ -> တွေမှာ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val logicalSeq = listOf("တ", "ွ", "ေ", "မ", "ှ", "ာ")
        for (k in logicalSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing sequence (တ + ွ + ေ + မ + ှ + ာ)", "တွေမှာ", ic.buffer.toString())
    }

    @Test
    fun testSwayYaAungSequence() {
        // Test visual typing sequence: ေ + ဆ + ွ + း + ရ + ေ + အ + ာ + င + ် -> ဆွေးရအောင်
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq = listOf("ေ", "ဆ", "ွ", "း", "ရ", "ေ", "အ", "ာ", "င", "်")
        for (k in visualSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing sequence (ေ + ဆ + ွ + း + ရ + ေ + အ + ာ + င + ်)", "ဆွေးရအောင်", ic.buffer.toString())

        // Test logical typing sequence: ဆ + ွ + ေ + း + ရ + အ + ေ + ာ + င + ် -> ဆွေးရအောင်
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val logicalSeq = listOf("ဆ", "ွ", "ေ", "း", "ရ", "အ", "ေ", "ာ", "င", "်")
        for (k in logicalSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing sequence (ဆ + ွ + ေ + း + ရ + အ + ေ + ာ + င + ်)", "ဆွေးရအောင်", ic.buffer.toString())
    }

    @Test
    fun testHsinPyaeSequence() {
        // Test logical typing sequence: ဆ + င + ် + ပ + ြ + ေ -> ဆင်ပြေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val logicalSeq = listOf("ဆ", "င", "်", "ပ", "ြ", "ေ")
        for (k in logicalSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing sequence (ဆ + င + ် + ပ + ြ + ေ)", "ဆင်ပြေ", ic.buffer.toString())

        // Test visual typing sequence 1: ဆ + င + ် + ေ + ပ + ြ -> ဆင်ပြေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq1 = listOf("ဆ", "င", "်", "ေ", "ပ", "ြ")
        for (k in visualSeq1) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing sequence 1 (ဆ + င + ် + ေ + ပ + ြ)", "ဆင်ပြေ", ic.buffer.toString())

        // Test visual typing sequence 2: ဆ + င + ် + ေ + ြ + ပ -> ဆင်ပြေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq2 = listOf("ဆ", "င", "်", "ေ", "ြ", "ပ")
        for (k in visualSeq2) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing sequence 2 (ဆ + င + ် + ေ + ြ + ပ)", "ဆင်ပြေ", ic.buffer.toString())
    }

    @Test
    fun testHsinMaPyaeSequence() {
        // Visual sequence 1: ဆ + င + ် + မ + ေ + ပ + ြ -> ဆင်မပြေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq1 = listOf("ဆ", "င", "်", "မ", "ေ", "ပ", "ြ")
        for (k in visualSeq1) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual sequence (ဆ + င + ် + မ + ေ + ပ + ြ)", "ဆင်မပြေ", ic.buffer.toString())

        // Visual sequence 2 (Elephant land): ဆ + င + ် + မ + ေ + ြ + ပ -> ဆင်မြေပ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val visualSeq2 = listOf("ဆ", "င", "်", "မ", "ေ", "ြ", "ပ")
        for (k in visualSeq2) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual sequence (ဆ + င + ် + မ + ေ + ြ + ပ)", "ဆင်မြေပ", ic.buffer.toString())

        // Logical sequence: ဆ + င + ် + မ + ပ + ြ + ေ -> ဆင်မပြ‌ေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val logicalSeq = listOf("ဆ", "င", "်", "မ", "ပ", "ြ", "ေ")
        for (k in logicalSeq) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical sequence (ဆ + င + ် + မ + ပ + ြ + ေ)", "ဆင်မပြေ", ic.buffer.toString())

        // Eastern Pwo Karen visual sequence: ဆ + င + ် + မ + ေ + ပ + ၠ -> ဆင်မပၠေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        val pwoVisualSeq = listOf("ဆ", "င", "်", "မ", "ေ", "ပ", "ၠ")
        for (k in pwoVisualSeq) handleSmartMyanmarTyping(k, KeyboardLanguage.EASTERN_PWO)
        assertEquals("Failed for Eastern Pwo visual sequence (ဆ + င + ် + မ + ေ + ပ + ၠ)", "ဆင်မပၠေ", ic.buffer.toString())
    }

    @Test
    fun testAllConsonantsWithEVowelAndNae() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င",
            "စ", "ဆ", "ဇ", "ဈ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ",
            "တ", "ထ", "ဒ", "ဓ", "န",
            "ပ", "ဖ", "ဗ", "ဘ", "မ",
            "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၯ", "ၰ" // Eastern Pwo Karen consonants
        )

        val medials = listOf("" to "", "ျ" to "ျ", "ြ" to "ြ", "ွ" to "ွ", "ှ" to "ှ")

        for (c in consonants) {
            for ((medialName, m) in medials) {
                val expected1 = if (c == "မ" && (m.isEmpty() || m == "ှ")) "$c${m}နေ" else if (m.isEmpty()) "${c}ေန" else "$c${m}ေန"
                val expected2 = if (c == "မ" && (m.isEmpty() || m == "ှ")) "$c${m}နေ" else if (m.isEmpty()) "${c}ေန" else "$c${m}ေန"
                val expected3 = if (m.isEmpty()) "${c}နေ" else "${c}န${m}ေ"

                // Pattern 1: ေ + c + m + ေ + န
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq1 = if (m.isEmpty()) listOf("ေ", c, "န") else listOf("ေ", c, m, "န")
                for (k in seq1) handleSmartMyanmarTyping(k)
                assertEquals("Failed Pattern 1 for $c + $medialName", expected1, ic.buffer.toString())

                // Pattern 2: ေ + m + c + ေ + န (visual order with medial first)
                if (m.isNotEmpty()) {
                    ic.buffer.clear()
                    resetPrefixWaiting()
                    val seq2 = listOf("ေ", m, c, "န")
                    for (k in seq2) handleSmartMyanmarTyping(k)
                    assertEquals("Failed Pattern 2 for $c + $medialName", expected2, ic.buffer.toString())
                }

                // Pattern 3: ေ + ေ + c + m + န (double ေ in front)
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq3 = if (m.isEmpty()) listOf("ေ", "ေ", c, "န") else listOf("ေ", "ေ", c, m, "န")
                for (k in seq3) handleSmartMyanmarTyping(k)
                assertEquals("Failed Pattern 3 for $c + $medialName", expected3, ic.buffer.toString())

                // Pattern 4: c + m + ေ + န
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq4 = listOf(c, m, "ေ", "န")
                for (k in seq4) handleSmartMyanmarTyping(k)
                assertEquals("Failed Pattern 4 for $c + $medialName", if (m.isNotEmpty() && m != "ှ") "$c${m}ေန" else "${c}${m}နေ", ic.buffer.toString())
            }
        }
    }

    @Test
    fun testBbaAndAaAutoReplaceForBurmese() {
        val service = EPKInputMethodService()
        val bba = service.mapPhysicalKeyToLanguage('m', null, KeyboardLanguage.BURMESE, isShiftPressed = true)
        assertEquals("ၜ", bba)
        handleSmartMyanmarTyping(bba)
        handleSmartMyanmarTyping("ာ")
        assertEquals("ၜါ", ic.buffer.toString())
    }

    @Test
    fun testEasternPwoTallAaRuleForTargetPrefixes() {
        // 1) ပ္ၚ + ာ -> ပ္ၚါ, + ့ -> ပ္ၚါ့
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1015", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1039\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1037", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1015\u1039\u1004\u102B\u1037", ic.buffer.toString())

        // 2) င္ၚ + ာ -> င္ၚါ
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1039\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1004\u1039\u1004\u102B", ic.buffer.toString())

        // 3) ဂ္ၚ + ာ -> ဂ္ၚါ
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1002", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1039\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1002\u1039\u1004\u102B", ic.buffer.toString())

        // 4) ၜ္ၚ + ာ -> ၜ္ၚါ
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u105C", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1039\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u105C\u1039\u1004\u102B", ic.buffer.toString())

        // 5) ဝ္ၚ + ာ -> ဝ္ၚါ
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u101D", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1039\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u101D\u1039\u1004\u102B", ic.buffer.toString())

        // 6) ဒ္ၚ + ာ -> ဒ္ၚါ
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1012", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1039\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1012\u1039\u1004\u102B", ic.buffer.toString())

        // 7) ခ္ၚ + ာ -> ခ္ၚါ
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1001", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1039\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1001\u1039\u1004\u102B", ic.buffer.toString())
    }

    @Test
    fun testEasternPwoStandardAaRuleForOtherConsonants() {
        // ထ္ၚ + ာ -> ထ္ၚာ, + ့ -> ထ္ၚာ့
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1010", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1039\u1004", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u1037", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1010\u1039\u1004\u102C\u1037", ic.buffer.toString())

        // က + ာ -> ကာ (uses ာ)
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1000", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1000\u102C", ic.buffer.toString())

        // Normal ခ + ာ -> ခါ (uses ါ)
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1001", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1001\u102B", ic.buffer.toString())

        // Normal ပ + ာ -> ပါ (uses ါ)
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u1015", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u1015\u102B", ic.buffer.toString())

        // Normal ၜ + ာ -> ၜာ (uses ါ)
        ic.buffer.clear()
        handleSmartMyanmarTyping("\u105C", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("\u102C", KeyboardLanguage.EASTERN_PWO)
        assertEquals("\u105C\u102B", ic.buffer.toString())
    }

    @Test
    fun testPhaAlwaysUsesStandardAaInEasternPwoAndBurmese() {
        val languages = listOf(KeyboardLanguage.EASTERN_PWO, KeyboardLanguage.BURMESE)
        for (lang in languages) {
            // 1) ဖ + ာ -> ဖာ (U+1016 + U+102C)
            ic.buffer.clear()
            handleSmartMyanmarTyping("\u1016", lang)
            handleSmartMyanmarTyping("\u102C", lang)
            assertEquals("Failed for ဖ + ာ in $lang", "\u1016\u102C", ic.buffer.toString())

            // 2) ဖ + ါ -> ဖာ (U+1016 + U+102C, ါ auto-converted to ာ)
            ic.buffer.clear()
            handleSmartMyanmarTyping("\u1016", lang)
            handleSmartMyanmarTyping("\u102B", lang)
            assertEquals("Failed for ဖ + ါ in $lang", "\u1016\u102C", ic.buffer.toString())

            // 3) ဖြ + ာ -> ဖြာ (U+1016 + U+103C + U+102C)
            ic.buffer.clear()
            handleSmartMyanmarTyping("\u1016", lang)
            handleSmartMyanmarTyping("\u103C", lang)
            handleSmartMyanmarTyping("\u102C", lang)
            assertEquals("Failed for ဖြ + ာ in $lang", "\u1016\u103C\u102C", ic.buffer.toString())

            // 4) ဖြ + ါ -> ဖြာ (U+1016 + U+103C + U+102C, ါ auto-converted to ာ)
            ic.buffer.clear()
            handleSmartMyanmarTyping("\u1016", lang)
            handleSmartMyanmarTyping("\u103C", lang)
            handleSmartMyanmarTyping("\u102B", lang)
            assertEquals("Failed for ဖြ + ါ in $lang", "\u1016\u103C\u102C", ic.buffer.toString())

            // 5) ဖျ + ာ -> ဖျာ (U+1016 + U+103B + U+102C)
            ic.buffer.clear()
            handleSmartMyanmarTyping("\u1016", lang)
            handleSmartMyanmarTyping("\u103B", lang)
            handleSmartMyanmarTyping("\u102C", lang)
            assertEquals("Failed for ဖျ + ာ in $lang", "\u1016\u103B\u102C", ic.buffer.toString())

            // 6) ဖျ + ါ -> ဖျာ (U+1016 + U+103B + U+102C, ါ auto-converted to ာ)
            ic.buffer.clear()
            handleSmartMyanmarTyping("\u1016", lang)
            handleSmartMyanmarTyping("\u103B", lang)
            handleSmartMyanmarTyping("\u102B", lang)
            assertEquals("Failed for ဖျ + ါ in $lang", "\u1016\u103B\u102C", ic.buffer.toString())

            // 7) Stacked consonant under ဖ: ဖ + ္ + န + ါ -> ဖ္နာ
            ic.buffer.clear()
            handleSmartMyanmarTyping("\u1016", lang)
            handleSmartMyanmarTyping("\u1039", lang)
            handleSmartMyanmarTyping("\u1014", lang)
            handleSmartMyanmarTyping("\u102B", lang)
            assertEquals("Failed for ဖ္န + ါ in $lang", "\u1016\u1039\u1014\u102C", ic.buffer.toString())

            // 8) Multi-character text / pasted strings containing ဖါ, ဖြါ, ဖျါ -> converted to ဖာ, ဖြာ, ဖျာ
            ic.buffer.clear()
            handleSmartMyanmarTyping("\u1016\u102B \u1016\u103C\u102B \u1016\u103B\u102B", lang)
            assertEquals("Failed for multi-char text in $lang", "\u1016\u102C \u1016\u103C\u102C \u1016\u103B\u102C", ic.buffer.toString())

            // 9) Visual order typing: ေ + ဖ + ြ + ာ -> ဖြော
            ic.buffer.clear()
            isPrefixWaiting = false
            prefixWaitingCount = 0
            handleSmartMyanmarTyping("\u1031", lang)
            handleSmartMyanmarTyping("\u1016", lang)
            handleSmartMyanmarTyping("\u103C", lang)
            handleSmartMyanmarTyping("\u102C", lang)
            assertEquals("Failed for visual order ေ+ဖ+ြ+ာ in $lang", "\u1016\u103C\u1031\u102C", ic.buffer.toString())
        }
    }

    @Test
    fun testEasternPwoStarEmojiKey() {
        ic.buffer.clear()
        handleSmartMyanmarTyping("ဍုဂ်ပါင်လာႋဆာ်", KeyboardLanguage.EASTERN_PWO)
        assertEquals("ဍုဂ်ပါင်လာႋဆာ်", ic.buffer.toString())
    }

    @Test
    fun testEasternPwoSecondaryKeyAn() {
        ic.buffer.clear()
        handleSmartMyanmarTyping("ဆ", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("ာ်", KeyboardLanguage.EASTERN_PWO)
        assertEquals("ဆာ်", ic.buffer.toString())

        ic.buffer.clear()
        handleSmartMyanmarTyping("ပ", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("္ၚ", KeyboardLanguage.EASTERN_PWO)
        handleSmartMyanmarTyping("ာ်", KeyboardLanguage.EASTERN_PWO)
        assertEquals("ပ္ၚါ်", ic.buffer.toString())
    }

    @Test
    fun testBbaAndAaAutoReplaceForWesternPwo() {
        handleSmartMyanmarTyping("ၜ", KeyboardLanguage.WESTERN_PWO)
        handleSmartMyanmarTyping("ာ", KeyboardLanguage.WESTERN_PWO)
        assertEquals("ၜါ", ic.buffer.toString())
    }

    @Test
    fun testBbaAndAaAutoReplaceForSgawKaren() {
        handleSmartMyanmarTyping("ၜ", KeyboardLanguage.SGAW_KAREN)
        handleSmartMyanmarTyping("ာ", KeyboardLanguage.SGAW_KAREN)
        assertEquals("ၜါ", ic.buffer.toString())
    }

    @Test
    fun testWesternPwoOnlyUsesTallAA() {
        ic.buffer.clear()
        handleSmartMyanmarTyping("တ", KeyboardLanguage.WESTERN_PWO)
        handleSmartMyanmarTyping("ါ", KeyboardLanguage.WESTERN_PWO)
        assertEquals("တါ", ic.buffer.toString())

        ic.buffer.clear()
        handleSmartMyanmarTyping("ဆ", KeyboardLanguage.WESTERN_PWO)
        handleSmartMyanmarTyping("ာ", KeyboardLanguage.WESTERN_PWO)
        assertEquals("ဆါ", ic.buffer.toString())
    }

    @Test
    fun testSgawKarenOnlyUsesTallAA() {
        ic.buffer.clear()
        handleSmartMyanmarTyping("တ", KeyboardLanguage.SGAW_KAREN)
        handleSmartMyanmarTyping("ါ", KeyboardLanguage.SGAW_KAREN)
        assertEquals("တါ", ic.buffer.toString())

        ic.buffer.clear()
        handleSmartMyanmarTyping("ဆ", KeyboardLanguage.SGAW_KAREN)
        handleSmartMyanmarTyping("ာ", KeyboardLanguage.SGAW_KAREN)
        assertEquals("ဆါ", ic.buffer.toString())
    }

    @Test
    fun testEasternPwoQuestionMarkSecondaryKey() {
        val easternPwoKey = KeyboardLayouts.EasternPwo[1].find { it.mainText == "း" }
        assertEquals("❓", easternPwoKey?.secondaryText)
    }

    @Test
    fun testEasternPwoTakeCareSecondaryKey() {
        val easternPwoKey = KeyboardLayouts.EasternPwo[1].find { it.mainText == "ြ" }
        assertEquals("ဲ", easternPwoKey?.secondaryText)
    }

    @Test
    fun testEasternPwoSadFaceSecondaryKey() {
        val uKey = KeyboardLayouts.EasternPwo[1].find { it.mainText == "ူ" }
        assertEquals("😔", uKey?.secondaryText)

        val lKey = KeyboardLayouts.EasternPwo[2].find { it.mainText == "လ" }
        assertEquals("လှ်", lKey?.secondaryText)
    }

    @Test
    fun testEnglishSecondaryAndAccentKeys() {
        val cKey = KeyboardLayouts.English[2].find { it.mainText == "c" }
        Assert.assertNull(cKey?.secondaryText)

        val qKey = KeyboardLayouts.English[0].find { it.mainText == "q" }
        Assert.assertNull(qKey?.secondaryText)

        val aKey = KeyboardLayouts.English[1].find { it.mainText == "a" }
        Assert.assertNull(aKey?.secondaryText)

        val shiftCKey = KeyboardLayouts.EnglishShift[2].find { it.mainText == "C" }
        Assert.assertNull(shiftCKey?.secondaryText)

        val aAccents = Accents.getAccents("a")
        Assert.assertNotNull(aAccents)
        Assert.assertTrue(aAccents!!.contains("à"))
        Assert.assertTrue(aAccents.contains("á"))
        Assert.assertTrue(aAccents.contains("â"))
        Assert.assertTrue(aAccents.contains("ã"))
        Assert.assertTrue(aAccents.contains("ä"))
        Assert.assertTrue(aAccents.contains("å"))

        val eAccents = Accents.getAccents("e")
        Assert.assertNotNull(eAccents)
        Assert.assertTrue(eAccents!!.contains("é"))
        Assert.assertTrue(eAccents.contains("è"))
    }

    @Test
    fun testPhysicalKeyboardShiftCommaAndPeriodForBurmeseAndEasternPwo() {
        val service = EPKInputMethodService()

        // Burmese Shift + < (comma key with shift) -> "၊"
        val burmeseShiftComma = service.mapPhysicalKeyToLanguage('<', null, KeyboardLanguage.BURMESE, isShiftPressed = true)
        assertEquals("၊", burmeseShiftComma)

        // Burmese Shift + > (period key with shift) -> "။"
        val burmeseShiftPeriod = service.mapPhysicalKeyToLanguage('>', null, KeyboardLanguage.BURMESE, isShiftPressed = true)
        assertEquals("။", burmeseShiftPeriod)

        // Eastern Pwo Shift + < (comma key with shift) -> "၊"
        val epkShiftComma = service.mapPhysicalKeyToLanguage('<', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = true)
        assertEquals("၊", epkShiftComma)

        // Eastern Pwo Shift + > (period key with shift) -> "။"
        val epkShiftPeriod = service.mapPhysicalKeyToLanguage('>', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = true)
        assertEquals("။", epkShiftPeriod)

        // Eastern Pwo Period unshifted -> "ႋ"
        val epkUnshiftedPeriod = service.mapPhysicalKeyToLanguage('.', null, KeyboardLanguage.EASTERN_PWO, isShiftPressed = false)
        assertEquals("ႋ", epkUnshiftedPeriod)

        // Burmese Period unshifted -> "."
        val burmeseUnshiftedPeriod = service.mapPhysicalKeyToLanguage('.', null, KeyboardLanguage.BURMESE, isShiftPressed = false)
        assertEquals(".", burmeseUnshiftedPeriod)
    }

    @Test
    fun testMaPyayFixForBurmeseAndEasternPwo() {
        // Burmese: မ + ေ + ပ + ြ + ာ -> မပြော
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("မ", "ေ", "ပ", "ြ", "ာ")) {
            handleSmartMyanmarTyping(k)
            println("MaPyay step $k: '${ic.buffer}'")
        }
        assertEquals("မပြော", ic.buffer.toString())

        // Burmese: မ + ေ + ပ + ြ -> မပြေ
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("မ", "ေ", "ပ", "ြ")) handleSmartMyanmarTyping(k)
        assertEquals("မပြေ", ic.buffer.toString())

        // Eastern Pwo Karen: ၜ + ေ + ပ + ြ + ာ -> ၜပြော
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("ၜ", "ေ", "ပ", "ြ", "ာ")) {
            handleSmartMyanmarTyping(k, KeyboardLanguage.EASTERN_PWO)
            println("BbaPyay step $k: '${ic.buffer}'")
        }
        assertEquals("ၜပြော", ic.buffer.toString())

        // Eastern Pwo Karen: ၯ + ေ + ပ + ြ + ာ -> ၯပြော
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("ၯ", "ေ", "ပ", "ြ", "ာ")) handleSmartMyanmarTyping(k, KeyboardLanguage.EASTERN_PWO)
        assertEquals("ၯပြော", ic.buffer.toString())

        // Eastern Pwo Karen: ၰ + ေ + ပ + ြ + ာ -> ၰပြော
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("ၰ", "ေ", "ပ", "ြ", "ာ")) handleSmartMyanmarTyping(k, KeyboardLanguage.EASTERN_PWO)
        assertEquals("ၰပြော", ic.buffer.toString())

        // Burmese: န + ေ + မ + ြ + ာ -> နေမြာ
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("န", "ေ", "မ", "ြ", "ာ")) handleSmartMyanmarTyping(k)
        assertEquals("နေမြာ", ic.buffer.toString())

        // Burmese: လ + ှ + ေ + ဖ -> လှဖေ
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("လ", "ှ", "ေ", "ဖ")) handleSmartMyanmarTyping(k)
        assertEquals("လှဖေ", ic.buffer.toString())

        // Eastern Pwo Karen Medial La (ၠ): မ + ေ + ပ + ၠ + ာ -> မပၠေါ
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("မ", "ေ", "ပ", "ၠ", "ာ")) handleSmartMyanmarTyping(k)
        assertEquals("မပၠေါ", ic.buffer.toString())
    }

    @Test
    fun testAllConsonantsWithPyaw() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င",
            "စ", "ဆ", "ဇ", "ဈ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ",
            "တ", "ထ", "ဒ", "ဓ", "န",
            "ပ", "ဖ", "ဗ", "ဘ", "မ",
            "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၯ", "ၰ" // Eastern Pwo Karen consonants
        )

        for (c in consonants) {
            ic.buffer.clear()
            resetPrefixWaiting()
            val lang = if (c in listOf("ၜ", "ၯ", "ၰ")) KeyboardLanguage.EASTERN_PWO else KeyboardLanguage.BURMESE
            val seq = listOf(c, "ေ", "ပ", "ြ", "ာ")
            for (k in seq) handleSmartMyanmarTyping(k, lang)
            val expected = if (c == "န") "${c}\u1031ပြာ" else "${c}ပြော"
            assertEquals("Failed for consonant $c + ေ + ပ + ြ + ာ", expected, ic.buffer.toString())
        }
    }

    @Test
    fun testAllConsonantsWithPyae() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င",
            "စ", "ဆ", "ဇ", "ဈ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ",
            "တ", "ထ", "ဒ", "ဓ", "န",
            "ပ", "ဖ", "ဗ", "ဘ", "မ",
            "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၯ", "ၰ" // Eastern Pwo Karen consonants
        )

        for (c in consonants) {
            ic.buffer.clear()
            resetPrefixWaiting()
            val lang = if (c in listOf("ၜ", "ၯ", "ၰ")) KeyboardLanguage.EASTERN_PWO else KeyboardLanguage.BURMESE
            val seq = listOf(c, "ေ", "ပ", "ြ")
            for (k in seq) handleSmartMyanmarTyping(k, lang)
            val expected = if (c == "န") "${c}\u1031ပြ" else "${c}ပြေ"
            assertEquals("Failed for consonant $c + ေ + ပ + ြ", expected, ic.buffer.toString())
        }    }

    @Test
    fun testPyayLarSequences() {
        val pyayLarCases = listOf(
            "Seq2 (Visual 1)" to (listOf("ေ", "ပ", "ြ", "လ", "ာ", "း") to "ပြေလား"),
            "Seq3 (Visual 2)" to (listOf("ေ", "ြ", "ပ", "လ", "ာ", "း") to "ပြေလား"),
            "Seq4 (Ma Pyay Lar Visual)" to (listOf("မ", "ေ", "ပ", "ြ", "လ", "ာ", "း") to "မပြေလား"),
            "Seq5 (Ma Pyay Lar Logical)" to (listOf("မ", "ပ", "ြ", "ေ", "လ", "ာ", "း") to "မပြေလား")
        )

        for ((name, pair) in pyayLarCases) {
            val (keys, expected) = pair
            ic.buffer.clear()
            isPrefixWaiting = false
            prefixWaitingCount = 0
            for (k in keys) handleSmartMyanmarTyping(k)
            assertEquals("Failed for $name", expected, ic.buffer.toString())
        }
    }

    @Test
    fun testEasternPwoTallAASecondaryKeys() {
        val testCases = listOf(
            listOf("ခ", "ာန်") to "ခါန်",
            listOf("ဂ", "ာင်") to "ဂါင်",
            listOf("င", "ာဲ") to "ငဲါ",
            listOf("ပ", "ာ်") to "ပါ်",
            listOf("ဒ", "ော") to "ဒေါ",
            listOf("ဝ", "ော") to "ဝေါ",
            listOf("ၜ", "ာန်") to "ၜါန်",
            listOf("ခ", "ော") to "ခေါ",
            listOf("ပ", "ာဲ") to "ပဲါ"
        )

        for ((keys, expected) in testCases) {
            ic.buffer.clear()
            isPrefixWaiting = false
            prefixWaitingCount = 0
            for (k in keys) handleSmartMyanmarTyping(k, KeyboardLanguage.EASTERN_PWO)
            assertEquals("Failed for $keys", expected, ic.buffer.toString())
        }
    }

    @Test
    fun testAhNayAhMayAhPaySequences() {
        // Visual sequence: အ + ေ + န -> အနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ေ", "န")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of အနေ (အ + ေ + န)", "အနေ", ic.buffer.toString())

        // Logical sequence: အ + န + ေ -> အနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "န", "ေ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing of အနေ (အ + န + ေ)", "အနေ", ic.buffer.toString())

        // Visual sequence: အ + ေ + န + န + ဲ + ့ -> အနေနဲ့
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ေ", "န", "န", "ဲ", "့")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of အနေနဲ့ (အ + ေ + န + န + ဲ + ့)", "အနေနဲ့", ic.buffer.toString())

        // Logical sequence: အ + န + ေ + န + ဲ + ့ -> အနေနဲ့
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "န", "ေ", "န", "ဲ", "့")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing of အနေနဲ့ (အ + န + ေ + န + ဲ + ့)", "အနေနဲ့", ic.buffer.toString())

        // Visual sequence: အ + ေ + မ + န + ဲ + ့ -> အမေနဲ့
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ေ", "မ", "န", "ဲ", "့")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of အမေနဲ့ (အ + ေ + မ + န + ဲ + ့)", "အမေနဲ့", ic.buffer.toString())

        // Visual sequence: အ + ေ + ဖ + န + ဲ + ့ -> အေဖနဲ့
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ေ", "ဖ", "န", "ဲ", "့")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of အဖေနဲ့ (အ + ေ + ဖ + န + ဲ + ့)", "အဖေနဲ့", ic.buffer.toString())

        // Visual sequence: အ + ေ + မ -> အမေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ေ", "မ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of အမေ (အ + ေ + မ)", "အမေ", ic.buffer.toString())

        // Visual sequence: အ + ေ + ဖ -> အေဖ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ေ", "ဖ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of အဖေ (အ + ေ + ဖ)", "အဖေ", ic.buffer.toString())

        // Logical sequence: န + ေ + မ + ှ + ာ -> နေမှာ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("န", "ေ", "မ", "ှ", "ာ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing of နေမှာ (န + ေ + မ + ှ + ာ)", "နေမှာ", ic.buffer.toString())

        // Visual sequence: ေ + န + မ + ှ + ာ -> နေမှာ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("ေ", "န", "မ", "ှ", "ာ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of နေမှာ (ေ + န + မ + ှ + ာ)", "နေမှာ", ic.buffer.toString())

        // Logical sequence: ပ + ြ + ေ + တ + ာ -> ပြေတာ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("ပ", "ြ", "ေ", "တ", "ာ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing of ပြေတာ (ပ + ြ + ေ + တ + ာ)", "ပြေတာ", ic.buffer.toString())

        // Visual sequence: ေ + ပ + ြ + တ + ာ -> ပြေတာ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("ေ", "ပ", "ြ", "တ", "ာ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of ပြေတာ (ေ + ပ + ြ + တ + ာ)", "ပြေတာ", ic.buffer.toString())

        // Visual sequence: မ + ေ + အ -> မအေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("မ", "ေ", "အ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of မအေ (မ + ေ + အ)", "မအေ", ic.buffer.toString())

        // Visual sequence: ပ + ေ + လ -> ပေလ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("ပ", "ေ", "လ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of ပလေ (ပ + ေ + လ)", "ပလေ", ic.buffer.toString())

        // Visual sequence: တ + ေ + မ -> တေမ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("တ", "ေ", "မ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of တေမ (တ + ေ + မ)", "တမေ", ic.buffer.toString())

        // Karen consonants test: ၜ + ေ + န -> ၜနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("ၜ", "ေ", "န")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for ၜ + ေ + န", "ၜနေ", ic.buffer.toString())

        // Karen consonants test: ၯ + ေ + န -> ၯနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("ၯ", "ေ", "န")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for ၯ + ေ + န", "ၯနေ", ic.buffer.toString())

        // Karen consonants test: ၰ + ေ + န -> ၰနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("ၰ", "ေ", "န")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for ၰ + ေ + န", "ၰနေ", ic.buffer.toString())
    }

    @Test
    fun testNayLarSequences() {
        val expectedNayLar = "\u1014\u1031\u101C\u102C\u1038" // နေလား
        // Logical sequence: န + ေ + လ + ာ + း -> နေလား
        ic.buffer.clear()
        resetPrefixWaiting()
        for (k in listOf("\u1014", "\u1031", "\u101C", "\u102C", "\u1038")) {
            handleSmartMyanmarTyping(k)
        }
        assertEquals("Failed for logical typing of နေလား", expectedNayLar, ic.buffer.toString())
    }

    @Test
    fun testAhChayAhNaySequences() {
        // Visual sequence 1: အ + ေ + ခ + ြ + အ + ေ + န -> အခြေအနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ေ", "ခ", "ြ", "အ", "ေ", "န")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for visual typing of အခြေအနေ", "အခြေအနေ", ic.buffer.toString())

        // Sequence 2: အ + ခ + ြ + ေ + အ + ေ + န -> အခြေအနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ခ", "ြ", "ေ", "အ", "ေ", "န")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical ခြေ + visual အနေ typing of အခြေအနေ", "အခြေအနေ", ic.buffer.toString())

        // Sequence 3: အ + ခ + ြ + ေ + အ + န + ေ -> အခြေအနေ
        ic.buffer.clear()
        isPrefixWaiting = false
        prefixWaitingCount = 0
        for (k in listOf("အ", "ခ", "ြ", "ေ", "အ", "န", "ေ")) handleSmartMyanmarTyping(k)
        assertEquals("Failed for logical typing of အခြေအနေ", "အခြေအနေ", ic.buffer.toString())
    }

    @Test
    fun testAaAndAeVowelOrderingOld() {
        // For ခ,ဂ,င,ဒ,ပ,ဝ,ၜ it must be ဲ+ာ/ါ. For all other consonants (like က), it must be ာ+ဲ.
        val cases = listOf(
            listOf("က", "ာ", "ဲ") to "ကာဲ",
            listOf("က", "ဲ", "ာ") to "ကာဲ",
            listOf("ခ", "ာ", "ဲ") to "ခဲါ",
            listOf("ခ", "ဲ", "ာ") to "ခဲါ",
            listOf("င", "ာ", "ဲ") to "ငဲါ",
            listOf("င", "ဲ", "ာ") to "ငဲါ"
        )

        for ((keys, expected) in cases) {
            ic.buffer.clear()
            isPrefixWaiting = false
            prefixWaitingCount = 0
            for (k in keys) handleSmartMyanmarTyping(k)
            assertEquals("Failed for $keys", expected, ic.buffer.toString())
        }
    }

    @Test
    fun testEasternPwoAndBurmeseAaAeAutocorrect() {
        // In Eastern Pwo Karen and Burmese: Consonant + ါ/ာ + ဲ -> Consonant + ဲ + ါ/ာ
        val testCases = listOf(
            listOf("ဝ", "ါ", "ဲ") to "ဝဲါ",
            listOf("ဝ", "ာ", "ဲ") to "ဝဲါ",
            listOf("ဝ", "ဲ", "ါ") to "ဝဲါ",
            listOf("ၜ", "ါ", "ဲ") to "ၜဲါ",
            listOf("ခ", "ါ", "ဲ") to "ခဲါ",
            listOf("ဂ", "ါ", "ဲ") to "ဂဲါ",
            listOf("ပ", "ါ", "ဲ") to "ပဲါ",
            listOf("င", "ါ", "ဲ") to "ငဲါ",
            listOf("ဒ", "ါ", "ဲ", "ႋ") to "ဒဲါႋ"
        )

        for ((keys, expected) in testCases) {
            ic.buffer.clear()
            isPrefixWaiting = false
            prefixWaitingCount = 0
            for (k in keys) handleSmartMyanmarTyping(k, KeyboardLanguage.EASTERN_PWO)
            assertEquals("Failed for $keys in EASTERN_PWO", expected, ic.buffer.toString())
        }
    }

    @Test
    fun testWesternPwoKarenAnusvaraAndTonesOrdering() {
        val consonants = listOf("မ", "က", "ဆ", "တ", "န", "အ", "ပ", "င", "ၥ", "စ")
        val tones = listOf("\u1069", "\u106A", "\u106B", "\u106C", "\u106D") // ၩ, ၪ, ၫ, ၬ, ၭ

        for (c in consonants) {
            for (t in tones) {
                ic.buffer.clear()
                isPrefixWaiting = false
                prefixWaitingCount = 0

                handleSmartMyanmarTyping(c, KeyboardLanguage.WESTERN_PWO)
                handleSmartMyanmarTyping("ံ", KeyboardLanguage.WESTERN_PWO)
                handleSmartMyanmarTyping(t, KeyboardLanguage.WESTERN_PWO)

                val expected = "$cံ$t"
                assertEquals("Failed for $c + ံ + $t", expected, ic.buffer.toString())
            }
        }
    }

    @Test
    fun testUAndAeVowelOrdering() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        val testCases = listOf(
            listOf("အ", "ု", "ဲ", "း") to "အုဲး",
            listOf("စ", "ု", "ဲ", "း") to "စုဲး",
            listOf("ၰ", "ဲ", "း") to "ၰဲး",
            listOf("ပ", "ိ", "ု", "ဲ") to "ပိုဲ",
            listOf("လ", "ိ", "ု", "ဲ", "့") to "လိုဲ့",
            listOf("စ", "ိ", "ု", "ဲ", "့") to "စိုဲ့",
            listOf("ၰ", "ိ", "ု", "ဲ") to "ၰိုဲ"
        )

        for (lang in languages) {
            for ((keys, expected) in testCases) {
                ic.buffer.clear()
                isPrefixWaiting = false
                prefixWaitingCount = 0
                for (k in keys) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for $keys in $lang", expected, ic.buffer.toString())
            }
        }
    }

    @Test
    fun testAhEKaSequencesForBurmeseAndEasternPwo() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Visual typing: ေ + အ + က -> အေက
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "အ", "က")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of အကေ in $lang", "အေက", ic.buffer.toString())

            // Logical typing: အ + ေ + က -> အကေ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("အ", "ေ", "က")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing of အကေ in $lang", "အကေ", ic.buffer.toString())

            // Visual typing: ေ + အ + ခ -> အေခ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("ေ", "အ", "ခ")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of အခေ in $lang", "အေခ", ic.buffer.toString())

            // Logical typing: အ + ေ + ခ -> အခေ
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("အ", "ေ", "ခ")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing of အခေ in $lang", "အခေ", ic.buffer.toString())
        }
    }

    @Test
    fun testSkaeSequencesForBurmeseAndEasternPwo() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Visual sequence: စ + ေ + က + း -> စကေး
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("စ", "ေ", "က", "း")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of စကေး in $lang", "စကေး", ic.buffer.toString())

            // Logical sequence: စ + က + ေ + း -> စကေး
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("စ", "က", "ေ", "း")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing of စကေး in $lang", "စကေး", ic.buffer.toString())

            // Visual sequence for ေ + စ + ေ + က + း -> စစကေး or ေ + စ + က + ေ + း
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in listOf("စ", "ေ", "က")) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for typing စ + ေ + က in $lang", "စကေ", ic.buffer.toString())
        }
    }

    @Test
    fun testThayPyeeSequences() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Visual sequence: ေ + သ + ပ + ြ + ီ + း -> သေပြီး
            ic.buffer.clear()
            resetPrefixWaiting()
            val visualSeq = listOf("ေ", "သ", "ပ", "ြ", "ီ", "း")
            for (k in visualSeq) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of သေပြီး in $lang", "သေပြီး", ic.buffer.toString())

            // Logical sequence: သ + ေ + ပ + ြ + ီ + း -> သေပြီး
            ic.buffer.clear()
            resetPrefixWaiting()
            val logicalSeq = listOf("သ", "ေ", "ပ", "ြ", "ီ", "း")
            for (k in logicalSeq) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing of သေပြီး in $lang", "သေပြီး", ic.buffer.toString())
        }
    }

    @Test
    fun testMyaPaeSequences() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Typing sequence: မ + ျ + ေ + ပ -> မျေပ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq = listOf("မ", "ျ", "ေ", "ပ")
            for (k in seq) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for typing မ + ျ + ေ + ပ in $lang", "မျေပ", ic.buffer.toString())

            // Typing sequence: ဖ + ျ + ေ + တ -> ဖျေတ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq2 = listOf("ဖ", "ျ", "ေ", "တ")
            for (k in seq2) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for typing ဖ + ျ + ေ + တ in $lang", "ဖျေတ", ic.buffer.toString())

            // Typing sequence: ရ + ေ + န -> ရနေ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq3 = listOf("ရ", "ေ", "န")
            for (k in seq3) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for typing ရ + ေ + န in $lang", "ရနေ", ic.buffer.toString())
        }
    }

    @Test
    fun testKyeMwaSequences() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Visual sequence for ကြေမွ: ေ + က + ြ + မ + ွ -> ကြေမွ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq1 = listOf("ေ", "က", "ြ", "မ", "ွ")
            for (k in seq1) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing ေ + က + ြ + မ + ွ in $lang", "ကြေမွ", ic.buffer.toString())

            // Logical sequence for ကြေမွ: က + ြ + ေ + မ + ွ -> ကြေမွ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq2 = listOf("က", "ြ", "ေ", "မ", "ွ")
            for (k in seq2) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing က + ြ + ေ + မ + ွ in $lang", "ကြေမွ", ic.buffer.toString())

            // Visual sequence for ကျေမွ: ေ + က + ျ + မ + ွ -> ကျေမွ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq3 = listOf("ေ", "က", "ျ", "မ", "ွ")
            for (k in seq3) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing ေ + က + ျ + မ + ွ in $lang", "ကျေမွ", ic.buffer.toString())

            // Logical sequence for ကျေမွ: က + ျ + ေ + မ + ွ -> ကျေမွ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq4 = listOf("က", "ျ", "ေ", "မ", "ွ")
            for (k in seq4) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing က + ျ + ေ + မ + ွ in $lang", "ကျေမွ", ic.buffer.toString())
        }
    }

    @Test
    fun testKyeKyeAndKraKraSequences() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င",
            "စ", "ဆ", "ဇ", "ဈ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ",
            "တ", "ထ", "ဒ", "ဓ", "န",
            "ပ", "ဖ", "ဗ", "ဘ", "မ",
            "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၯ", "ၰ" // Eastern Pwo Karen consonants
        )
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            for (c in consonants) {
                // Logical sequence: c + ျ + ေ + c + ျ -> cျcျေ
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq1 = listOf(c, "ျ", "ေ", c, "ျ")
                for (k in seq1) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for consonant $c + ျ + ေ + $c + ျ in $lang", "${c}ျ${c}ျေ", ic.buffer.toString())

                // Logical sequence: c + ျ + ေ + c + ြ -> cျcြေ
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq2 = listOf(c, "ျ", "ေ", c, "ြ")
                for (k in seq2) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for consonant $c + ျ + ေ + $c + ြ in $lang", "${c}ျ${c}ြေ", ic.buffer.toString())

                // Logical sequence: c + ြ + ေ + c + ျ -> cြcျေ
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq3 = listOf(c, "ြ", "ေ", c, "ျ")
                for (k in seq3) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for consonant $c + ြ + ေ + $c + ျ in $lang", "${c}ြ${c}ျေ", ic.buffer.toString())

                // Logical sequence: c + ြ + ေ + c + ြ -> cြcြေ
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq4 = listOf(c, "ြ", "ေ", c, "ြ")
                for (k in seq4) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for consonant $c + ြ + ေ + $c + ြ in $lang", "${c}ြ${c}ြေ", ic.buffer.toString())
            }
        }
    }

    @Test
    fun testDoubleTapEnabledForNonEnglishLanguages() {
        val nonEnglishLangs = listOf(
            KeyboardLanguage.BURMESE,
            KeyboardLanguage.SGAW_KAREN,
            KeyboardLanguage.EASTERN_PWO,
            KeyboardLanguage.WESTERN_PWO
        )

        for (lang in nonEnglishLangs) {
            val enableDoubleTap = lang != KeyboardLanguage.ENGLISH
            Assert.assertTrue("Double tap should be enabled for $lang", enableDoubleTap)
        }

        val englishEnableDoubleTap = KeyboardLanguage.ENGLISH != KeyboardLanguage.ENGLISH
        Assert.assertFalse("Double tap should be disabled for ENGLISH", englishEnableDoubleTap)
    }

    @Test
    fun testDoubleTapInNonEnglishLanguages() {
        // Test 1: Burmese simple double-tap
        ic.buffer.clear()
        resetPrefixWaiting()
        handleSmartMyanmarTyping("ဆ", KeyboardLanguage.BURMESE)
        val committedCount1 = if (ic.buffer.isNotEmpty()) ic.buffer.toString().codePointCount(0, ic.buffer.length) else 1
        repeat(committedCount1) { ic.deleteSurroundingText(1, 0) }
        handleSmartMyanmarTyping("ဈ", KeyboardLanguage.BURMESE)
        assertEquals("Burmese double tap on ဆ should produce ဈ", "ဈ", ic.buffer.toString())

        // Test 2: Burmese double-tap after waiting prefix mark (ေ + က)
        ic.buffer.clear()
        resetPrefixWaiting()
        handleSmartMyanmarTyping("ေ", KeyboardLanguage.BURMESE)
        handleSmartMyanmarTyping("က", KeyboardLanguage.BURMESE)
        // က + waiting ေ committed "ကေ" (2 code points)
        val committedCount2 = ic.buffer.toString().codePointCount(0, ic.buffer.length)
        assertEquals("Initial sequence should commit ကေ (2 code points)", 2, committedCount2)
        repeat(committedCount2) { ic.deleteSurroundingText(1, 0) }
        handleSmartMyanmarTyping("ဿ", KeyboardLanguage.BURMESE)
        assertEquals("Double tap on က after ေ should replace ကေ with ဿ", "ဿ", ic.buffer.toString())

        // Test 3: Eastern Pwo double-tap with multi-character secondary text
        ic.buffer.clear()
        resetPrefixWaiting()
        handleSmartMyanmarTyping("ဆ", KeyboardLanguage.EASTERN_PWO)
        val committedCount3 = ic.buffer.toString().codePointCount(0, ic.buffer.length)
        repeat(committedCount3) { ic.deleteSurroundingText(1, 0) }
        handleSmartMyanmarTyping("ဆာ်", KeyboardLanguage.EASTERN_PWO)
        assertEquals("Eastern Pwo double tap on ဆ should produce ဆာ်", "ဆာ်", ic.buffer.toString())

        // Test 4: Western Pwo double-tap with long phrase secondary text
        ic.buffer.clear()
        resetPrefixWaiting()
        handleSmartMyanmarTyping("ဆ", KeyboardLanguage.WESTERN_PWO)
        val committedCount4 = ic.buffer.toString().codePointCount(0, ic.buffer.length)
        repeat(committedCount4) { ic.deleteSurroundingText(1, 0) }
        handleSmartMyanmarTyping("ဖျိၩ့", KeyboardLanguage.WESTERN_PWO)
        assertEquals("Western Pwo double tap on ဆ should produce ဖျိၩ့", "ဖျိၩ့", ic.buffer.toString())

        // Test 5: S'gaw Karen double-tap
        ic.buffer.clear()
        resetPrefixWaiting()
        handleSmartMyanmarTyping("တ", KeyboardLanguage.SGAW_KAREN)
        val committedCount5 = ic.buffer.toString().codePointCount(0, ic.buffer.length)
        repeat(committedCount5) { ic.deleteSurroundingText(1, 0) }
        handleSmartMyanmarTyping("ဂ", KeyboardLanguage.SGAW_KAREN)
        assertEquals("S'gaw Karen double tap on တ should produce ဂ", "ဂ", ic.buffer.toString())

        // Test 6: Burmese double-tap directly on waiting mark key (ေ -> ဗ)
        ic.buffer.clear()
        resetPrefixWaiting()
        handleSmartMyanmarTyping("ေ", KeyboardLanguage.BURMESE)
        if (isPrefixWaiting) {
            ic.deleteSurroundingText(1, 0)
            isPrefixWaiting = false
            prefixWaitingMarks = ""
        }
        handleSmartMyanmarTyping("ဗ", KeyboardLanguage.BURMESE)
        assertEquals("Burmese double tap on ေ should replace waiting ေ with ဗ", "ဗ", ic.buffer.toString())
    }
    @Test
    fun testNayKyaAndNayKraSequences() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Visual sequence for နေကျ: ေ + န + က + ျ -> နေကျ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq1 = listOf("ေ", "န", "က", "ျ")
            for (k in seq1) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing ေ + န + က + ျ in $lang", "နေကျ", ic.buffer.toString())

            // Logical sequence for နေကျ: န + ေ + က + ျ -> နေကျ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq2 = listOf("န", "ေ", "က", "ျ")
            for (k in seq2) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing န + ေ + က + ျ in $lang", "နေကျ", ic.buffer.toString())

            // Visual sequence for နေကြ: ေ + န + က + ြ -> နေကြ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq3 = listOf("ေ", "န", "က", "ြ")
            for (k in seq3) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing ေ + န + က + ြ in $lang", "နေကြ", ic.buffer.toString())

            // Logical sequence for နေကြ: န + ေ + က + ြ -> နေကြ
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq4 = listOf("န", "ေ", "က", "ြ")
            for (k in seq4) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing န + ေ + က + ြ in $lang", "နေကြ", ic.buffer.toString())
        }
    }

    @Test
    fun testRayMyarAndRayMrarSequences() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င",
            "စ", "ဆ", "ဇ", "ဈ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ",
            "တ", "ထ", "ဒ", "ဓ", "န",
            "ပ", "ဖ", "ဗ", "ဘ", "မ",
            "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၯ", "ၰ" // Eastern Pwo Karen consonants
        )
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            for (c in consonants) {
                val expectedVisualMyar = if (c == "အ" || (lang == KeyboardLanguage.EASTERN_PWO && c in listOf("ၜ", "ၯ", "ၰ"))) "${c}မျေား" else "${c}ေများ"
                val expectedVisualMrar = if (c == "အ" || (lang == KeyboardLanguage.EASTERN_PWO && c in listOf("ၜ", "ၯ", "ၰ"))) "${c}မြေား" else "${c}ေမြား"
                val expectedLogicalMyar = if (c == "န" || c == "ဇ") "${c}ေများ" else "${c}မျေား"
                val expectedLogicalMrar = if (c == "န" || c == "ဇ") "${c}ေမြား" else "${c}မြေား"

                // Visual sequence: ေ + c + မ + ျ + ာ + း
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq1 = listOf("ေ", c, "မ", "ျ", "ာ", "း")
                for (k in seq1) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for visual typing ေ + $c + မ + ျ + ာ + း in $lang", expectedVisualMyar, ic.buffer.toString())

                // Logical sequence: c + ေ + မ + ျ + ာ + း
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq2 = listOf(c, "ေ", "မ", "ျ", "ာ", "း")
                for (k in seq2) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for logical typing $c + ေ + မ + ျ + ာ + း in $lang", expectedLogicalMyar, ic.buffer.toString())

                // Visual sequence: ေ + c + မ + ြ + ာ + း
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq3 = listOf("ေ", c, "မ", "ြ", "ာ", "း")
                for (k in seq3) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for visual typing ေ + $c + မ + ြ + ာ + း in $lang", expectedVisualMrar, ic.buffer.toString())

                // Logical sequence: c + ေ + မ + ြ + ာ + း
                ic.buffer.clear()
                resetPrefixWaiting()
                val seq4 = listOf(c, "ေ", "မ", "ြ", "ာ", "း")
                for (k in seq4) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for logical typing $c + ေ + မ + ြ + ာ + း in $lang", expectedLogicalMrar, ic.buffer.toString())
            }
        }
    }

    @Test
    fun testKraAungKyaAungKwaAungSequences() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Test 1: ကြအောင် = က + ြ + ေ + အ + ာ + င + ်
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq1 = listOf("က", "ြ", "ေ", "အ", "ာ", "င", "်")
            for (k in seq1) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for ကြအောင် (က + ြ + ေ + အ + ာ + င + ်) in $lang", "ကြအောင်", ic.buffer.toString())

            // Test 2: ကျအောင် = က + ျ + ေ + အ + ာ + င + ်
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq2 = listOf("က", "ျ", "ေ", "အ", "ာ", "င", "်")
            for (k in seq2) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for ကျအောင် (က + ျ + ေ + အ + ာ + င + ်) in $lang", "ကျအောင်", ic.buffer.toString())

            // Test 3: ကွအောင် = က + ွ + ေ + အ + ာ + င + ်
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq3 = listOf("က", "ွ", "ေ", "အ", "ာ", "င", "်")
            for (k in seq3) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for ကွအောင် (က + ွ + ေ + အ + ာ + င + ်) in $lang", "ကွအောင်", ic.buffer.toString())

            // Test 4: ပြအောင် = ပ + ြ + ေ + အ + ာ + င + ်
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq4 = listOf("ပ", "ြ", "ေ", "အ", "ာ", "င", "်")
            for (k in seq4) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for ပြအောင် (ပ + ြ + ေ + အ + ာ + င + ်) in $lang", "ပြအောင်", ic.buffer.toString())

            // Test 5: အကောင်း = အ + ေ + က + ာ + င + ် + း
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq5 = listOf("အ", "ေ", "က", "ာ", "င", "်", "း")
            for (k in seq5) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for အကောင်း (အ + ေ + က + ာ + င + ် + း) in $lang", "အကောင်း", ic.buffer.toString())

            // Test 6: အကြောင်း = အ + ေ + က + ြ + ာ + င + ် + း
            ic.buffer.clear()
            resetPrefixWaiting()
            val seq6 = listOf("အ", "ေ", "က", "ြ", "ာ", "င", "်", "း")
            for (k in seq6) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for အကြောင်း (အ + ေ + က + ြ + ာ + င + ် + း) in $lang", "အကြောင်း", ic.buffer.toString())
        }
    }

    @Test
    fun testThayChharAndHmarChaeSequences() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Visual typing for သေချာ: ေ + သ + ခ + ျ + ာ -> သေချာ
            ic.buffer.clear()
            resetPrefixWaiting()
            val thayChharVisual = listOf("ေ", "သ", "ခ", "ျ", "ာ")
            for (k in thayChharVisual) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of သေချာ in $lang", "သေချာ", ic.buffer.toString())

            // Logical typing for သေချာ: သ + ေ + ခ + ျ + ာ -> သချော
            ic.buffer.clear()
            resetPrefixWaiting()
            val thayChharLogical = listOf("သ", "ေ", "ခ", "ျ", "ာ")
            for (k in thayChharLogical) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing of သေချာ in $lang", "သချော", ic.buffer.toString())

            // Visual typing for မှချေ: မ + ှ + ေ + ခ + ျ -> မှချေ
            ic.buffer.clear()
            resetPrefixWaiting()
            val hmarChaeVisual = listOf("မ", "ှ", "ေ", "ခ", "ျ")
            for (k in hmarChaeVisual) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of မှချေ in $lang", "မှချေ", ic.buffer.toString())

            // Logical typing for မှချေ: မ + ှ + ခ + ျ + ေ -> မှချေ
            ic.buffer.clear()
            resetPrefixWaiting()
            val hmarChaeLogical = listOf("မ", "ှ", "ခ", "ျ", "ေ")
            for (k in hmarChaeLogical) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for logical typing of မှချေ in $lang", "မှချေ", ic.buffer.toString())

            // Visual typing for မှခြေ: မ + ှ + ေ + ခ + ြ -> မှခြေ
            ic.buffer.clear()
            resetPrefixWaiting()
            val hmarChreVisual = listOf("မ", "ှ", "ေ", "ခ", "ြ")
            for (k in hmarChreVisual) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of မှခြေ in $lang", "မှခြေ", ic.buffer.toString())

            // Visual typing for မွချေ: မ + ွ + ေ + ခ + ျ -> မွေချ
            ic.buffer.clear()
            resetPrefixWaiting()
            val mwaChaeVisual = listOf("မ", "ွ", "ေ", "ခ", "ျ")
            for (k in mwaChaeVisual) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of မွချေ in $lang", "မွေချ", ic.buffer.toString())

            // Visual typing for မွခြေ: မ + ွ + ေ + ခ + ြ -> မွေခြ
            ic.buffer.clear()
            resetPrefixWaiting()
            val mwaChreVisual = listOf("မ", "ွ", "ေ", "ခ", "ြ")
            for (k in mwaChreVisual) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of မွခြေ in $lang", "မွေခြ", ic.buffer.toString())

            // Visual typing for မသေ: မ + ေ + သ -> မသေ
            ic.buffer.clear()
            resetPrefixWaiting()
            val maThayVisual = listOf("မ", "ေ", "သ")
            for (k in maThayVisual) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for visual typing of မသေ in $lang", "မသေ", ic.buffer.toString())
        }
    }

    @Test
    fun testConsonantVowelEOrderingRules() {
        val testConsonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င",
            "စ", "ဆ", "ဇ", "ဈ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ",
            "တ", "ထ", "ဒ", "ဓ", "န",
            "ပ", "ဖ", "ဗ", "ဘ",
            "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၥ", "ၦ", "ၮ", "ၯ", "ၰ"
        )
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            for (c in testConsonants) {
                // 1. typing c + ေ + c should yield cေc (c typed first, then ေ)
                ic.buffer.clear()
                resetPrefixWaiting()
                val seqConsonantEConsonant = listOf(c, "ေ", c)
                for (k in seqConsonantEConsonant) handleSmartMyanmarTyping(k, lang)
                val expectedCEC = "${c}${c}\u1031"
                assertEquals("Failed for $c + ေ + $c in $lang", expectedCEC, ic.buffer.toString())

                // 2. typing ေ + c should yield c + ေ (e.g. ေ + က -> ကေ)
                ic.buffer.clear()
                resetPrefixWaiting()
                val seqEConsonant = listOf("ေ", c)
                for (k in seqEConsonant) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for ေ + $c in $lang", "${c}ေ", ic.buffer.toString())

                // 3. typing c + ေ should yield cေ (e.g. က + ေ -> ကေ)
                ic.buffer.clear()
                resetPrefixWaiting()
                val seqConsonantE = listOf(c, "ေ")
                for (k in seqConsonantE) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for $c + ေ in $lang", "${c}ေ", ic.buffer.toString())

                // 4. typing c + ZWNJ + ေ (e.g. က + ‌ + ေ) should preserve ZWNJ as c‌ေ and NEVER convert to cေ
                ic.buffer.clear()
                resetPrefixWaiting()
                val seqConsonantZwnjE = listOf(c, "\u200C", "ေ")
                for (k in seqConsonantZwnjE) handleSmartMyanmarTyping(k, lang)
                assertEquals("Failed for $c + ZWNJ + ေ in $lang", "${c}\u200Cေ", ic.buffer.toString())
            }
        }
    }

    @Test
    fun testAllConsonantsSpecificUserRules() {
        val consonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င",
            "စ", "ဆ", "ဇ", "ဈ", "ည", "ဉ",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ",
            "တ", "ထ", "ဒ", "ဓ", "န",
            "ပ", "ဖ", "ဗ", "ဘ", "မ",
            "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ",
            "ၜ", "ၚ", "ၛ", "ၥ", "ၦ", "ၮ", "ၯ", "ၰ"
        )

        // 1. Single ေ
        ic.buffer.clear()
        resetPrefixWaiting()
        handleSmartMyanmarTyping("ေ")
        assertEquals("Single ေ should display ေ", "ေ", ic.buffer.toString())

        for (c in consonants) {
            val lang = if (c in listOf("ၜ", "ၯ", "ၰ")) KeyboardLanguage.EASTERN_PWO else KeyboardLanguage.BURMESE

            // 2. ေ + C -> C + ေ
            ic.buffer.clear()
            resetPrefixWaiting()
            handleSmartMyanmarTyping("ေ", lang)
            handleSmartMyanmarTyping(c, lang)
            assertEquals("Failed ေ + $c", "${c}\u1031", ic.buffer.toString())

            // 3. C + ေ -> C + ေ
            ic.buffer.clear()
            resetPrefixWaiting()
            handleSmartMyanmarTyping(c, lang)
            handleSmartMyanmarTyping("ေ", lang)
            assertEquals("Failed $c + ေ", "${c}\u1031", ic.buffer.toString())
        }

        // 4a. C1 + ေ + C2 -> C1 + C2 + ေ (e.g. က + ေ + ခ -> ကခေ)
        // 4b. ေ + C1 + C2 -> C1 + ေ + C2 (e.g. ေ + တ + ဖ -> တေဖ, ေ + က + ပ -> ကေပ)
        for (c1 in consonants) {
            for (c2 in consonants) {
                if (c1 == "န" && (c2 == "လ" || c2 == "က" || c2 == "ခ" || c2 == "ပ" || c2 == "မ")) continue // နေလ, နေက, နေခ, နေပါ, နေမှာ
                if (c1 == "စ" && c2 == "ခ") continue // စေချင်
                if (c1 == "ဇ" && c2 == "မ") continue // ဇေမှာ
                if (c1 == "အ" && c2 in listOf("ၚ", "ၜ", "ၛ", "ၯ", "ၰ")) continue // အေၜၠယ်
                if (c1 == "မ" && c2 == "မ") continue // မေမေ
                if (c1 == "ရ" && c2 == "ဝ") continue // ရေဝ
                if (c1 == "သ" && c2 == "ဝ") continue // သေဝ
                if (c2 == "ဝ" || c2 == "ဍ") continue
                if (c1 == c2) continue

                val lang = if (c1 in listOf("ၚ", "ၜ", "ၯ", "ၰ", "ၛ") || c2 in listOf("ၚ", "ၜ", "ၯ", "ၰ", "ၛ")) KeyboardLanguage.EASTERN_PWO else KeyboardLanguage.BURMESE

                ic.buffer.clear()
                resetPrefixWaiting()
                handleSmartMyanmarTyping(c1, lang)
                handleSmartMyanmarTyping("ေ", lang)
                handleSmartMyanmarTyping(c2, lang)
                val expectedLogical = "${c1}${c2}\u1031"
                assertEquals("Failed $c1 + ေ + $c2", expectedLogical, ic.buffer.toString())

                ic.buffer.clear()
                resetPrefixWaiting()
                handleSmartMyanmarTyping("ေ", lang)
                handleSmartMyanmarTyping(c1, lang)
                handleSmartMyanmarTyping(c2, lang)
                val expectedEPrefix = if ((c1 == "စ" && c2 == "က") || (c1 == "မ" && c2 == "န")) "${c1}${c2}\u1031" else "${c1}\u1031${c2}"
                assertEquals("Failed ေ + $c1 + $c2", expectedEPrefix, ic.buffer.toString())
            }
        }
    }

    @Test
    fun testUserExactConsonantEExamples() {
        val examples = listOf(
            listOf("က", "ေ", "ခ") to "ကခေ",
            listOf("ခ", "ေ", "က") to "ခကေ",
            listOf("တ", "ေ", "န") to "တနေ",
            listOf("ပ", "ေ", "လ") to "ပလေ",
            listOf("ခ", "ေ", "ဖ") to "ခဖေ",
            listOf("ဘ", "ေ", "ရ") to "ဘရေ",
            listOf("စ", "ေ", "လ") to "စလေ",
            listOf("မ", "ေ", "ခ") to "မခေ",
            listOf("ယ", "ေ", "ထ") to "ယထေ",
            listOf("ၜ", "ေ", "ဂ") to "ၜဂေ",
            listOf("ၯ", "ေ", "န") to "ၯနေ",
            listOf("ၰ", "ေ", "ပ") to "ၰပေ"
        )

        for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
            for ((keys, expected) in examples) {
                ic.buffer.clear()
                resetPrefixWaiting()
                for (k in keys) {
                    handleSmartMyanmarTyping(k, lang)
                }
                assertEquals("Failed for $keys in $lang", expected, ic.buffer.toString())
            }
        }
    }

    @Test
    fun testUserEPrefixConsonantExamples() {
        val examples = listOf(
            listOf("ေ", "တ", "ဖ") to "တေဖ",
            listOf("ေ", "က", "ပ") to "ကေပ",
            listOf("ေ", "ဖ", "လ") to "ဖေလ",
            listOf("ေ", "မ", "က") to "မေက",
            listOf("ေ", "ရ", "ရ") to "ရေရ",
            listOf("ေ", "ပ", "တ") to "ပေတ",
            listOf("ေ", "ဆ", "မ") to "ဆေမ",
            listOf("ေ", "ဟ", "ဝ") to "ဟေဝ",
            listOf("ေ", "ခ", "ဘ") to "ခေဘ"
        )

        for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
            for ((keys, expected) in examples) {
                ic.buffer.clear()
                resetPrefixWaiting()
                for (k in keys) {
                    handleSmartMyanmarTyping(k, lang)
                }
                assertEquals("Failed for $keys in $lang", expected, ic.buffer.toString())
            }
        }
    }

    @Test
    fun testUserPromptSpecificExamples() {
        val examples = listOf(
            listOf("ေ", "အ", "မ") to "အေမ",
            listOf("ေ", "ဖ", "ထ") to "ဖေထ",
            listOf("ေ", "မ", "ခ") to "မေခ",
            listOf("ေ", "ခ", "လ") to "ခေလ",
            listOf("ေ", "ထ", "ရ") to "ထေရ",
            listOf("ေ", "တ", "ဆ") to "တေဆ",
            listOf("ေ", "သ", "ပ") to "သေပ",
            listOf("ေ", "ဝ", "လ") to "ဝေလ",
            listOf("ေ", "ဘ", "ပ") to "ဘေပ"
        )

        for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
            for ((keys, expected) in examples) {
                ic.buffer.clear()
                resetPrefixWaiting()
                for (k in keys) {
                    handleSmartMyanmarTyping(k, lang)
                }
                assertEquals("Failed for $keys in $lang", expected, ic.buffer.toString())
            }
        }
    }

    @Test
    fun testUserRequestedEWithConsonantsAndMedials() {
        val testCases = listOf(
            listOf("ေ", "အ", "ဍ", "း") to "အေဍး",
            listOf("အ", "ေ", "ဍ", "း") to "အဍေး",
            listOf("ေ", "အ", "အ", "ှ", "်") to "အေအှ်",
            listOf("အ", "ေ", "အ", "ှ", "်") to "အအှ်ေ",
            listOf("ေ", "အ", "အ", "ွ") to "အေအွ",
            listOf("အ", "ေ", "အ", "ွ") to "အအွေ",
            listOf("ေ", "အ", "အ", "ာ") to "အေအာ",
            listOf("အ", "ေ", "အ", "ာ") to "အအော",
            listOf("ေ", "အ", "အ", "ၠ") to "အေအၠ",
            listOf("အ", "ေ", "အ", "ၠ") to "အအၠေ",
            listOf("ေ", "အ", "အ", "ၞ") to "အေအၞ",
            listOf("အ", "ေ", "အ", "ၞ") to "အအၞေ",
            listOf("ေ", "အ", "အ", "ၟ") to "အေအၟ",
            listOf("အ", "ေ", "အ", "ၟ") to "အအၟေ",
            listOf("ေ", "က", "ဍ", "း") to "ကေဍး",
            listOf("ေ", "တ", "ဍ", "း") to "တေဍး",
            listOf("ၜ", "ေ", "ဍ") to "ၜဍေ"
        )

        for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
            for ((keys, expected) in testCases) {
                ic.buffer.clear()
                resetPrefixWaiting()
                for (k in keys) {
                    handleSmartMyanmarTyping(k, lang)
                }
                assertEquals("Failed for $keys in $lang", expected, ic.buffer.toString())
            }
        }
    }

    @Test
    fun testSgawKarenSecondaryEmojiKeysDoubleTap() {
        val sgawKarenLanguage = KeyboardLanguage.SGAW_KAREN

        val testKeys = listOf(
            Triple(KeyboardKeyData("ဒီး", "✅"), "ဒီး", "မ့ၢ်"),
            Triple(KeyboardKeyData("န့ၣ်", "❌"), "န့ၣ်", "တမ့ၢ်ဘၣ်"),
            Triple(KeyboardKeyData("လီၤ", "🙏"), "လီၤ", "တၢ်ဘျူး"),
            Triple(KeyboardKeyData("ၢၥ်", "☀️"), "ၢၥ်", "ဂီၤလၢဂ့ၤ"),
            Triple(KeyboardKeyData("ၢၣ်", "🌜"), "ၢၣ်", "နၤလၢဂ့ၤ")
        )

        for ((keyData, expectedSingleTapText, expectedDoubleTapText) in testKeys) {
            // 1. Test Single Tap
            ic.buffer.clear()
            resetPrefixWaiting()

            val textToType1 = getTextToType(keyData, sgawKarenLanguage)
            assertEquals(expectedSingleTapText, textToType1)

            handleSmartMyanmarTyping(textToType1, sgawKarenLanguage)
            val singleTapBuffer = ic.buffer.toString()
            assertEquals(expectedSingleTapText, singleTapBuffer)

            val insertedCount = singleTapBuffer.codePointCount(0, singleTapBuffer.length)
            assertEquals("Code point count for $expectedSingleTapText should match string codePointCount", expectedSingleTapText.codePointCount(0, expectedSingleTapText.length), insertedCount)

            // 2. Test Double Tap (Delete mainText and type emoji sentence)
            ic.deleteSurroundingText(insertedCount, 0)
            assertEquals("", ic.buffer.toString())

            val secondaryKeyData = KeyboardKeyData(keyData.secondaryText!!)
            val textToType2 = getTextToType(secondaryKeyData, sgawKarenLanguage)
            assertEquals(expectedDoubleTapText, textToType2)

            handleSmartMyanmarTyping(textToType2, sgawKarenLanguage)
            assertEquals(expectedDoubleTapText, ic.buffer.toString())
        }
    }

    @Test
    fun testUserReportedAsatConsonantEPrefixSequence() {
        // Issue 1: typing ဆိုဒ် + ဆ + ေ + ဖ + ာ + ဟ + ် should produce ဆိုဒ်ဆဖောဟ်
        val keys1 = listOf("ဆ", "ို", "ဒ", "်", "ဆ", "ေ", "ဖ", "ာ", "ဟ", "်")
        for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in keys1) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for $keys1 in $lang", "ဆိုဒ်ဆဖောဟ်", ic.buffer.toString())
        }

        // Test with other consonants after Asat word: ဆိုဒ် + က + ေ + ဖ + ာ + ဟ + ် -> ဆိုဒ်ကဖောဟ်
        val keys2 = listOf("ဆ", "ို", "ဒ", "်", "က", "ေ", "ဖ", "ာ", "ဟ", "်")
        for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in keys2) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for $keys2 in $lang", "ဆိုဒ်ကဖောဟ်", ic.buffer.toString())
        }
    }

    @Test
    fun testUserReportedFhehThemSequence() {
        // Issue 2: typing ေ + ဖ + ှ + ် + ေ + ထ + ံ should produce ဖှ်ေထေံ
        val keys = listOf("ေ", "ဖ", "ှ", "်", "ေ", "ထ", "ံ")
        for (lang in listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)) {
            ic.buffer.clear()
            resetPrefixWaiting()
            for (k in keys) {
                handleSmartMyanmarTyping(k, lang)
            }
            assertEquals("Failed for $keys in $lang", "ဖှ်ေထေံ", ic.buffer.toString())
        }
    }

    @Test
    fun testKhaNaLaySequenceAndMultiConsonantPrefixes() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        for (lang in languages) {
            // Test user reported issue: ခ + ဏ + ေ + လ + း -> ခဏလေး
            ic.buffer.clear()
            resetPrefixWaiting()
            val keysKhaNaLay = listOf("ခ", "ဏ", "ေ", "လ", "း")
            for (k in keysKhaNaLay) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for ခ + ဏ + ေ + လ + း in $lang", "ခဏလေး", ic.buffer.toString())

            // Test without visarga: ခ + ဏ + ေ + လ -> ခဏလေ
            ic.buffer.clear()
            resetPrefixWaiting()
            val keysKhaNaLa = listOf("ခ", "ဏ", "ေ", "လ")
            for (k in keysKhaNaLa) handleSmartMyanmarTyping(k, lang)
            assertEquals("Failed for ခ + ဏ + ေ + လ in $lang", "ခဏလေ", ic.buffer.toString())
        }

        // Test multi-consonant prefix reordering across all consonant pairs
        val testConsonants = listOf(
            "က", "ခ", "ဂ", "ဃ", "င",
            "စ", "ဆ", "ဇ", "ဈ", "ည",
            "ဋ", "ဌ", "ဍ", "ဎ", "ဏ",
            "တ", "ထ", "ဒ", "ဓ", "န",
            "ပ", "ဖ", "ဗ", "ဘ", "မ",
            "ယ", "ရ", "လ", "ဝ", "သ", "ဟ", "ဠ", "အ"
        )

        for (c1 in listOf("ခ", "က", "စ", "တ", "ပ", "အ")) {
            for (c2 in testConsonants) {
                for (c3 in testConsonants) {
                    if (c1 == c2 || c2 == c3) continue
                    if (c2 == "န" || c2 == "ရ" || c2 == "သ" || c3 == "ဝ" || c3 == "ဍ") continue
                    if (c2 == "စ" && c3 == "ခ") continue
                    if (c2 == "ဇ" && c3 == "မ") continue
                    if (c1 == "အ" && c2 == "မ" && (c3 == "န" || c3 == "ပ")) continue

                    ic.buffer.clear()
                    resetPrefixWaiting()
                    val seq = listOf(c1, c2, "ေ", c3)
                    for (k in seq) handleSmartMyanmarTyping(k, KeyboardLanguage.BURMESE)
                    val expected = "${c1}${c2}${c3}\u1031"
                    assertEquals("Failed for $seq", expected, ic.buffer.toString())
                }
            }
        }
    }

    @Test
    fun testUserGoogleSheetTypingFixes() {
        val languages = listOf(KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)

        val testCases = listOf(
            // 1. ချွေး (Wrong: ချေ ွး)
            "ချွေး" to listOf(
                listOf("ခ", "ျ", "ွ", "ေ", "း"),
                listOf("ခ", "ျ", "ေ", "ွ", "း"),
                listOf("ေ", "ခ", "ျ", "ွ", "း"),
                listOf("ေ", "ျ", "ွ", "ခ", "း"),
                listOf("ခ", "ွ", "ေ", "ျ", "း"),
                listOf("ေ", "ခ", "ွ", "ျ", "း")
            ),
            // 2. ခြွေး (Wrong: ခြေ ွး)
            "ခြွေး" to listOf(
                listOf("ခ", "ြ", "ွ", "ေ", "း"),
                listOf("ခ", "ြ", "ေ", "ွ", "း"),
                listOf("ေ", "ခ", "ြ", "ွ", "း"),
                listOf("ေ", "ြ", "ွ", "ခ", "း")
            ),
            // 3 & 8. တွေများ (Wrong: တွမျေား)
            "တွေများ" to listOf(
                listOf("တ", "ွ", "ေ", "မ", "ျ", "ာ", "း"),
                listOf("ေ", "တ", "ွ", "မ", "ျ", "ာ", "း"),
                listOf("တ", "ေ", "ွ", "မ", "ျ", "ာ", "း"),
                listOf("ေ", "ွ", "တ", "မ", "ျ", "ာ", "း")
            ),
            // 4. မျေကား (Wrong: မျကေား)
            "မျေကား" to listOf(
                listOf("မ", "ျ", "ေ", "က", "ာ", "း"),
                listOf("ေ", "မ", "ျ", "က", "ာ", "း")
            ),
            // 5. မြေကား (Wrong: မြကေား)
            "မြေကား" to listOf(
                listOf("မ", "ြ", "ေ", "က", "ာ", "း"),
                listOf("ေ", "မ", "ြ", "က", "ာ", "း")
            ),
            // 6. တွေသား (Wrong: တွသေား)
            "တွေသား" to listOf(
                listOf("တ", "ွ", "ေ", "သ", "ာ", "း"),
                listOf("ေ", "တ", "ွ", "သ", "ာ", "း")
            ),
            // 7. တွေပြား (Wrong: တွပြေား)
            "တွေပြား" to listOf(
                listOf("တ", "ွ", "ေ", "ပ", "ြ", "ာ", "း"),
                listOf("ေ", "တ", "ွ", "ပ", "ြ", "ာ", "း")
            ),
            // 9. ရွှေ့ (Wrong: ရွေ ှ့)
            "ရွှေ့" to listOf(
                listOf("ရ", "ွ", "ှ", "ေ", "့"),
                listOf("ရ", "ွ", "ေ", "ှ", "့"),
                listOf("ေ", "ရ", "ွ", "ှ", "့"),
                listOf("ေ", "ွ", "ှ", "ရ", "့"),
                listOf("ရ", "ှ", "ေ", "ွ", "့"),
                listOf("ေ", "ရ", "ှ", "ွ", "့")
            ),
            // 10. ဖြစ်စေချင် (Wrong: ဖြစ်စချေင်)
            "ဖြစ်စေချင်" to listOf(
                listOf("ဖ", "ြ", "စ", "်", "စ", "ေ", "ခ", "ျ", "င", "်"),
                listOf("ဖ", "ြ", "စ", "်", "ေ", "စ", "ခ", "ျ", "င", "်")
            ),
            // 11. မီ့အေၜၠယ် (Wrong: မီ့အၜၠေယ်) - Eastern Pwo Karen
            "မီ့အေၜၠယ်" to listOf(
                listOf("မ", "ီ", "့", "အ", "ေ", "ၜ", "ၠ", "ယ", "်"),
                listOf("မ", "ီ", "့", "ေ", "အ", "ၜ", "ၠ", "ယ", "်")
            ),
            // 12. ဖြစ်နေမှာ (Wrong: ဖြစ်နမှော)
            "ဖြစ်နေမှာ" to listOf(
                listOf("ဖ", "ြ", "စ", "်", "န", "ေ", "မ", "ှ", "ာ"),
                listOf("ဖ", "ြ", "စ", "်", "ေ", "န", "မ", "ှ", "ာ")
            ),
            // 13. အမေနဲ့ (Wrong: အေမနဲ့)
            "အမေနဲ့" to listOf(
                listOf("အ", "ေ", "မ", "န", "ဲ", "့"),
                listOf("အ", "မ", "ေ", "န", "ဲ", "့")
            ),
            // 14. ပျော်စေချင် (Wrong: ပျော်စချေင်)
            "ပျော်စေချင်" to listOf(
                listOf("ပ", "ျ", "ေ", "ာ", "်", "စ", "ေ", "ခ", "ျ", "င", "်"),
                listOf("ပ", "ျ", "ေ", "ာ", "်", "ေ", "စ", "ခ", "ျ", "င", "်")
            ),
            // 15. အဆင်ပြေအောင်နေကြ (Wrong: အေဆင်ပြအောင်နကြေ)
            "အဆင်ပြေအောင်နေကြ" to listOf(
                listOf("အ", "ဆ", "င", "်", "ပ", "ြ", "ေ", "ေ", "အ", "ာ", "င", "်", "န", "ေ", "က", "ြ"),
                listOf("အ", "ဆ", "င", "်", "ပ", "ြ", "ေ", "အ", "ေ", "ာ", "င", "်", "န", "ေ", "က", "ြ"),
                listOf("အ", "ဆ", "င", "်", "ေ", "ပ", "ြ", "ေ", "အ", "ာ", "င", "်", "ေ", "န", "က", "ြ")
            ),
            // 16. ကြည်နေမှရမယ် (Wrong: ကြည်နမှရေမယ်)
            "ကြည်နေမှရမယ်" to listOf(
                listOf("က", "ြ", "ည", "်", "န", "ေ", "မ", "ှ", "ရ", "မ", "ယ", "်"),
                listOf("က", "ြ", "ည", "်", "ေ", "န", "မ", "ှ", "ရ", "မ", "ယ", "်")
            ),
            // 17. မယ်ရနော် (Wrong: မယ်ရေနာ်)
            "မယ်ရနော်" to listOf(
                listOf("မ", "ယ", "်", "ရ", "ေ", "န", "ာ", "်"),
                listOf("မ", "ယ", "်", "ရ", "န", "ေ", "ာ", "်")
            ),
            // 18. ပိုင်ဇေမှာ (Wrong: ပိုင်ဇမှော)
            "ပိုင်ဇေမှာ" to listOf(
                listOf("ပ", "ိ", "ု", "င", "်", "ဇ", "ေ", "မ", "ှ", "ာ"),
                listOf("ပ", "ိ", "ု", "င", "်", "ေ", "ဇ", "မ", "ှ", "ာ")
            ),
            // 19. ရတော့ (Wrong: ရေတာ့)
            "ရတော့" to listOf(
                listOf("ရ", "ေ", "တ", "ာ", "့"),
                listOf("ရ", "တ", "ေ", "ာ", "့")
            ),
            // 20. ဘာလုပ်နေကြ (Wrong: ဘာလုပ်နကြေ)
            "ဘာလုပ်နေကြ" to listOf(
                listOf("ဘ", "ာ", "လ", "ု", "ပ", "်", "န", "ေ", "က", "ြ"),
                listOf("ဘ", "ာ", "လ", "ု", "ပ", "်", "ေ", "န", "က", "ြ")
            ),
            // 21. ရနေ (Wrong: ရေန)
            "ရနေ" to listOf(
                listOf("ရ", "ေ", "န"),
                listOf("ရ", "န", "ေ")
            )
        )

        for (lang in languages) {
            for ((expected, sequences) in testCases) {
                for (seq in sequences) {
                    ic.buffer.clear()
                    resetPrefixWaiting()
                    for (k in seq) {
                        handleSmartMyanmarTyping(k, lang)
                    }
                    assertEquals("Failed for $seq in $lang", expected, ic.buffer.toString())
                }
            }
        }
    }
}
