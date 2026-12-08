package com.EPKUT.epkkeyboard.ui

object KeyboardLayouts {
    // ==========================================
    // ENGLISH LAYOUT
    // ==========================================
    val English: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("q"), KeyboardKeyData("w"), KeyboardKeyData("e"),
            KeyboardKeyData("r"), KeyboardKeyData("t"), KeyboardKeyData("y"), 
            KeyboardKeyData("u"), KeyboardKeyData("i"), KeyboardKeyData("o"), 
            KeyboardKeyData("p")
        ),
        listOf(
            KeyboardKeyData("a"), KeyboardKeyData("s"), KeyboardKeyData("d"), 
            KeyboardKeyData("f"), KeyboardKeyData("g"), KeyboardKeyData("h"), 
            KeyboardKeyData("j"), KeyboardKeyData("k"), KeyboardKeyData("l")
        ),
        listOf(
            KeyboardKeyData("z"), KeyboardKeyData("x"), KeyboardKeyData("c"), 
            KeyboardKeyData("v"), KeyboardKeyData("b"), KeyboardKeyData("n"), 
            KeyboardKeyData("m")
        )
    )

    val EnglishShift: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("Q"), KeyboardKeyData("W"), KeyboardKeyData("E"),
            KeyboardKeyData("R"), KeyboardKeyData("T"), KeyboardKeyData("Y"),
            KeyboardKeyData("U"), KeyboardKeyData("I"), KeyboardKeyData("O"),
            KeyboardKeyData("P")
        ),
        listOf(
            KeyboardKeyData("A"), KeyboardKeyData("S"), KeyboardKeyData("D"),
            KeyboardKeyData("F"), KeyboardKeyData("G"), KeyboardKeyData("H"),
            KeyboardKeyData("J"), KeyboardKeyData("K"), KeyboardKeyData("L")
        ),
        listOf(
            KeyboardKeyData("Z"), KeyboardKeyData("X"), KeyboardKeyData("C"),
            KeyboardKeyData("V"), KeyboardKeyData("B"), KeyboardKeyData("N"),
            KeyboardKeyData("M")
        )
    )

    val TopSymbolsEnglish: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("!"),
        KeyboardKeyData("&"), KeyboardKeyData("\""), KeyboardKeyData("\'"),
        KeyboardKeyData("%")
    )

    val TopSymbolsEnglishShift: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("?"),
        KeyboardKeyData("="), KeyboardKeyData("'"), KeyboardKeyData("@"),
        KeyboardKeyData("$")
    )

    val NumpadEnglish: List<List<KeyboardKeyData>> = listOf(
        listOf(KeyboardKeyData("1"), KeyboardKeyData("2"), KeyboardKeyData("3"), KeyboardKeyData("+")),
        listOf(KeyboardKeyData("4"), KeyboardKeyData("5"), KeyboardKeyData("6"), KeyboardKeyData("-")),
        listOf(KeyboardKeyData("7"), KeyboardKeyData("8"), KeyboardKeyData("9"), KeyboardKeyData("BACKSPACE")),
        listOf(KeyboardKeyData(","), KeyboardKeyData("0"), KeyboardKeyData("."), KeyboardKeyData("CLOSE"))
    )

    // ==========================================
    // BURMESE LAYOUT
    // ==========================================
    val Burmese: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ဆ","ဈ"), KeyboardKeyData("တ","ဝ"), KeyboardKeyData("န","ဣ"),
            KeyboardKeyData("မ","၎င်း"), KeyboardKeyData("အ","ဤ"), KeyboardKeyData("ပ","၌"),
            KeyboardKeyData("က","ဿ"), KeyboardKeyData("င","၍"), KeyboardKeyData("သ","ဥ"),
            KeyboardKeyData("စ","ဧ")
        ),
        listOf(
            KeyboardKeyData("ေ","ဗ"), KeyboardKeyData("ျ","ှ"), KeyboardKeyData("ိ","ီ"),
            KeyboardKeyData("်","္"),  KeyboardKeyData("့","ံ"), KeyboardKeyData("ြ","ဲ"),
            KeyboardKeyData("ု","ဒ"), KeyboardKeyData("ူ","ဓ"), KeyboardKeyData("း","၏"),
        ),
        listOf(
            KeyboardKeyData("ဖ","ဇ"), KeyboardKeyData("ထ","ဌ"), KeyboardKeyData("ခ","ဃ"),
            KeyboardKeyData("လ","ဠ"), KeyboardKeyData("ဘ","၊"), KeyboardKeyData("ည","ဉ"),
            KeyboardKeyData("ာ","ါ"), KeyboardKeyData("ယ","။")
        )
    )

    val BurmeseShift: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ဈ"), KeyboardKeyData("ဎ"), KeyboardKeyData("ဣ"),
            KeyboardKeyData("၎င်း"), KeyboardKeyData("ဤ"), KeyboardKeyData("၌"),
            KeyboardKeyData("ဿ"), KeyboardKeyData("၍"), KeyboardKeyData("ဥ"),
            KeyboardKeyData("ဧ")
        ),
        listOf(
            KeyboardKeyData("ဗ"), KeyboardKeyData("ှ"), KeyboardKeyData("ီ"),
            KeyboardKeyData("ွ"), KeyboardKeyData("ံ"), KeyboardKeyData("ဲ"),
            KeyboardKeyData("ဒ"), KeyboardKeyData("ဓ"), KeyboardKeyData("၏"),
        ),
        listOf(
            KeyboardKeyData("ဇ"), KeyboardKeyData("ဌ"), KeyboardKeyData("ဃ"),
            KeyboardKeyData("ဠ"), KeyboardKeyData("၊"), KeyboardKeyData("ဉ"),
            KeyboardKeyData("ါ"), KeyboardKeyData("။")
        )
    )

    val TopSymbolsBurmese: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("ဏ","ဎ"),
        KeyboardKeyData("ရ","ဋ္ဌ"), KeyboardKeyData("ဂ","ဏ္ဍ"), KeyboardKeyData("ဝ","ဠ"),
        KeyboardKeyData("ဟ","ဍ")
    )

    val TopSymbolsBurmeseShift: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("ဩ"),
        KeyboardKeyData("ဋ္ဌ"), KeyboardKeyData("ဏ္ဍ"), KeyboardKeyData("ဋ"),
        KeyboardKeyData("ဍ")
    )

    val NumpadBurmese: List<List<KeyboardKeyData>> = listOf(
        listOf(KeyboardKeyData("နာရီ"), KeyboardKeyData("၁"), KeyboardKeyData("၂"), KeyboardKeyData("၃"), KeyboardKeyData("သိန်း")),
        listOf(KeyboardKeyData("မိနစ်"), KeyboardKeyData("၄"), KeyboardKeyData("၅"), KeyboardKeyData("၆"), KeyboardKeyData("သောင်း")),
        listOf(KeyboardKeyData("ရက်"), KeyboardKeyData("၇"), KeyboardKeyData("၈"), KeyboardKeyData("၉"), KeyboardKeyData("BACKSPACE")),
        listOf(KeyboardKeyData("ခွဲ"), KeyboardKeyData("ထောင်"), KeyboardKeyData("၀"), KeyboardKeyData("ရာ"), KeyboardKeyData("CLOSE"))
    )

    // ==========================================
    // SGAW KAREN LAYOUT
    // ==========================================
    val SgawKaren: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("တ","ဂ"), KeyboardKeyData("ပ","ယ"), KeyboardKeyData("န","ဃ"),
            KeyboardKeyData("ဘ","ရ"), KeyboardKeyData("ခ","က"), KeyboardKeyData("ဝ","င"),
            KeyboardKeyData("ဒ","ၡ"), KeyboardKeyData("ၢ်","ည"), KeyboardKeyData("ၣ်","ဟ"),
            KeyboardKeyData("ဒ်","ၢၢ်")
        ),
        listOf(
            KeyboardKeyData("ထ","စ"), KeyboardKeyData("လ","ၠ"), KeyboardKeyData("ါ","ှ"),
            KeyboardKeyData("ု","ူ"), KeyboardKeyData("ဲ","ၢ"), KeyboardKeyData("ံ","့"),
            KeyboardKeyData("ီ","ိ"), KeyboardKeyData("း","ၦ"), KeyboardKeyData("ၤ","အ")
        ),
        listOf(
            KeyboardKeyData("ဖ","ဇ"), KeyboardKeyData("သ","မ်"), KeyboardKeyData("အ","ဒ်"),
            KeyboardKeyData("မ","ြ"), KeyboardKeyData("ဆ","ျ"), KeyboardKeyData("ၥ်","ွ"),
            KeyboardKeyData("ဧ","်"), KeyboardKeyData("မ်","လီၤ")
        )
    )

    val SgawKarenShift: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ဂ"), KeyboardKeyData("ယ"), KeyboardKeyData("ဃ"),
            KeyboardKeyData("ရ"), KeyboardKeyData("က"), KeyboardKeyData("င"),
            KeyboardKeyData("ၡ"), KeyboardKeyData("ည"), KeyboardKeyData("ဟ"),
            KeyboardKeyData("ၢၢ်")
        ),
        listOf(
            KeyboardKeyData("စ"), KeyboardKeyData("ၠ"), KeyboardKeyData("ှ"),
            KeyboardKeyData("ူ"), KeyboardKeyData("ၢ"), KeyboardKeyData("့"),
            KeyboardKeyData("ိ"), KeyboardKeyData("ၦ"), KeyboardKeyData("အ")
        ),
        listOf(
            KeyboardKeyData("ဇ"), KeyboardKeyData("မ်"), KeyboardKeyData("ဒ်"),
            KeyboardKeyData("ြ"), KeyboardKeyData("ျ"), KeyboardKeyData("ွ"),
            KeyboardKeyData("်"), KeyboardKeyData("လီၤ")
        )
    )

    val TopSymbolsSgawKaren: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("ဒီး", "✅"),
        KeyboardKeyData("န့ၣ်", "❌"), KeyboardKeyData("လီၤ", "🙏"), KeyboardKeyData("ၢၥ်", "☀️"),
        KeyboardKeyData("ၢၣ်", "🌜")
    )

    val TopSymbolsSgawKarenShift: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("✅"),
        KeyboardKeyData("❌"), KeyboardKeyData("🙏"), KeyboardKeyData("☀️"),
        KeyboardKeyData("🌜")
    )

    val NumpadSgawKaren: List<List<KeyboardKeyData>> = listOf(
        listOf(KeyboardKeyData("နၣ်ရံၣ်"), KeyboardKeyData("၁"), KeyboardKeyData("၂"), KeyboardKeyData("၃"), KeyboardKeyData("ကလီၤ")),
        listOf(KeyboardKeyData("မံးနံး"), KeyboardKeyData("၄"), KeyboardKeyData("၅"), KeyboardKeyData("၆"), KeyboardKeyData("ကလး")),
        listOf(KeyboardKeyData("သီ"), KeyboardKeyData("၇"), KeyboardKeyData("၈"), KeyboardKeyData("၉"), KeyboardKeyData("BACKSPACE")),
        listOf(KeyboardKeyData("တခီ"), KeyboardKeyData("ကထိ"), KeyboardKeyData("၀"), KeyboardKeyData("ကယၤ"), KeyboardKeyData("CLOSE"))
    )

    // ==========================================
    // EASTERN PWO LAYOUT
    // ==========================================
    val EasternPwo: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ဆ","ဆာ်"), KeyboardKeyData("တ","ၠ"), KeyboardKeyData("န","ၞ"),
            KeyboardKeyData("မ","ၟ"), KeyboardKeyData("အ","ရ"), KeyboardKeyData("ပ","္ဍ"),
            KeyboardKeyData("က","ဂ"), KeyboardKeyData("င","္ၚ"), KeyboardKeyData("သ","ဴ"),
            KeyboardKeyData("စ","ှ်")
        ),
        listOf(
            KeyboardKeyData("ေ","🤩"), KeyboardKeyData("ျ","ှ"), KeyboardKeyData("ိ","ီ"),
            KeyboardKeyData("်","ွ"), KeyboardKeyData("့","ံ"), KeyboardKeyData("ြ","ဲ"),
            KeyboardKeyData("ု","ါ်/ာ်"), KeyboardKeyData("ူ","😔"),  KeyboardKeyData("း","❓"),
        ),
        listOf(
            KeyboardKeyData("ဖ","✅"), KeyboardKeyData("ထ","❌"), KeyboardKeyData("ခ","🥰"),
            KeyboardKeyData("လ","လှ်"), KeyboardKeyData("ဘ","၊"), KeyboardKeyData("ည","။"),
            KeyboardKeyData("ာ","ော"), KeyboardKeyData("ယ","ယှ")
        )
    )

    val EasternPwoShift: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ဆာ်"), KeyboardKeyData("ၠ"), KeyboardKeyData("ၞ"),
            KeyboardKeyData("ၟ"), KeyboardKeyData("ရ"), KeyboardKeyData("ဍေ"),
            KeyboardKeyData("ဥ"), KeyboardKeyData("္ၚ"), KeyboardKeyData("ဴ"),
            KeyboardKeyData("လှ်")
        ),
        listOf(
            KeyboardKeyData("ဗ"), KeyboardKeyData("ှ"), KeyboardKeyData("ီ"),
            KeyboardKeyData("ွ"), KeyboardKeyData("ံ"), KeyboardKeyData("ဲ"),
            KeyboardKeyData("ဒ"), KeyboardKeyData("ဓ"), KeyboardKeyData("ဋ"),
        ),
        listOf(
            KeyboardKeyData("ဇ"), KeyboardKeyData("ဌ"), KeyboardKeyData("ဃ"),
            KeyboardKeyData("ဠ"), KeyboardKeyData("၊"), KeyboardKeyData("ဉ"),
            KeyboardKeyData("။"), KeyboardKeyData("?")
        )
    )

    val TopSymbolsEasternPwo: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("ဏ","ဏှ်"),
        KeyboardKeyData("ၜ","☀️"), KeyboardKeyData("ဍ","🙏"), KeyboardKeyData("ဝ","ၰ"),
        KeyboardKeyData("ဟ","ၯ"),
    )

    val TopSymbolsEasternPwoShift: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("☀️"),
        KeyboardKeyData("🙏"), KeyboardKeyData("ဂ"), KeyboardKeyData("ၯ"),
        KeyboardKeyData("ၰ"),
    )

    val NumpadEasternPwo: List<List<KeyboardKeyData>> = listOf(
        listOf(KeyboardKeyData("နာႋဍီ"), KeyboardKeyData("Ⳙ"), KeyboardKeyData("\uD838\uDEE7"), KeyboardKeyData("7"), KeyboardKeyData("လုဂ်")),
        listOf(KeyboardKeyData("မေံဏေံ"), KeyboardKeyData("\uD838\uDEC9"), KeyboardKeyData("∃"), KeyboardKeyData("꒹"), KeyboardKeyData("လာ")),
        listOf(KeyboardKeyData("သင့်"), KeyboardKeyData("\uD804\uDDA2"), KeyboardKeyData("\uD801\uDD12"), KeyboardKeyData("ᖾ"), KeyboardKeyData("BACKSPACE")),
        listOf(KeyboardKeyData("လ်ုခဝ့်"), KeyboardKeyData("ထံင့်"), KeyboardKeyData("Ⲟ"), KeyboardKeyData("ယာ"), KeyboardKeyData("CLOSE"))
    )

    // ==========================================
    // WESTERN PWO LAYOUT
    // ==========================================
    val WesternPwo: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ဆ","ဖျိၩ့"), KeyboardKeyData("တ","ၠ"), KeyboardKeyData("န","ၩ"),
            KeyboardKeyData("မ","ၪ"), KeyboardKeyData("အ","ၫ"), KeyboardKeyData("ပ","ၬ"),
            KeyboardKeyData("က","ၭ"), KeyboardKeyData("င","ၩ့"), KeyboardKeyData("ၥ","ၪ့"),
            KeyboardKeyData("စ","ၫ့")
        ),
        listOf(
            KeyboardKeyData("ရှ","ၦ"), KeyboardKeyData("ျ","ှ"), KeyboardKeyData("ိ","ီ"),
            KeyboardKeyData("ါ","ွ"), KeyboardKeyData("့","ံ"), KeyboardKeyData("ြ","ဲ"),
            KeyboardKeyData("ု","ဒ"), KeyboardKeyData("ူ","ၧ"), KeyboardKeyData("း","ၨ")
        ),
        listOf(
            KeyboardKeyData("ဖ","ဇ"), KeyboardKeyData("ထ","ရွှ"), KeyboardKeyData("ခ","ရှု"),
            KeyboardKeyData("လ","ရှူ"), KeyboardKeyData("ဘ","၊"), KeyboardKeyData("ည","။"),
            KeyboardKeyData("ဎ",","), KeyboardKeyData("ယ",".")
        )
    )

    val WesternPwoShift: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ဖျိၩ့"), KeyboardKeyData("ၠ"), KeyboardKeyData("ၩ"),
            KeyboardKeyData("ၪ"), KeyboardKeyData("ၫ"), KeyboardKeyData("ၬ"),
            KeyboardKeyData("ၭ"), KeyboardKeyData("ၩ့"), KeyboardKeyData("ၪ့"),
            KeyboardKeyData("ၫ့")
        ),
        listOf(
            KeyboardKeyData("ၦ"), KeyboardKeyData("ှ"), KeyboardKeyData("ီ"),
            KeyboardKeyData("ွ"), KeyboardKeyData("ံ"), KeyboardKeyData("ဲ"),
            KeyboardKeyData("ဒ"), KeyboardKeyData("ၧ"), KeyboardKeyData("ၨ"),
        ),
        listOf(
            KeyboardKeyData("ဇ"), KeyboardKeyData("ရွှ"), KeyboardKeyData("ရှု"),
            KeyboardKeyData("ရှူ"), KeyboardKeyData("၊"), KeyboardKeyData("။"),
            KeyboardKeyData(","), KeyboardKeyData(".")
        )
    )

    val TopSymbolsWesternPwo: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("ရ","ရွှ့"),
        KeyboardKeyData("ဂ","ဆၧ"), KeyboardKeyData("ဟ","မွဲ"), KeyboardKeyData("ဝ","မွဲအ့ၬ"),
        KeyboardKeyData("ဧ","နီၪလီၫ.")
    )

    val TopSymbolsWesternPwoShift: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("☀️"),
        KeyboardKeyData("🌜"), KeyboardKeyData("🙏"), KeyboardKeyData("✅"),
        KeyboardKeyData("❌")
    )

    val NumpadWesternPwo: List<List<KeyboardKeyData>> = listOf(
        listOf(KeyboardKeyData("နၩရံၩ"), KeyboardKeyData("၁"), KeyboardKeyData("၂"), KeyboardKeyData("၃"), KeyboardKeyData("ကုၭ")),
        listOf(KeyboardKeyData("မံနံၬ"), KeyboardKeyData("၄"), KeyboardKeyData("၅"), KeyboardKeyData("၆"), KeyboardKeyData("လၬ")),
        listOf(KeyboardKeyData("ၥၫ့"), KeyboardKeyData("၇"), KeyboardKeyData("၈"), KeyboardKeyData("၉"), KeyboardKeyData("BACKSPACE")),
        listOf(KeyboardKeyData("ခီၫ"), KeyboardKeyData("ထီၫ့"), KeyboardKeyData("၀"), KeyboardKeyData("ယၩ"), KeyboardKeyData("CLOSE"))
    )

    // ==========================================
    // THAI LAYOUT
    // ==========================================
    val Thai: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ๅ"), KeyboardKeyData("/", "\\"), KeyboardKeyData("_"),
            KeyboardKeyData("ภ"), KeyboardKeyData("ถ"), KeyboardKeyData("ุ"),
            KeyboardKeyData("ึ"), KeyboardKeyData("ค", "ฅ"), KeyboardKeyData("ต"),
            KeyboardKeyData("จ"), KeyboardKeyData("ข"), KeyboardKeyData("ช")
        ),
        listOf(
            KeyboardKeyData("ๆ"), KeyboardKeyData("ไ"), KeyboardKeyData("ำ"),
            KeyboardKeyData("พ"), KeyboardKeyData("ะ"), KeyboardKeyData("ั"),
            KeyboardKeyData("ี"), KeyboardKeyData("ร"), KeyboardKeyData("น"),
            KeyboardKeyData("ย"), KeyboardKeyData("บ"), KeyboardKeyData("ล")
        ),
        listOf(
            KeyboardKeyData("ฟ"), KeyboardKeyData("ห"), KeyboardKeyData("ก"),
            KeyboardKeyData("ด"), KeyboardKeyData("เ"), KeyboardKeyData("้"),
            KeyboardKeyData("่","่"), KeyboardKeyData("า"), KeyboardKeyData("ส"),
            KeyboardKeyData("ว"), KeyboardKeyData("ง"), KeyboardKeyData("ฃ")
        ),
        listOf(
            KeyboardKeyData("ผ"), KeyboardKeyData("ป"), KeyboardKeyData("แ"),
            KeyboardKeyData("อ"), KeyboardKeyData("ิ"), KeyboardKeyData("ื"),
            KeyboardKeyData("ท"), KeyboardKeyData("ม"), KeyboardKeyData("ใ"),
            KeyboardKeyData("ฝ")
        )
    )

    val ThaiShift: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("+"), KeyboardKeyData("๑"), KeyboardKeyData("๒"),
            KeyboardKeyData("๓"), KeyboardKeyData("๔"), KeyboardKeyData("ู"),
            KeyboardKeyData("฿"), KeyboardKeyData("๕"), KeyboardKeyData("๖"),
            KeyboardKeyData("๗"), KeyboardKeyData("๘"), KeyboardKeyData("๙")
        ),
        listOf(
            KeyboardKeyData("๐"), KeyboardKeyData("\""), KeyboardKeyData("ฎ"),
            KeyboardKeyData("ฑ"), KeyboardKeyData("ธ"), KeyboardKeyData("ํ"),
            KeyboardKeyData("๊"), KeyboardKeyData("ณ"), KeyboardKeyData("ฯ","๏"),
            KeyboardKeyData("ญ"), KeyboardKeyData("ฐ"), KeyboardKeyData(",")
        ),
        listOf(
            KeyboardKeyData("ฤ"), KeyboardKeyData("ฆ"), KeyboardKeyData("ฏ"),
            KeyboardKeyData("โ"), KeyboardKeyData("ฌ"), KeyboardKeyData("็"),
            KeyboardKeyData("๋", "+"), KeyboardKeyData("ษ"), KeyboardKeyData("ศ"),
            KeyboardKeyData("ซ"), KeyboardKeyData(".", "..."), KeyboardKeyData("ฅ")
        ),
        listOf(
            KeyboardKeyData("("), KeyboardKeyData(")"), KeyboardKeyData("ฉ"),
            KeyboardKeyData("ฮ"), KeyboardKeyData("ฺ"), KeyboardKeyData("์"),
            KeyboardKeyData("?", "¿"), KeyboardKeyData("ฒ"), KeyboardKeyData("ฬ"),
            KeyboardKeyData("ฦ")
        )
    )

    val TopSymbolsThai: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("!"),
        KeyboardKeyData("&"), KeyboardKeyData("\""), KeyboardKeyData("#"),
        KeyboardKeyData("%")
    )

    val TopSymbolsThaiShift: List<KeyboardKeyData> = listOf(
        KeyboardKeyData("THEME_TOGGLE"), KeyboardKeyData("⚙️"), KeyboardKeyData("📋"),
        KeyboardKeyData("🙂"), KeyboardKeyData("▦"), KeyboardKeyData("?"),
        KeyboardKeyData("="), KeyboardKeyData("'"), KeyboardKeyData("@"),
        KeyboardKeyData("$")
    )

    // ==========================================
    // SYMBOLS MODE LAYOUTS
    // ==========================================
    val Symbols: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("1"), KeyboardKeyData("2"), KeyboardKeyData("3"), 
            KeyboardKeyData("4"), KeyboardKeyData("5"), KeyboardKeyData("6"), 
            KeyboardKeyData("7"), KeyboardKeyData("8"), KeyboardKeyData("9"), 
            KeyboardKeyData("0")
        ),
        listOf(
            KeyboardKeyData("!"), KeyboardKeyData("@"), KeyboardKeyData("#"),
            KeyboardKeyData("$"), KeyboardKeyData("%"), KeyboardKeyData("^"),
            KeyboardKeyData("&"), KeyboardKeyData("*"), KeyboardKeyData("(")
        ),
        listOf(
            KeyboardKeyData("\""), KeyboardKeyData("'"), KeyboardKeyData(","),
            KeyboardKeyData(":"), KeyboardKeyData("?"), KeyboardKeyData("/"),
            KeyboardKeyData("-"), KeyboardKeyData("="), KeyboardKeyData("+"),
            KeyboardKeyData(")")
        )
    )

    val ExtendedSymbols: List<List<KeyboardKeyData>> = listOf(
        listOf(
            KeyboardKeyData("ESC"), KeyboardKeyData("~"), KeyboardKeyData("±"),
            KeyboardKeyData("×"), KeyboardKeyData("÷"), KeyboardKeyData("["),
            KeyboardKeyData("]"), KeyboardKeyData("{"), KeyboardKeyData("}"),
            KeyboardKeyData("|")
        ),
        listOf(
            KeyboardKeyData("⇥"), KeyboardKeyData("¡"), KeyboardKeyData("¿"),
            KeyboardKeyData("❤️"), KeyboardKeyData("©"), KeyboardKeyData("®"),
            KeyboardKeyData("<"), KeyboardKeyData("^"), KeyboardKeyData("v")
        ),
        listOf(
            KeyboardKeyData("`"), KeyboardKeyData("°"), KeyboardKeyData("·"),
            KeyboardKeyData("\\"), KeyboardKeyData("_"), KeyboardKeyData("<"),
            KeyboardKeyData(">")
        )
    )

    // ==========================================
    // FULL KEYBOARD OVERLAYS
    // ==========================================
    val NumpadFull: List<List<KeyboardKeyData>> = listOf(
        listOf(KeyboardKeyData("("), KeyboardKeyData(")"), KeyboardKeyData("1"), KeyboardKeyData("2"), KeyboardKeyData("3"), KeyboardKeyData("123")),
        listOf(KeyboardKeyData("+"), KeyboardKeyData("-"), KeyboardKeyData("4"), KeyboardKeyData("5"), KeyboardKeyData("6"), KeyboardKeyData("=")),
        listOf(KeyboardKeyData("/"), KeyboardKeyData("%"), KeyboardKeyData("7"), KeyboardKeyData("8"), KeyboardKeyData("9")),
        listOf(KeyboardKeyData("×"), KeyboardKeyData("*"), KeyboardKeyData(","), KeyboardKeyData("0"), KeyboardKeyData("."))
    )

    val BurmeseNumpadFull: List<List<KeyboardKeyData>> = listOf(
        listOf(KeyboardKeyData("("), KeyboardKeyData(")"), KeyboardKeyData("၁"), KeyboardKeyData("၂"), KeyboardKeyData("၃"), KeyboardKeyData("123")),
        listOf(KeyboardKeyData("+"), KeyboardKeyData("-"), KeyboardKeyData("၄"), KeyboardKeyData("၅"), KeyboardKeyData("၆"), KeyboardKeyData("=")),
        listOf(KeyboardKeyData("/"), KeyboardKeyData("%"), KeyboardKeyData("၇"), KeyboardKeyData("၈"), KeyboardKeyData("၉")),
        listOf(KeyboardKeyData("×"), KeyboardKeyData("*"), KeyboardKeyData("၊"), KeyboardKeyData("၀"), KeyboardKeyData("."))
    )

    val EmojiSmileys = listOf(
        "karen_flag", "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "😊", "😇",
        "🙂", "🙃", "😉", "😌", "😍", "🥰", "😘", "😗", "😙", "😚",
        "😋", "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🤩",
        "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣",
        "😖", "😫", "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬",
        "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰", "😥", "😓", "🤔",
        "🤭", "🤫", "🤥", "😶", "😐", "😑", "😬", "🙄", "😯", "😦",
        "😧", "😮", "😲", "🥱", "😴", "🤤", "😪", "😵", "🥴",
        "🤢", "🤮", "🤧", "😷", "🤒", "🤕", "🤑", "🤠", "😈", "👿",
        "👹", "👺", "🤡", "💩", "👻", "💀", "☠️", "👽", "👾", "🤖",
        "🎃", "😺", "😸", "😻", "😼", "😽", "🙀", "😿", "😾",
        "👋", "🤚", "🖐", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞",
        "🤟", "🤘", "🤙", "👈", "👉", "👆", "🖕", "👇", "☝️", "👍",
        "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "👐", "🤲", "🤝",
        "🙏", "✍️", "💅", "🤳", "💪", "🦾", "🦿", "🦵", "🦶", "👂",
        "🦻", "👃", "🧠", "🫀", "🫁", "🦷", "🦴", "👀", "👁", "👅", "👄"
    )

    val EmojiAnimals = listOf(
        "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐻‍❄️", "🐨",
        "🐯", "🦁", "🐮", "🐷", "🐽", "🐸", "🐵", "🙈", "🙉", "🙊",
        "🐒", "🐧", "🐦", "🐤", "🐣", "🐥", "🦆", "🦅", "🦉", "🦇",
        "🐺", "🐴", "🦄", "🐝", "🪱", "🐛", "🦋", "🐌", "🐞", "🐜",
        "🦟", "🦗", "🕷", "🕸", "🐢", "🐍", "🦎", "🦕", "🐙", "🦑",
        "🦐", "🦞", "🦀", "🐡", "🐠", "🐟", "🐬", "🐳", "🐋", "🦈",
        "🐊", "🐅", "🐆", "ZEBRA", "🦍", "🦧", "🐘", "🦛", "🦏", "🐪",
        "🐫", "🦒", "🦘", "🦬", "🐃", "🐄", "🐎", "🐖", "🐏", "🐑",
        "🦙", "🐐", "🐕", "🐩", "🦮", "🐈", "🐈‍⬛", "🐓", "🦃", "🦚",
        "🦜", "🦢", "🦩", "🕊", "🐇", "🦝", "🦨", "🦡", "🦫", "🦦",
        "🦥", "🐁", "🐀", "🐿", "🦔", "🐾", "🐉", "🐲", "🌵", "🎄",
        "🌲", "🌳", "🌴", "🌱", "🌿", "☘️", "🍀", "🎍", "🪴", "🎋",
        "🍃", "🍂", "🍁", "🍄", "🐚", "🌾", "💐", "🌷", "🌹", "🥀",
        "🌺", "🌸", "🌼", "🌻", "🌞", "🌝", "🌛", "🌜", "🌚", "🌕",
        "🌖", "🌗", "🌘", "🌑", "🌍", "🌎", "🌏", "🪐", "💫", "⭐️",
        "🌟", "✨", "⚡️", "☄️", "💥", "🔥", "🌪", "🌈", "☀️", "🌤",
        "⛅️", "🌥", "☁️", "🌦", "🌧", "⛈", "🌩", "🌨", "❄️", "☃️",
        "⛄️", "🌬", "💨", "💧", "💦", "☔️", "☂️", "🌊", "🌫"
    )

    val EmojiFood = listOf(
        "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐",
        "🍈", "🍒", "🍑", "🥭", "🍍", "🥥", "🍅", "🍆", "🥑", "🥦",
        "🥬", "🥒", "🌶", "🫑", "🌽", "🥕", "🫒", "🧄", "🧅", "🥔",
        "🍠", "🥐", "🥯", "🍞", "🥖", "🥨", "🧀", "🥚", "🍳", "🧈",
        "🥞", "🧇", "🥓", "🥩", "🍗", "🍖", "🦴", "🌭", "🍔", "🍟",
        "🍕", "🫓", "🥪", "🥙", "🧆", "🌮", "🌯", "🫔", "🥗", "🥘",
        "🫕", "🥣", "🍝", "🍜", "🍲", "🍛", "🍣", "🍱", "🥟", "🦪",
        "🍤", "🍙", "🍚", "🍘", "🍥", "🥠", "🥮", "🍢", "🍡", "🍧",
        "🍨", "🍦", "🥧", "🧁", "🍰", "🎂", "🍭", "🍬", "🍫", "🍿",
        "🍩", "🍪", "🌰", "🥜", "🍯", "🥛", "🍼", "☕️", "🍵", "🧃",
        "🥤", "🧋", "🍶", "🍺", "🍻", "🥂", "🍷", "🥃", "🍸", "🍹",
        "🧉", "🍾", "🧊", "🥄", "🍴", "🍽", "🥢"
    )

    val EmojiActivities = listOf(
        "⚽️", "🏀", "🏈", "⚾️", "🥎", "🎾", "🏐", "🏉", "🥏", "🎱",
        "🪀", "🏓", "🏸", "🏒", "🏑", "🥍", "🏏", "🪃", "🥅", "⛳️",
        "🏹", "🎣", "🤿", "🥊", "🥋", "⛸", "🛷", "🥌", "🎯", "🪩",
        "🎮", "🎰", "🎲", "🧩", "♟", "🎭", "🎨", "🧵", "🧶", "🎼",
        "🎤", "🎧", "🎷", "🎸", "🎹", "🎺", "🎻", "🪕", "🪘", "🎬"
    )

    val EmojiTravel = listOf(
        "🚗", "🚕", "🚙", "🚌", "🚎", "🏎", "🚓", "🚒", "🚐", "🛻",
        "🚚", "🚛", "🚜", "🛵", "🛺", "🚲", "🛴", "🛼", "🚨", "🚔",
        "🚍", "🚘", "🚖", "🚡", "🚠", "🚟", "🚃", "🚋", "🚞", "🚝",
        "🚄", "🚅", "🚈", "🚂", "🚆", "🚊", "🚉", "✈️", "🛬", "🛩",
        "💺", "🛰", "🚀", "🛸", "🚁", "🛶", "⛵️", "🚤", "🛥", "🛳",
        "⛴", "🚢", "⚓️", "🛟", "⛽️", "🚧", "🚦", "🚥", "🚏", "🗺",
        "🗿", "🗼", "🏰", "🏯", "🏟", "🎡", "🎢", "⛲️", "⛱", "🏖",
        "🏝", "🏜", "⛰", "🏔", "🗻", "🏕", "⛺️", "🏠", "🏡", "🏘",
        "🏚", "🏗", "🏢", "🏣", "🏤", "🏥", "🏦", "🏨", "🏫", "🏩",
        "💒", "🏛", "⛪️", "🕌", "🛕", "🕍", "🕋", "⛩", "🛤", "🗾",
        "惬", "🏞", "🌅", "🌄", "🌇", "🏙", "🌃", "🌌", "🌉", "🌁"
    )

    val EmojiObjects = listOf(
        "⌚️", "📱", "📲", "💻", "⌨️", "🖥", "🖨", "🖱", "🖲", "🕹",
        "🗜", "💽", "💾", "💿", "📀", "📼", "📷", "📸", "📹", "🎥",
        "📽", "🎞", "📞", "☎️", "📟", "📠", "📺", "📻", "🎙", "🎚",
        "🎛", "🧭", "⏱", "⏲", "⏰", "🕰", "⌛️", "⏳", "📡", "🔋",
        "🔌", "💡", "🔦", "🕯", "🪔", "🧯", "🛢", "💸", "💵", "💶",
        "💷", "🪙", "💰", "💳", "💎", "⚖️", "🪜", "🧰", "🪛", "🔧",
        "🔨", "⚒", "🛠", "⛏", "🪚", "🔩", "⚙️", "🪝", "🧱", "⛓",
        "🧲", "💣", "🧨", "🪓", "🔪", "🗡", "⚔️", "🛡", "🚬", "⚰️",
        "🪦", "⚱️", "🏺", "🔮", "📿", "🧿", "💈", "⚗️", "🔭", "🔬",
        "🕳", "🩹", "🩺", "💊", "💉", "🩸", "🧬", "🦠", "🧫", "🧪",
        "🌡", "🧹", "🪠", "🧺", "🧻", "туа", "🚰", "🛀", "🧼", "🪥",
        "🪒", "🧽", "🪣", "🧴", "🛎", "🔑", "🗝", "🚪", "🪑", "🛋",
        "🛏", "🛌", "🧸", "🪆", "🖼", "🪞", "🛍", "🛒", "🎁", "🎈",
        "🎏", "🎀", "🪄", "🎊", "🎉", "🎎", "🏮", "🎐", "🧧", "✉️",
        "📩", "📧", "📨", "📤", "📥", "📦", "🏷", "🪧", "📫", "📪",
        "📬", "📭", "📮", "🗳", "✏️", "✒️", "🖋", "🖊", "🖌", "🖍",
        "📝", "💼", "📁", "📂", "🗂", "📅", "📆", "🗒", "🗓", "📇",
        "📈", "📉", "📊", "📋", "📌", "📍", "📎", "🖇", "📏", "📐",
        "✂️", "🗃", "🗄", "🗑", "🔒", "🔓", "🔏", "🔐"
    )

    val EmojiSymbols = listOf(
        "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜", "🖤", "🩶",
        "🤍", "🤎", "💔", "❤️‍🔥", "❤️‍🩹", "❣️", "💕", "💞", "💓", "💗",
        "💖", "💘", "💝", "💟", "☮️", "✝️", "☪️", "🪯", "🕉", "☸️",
        "✡️", "🔯", "🕎", "☯️", "☦️", "🛐", "⛎", "🆔", "⚛️", "🉑",
        "☢️", "☣️", "📴", "📳", "🈶", "🈚️", "🈸", "🈺", "🈷️", "✴️",
        "🆚", "㊗️", "㊙️", "🉐", "🈹", "🈚️", "🈲", "🅰️", "🅱️", "🆎",
        "🆑", "🅾️", "🆘", "❌", "⭕️", "🛑", "⛔️", "📛", "🚫", "💯",
        "💢", "♨️", "🚷", "🚯", "🚳", "🚱", "🔞", "📵", "❗️", "❕",
        "❓", "❔", "‼️", "⁉️", "🔅", "🚸", "⚠️", "⚜️", "〽️", "🔰",
        "♻️", "✅", "🈯️", "💹", "❇️", "✳️", "🌐", "💠", "Ⓜ️", "🌀",
        "💤", "🏧", "🚾", "♿️", "🅿️", "🛗", "🈳", "🈂️", "🛂", "🛃",
        "🛄", "🛅", "🚹", "🚺", "🚼", "⚧", "🚻", "🚮", "🎦", "📶",
        "", "🔣", "ℹ️", "🔤", "🔡", "🔠", "🆖", "🆗", "🆙", "🆒",
        "🆕", "🆓", "0️⃣", "1️⃣", "2️⃣", "3️⃣", "4️⃣", "5️⃣", "6️⃣",
        "7️⃣", "8️⃣", "9️⃣", "🔟", "🔢", "#️⃣", "*️⃣", "⏏️", "▶️",
        "⏸", "⏯", "⏹", "⏺", "⏮", "⏩", "⏪", "⏫", "⏬", "◀️",
        "🔼", "🔽", "➡️", "⬅️", "⬆️", "⬇️", "↗️", "↘️", "↙️", "↖️",
        "↕️", "↔️", "↪️", "↩️", "⤴️", "⤵️", "🔀", "🔂", "🔄", "🔃",
        "🎵", "🎶", "➕", "➖", "✖️", "♾", "💲", "💱", "™️", "©️",
        "®️", "👁‍🗨", "🔚", "🔛", "🔝", "🔜"
    )

    val EmojiFlags = listOf(
        "karen_flag", "🚩", "🎌", "🏴", "🏳️", "🏁",
        "🇲🇲", "🇹🇭", "🇺🇸", "🇬🇧", "🇯🇵", "🇰🇷", "🇨🇳", "🇮🇳", "🇫🇷", "🇩🇪",
        "🇨🇦", "🇦🇺", "🇧🇷", "🇷🇺", "🇮🇹", "🇪🇸", "🇲🇽", "🇸🇬", "🇲🇾", "🇮🇩",
        "🇵🇭", "🇻🇳", "🇰🇭", "🇱🇦", "🇹🇼", "🇭🇰", "🇸🇪", "🇳🇴", "🇫🇮", "🇩🇰",
        "🇳🇱", "🇧🇪", "🇨🇭", "🇦🇹", "🇵🇹", "🇬🇷", "🇹🇷", "🇮🇪", "🇳🇿", "🇿🇦",
        "🇪🇬", "🇦🇪", "🇸🇦", "🇮🇱", "🇵🇰", "🇧🇩", "🇳🇵", "🇱🇰", "🇺🇦", "🇵🇱"
    )

    val EmojiCategories = listOf(
        EmojiCategoryData("Smileys", "😀", EmojiSmileys),
        EmojiCategoryData("Animals", "🐶", EmojiAnimals),
        EmojiCategoryData("Food", "🍕", EmojiFood),
        EmojiCategoryData("Activities", "⚽️", EmojiActivities),
        EmojiCategoryData("Travel", "🚗", EmojiTravel),
        EmojiCategoryData("Objects", "💡", EmojiObjects),
        EmojiCategoryData("Symbols", "❤️", EmojiSymbols),
        EmojiCategoryData("Flags", "🚩", EmojiFlags)
    )
}
