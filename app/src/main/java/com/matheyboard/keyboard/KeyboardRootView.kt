package com.matheyboard.keyboard

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import kotlin.math.min

class KeyboardRootView(
    private val service: MathKeyboardService,
    private val prefs: Prefs,
) : FrameLayout(service),
    KeyboardView.Listener,
    MathPanelView.Listener,
    EmojiPanelView.Listener,
    ClipboardPanelView.Listener {

    enum class Panel { NONE, MATH, EMOJI, CLIPBOARD }

    private var theme: KeyboardTheme = KeyboardTheme.from(service, prefs)
    private var activePanel = Panel.NONE
    private var clipboardEnabled = true
    private var enterIcon = SpecialIcon.ENTER

    private lateinit var vertical: LinearLayout
    private lateinit var toolbar: LinearLayout
    private lateinit var host: FrameLayout
    private lateinit var keyboardView: KeyboardView
    private lateinit var overlay: KeyboardOverlayView
    private lateinit var mathButton: TextView
    private lateinit var languageChip: TextView
    private lateinit var emojiButton: ImageButton
    private lateinit var clipboardButton: ImageButton
    private lateinit var themeButton: ImageButton
    private lateinit var settingsButton: ImageButton
    private lateinit var hideButton: ImageButton

    private var mathPanel: MathPanelView? = null
    private var emojiPanel: EmojiPanelView? = null
    private var clipboardPanel: ClipboardPanelView? = null

    init {
        clipChildren = false
        clipToPadding = false
        setBackgroundColor(theme.background)

        vertical = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        toolbar = buildToolbar()
        host = FrameLayout(service).apply {
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                calculateKeyboardHeight(),
            )
            setBackgroundColor(theme.background)
        }

        keyboardView = KeyboardView(service, theme).apply {
            listener = this@KeyboardRootView
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        host.addView(keyboardView)

        overlay = KeyboardOverlayView(service, theme)
        overlay.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)

        vertical.addView(toolbar, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(46)))
        vertical.addView(host)
        addView(vertical)
        addView(overlay)

        keyboardView.overlay = overlay
        applyPreferences()
    }

    fun applyPreferences() {
        theme = KeyboardTheme.from(service, prefs)
        setBackgroundColor(theme.background)
        vertical.setBackgroundColor(theme.background)
        toolbar.setBackgroundColor(theme.background)
        host.setBackgroundColor(theme.background)

        mathButton.text = "Σ"
        mathButton.setTextColor(theme.accentText)
        mathButton.background = rippleRounded(
            11f,
            theme.accent,
            ColorUtils.setAlphaComponent(theme.accentText, 40),
        )

        languageChip.setTextColor(theme.text)
        languageChip.background = rippleRounded(
            100f,
            theme.chip,
            ColorUtils.setAlphaComponent(theme.accent, 45),
        )

        emojiButton.background = toolbarIconBackground()
        clipboardButton.background = toolbarIconBackground()
        themeButton.background = toolbarIconBackground()
        settingsButton.background = toolbarIconBackground()
        hideButton.background = toolbarIconBackground()

        keyboardView.setTheme(theme)
        keyboardView.setNumberRow(prefs.numberRow)
        keyboardView.setPreviewEnabled(prefs.keyPreviewEnabled)
        overlay.setTheme(theme)

        mathPanel?.setTheme(theme)
        emojiPanel?.setTheme(theme)
        clipboardPanel?.setTheme(theme)

        updateLanguageUi()
        updateKeyboardHeight()
        updateToolbarState()
    }

    fun prepareForEditor(numeric: Boolean, icon: SpecialIcon) {
        closePanel()
        setEnterIcon(icon)
        keyboardView.prepareForEditor(numeric)
    }

    fun setEnterIcon(icon: SpecialIcon) {
        enterIcon = icon
        keyboardView.setEnterIcon(icon)
        mathPanel?.setEnterIcon(icon)
        emojiPanel?.setEnterIcon(icon)
        clipboardPanel?.setEnterIcon(icon)
    }

    fun setClipboardEnabled(enabled: Boolean) {
        clipboardEnabled = enabled
        clipboardButton.isEnabled = enabled
        clipboardButton.alpha = if (enabled) 1f else 0.35f
        if (!enabled && activePanel == Panel.CLIPBOARD) {
            closePanel()
        }
        updateToolbarState()
    }

    fun updateAutoShift(caps: Boolean) {
        keyboardView.updateAutoShift(caps)
    }

    fun hideTransientUi() {
        keyboardView.hideTransientUi()
    }

    fun onClipboardChanged() {
        if (activePanel == Panel.CLIPBOARD) {
            clipboardPanel?.refresh()
        }
    }

    private fun buildToolbar(): LinearLayout {
        val bar = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(5), dp(4), dp(4))
            setBackgroundColor(theme.background)
        }

        mathButton = TextView(service).apply {
            text = "Σ"
            gravity = Gravity.CENTER
            textSize = 19f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            contentDescription = service.getString(R.string.math_button)
            setOnClickListener {
                service.feedback()
                togglePanel(Panel.MATH)
            }
        }
        bar.addView(
            mathButton,
            LinearLayout.LayoutParams(dp(42), dp(34)),
        )

        languageChip = TextView(service).apply {
            gravity = Gravity.CENTER
            textSize = 11.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            minWidth = dp(36)
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener {
                service.feedback()
                toggleLanguage()
            }
        }
        bar.addView(
            languageChip,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(32),
            ).apply { marginStart = dp(6) },
        )

        bar.addView(
            View(service),
            LinearLayout.LayoutParams(0, 1, 1f),
        )

        emojiButton = toolbarIcon(
            R.drawable.ic_emoji,
            R.string.emoji_button,
        ) {
            service.feedback()
            togglePanel(Panel.EMOJI)
        }
        clipboardButton = toolbarIcon(
            R.drawable.ic_clipboard,
            R.string.clipboard_button,
        ) {
            service.feedback()
            if (clipboardEnabled) togglePanel(Panel.CLIPBOARD)
        }
        themeButton = toolbarIcon(
            R.drawable.ic_theme,
            R.string.theme_button,
        ) {
            service.feedback()
            toggleTheme()
        }
        settingsButton = toolbarIcon(
            R.drawable.ic_settings,
            R.string.settings_button,
        ) {
            service.feedback()
            service.openSettings()
        }
        hideButton = toolbarIcon(
            R.drawable.ic_hide_keyboard,
            R.string.hide_keyboard,
        ) {
            service.feedback()
            service.hideKeyboard()
        }

        listOf(emojiButton, clipboardButton, themeButton, settingsButton, hideButton).forEach {
            bar.addView(
                it,
                LinearLayout.LayoutParams(dp(38), dp(38)),
            )
        }
        return bar
    }

    private fun toolbarIcon(resId: Int, descriptionRes: Int, onClick: () -> Unit): ImageButton =
        ImageButton(service).apply {
            setImageResource(resId)
            scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(8), dp(8), dp(8), dp(8))
            contentDescription = service.getString(descriptionRes)
            background = toolbarIconBackground()
            tintIcon(theme.hint)
            setOnClickListener { onClick() }
        }

    private fun toolbarIconBackground() = rippleCircle(
        android.graphics.Color.TRANSPARENT,
        ColorUtils.setAlphaComponent(theme.accent, 50),
    )

    private fun updateToolbarState() {
        emojiButton.tintIcon(if (activePanel == Panel.EMOJI) theme.accent else theme.hint)
        clipboardButton.tintIcon(
            when {
                !clipboardEnabled -> theme.hint
                activePanel == Panel.CLIPBOARD -> theme.accent
                else -> theme.hint
            },
        )
        themeButton.tintIcon(theme.hint)
        settingsButton.tintIcon(theme.hint)
        hideButton.tintIcon(theme.hint)
        clipboardButton.alpha = if (clipboardEnabled) 1f else 0.35f
        languageChip.setTextColor(theme.text)
    }

    private fun updateLanguageUi() {
        val label = spaceLabel()
        keyboardView.setLanguage(prefs.language, label)
        languageChip.text = if (prefs.language == "fa") "فا" else "EN"
        languageChip.contentDescription = service.getString(
            if (prefs.language == "fa") R.string.switch_to_english else R.string.switch_to_persian,
        )
        mathPanel?.setLanguageLabel(label)
        emojiPanel?.setLanguageLabel(label)
        clipboardPanel?.setLanguageLabel(label)
    }

    private fun spaceLabel(): String = service.getString(
        if (prefs.language == "fa") R.string.language_persian else R.string.language_english,
    )

    private fun toggleLanguage() {
        prefs.toggleLanguage()
        updateLanguageUi()
        service.refreshShiftState()
    }

    private fun toggleTheme() {
        val goDark = !theme.isDark
        prefs.themeMode = if (goDark) "dark" else "light"
        applyPreferences()
        val message = service.getString(
            if (goDark) R.string.dark_theme_on else R.string.light_theme_on,
        )
        android.widget.Toast.makeText(service, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun updateKeyboardHeight() {
        val desired = calculateKeyboardHeight()
        val current = (host.layoutParams as? LinearLayout.LayoutParams)?.height ?: -1
        if (current != desired) {
            host.layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, desired)
            requestLayout()
        }
    }

    private fun calculateKeyboardHeight(): Int {
        val baseDp = when (prefs.keyboardHeight) {
            "compact" -> 236
            "tall" -> 302
            else -> 270
        }
        val landscape = service.resources.configuration.orientation ==
            Configuration.ORIENTATION_LANDSCAPE
        val scaledBase = if (landscape) (baseDp * 0.70f).toInt() else baseDp
        val screenDp = service.resources.displayMetrics.heightPixels /
            service.resources.displayMetrics.density
        val maxHostDp = (screenDp * 0.62f - 46f).toInt().coerceAtLeast(170)
        return dp(min(scaledBase, maxHostDp))
    }

    private fun togglePanel(panel: Panel) {
        if (activePanel == panel) {
            closePanel()
        } else {
            openPanel(panel)
        }
    }

    private fun openPanel(panel: Panel) {
        if (panel == Panel.CLIPBOARD && !clipboardEnabled) return
        if (activePanel != Panel.NONE) {
            currentPanelView()?.let { if (it.parent === host) host.removeView(it) }
        }

        activePanel = panel
        keyboardView.visibility = View.GONE
        keyboardView.hideTransientUi()

        val view = when (panel) {
            Panel.MATH -> mathPanel ?: MathPanelView(service, theme, prefs).also {
                it.listener = this
                it.setLanguageLabel(spaceLabel())
                it.setEnterIcon(enterIcon)
                mathPanel = it
            }
            Panel.EMOJI -> emojiPanel ?: EmojiPanelView(service, theme, prefs).also {
                it.listener = this
                it.setLanguageLabel(spaceLabel())
                it.setEnterIcon(enterIcon)
                emojiPanel = it
            }
            Panel.CLIPBOARD -> clipboardPanel ?: ClipboardPanelView(service, theme, prefs).also {
                it.listener = this
                it.setLanguageLabel(spaceLabel())
                it.setEnterIcon(enterIcon)
                clipboardPanel = it
            }
            Panel.NONE -> return
        }

        if (view.parent === host) host.removeView(view)
        host.addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        when (panel) {
            Panel.MATH -> mathPanel?.refreshRecents()
            Panel.EMOJI -> emojiPanel?.refreshRecents()
            Panel.CLIPBOARD -> {
                service.captureClipboardNow()
                clipboardPanel?.refresh()
            }
            Panel.NONE -> Unit
        }
        updateToolbarState()
    }

    private fun closePanel() {
        if (activePanel == Panel.NONE) return
        currentPanelView()?.let { if (it.parent === host) host.removeView(it) }
        activePanel = Panel.NONE
        keyboardView.visibility = View.VISIBLE
        updateToolbarState()
    }

    private fun currentPanelView(): View? = when (activePanel) {
        Panel.MATH -> mathPanel
        Panel.EMOJI -> emojiPanel
        Panel.CLIPBOARD -> clipboardPanel
        Panel.NONE -> null
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = getDefaultSize(service.resources.displayMetrics.widthPixels, widthMeasureSpec)
        val maxHeight = when (MeasureSpec.getMode(heightMeasureSpec)) {
            MeasureSpec.UNSPECIFIED -> service.resources.displayMetrics.heightPixels
            else -> MeasureSpec.getSize(heightMeasureSpec)
        }
        vertical.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST),
        )
        val height = min(vertical.measuredHeight, maxHeight)
        overlay.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val width = right - left
        val height = bottom - top
        vertical.layout(0, 0, width, height)
        overlay.layout(0, 0, width, height)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK &&
            event.action == KeyEvent.ACTION_UP &&
            activePanel != Panel.NONE
        ) {
            closePanel()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    // KeyboardView.Listener
    override fun onText(text: String) {
        service.commitText(text)
    }

    override fun onSpace() {
        service.commitSpace()
    }

    override fun onBackspace() {
        service.backspace()
    }

    override fun onDeleteWord() {
        service.deleteWord()
    }

    override fun onEnter() {
        service.performEnterAction()
    }

    override fun onSwitchIme() {
        service.switchToNextIme()
    }

    override fun onShowImePicker() {
        service.showImePicker()
    }

    override fun onToggleLanguage() {
        toggleLanguage()
    }

    override fun onMoveCursor(direction: Int) {
        service.moveCursor(direction)
    }

    override fun onOpenMath() {
        openPanel(Panel.MATH)
    }

    override fun onOpenEmoji() {
        openPanel(Panel.EMOJI)
    }

    override fun onOpenClipboard() {
        if (clipboardEnabled) openPanel(Panel.CLIPBOARD)
    }

    override fun onOpenSettings() {
        service.openSettings()
    }

    override fun onHideKeyboard() {
        service.hideKeyboard()
    }

    override fun onKeyFeedback() {
        service.feedback()
    }

    // MathPanelView.Listener
    override fun onSymbol(symbol: String) {
        keyboardView.resetShiftState()
        service.commitText(symbol)
    }

    // EmojiPanelView.Listener
    override fun onEmoji(emoji: String) {
        keyboardView.resetShiftState()
        service.commitText(emoji)
    }

    // ClipboardPanelView.Listener
    override fun onInsert(text: String) {
        keyboardView.resetShiftState()
        service.commitText(text)
        closePanel()
    }

    override fun onPasteCurrent() {
        if (service.pasteCurrentClipboard()) {
            closePanel()
        }
    }

    // Shared panel bottom bar
    override fun onLetters() {
        closePanel()
    }
}
