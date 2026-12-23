package com.matheyboard.keyboard

import android.graphics.RectF

enum class KeyboardLayer {
    LETTERS,
    SYMBOLS,
    MORE_SYMBOLS,
    NUMERIC,
    PHONE,
}

enum class KeyAction {
    TEXT,
    SHIFT,
    BACKSPACE,
    ENTER,
    SPACE,
    GLOBE,
    EMOJI,
    MATH,
    CLIPBOARD,
    SETTINGS,
    HIDE,
    TO_SYMBOLS,
    TO_MORE_SYMBOLS,
    TO_LETTERS,
    LANGUAGE,
}

enum class SpecialIcon {
    NONE,
    SHIFT,
    CAPS,
    BACKSPACE,
    ENTER,
    SEARCH,
    SEND,
    NEXT,
    DONE,
    GLOBE,
    EMOJI,
    ZWNJ,
}

data class KeySpec(
    val action: KeyAction,
    val label: String = "",
    val weight: Float = 1f,
    val insertText: String? = null,
    val shiftedText: String? = null,
    val alternates: List<String> = emptyList(),
    val icon: SpecialIcon = SpecialIcon.NONE,
    val isSpecial: Boolean = action != KeyAction.TEXT,
    val includePrimaryInAlternates: Boolean = true,
    val alternateColumns: Int = 0,
    val defaultAlternateIndex: Int = 0,
    val cornerHint: String? = null,
)

data class RowSpec(
    val keys: List<KeySpec>,
    val leftInset: Float = 0f,
    val rightInset: Float = 0f,
)

data class KeyboardLayout(val rows: List<RowSpec>)

data class PositionedKey(
    val spec: KeySpec,
    val rect: RectF,
)
