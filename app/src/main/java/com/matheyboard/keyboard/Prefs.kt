package com.matheyboard.keyboard

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import java.util.Locale

/**
 * Small, synchronous preference store. MatheyBoard deliberately avoids
 * DataStore/Room to stay lightweight; this is a keyboard, not an app.
 */
class Prefs(context: Context) {

    val raw: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var themeMode: String
        get() = raw.getString(KEY_THEME, "light") ?: "light"
        set(value) = raw.edit().putString(KEY_THEME, value).apply()

    var accentColor: Int
        get() = raw.getInt(KEY_ACCENT, DEFAULT_ACCENT)
        set(value) = raw.edit().putInt(KEY_ACCENT, value).apply()

    var language: String
        get() = raw.getString(KEY_LANGUAGE, null) ?: defaultLanguage()
        set(value) = raw.edit().putString(KEY_LANGUAGE, value).apply()

    var soundEnabled: Boolean
        get() = raw.getBoolean(KEY_SOUND, true)
        set(value) = raw.edit().putBoolean(KEY_SOUND, value).apply()

    var hapticsEnabled: Boolean
        get() = raw.getBoolean(KEY_HAPTICS, true)
        set(value) = raw.edit().putBoolean(KEY_HAPTICS, value).apply()

    var keyPreviewEnabled: Boolean
        get() = raw.getBoolean(KEY_PREVIEW, true)
        set(value) = raw.edit().putBoolean(KEY_PREVIEW, value).apply()

    var numberRow: Boolean
        get() = raw.getBoolean(KEY_NUMBER_ROW, false)
        set(value) = raw.edit().putBoolean(KEY_NUMBER_ROW, value).apply()

    var autoCapitalize: Boolean
        get() = raw.getBoolean(KEY_AUTO_CAP, true)
        set(value) = raw.edit().putBoolean(KEY_AUTO_CAP, value).apply()

    var doubleSpacePeriod: Boolean
        get() = raw.getBoolean(KEY_DOUBLE_SPACE, true)
        set(value) = raw.edit().putBoolean(KEY_DOUBLE_SPACE, value).apply()

    /** compact | normal | tall */
    var keyboardHeight: String
        get() = raw.getString(KEY_HEIGHT, "normal") ?: "normal"
        set(value) = raw.edit().putString(KEY_HEIGHT, value).apply()

    fun toggleLanguage(): String {
        language = if (language == "fa") "en" else "fa"
        return language
    }

    fun isPersian(): Boolean = language == "fa"

    /** Only these changes need the live IME view to be rebuilt. */
    fun isKeyboardAppearanceKey(key: String?): Boolean = key == null ||
        key == KEY_THEME ||
        key == KEY_ACCENT ||
        key == KEY_LANGUAGE ||
        key == KEY_NUMBER_ROW ||
        key == KEY_PREVIEW ||
        key == KEY_HEIGHT

    fun mathRecent(): List<String> = readList(KEY_MATH_RECENT)

    fun addMathRecent(symbol: String) {
        addToRecent(KEY_MATH_RECENT, symbol, MAX_MATH_RECENT)
    }

    fun clearMathRecent() {
        raw.edit().remove(KEY_MATH_RECENT).apply()
    }

    fun emojiRecent(): List<String> = readList(KEY_EMOJI_RECENT)

    fun addEmojiRecent(emoji: String) {
        addToRecent(KEY_EMOJI_RECENT, emoji, MAX_EMOJI_RECENT)
    }

    fun clipboardHistory(): List<String> = readList(KEY_CLIPBOARD)

    fun addClipboard(text: String) {
        if (text.isBlank()) return
        val safe = truncateSafely(text, MAX_CLIPBOARD_ITEM)
        val items = clipboardHistory().toMutableList()
        items.remove(safe)
        items.add(0, safe)
        writeList(KEY_CLIPBOARD, items.take(MAX_CLIPBOARD_ITEMS))
    }

    fun removeClipboard(text: String) {
        val items = clipboardHistory().toMutableList()
        items.remove(text)
        writeList(KEY_CLIPBOARD, items)
    }

    fun clearClipboard() {
        raw.edit().remove(KEY_CLIPBOARD).apply()
    }

    private fun defaultLanguage(): String =
        if (Locale.getDefault().language.equals("fa", ignoreCase = true)) "fa" else "en"

    private fun addToRecent(key: String, value: String, limit: Int) {
        if (value.isEmpty()) return
        val items = readList(key).toMutableList()
        items.remove(value)
        items.add(0, value)
        writeList(key, items.take(limit))
    }

    private fun readList(key: String): List<String> {
        val encoded = raw.getString(key, null) ?: return emptyList()
        return try {
            val array = JSONArray(encoded)
            buildList {
                for (i in 0 until array.length()) {
                    val value = array.optString(i, "")
                    if (value.isNotEmpty()) add(value)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeList(key: String, values: List<String>) {
        val array = JSONArray()
        values.forEach(array::put)
        raw.edit().putString(key, array.toString()).apply()
    }

    private fun truncateSafely(text: String, limit: Int): String {
        if (text.length <= limit) return text
        var end = limit
        if (end > 0 && Character.isHighSurrogate(text[end - 1])) end--
        return text.substring(0, end)
    }

    companion object {
        private const val FILE_NAME = "matheyboard_prefs"
        private const val KEY_THEME = "theme"
        private const val KEY_ACCENT = "accent"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SOUND = "sound"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_PREVIEW = "preview"
        private const val KEY_NUMBER_ROW = "number_row"
        private const val KEY_AUTO_CAP = "auto_cap"
        private const val KEY_DOUBLE_SPACE = "double_space"
        private const val KEY_HEIGHT = "height"
        private const val KEY_MATH_RECENT = "math_recent"
        private const val KEY_EMOJI_RECENT = "emoji_recent"
        private const val KEY_CLIPBOARD = "clipboard"

        private const val MAX_MATH_RECENT = 30
        private const val MAX_EMOJI_RECENT = 40
        private const val MAX_CLIPBOARD_ITEMS = 25
        private const val MAX_CLIPBOARD_ITEM = 4000

        const val DEFAULT_ACCENT = 0xFF2F6BFF.toInt()
    }
}
