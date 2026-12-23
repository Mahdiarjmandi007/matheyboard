package com.matheyboard.keyboard

import android.content.Context
import android.content.res.Configuration
import androidx.core.graphics.ColorUtils

/**
 * The keyboard paints itself, so every colour lives here. The activity UI keeps
 * using the Material light theme; only the keyboard can switch to dark.
 */
data class KeyboardTheme(
    val isDark: Boolean,
    val accent: Int,
    val accentText: Int,
    val background: Int,
    val key: Int,
    val specialKey: Int,
    val pressedKey: Int,
    val pressedSpecialKey: Int,
    val text: Int,
    val hint: Int,
    val accentSoft: Int,
    val chip: Int,
    val card: Int,
    val shadow: Int,
    val divider: Int,
) {
    companion object {
        fun from(
            context: Context,
            prefs: Prefs,
            configuration: Configuration = context.resources.configuration,
        ): KeyboardTheme {
            val dark = when (prefs.themeMode) {
                "dark" -> true
                "light" -> false
                else -> (configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            }
            val accent = prefs.accentColor
            val accentText = if (ColorUtils.calculateLuminance(accent) > 0.62) 0xFF111318.toInt() else 0xFFFFFFFF.toInt()

            return if (dark) {
                val bg = 0xFF14161C.toInt()
                val key = 0xFF2B2F38.toInt()
                val special = 0xFF20242C.toInt()
                KeyboardTheme(
                    isDark = true,
                    accent = accent,
                    accentText = accentText,
                    background = bg,
                    key = key,
                    specialKey = special,
                    pressedKey = ColorUtils.blendARGB(key, accent, 0.25f),
                    pressedSpecialKey = ColorUtils.blendARGB(special, accent, 0.22f),
                    text = 0xFFF4F6FB.toInt(),
                    hint = 0xFF9BA3B2.toInt(),
                    accentSoft = ColorUtils.blendARGB(bg, accent, 0.30f),
                    chip = 0xFF292D36.toInt(),
                    card = 0xFF1C1F26.toInt(),
                    shadow = 0x3D000000,
                    divider = 0xFF2C313A.toInt(),
                )
            } else {
                val bg = 0xFFF0F2F8.toInt()
                val key = 0xFFFFFFFF.toInt()
                val special = 0xFFDDE2EC.toInt()
                KeyboardTheme(
                    isDark = false,
                    accent = accent,
                    accentText = accentText,
                    background = bg,
                    key = key,
                    specialKey = special,
                    pressedKey = ColorUtils.blendARGB(key, accent, 0.16f),
                    pressedSpecialKey = ColorUtils.blendARGB(special, accent, 0.16f),
                    text = 0xFF171B24.toInt(),
                    hint = 0xFF6D7586.toInt(),
                    accentSoft = ColorUtils.blendARGB(bg, accent, 0.14f),
                    chip = 0xFFE4E8F0.toInt(),
                    card = 0xFFFFFFFF.toInt(),
                    shadow = 0x1F000000,
                    divider = 0xFFDCE1EA.toInt(),
                )
            }
        }
    }
}
