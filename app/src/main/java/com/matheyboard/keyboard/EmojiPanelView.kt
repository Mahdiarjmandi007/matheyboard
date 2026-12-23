package com.matheyboard.keyboard

import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.ColorUtils

class EmojiPanelView(
    context: Context,
    theme: KeyboardTheme,
    private val prefs: Prefs,
) : LinearLayout(context) {

    interface Listener {
        fun onEmoji(emoji: String)
        fun onLetters()
        fun onSpace()
        fun onBackspace()
        fun onEnter()
        fun onKeyFeedback()
    }

    var listener: Listener? = null

    private var theme = theme
    private var selectedIndex = 1 // 0 = recent
    private var spaceLabel = "English (US)"
    private var enterIcon = SpecialIcon.ENTER

    private lateinit var tabsRow: LinearLayout
    private lateinit var tabsScroll: HorizontalScrollView
    private lateinit var contentScroll: ScrollView
    private lateinit var contentBox: LinearLayout
    private lateinit var grid: GridLayout
    private lateinit var emptyHint: TextView
    private lateinit var bottomBar: PanelBottomBar
    private val tabViews = mutableListOf<TextView>()

    init {
        orientation = VERTICAL
        buildTabs()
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

    fun refreshRecents() {
        if (selectedIndex == 0) rebuildContent()
    }

    private fun buildTabs() {
        tabsScroll = HorizontalScrollView(context).apply {
            isHorizontalFadingEdgeEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        tabsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(5), dp(6), dp(5))
        }
        tabsScroll.addView(
            tabsRow,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        addView(
            tabsScroll,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
    }

    private fun buildContent() {
        contentScroll = ScrollView(context).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        contentBox = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(4))
        }
        emptyHint = TextView(context).apply {
            setText(R.string.emoji_empty_hint)
            gravity = Gravity.CENTER
            textSize = 13f
            setPadding(dp(24), dp(24), dp(24), dp(24))
            visibility = View.GONE
        }
        grid = GridLayout(context).apply {
            columnCount = 8
            useDefaultMargins = false
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }
        contentBox.addView(emptyHint)
        contentBox.addView(
            grid,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        contentScroll.addView(
            contentBox,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        addView(contentScroll)
    }

    private fun buildBottomBar() {
        bottomBar = PanelBottomBar(context, theme).apply {
            listener = object : PanelBottomBar.Listener {
                override fun onLetters() {
                    this@EmojiPanelView.listener?.onLetters()
                }

                override fun onSpace() {
                    this@EmojiPanelView.listener?.onSpace()
                }

                override fun onBackspace() {
                    this@EmojiPanelView.listener?.onBackspace()
                }

                override fun onEnter() {
                    this@EmojiPanelView.listener?.onEnter()
                }

                override fun onKeyFeedback() {
                    this@EmojiPanelView.listener?.onKeyFeedback()
                }
            }
            layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
            setSpaceLabel(spaceLabel)
            setEnterIcon(enterIcon)
        }
        addView(bottomBar)
    }

    private fun applyTheme() {
        setBackgroundColor(theme.background)
        tabsScroll.setBackgroundColor(theme.background)
        emptyHint.setTextColor(theme.hint)
        if (::bottomBar.isInitialized) bottomBar.setTheme(theme)
        rebuildTabs()
        rebuildContent()
    }

    private fun rebuildTabs() {
        tabsRow.removeAllViews()
        tabViews.clear()
        val icons = mutableListOf("⏱")
        icons.addAll(EmojiCatalog.categories.map { it.icon })

        icons.forEachIndexed { index, icon ->
            val tab = TextView(context).apply {
                text = icon
                gravity = Gravity.CENTER
                textSize = 17f
                minWidth = dp(40)
                setPadding(dp(10), 0, dp(10), 0)
                contentDescription = if (index == 0) {
                    context.getString(R.string.emoji_recent)
                } else {
                    context.getString(EmojiCatalog.categories[index - 1].nameRes)
                }
                setOnClickListener { selectTab(index) }
            }
            tabsRow.addView(
                tab,
                LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                },
            )
            tabViews.add(tab)
        }
        updateTabStyles()
    }

    private fun updateTabStyles() {
        tabViews.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            tab.background = rippleRounded(
                100f,
                if (selected) theme.accent else theme.chip,
                ColorUtils.setAlphaComponent(theme.accent, 40),
            )
        }
    }

    private fun selectTab(index: Int) {
        if (index == selectedIndex) return
        selectedIndex = index
        updateTabStyles()
        rebuildContent()
        contentScroll.scrollTo(0, 0)
    }

    private fun rebuildContent() {
        if (!::grid.isInitialized) return
        grid.removeAllViews()
        val category = EmojiCatalog.categories.getOrNull(selectedIndex - 1)
        val emojis = if (selectedIndex == 0) prefs.emojiRecent() else category?.emojis.orEmpty()

        if (emojis.isEmpty()) {
            emptyHint.visibility = View.VISIBLE
            grid.visibility = View.GONE
            return
        }
        emptyHint.visibility = View.GONE
        grid.visibility = View.VISIBLE

        emojis.forEach { emoji ->
            val key = TextView(context).apply {
                text = emoji
                gravity = Gravity.CENTER
                textSize = 24f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                isClickable = true
                background = rippleRounded(
                    8.5f,
                    theme.key,
                    ColorUtils.setAlphaComponent(theme.accent, 40),
                )
                contentDescription = emoji
                setOnClickListener { insertEmoji(emoji) }
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(46)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
                rowSpec = GridLayout.spec(GridLayout.UNDEFINED)
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
            grid.addView(key, params)
        }
    }

    private fun insertEmoji(emoji: String) {
        listener?.onKeyFeedback()
        prefs.addEmojiRecent(emoji)
        listener?.onEmoji(emoji)
    }
}
