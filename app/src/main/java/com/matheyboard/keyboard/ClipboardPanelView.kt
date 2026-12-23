package com.matheyboard.keyboard

import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.ColorUtils
import androidx.core.widget.ImageViewCompat

class ClipboardPanelView(
    context: Context,
    theme: KeyboardTheme,
    private val prefs: Prefs,
) : LinearLayout(context) {

    interface Listener {
        fun onInsert(text: String)
        fun onPasteCurrent()
        fun onLetters()
        fun onSpace()
        fun onBackspace()
        fun onEnter()
        fun onKeyFeedback()
    }

    var listener: Listener? = null

    private var theme = theme
    private var spaceLabel = "English (US)"
    private var enterIcon = SpecialIcon.ENTER

    private lateinit var headerTitle: TextView
    private lateinit var clearButton: TextView
    private lateinit var scroll: ScrollView
    private lateinit var list: LinearLayout
    private lateinit var bottomBar: PanelBottomBar

    init {
        orientation = VERTICAL
        buildHeader()
        buildContent()
        buildBottomBar()
        applyTheme()
    }

    fun setTheme(theme: KeyboardTheme) {
        this.theme = theme
        applyTheme()
    }

    fun setLanguageLabel(label: String) {
        spaceLabel = label
        if (::bottomBar.isInitialized) bottomBar.setSpaceLabel(label)
    }

    fun setEnterIcon(icon: SpecialIcon) {
        enterIcon = icon
        if (::bottomBar.isInitialized) bottomBar.setEnterIcon(icon)
    }

    fun refresh() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val clips = prefs.clipboardHistory()
        clearButton.visibility = if (clips.isEmpty()) View.INVISIBLE else View.VISIBLE
        clearButton.setTextColor(theme.accent)

        if (clips.isEmpty()) {
            list.addView(buildEmptyState())
            return
        }

        clips.forEach { clip ->
            list.addView(
                buildClipItem(clip),
                LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                },
            )
        }
        list.addView(
            TextView(context).apply {
                setText(R.string.clipboard_note)
                textSize = 10.5f
                setTextColor(theme.hint)
                setPadding(dp(6), dp(8), dp(6), dp(10))
            },
        )
    }

    private fun buildHeader() {
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(6), dp(12), dp(4))
        }
        headerTitle = TextView(context).apply {
            setText(R.string.clipboard)
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        clearButton = TextView(context).apply {
            setText(R.string.clipboard_clear)
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = rippleRounded(100f, theme.chip, ColorUtils.setAlphaComponent(theme.accent, 45))
            setOnClickListener {
                listener?.onKeyFeedback()
                prefs.clearClipboard()
                Toast.makeText(context, R.string.clipboard_cleared, Toast.LENGTH_SHORT).show()
                refresh()
            }
        }
        header.addView(
            headerTitle,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        header.addView(clearButton)
        addView(
            header,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
    }

    private fun buildContent() {
        scroll = ScrollView(context).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        list = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(10), dp(2), dp(10), dp(4))
        }
        scroll.addView(
            list,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        addView(scroll)
    }

    private fun buildBottomBar() {
        bottomBar = PanelBottomBar(context, theme).apply {
            listener = object : PanelBottomBar.Listener {
                override fun onLetters() {
                    this@ClipboardPanelView.listener?.onLetters()
                }

                override fun onSpace() {
                    this@ClipboardPanelView.listener?.onSpace()
                }

                override fun onBackspace() {
                    this@ClipboardPanelView.listener?.onBackspace()
                }

                override fun onEnter() {
                    this@ClipboardPanelView.listener?.onEnter()
                }

                override fun onKeyFeedback() {
                    this@ClipboardPanelView.listener?.onKeyFeedback()
                }
            }
            layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
            setSpaceLabel(spaceLabel)
            setEnterIcon(enterIcon)
        }
        addView(bottomBar)
    }

    private fun buildEmptyState(): View {
        val container = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(18), dp(24), dp(20))
        }
        val icon = ImageView(context).apply {
            setImageResource(R.drawable.ic_clipboard)
            ImageViewCompat.setImageTintList(
                this,
                android.content.res.ColorStateList.valueOf(theme.hint),
            )
        }
        container.addView(icon, LayoutParams(dp(34), dp(34)))
        container.addView(
            TextView(context).apply {
                setText(R.string.clipboard_empty_title)
                textSize = 15f
                setTextColor(theme.text)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, 0)
            },
        )
        container.addView(
            TextView(context).apply {
                setText(R.string.clipboard_empty_desc)
                textSize = 12f
                setTextColor(theme.hint)
                gravity = Gravity.CENTER
                setPadding(0, dp(5), 0, dp(14))
            },
        )
        val pasteButton = TextView(context).apply {
            setText(R.string.clipboard_paste_current)
            textSize = 12.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setTextColor(theme.accentText)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = rippleRounded(12f, theme.accent, ColorUtils.setAlphaComponent(theme.accentText, 45))
            setOnClickListener { listener?.onPasteCurrent() }
        }
        container.addView(pasteButton)
        return container
    }

    private fun buildClipItem(clip: String): View {
        return TextView(context).apply {
            text = clip
            textSize = 13f
            setTextColor(theme.text)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(13), dp(12), dp(13), dp(12))
            background = rippleRounded(10f, theme.key, ColorUtils.setAlphaComponent(theme.accent, 40))
            setOnClickListener {
                listener?.onKeyFeedback()
                listener?.onInsert(clip)
            }
            setOnLongClickListener {
                listener?.onKeyFeedback()
                prefs.removeClipboard(clip)
                Toast.makeText(context, R.string.clipboard_removed, Toast.LENGTH_SHORT).show()
                refresh()
                true
            }
        }
    }

    private fun applyTheme() {
        setBackgroundColor(theme.background)
        if (::headerTitle.isInitialized) headerTitle.setTextColor(theme.text)
        if (::clearButton.isInitialized) {
            clearButton.background = rippleRounded(
                100f,
                theme.chip,
                ColorUtils.setAlphaComponent(theme.accent, 45),
            )
        }
        if (::bottomBar.isInitialized) bottomBar.setTheme(theme)
        refresh()
    }
}
