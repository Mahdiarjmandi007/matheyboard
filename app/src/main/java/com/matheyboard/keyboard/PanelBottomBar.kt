package com.matheyboard.keyboard

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.widget.ImageViewCompat

/** Bottom row shared by the math, emoji and clipboard panels. */
class PanelBottomBar(context: Context, theme: KeyboardTheme) : LinearLayout(context) {

    interface Listener {
        fun onLetters()
        fun onSpace()
        fun onBackspace()
        fun onEnter()
    }

    var listener: Listener? = null
    private var theme = theme
    private var spaceLabel = "English (US)"
    private var enterIcon = SpecialIcon.ENTER

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(4), dp(4), dp(4), dp(5))
        rebuild()
    }

    fun setTheme(theme: KeyboardTheme) {
        this.theme = theme
        rebuild()
    }

    fun setSpaceLabel(label: String) {
        if (spaceLabel == label) return
        spaceLabel = label
        rebuild()
    }

    fun setEnterIcon(icon: SpecialIcon) {
        if (enterIcon == icon) return
        enterIcon = icon
        rebuild()
    }

    private fun rebuild() {
        removeAllViews()

        addTextKey(
            text = "ABC",
            weight = 1.35f,
            fill = theme.specialKey,
            textColor = theme.text,
            textSizeSp = 12.5f,
        ) { listener?.onLetters() }

        addTextKey(
            text = spaceLabel,
            weight = 3.6f,
            fill = theme.key,
            textColor = theme.hint,
            textSizeSp = 11f,
        ) { listener?.onSpace() }

        addIconKey(
            iconRes = R.drawable.ic_backspace,
            weight = 1.25f,
            fill = theme.specialKey,
            tint = theme.text,
            contentDescription = context.getString(R.string.backspace),
        ) { listener?.onBackspace() }

        addIconKey(
            iconRes = when (enterIcon) {
                SpecialIcon.SEARCH -> R.drawable.ic_search
                SpecialIcon.SEND -> R.drawable.ic_send
                SpecialIcon.NEXT -> R.drawable.ic_next
                SpecialIcon.DONE -> R.drawable.ic_check
                else -> R.drawable.ic_enter
            },
            weight = 1.45f,
            fill = theme.accent,
            tint = theme.accentText,
            contentDescription = context.getString(R.string.enter),
        ) { listener?.onEnter() }
    }

    private fun addTextKey(
        text: String,
        weight: Float,
        fill: Int,
        textColor: Int,
        textSizeSp: Float,
        onClick: () -> Unit,
    ) {
        val view = TextView(context).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextColor(textColor)
            textSize = textSizeSp
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            background = rippleRounded(8.5f, fill, rippleColor(fill))
            setOnClickListener { onClick() }
        }
        addView(view, weightedParams(weight))
    }

    private fun addIconKey(
        iconRes: Int,
        weight: Float,
        fill: Int,
        tint: Int,
        contentDescription: String,
        onClick: () -> Unit,
    ) {
        val view = ImageButton(context).apply {
            setImageResource(iconRes)
            scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rippleRounded(8.5f, fill, rippleColor(fill))
            this.contentDescription = contentDescription
            ImageViewCompat.setImageTintList(
                this,
                android.content.res.ColorStateList.valueOf(tint),
            )
            setOnClickListener { onClick() }
        }
        addView(view, weightedParams(weight))
    }

    private fun weightedParams(weight: Float): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
            marginStart = dp(2)
            marginEnd = dp(2)
        }

    private fun rippleColor(fill: Int): Int {
        val base = if (ColorUtils.calculateLuminance(fill) > 0.55) {
            0xFF000000.toInt()
        } else {
            0xFFFFFFFF.toInt()
        }
        return ColorUtils.setAlphaComponent(base, 40)
    }
}
