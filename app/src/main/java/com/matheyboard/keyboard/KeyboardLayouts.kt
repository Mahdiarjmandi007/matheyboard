package com.matheyboard.keyboard

/**
 * Layout data for English, Persian, symbol and numeric layers.
 * Weights are relative; each row is normalised independently so the home-row
 * indentation of a Gboard-style keyboard works on every screen width.
 */
object KeyboardLayouts {

    private const val ZWNJ = "\u200C"
    private const val PERIOD_ALTERNATE_COLUMNS = 8
    private const val PERIOD_DEFAULT_INDEX = 14
    private val enTopRowDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val faTopRowDigits = listOf("۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰")

    // Gboard-style 2-row (8x2) period long-press punctuation: '?' sits directly
    // above '.' (row 1, col 6) with '!' to its right.
    private val enPeriodAlternates = listOf(
        "&", "%", "+", "\"", "-", ":", "@", "'",
        ";", "/", "(", ")", "#", ",", "?", "!",
    )

    // Persian 2-row (8x2) period long-press: top row holds Persian short vowels
    // and diacritics right-to-left (فتحه، کسره، ضمه، تشدید، ساکن، تنوین‌ها),
    // bottom row holds common Persian punctuation with '؟' directly above '.'.
    private val faPeriodAlternates = listOf(
        "\u064C", "\u064D", "\u064B", "\u0652", "\u0651", "\u064F", "\u0650", "\u064E",
        "…", "»", "«", ":", "؛", "،", "؟", "!",
    )

    private val enAccents = mapOf(
        "a" to listOf("á", "à", "â", "ä", "ã", "å", "ā"),
        "c" to listOf("ç", "ć", "č"),
        "d" to listOf("ð", "ď"),
        "e" to listOf("é", "è", "ê", "ë", "ē", "ė"),
        "g" to listOf("ğ", "ġ", "ģ"),
        "i" to listOf("í", "ì", "î", "ï", "ī", "į"),
        "l" to listOf("ł", "ľ", "ĺ"),
        "n" to listOf("ñ", "ń", "ň"),
        "o" to listOf("ó", "ò", "ô", "ö", "ø", "õ"),
        "r" to listOf("ř", "ŕ"),
        "s" to listOf("ß", "ś", "š", "ş"),
        "t" to listOf("þ", "ť", "ţ"),
        "u" to listOf("ú", "ù", "û", "ü", "ū", "ů"),
        "y" to listOf("ý", "ÿ"),
        "z" to listOf("ž", "ź", "ż"),
    )

    private val faAlternates = mapOf(
        "ا" to listOf("آ", "أ", "إ", "ٱ"),
        "ی" to listOf("ي", "ئ", "ى"),
        "ک" to listOf("ك", "ڪ"),
        "ه" to listOf("ۀ", "ة", "ھ"),
        "و" to listOf("ؤ", "ۋ"),
        "ن" to listOf("ں"),
        "ر" to listOf("ڕ"),
        "ز" to listOf("ژ", "ږ"),
        "س" to listOf("ښ"),
        "ق" to listOf("ڨ"),
    )

    // Secondary Persian layer accessed via Shift: exposes آ، ژ، ئ، ؤ، ۀ، ة، أ، إ،
    // Persian diacritics (ISIRI 9147 top row), kashida and common Persian symbols.
    private val faShifted = mapOf(
        "ض" to "\u0652", // ْ sukun
        "ص" to "\u064C", // ٌ dammatan
        "ث" to "\u064D", // ٍ kasratan
        "ق" to "\u064B", // ً fathatan
        "ف" to "\u064F", // ُ damma
        "غ" to "\u0650", // ِ kasra
        "ع" to "\u064E", // َ fatha
        "ه" to "ۀ",
        "خ" to "\u0651", // ّ shadda
        "ح" to "ء",
        "ج" to "«",
        "چ" to "»",
        "ش" to "ي",
        "س" to "ٱ",
        "ی" to "ئ",
        "ب" to "إ",
        "ل" to "أ",
        "ا" to "آ",
        "ت" to "ة",
        "ن" to "،",
        "م" to "؛",
        "ک" to "ك",
        "گ" to "ـ",
        "ظ" to "؟",
        "ط" to "!",
        "ز" to "ژ",
        "ر" to "…",
        "ذ" to "\u0670", // ٰ superscript alef
        "د" to ":",
        "پ" to "﷼",
        "و" to "ؤ",
    )

    private val digitAlternates = mapOf(
        "1" to listOf("¹", "½", "⅓", "¼", "①"),
        "2" to listOf("²", "⅔", "⅖", "②"),
        "3" to listOf("³", "¾", "⅗", "③"),
        "4" to listOf("⁴", "⅘", "④"),
        "5" to listOf("⁵", "⅕", "⑤"),
        "6" to listOf("⁶", "⅙", "⑥"),
        "7" to listOf("⁷", "⅐", "⑦"),
        "8" to listOf("⁸", "⅛", "⑧"),
        "9" to listOf("⁹", "⅑", "⑨"),
        "0" to listOf("⁰", "∅", "⓪"),
    )

    private val symbolAlternates = mapOf(
        "-" to listOf("–", "—", "−", "·", "±"),
        "'" to listOf("‘", "’", "“", "”", "`"),
        "\"" to listOf("„", "“", "”", "«", "»"),
        "." to listOf("…", "·", "•"),
        "," to listOf(";", "·", "،"),
        "?" to listOf("¿"),
        "!" to listOf("¡"),
        "/" to listOf("\\", "|", "⁄"),
        "=" to listOf("≠", "≈", "≡", "≅"),
        "+" to listOf("±", "⊕", "∑"),
        "*" to listOf("×", "·", "•", "∗"),
        ":" to listOf("؛", "∶"),
        ";" to listOf("؛", ":", "⁏"),
        "@" to listOf("＠", "✉"),
        "#" to listOf("№", "♯"),
        "$" to listOf("€", "£", "¥", "₿", "¢"),
        "%" to listOf("‰", "‱", "٪"),
        "&" to listOf("§", "¶"),
        "(" to listOf("[", "{", "⟨", "（"),
        ")" to listOf("]", "}", "⟩", "）"),
        "_" to listOf("‾", "—", "﹍"),
        "^" to listOf("ˆ", "⌃", "↑"),
        "~" to listOf("˜", "≈", "∼"),
        "|" to listOf("¦", "｜", "‖"),
        "\\" to listOf("/", "|", "∖"),
        "<" to listOf("≤", "≪", "⟨"),
        ">" to listOf("≥", "≫", "⟩"),
        "`" to listOf("´", "‘", "‛"),
    )

    fun build(language: String, layer: KeyboardLayer, numberRow: Boolean): KeyboardLayout =
        when (layer) {
            KeyboardLayer.LETTERS ->
                if (language == "fa") persianLetters(numberRow) else englishLetters(numberRow)
            KeyboardLayer.SYMBOLS -> symbols(language)
            KeyboardLayer.MORE_SYMBOLS -> moreSymbols(language)
            KeyboardLayer.NUMERIC -> numeric()
            KeyboardLayer.PHONE -> numeric(phone = true)
        }

    private fun text(label: String, weight: Float = 1f, alternates: List<String> = emptyList()): KeySpec =
        KeySpec(
            action = KeyAction.TEXT,
            label = label,
            weight = weight,
            alternates = alternates,
        )

    private fun special(
        action: KeyAction,
        label: String = "",
        weight: Float = 1f,
        icon: SpecialIcon = SpecialIcon.NONE,
    ): KeySpec = KeySpec(
        action = action,
        label = label,
        weight = weight,
        icon = icon,
        isSpecial = true,
    )

    private fun shiftKey(weight: Float = 1.5f) =
        special(KeyAction.SHIFT, weight = weight, icon = SpecialIcon.SHIFT)

    private fun backspaceKey(weight: Float = 1.5f) =
        special(KeyAction.BACKSPACE, weight = weight, icon = SpecialIcon.BACKSPACE)

    private fun enterKey(weight: Float = 1.4f) =
        special(KeyAction.ENTER, weight = weight, icon = SpecialIcon.ENTER)

    private fun englishLetters(numberRow: Boolean): KeyboardLayout {
        val rows = mutableListOf<RowSpec>()
        if (numberRow) {
            rows += RowSpec(
                (1..9).map { digitKey(it.toString()) } + digitKey("0"),
            )
        }
        rows += RowSpec(
            "qwertyuiop".mapIndexed { index, ch ->
                val digit = if (numberRow) null else enTopRowDigits[index]
                englishLetter(ch.toString(), digitHint = digit)
            },
        )
        rows += RowSpec(
            "asdfghjkl".map { englishLetter(it.toString()) },
            leftInset = 0.5f,
            rightInset = 0.5f,
        )
        rows += RowSpec(
            buildList {
                add(shiftKey())
                "zxcvbnm".forEach { add(englishLetter(it.toString())) }
                add(backspaceKey())
            },
        )
        rows += RowSpec(
            buildList {
                add(special(KeyAction.TO_SYMBOLS, "?123", 1.4f))
                add(text(","))
                add(special(KeyAction.GLOBE, weight = 1f, icon = SpecialIcon.GLOBE))
                add(special(KeyAction.SPACE, weight = 4f))
                add(periodKey(persian = false))
                add(enterKey())
            },
        )
        return KeyboardLayout(rows)
    }

    private fun persianLetters(numberRow: Boolean): KeyboardLayout {
        val rows = mutableListOf<RowSpec>()
        if (numberRow) {
            rows += RowSpec("۱۲۳۴۵۶۷۸۹۰".map { persianDigitKey(it.toString()) })
        }
        rows += RowSpec(
            "ضصثقفغعهخحجچ".mapIndexed { index, ch ->
                val digit = if (!numberRow && index < faTopRowDigits.size) faTopRowDigits[index] else null
                persianLetter(ch.toString(), digitHint = digit)
            },
        )
        rows += RowSpec("شسیبلاتنمکگ".map { persianLetter(it.toString()) })
        rows += RowSpec(
            buildList {
                add(shiftKey(1.35f))
                "ظطزرذدپو".forEach { add(persianLetter(it.toString())) }
                add(backspaceKey(1.35f))
            },
        )
        rows += RowSpec(
            buildList {
                add(special(KeyAction.TO_SYMBOLS, "?123", 1.4f))
                add(text("،", weight = 0.9f, alternates = listOf(ZWNJ, "؛", "٬")))
                add(special(KeyAction.GLOBE, weight = 0.9f, icon = SpecialIcon.GLOBE))
                add(special(KeyAction.SPACE, weight = 3.3f))
                add(zwnjKey())
                add(periodKey(persian = true))
                add(enterKey())
            },
        )
        return KeyboardLayout(rows)
    }

    private fun symbols(language: String): KeyboardLayout {
        val persian = language == "fa"
        val digits = if (persian) {
            "۱۲۳۴۵۶۷۸۹۰".map { persianDigitKey(it.toString()) }
        } else {
            (1..9).map { digitKey(it.toString()) } + digitKey("0")
        }
        val punctuation = if (persian) {
            listOf("؟", "،", "؛", "«", "»", "٪", "ـ", "_", "&", "/")
        } else {
            listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
        }
        val rowTwo = punctuation.map { punctuationKey(it) }

        val rowThree = if (persian) {
            buildList {
                listOf("*", "\"", "'", ":", "!", "=", "(", ")")
                    .forEach { add(punctuationKey(it)) }
                add(backspaceKey())
            }
        } else {
            buildList {
                listOf("*", "\"", "'", ":", ";", "!", "?", "=")
                    .forEach { add(punctuationKey(it)) }
                add(backspaceKey())
            }
        }

        return KeyboardLayout(
            listOf(
                RowSpec(digits),
                RowSpec(rowTwo),
                RowSpec(rowThree),
                RowSpec(
                    buildList {
                        add(special(KeyAction.TO_LETTERS, "ABC", 1.4f))
                        add(special(KeyAction.TO_MORE_SYMBOLS, "=\\<", 1.15f))
                        add(text(if (persian) "،" else ",", alternates = punctuationAlternates(",")))
                        add(special(KeyAction.GLOBE, weight = 0.95f, icon = SpecialIcon.GLOBE))
                        add(special(KeyAction.SPACE, weight = 3.35f))
                        add(periodKey(persian = persian))
                        add(enterKey())
                    },
                ),
            ),
        )
    }

    private fun moreSymbols(language: String): KeyboardLayout {
        val persian = language == "fa"
        val rowOne = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆")
        val rowTwo = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
        val rowThree = buildList {
            listOf("%", "©", "®", "™", "✓", "[", "]", "<", ">")
                .forEach { add(punctuationKey(it)) }
            add(backspaceKey())
        }

        return KeyboardLayout(
            listOf(
                RowSpec(rowOne.map(::punctuationKey)),
                RowSpec(rowTwo.map(::punctuationKey)),
                RowSpec(rowThree),
                RowSpec(
                    buildList {
                        add(special(KeyAction.TO_LETTERS, "ABC", 1.4f))
                        add(special(KeyAction.TO_SYMBOLS, "?123", 1.15f))
                        add(text(if (persian) "،" else ",", alternates = punctuationAlternates(",")))
                        add(special(KeyAction.GLOBE, weight = 0.95f, icon = SpecialIcon.GLOBE))
                        add(special(KeyAction.SPACE, weight = 3.35f))
                        add(periodKey(persian = persian))
                        add(enterKey())
                    },
                ),
            ),
        )
    }

    private fun numeric(phone: Boolean = false): KeyboardLayout = KeyboardLayout(
        listOf(
            RowSpec(listOf("1", "2", "3", "4", "5").map { text(it, alternates = digitAlternates[it].orEmpty()) }),
            RowSpec(listOf("6", "7", "8", "9", "0").map { text(it, alternates = digitAlternates[it].orEmpty()) }),
            RowSpec(
                buildList {
                    if (phone) {
                        add(text("*"))
                        add(text("#"))
                        add(text("+"))
                    } else {
                        add(text("."))
                        add(text(","))
                        add(text("-", alternates = listOf("–", "—", "−")))
                        add(text("+", alternates = listOf("±", "×", "÷")))
                    }
                    add(backspaceKey())
                },
            ),
            RowSpec(
                listOf(
                    special(KeyAction.TO_LETTERS, "ABC", 1.4f),
                    special(KeyAction.GLOBE, weight = 1f, icon = SpecialIcon.GLOBE),
                    special(KeyAction.SPACE, weight = 4f),
                    enterKey(1.5f),
                ),
            ),
        ),
    )

    private fun englishLetter(letter: String, digitHint: String? = null): KeySpec {
        val accents = enAccents[letter].orEmpty()
        return if (digitHint != null) {
            KeySpec(
                action = KeyAction.TEXT,
                label = letter,
                alternates = listOf(digitHint) + accents,
                includePrimaryInAlternates = false,
                cornerHint = digitHint,
            )
        } else {
            text(letter, alternates = accents)
        }
    }

    private fun persianLetter(letter: String, digitHint: String? = null): KeySpec {
        val alternates = faAlternates[letter].orEmpty()
        return KeySpec(
            action = KeyAction.TEXT,
            label = letter,
            shiftedText = faShifted[letter],
            alternates = if (digitHint != null) listOf(digitHint) + alternates else alternates,
            includePrimaryInAlternates = digitHint == null,
            cornerHint = digitHint,
        )
    }

    private fun zwnjKey(): KeySpec = KeySpec(
        action = KeyAction.TEXT,
        label = "",
        weight = 0.9f,
        insertText = ZWNJ,
        icon = SpecialIcon.ZWNJ,
        isSpecial = true,
    )

    private fun digitKey(digit: String): KeySpec =
        text(digit, alternates = digitAlternates[digit].orEmpty())

    private fun persianDigitKey(digit: String): KeySpec {
        val ascii = "۰۱۲۳۴۵۶۷۸۹".indexOf(digit).let { if (it < 0) "" else it.toString() }
        val arabic = listOf("٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩")
        val index = "۰۱۲۳۴۵۶۷۸۹".indexOf(digit)
        val extra = if (index >= 0) listOf(ascii, arabic[index]) else emptyList()
        return text(digit, alternates = extra + digitAlternates[ascii].orEmpty())
    }

    private fun periodKey(persian: Boolean): KeySpec = KeySpec(
        action = KeyAction.TEXT,
        label = ".",
        alternates = if (persian) faPeriodAlternates else enPeriodAlternates,
        includePrimaryInAlternates = false,
        alternateColumns = PERIOD_ALTERNATE_COLUMNS,
        defaultAlternateIndex = PERIOD_DEFAULT_INDEX,
        cornerHint = if (persian) "؟" else "?",
    )

    private fun punctuationKey(value: String): KeySpec =
        text(value, alternates = symbolAlternates[value].orEmpty())

    private fun punctuationAlternates(key: String): List<String> =
        if (key == ",") listOf("،", "؛", "٬", "·") else symbolAlternates[key].orEmpty()
}

