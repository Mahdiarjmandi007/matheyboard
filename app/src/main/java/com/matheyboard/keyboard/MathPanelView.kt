package com.matheyboard.keyboard

import android.content.ClipData
import android.content.ClipboardManager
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
import android.widget.Toast
import androidx.core.graphics.ColorUtils

class MathPanelView(
    context: Context,
    theme: KeyboardTheme,
    private val prefs: Prefs,
) : LinearLayout(context) {

    interface Listener {
        fun onSymbol(symbol: String, cursorBackSteps: Int = 0)
        fun onLetters()
        fun onSpace()
        fun onBackspace()
        fun onEnter()
        fun onKeyFeedback()
    }

    var listener: Listener? = null

    private var theme = theme
    private var selectedIndex = 1 // 0 = recent, 1.. = MathCatalog.categories
    private var spaceLabel = "English (US)"
    private var enterIcon = SpecialIcon.ENTER

    private lateinit var tabsRow: LinearLayout
    private lateinit var tabsScroll: HorizontalScrollView
    private lateinit var contentScroll: ScrollView
    private lateinit var contentBox: LinearLayout
    private lateinit var grid: GridLayout
    private lateinit var emptyHint: TextView
    private lateinit var latexNote: TextView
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
            setText(R.string.math_empty_hint)
            gravity = Gravity.CENTER
            textSize = 13f
            setPadding(dp(24), dp(24), dp(24), dp(24))
            visibility = View.GONE
        }
        latexNote = TextView(context).apply {
            setText(R.string.math_latex_note)
            textSize = 11f
            setPadding(dp(10), dp(8), dp(10), dp(4))
            visibility = View.GONE
        }
        grid = GridLayout(context).apply {
            columnCount = 6
            useDefaultMargins = false
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }

        contentBox.addView(emptyHint)
        contentBox.addView(latexNote)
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
                    this@MathPanelView.listener?.onLetters()
                }

                override fun onSpace() {
                    this@MathPanelView.listener?.onSpace()
                }

                override fun onBackspace() {
                    this@MathPanelView.listener?.onBackspace()
                }

                override fun onEnter() {
                    this@MathPanelView.listener?.onEnter()
                }

                override fun onKeyFeedback() {
                    this@MathPanelView.listener?.onKeyFeedback()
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
        if (::bottomBar.isInitialized) bottomBar.setTheme(theme)

        emptyHint.setTextColor(theme.hint)
        latexNote.setTextColor(theme.hint)
        rebuildTabs()
        rebuildContent()
    }

    private fun rebuildTabs() {
        tabsRow.removeAllViews()
        tabViews.clear()
        val labels = mutableListOf("⏱")
        labels.addAll(MathCatalog.categories.map { it.tab })

        labels.forEachIndexed { index, label ->
            val tab = TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = if (label == "TeX") 12.5f else 15f
                typeface = if (label == "TeX") Typeface.MONOSPACE else Typeface.DEFAULT_BOLD
                minWidth = dp(40)
                setPadding(dp(11), 0, dp(11), 0)
                setOnClickListener { selectTab(index) }
                contentDescription = if (index == 0) context.getString(R.string.math_tab_recent) else label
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
            tab.setTextColor(if (selected) theme.accentText else theme.hint)
            tab.background = rippleRounded(
                100f,
                if (selected) theme.accent else theme.chip,
                if (selected) {
                    ColorUtils.setAlphaComponent(theme.accentText, 40)
                } else {
                    ColorUtils.setAlphaComponent(theme.accent, 40)
                },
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
        val category = MathCatalog.categories.getOrNull(selectedIndex - 1)
        val isRecent = selectedIndex == 0
        val symbols = if (isRecent) prefs.mathRecent() else category?.symbols.orEmpty()
        val columns = if (isRecent) 6 else (category?.columns ?: 6).coerceAtLeast(1)
        val latex = category?.isLatex == true
        grid.columnCount = columns

        latexNote.visibility = if (latex) View.VISIBLE else View.GONE

        if (symbols.isEmpty()) {
            emptyHint.visibility = View.VISIBLE
            grid.visibility = View.GONE
            return
        }
        emptyHint.visibility = View.GONE
        grid.visibility = View.VISIBLE

        symbols.forEach { symbol ->
            val displayText = formatMathTileLabel(symbol)
            val visualLength = displayText.count {
                Character.getType(it) != Character.NON_SPACING_MARK.toInt()
            }.coerceAtLeast(1)
            val key = TextView(context).apply {
                text = displayText
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(theme.text)
                isClickable = true
                setPadding(dp(3), 0, dp(3), 0)
                background = rippleRounded(
                    8.5f,
                    theme.key,
                    ColorUtils.setAlphaComponent(theme.accent, 40),
                )
                textSize = when {
                    latex -> 11f
                    visualLength > 4 -> 12.5f
                    visualLength > 2 -> 15f
                    visualLength == 2 -> 18f
                    else -> 21f
                }
                typeface = if (latex) Typeface.MONOSPACE else Typeface.DEFAULT
                contentDescription = displayText
                setOnClickListener { insertSymbol(symbol) }
                setOnLongClickListener {
                    copySymbol(symbol)
                    true
                }
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(if (latex) 42 else 46)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
                rowSpec = GridLayout.spec(GridLayout.UNDEFINED)
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
            grid.addView(key, params)
        }
    }

    private fun formatMathTileLabel(symbol: String): String =
        if (symbol.length == 1 && isCombiningMark(symbol[0])) "\u25CC$symbol" else symbol

    private fun isCombiningMark(ch: Char): Boolean = when (Character.getType(ch)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> false
    }

    private fun insertSymbol(symbol: String) {
        listener?.onKeyFeedback()
        prefs.addMathRecent(symbol)
        listener?.onSymbol(symbol, MathCatalog.latexCursorLeftOffset(symbol))
    }

    private fun copySymbol(symbol: String) {
        listener?.onKeyFeedback()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("Math symbol", symbol))
        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
    }
}
