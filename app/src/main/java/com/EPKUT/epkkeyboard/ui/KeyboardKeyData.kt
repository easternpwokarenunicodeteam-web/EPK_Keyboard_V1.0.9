package com.EPKUT.epkkeyboard.ui

data class KeyboardKeyData(
    val mainText: String,
    val secondaryText: String? = null
)

data class EmojiCategoryData(
    val name: String,
    val icon: String,
    val emojis: List<String>
)

data class AccentPopupData(
    val mainText: String,
    val items: List<String>
)

object Accents {
    val map: Map<String, List<String>> = mapOf(
        "a" to listOf("à", "á", "â", "ã", "ä", "å", "æ", "ā", "ă", "ą", "a"),
        "A" to listOf("À", "Á", "Â", "Ã", "Ä", "Å", "Æ", "Ā", "Ă", "Ą", "A"),
        "c" to listOf("ç", "ć", "č", "c"),
        "C" to listOf("Ç", "Ć", "Č", "C"),
        "d" to listOf("ð", "d"),
        "D" to listOf("Ð", "D"),
        "e" to listOf("è", "é", "ê", "ë", "ē", "ė", "ę", "e"),
        "E" to listOf("È", "É", "Ê", "Ë", "Ē", "Ė", "Ę", "E"),
        "g" to listOf("ğ", "g"),
        "G" to listOf("Ğ", "G"),
        "i" to listOf("ì", "í", "î", "ï", "ī", "į", "ı", "i"),
        "I" to listOf("Ì", "Í", "Î", "Ï", "Ī", "Į", "İ", "I"),
        "l" to listOf("ł", "l"),
        "L" to listOf("Ł", "L"),
        "n" to listOf("ñ", "ń", "n"),
        "N" to listOf("Ñ", "Ń", "N"),
        "o" to listOf("ò", "ó", "ô", "õ", "ö", "ø", "œ", "ō", "o"),
        "O" to listOf("Ò", "Ó", "Ô", "Õ", "Ö", "Ø", "Œ", "Ō", "O"),
        "r" to listOf("ř", "r"),
        "R" to listOf("Ř", "R"),
        "s" to listOf("ß", "ś", "š", "ş", "s"),
        "S" to listOf("Ś", "Š", "Ş", "S"),
        "t" to listOf("þ", "t"),
        "T" to listOf("Þ", "T"),
        "u" to listOf("ù", "ú", "û", "ü", "ū", "u"),
        "U" to listOf("Ù", "Ú", "Û", "Ü", "Ū", "U"),
        "w" to listOf("ŵ", "w"),
        "W" to listOf("Ŵ", "W"),
        "y" to listOf("ÿ", "ý", "y"),
        "Y" to listOf("Ÿ", "Ý", "Y"),
        "z" to listOf("ž", "ź", "ż", "z"),
        "Z" to listOf("Ž", "Ź", "Ż", "Z"),
        "." to listOf(",", "'", "."),
        "่" to listOf("์", "ฺ", "ู", "๋", "๊", "็", "ํ")
    )

    fun getAccents(key: String): List<String>? = map[key]
}
