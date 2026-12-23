package com.matheyboard.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.Button
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class KeyboardView(
    context: Context,
    initialTheme: KeyboardTheme,
) : View(context) {

    interface Listener {
        fun onText(text: String)
        fun onSpace()
        fun onBackspace()
        fun onDeleteWord()
        fun onEnter()
        fun onSwitchIme()
        fun onShowImePicker()
        fun onToggleLanguage()
        fun onMoveCursor(direction: Int)
        fun onOpenMath()
        fun onOpenEmoji()
        fun onOpenClipboard()
        fun onOpenSettings()
        fun onHideKeyboard()
        fun onKeyFeedback()
    }

    var listener: Listener? = null
    var overlay: KeyboardOverlayView? = null

    private var theme = initialTheme
    private var language = "en"
    private var spaceLabel = "English (US)"
    private var layer = KeyboardLayer.LETTERS
    private var numberRowEnabled = false
    private var previewEnabled = true
    private var enterIcon = SpecialIcon.ENTER

    private var capsLock = false
    private var oneShotShift = false
    private var autoShift = false
    private var shiftHeld = false
    private var shiftUsedAsChord = false

    private data class SecondaryKeyPress(
        val key: PositionedKey,
        val shifted: Boolean,
    )

    private var layoutModel: KeyboardLayout = KeyboardLayouts.build(language, layer, numberRowEnabled)
    private val positionedKeys = ArrayList<PositionedKey>()

    private var downKey: PositionedKey? = null
    private var pressedKey: PositionedKey? = null
    private var pointerId = MotionEvent.INVALID_POINTER_ID
    private var longPressFired = false
    private var alternateMode = false
    private var alternateOptions: List<OverlayItem> = emptyList()
    private var spaceMoved = false
    private var spaceAccumulator = 0f
    private var lastMoveX = 0f
    private var pendingImePicker = false
    private val secondaryKeys = LinkedHashMap<Int, SecondaryKeyPress>()

    private var backspaceRepeating = false

    private val handler = Handler(Looper.getMainLooper())
    private val longPressTimeout = min(ViewConfiguration.getLongPressTimeout(), 400).toLong()
    private val longPressRunnable = Runnable { handleLongPress() }
    private val repeatRunnable = object : Runnable {
        override fun run() {
            if (!backspaceRepeating) return
            if (downKey?.spec?.action != KeyAction.BACKSPACE) {
                backspaceRepeating = false
                return
            }
            listener?.onBackspace()
            handler.postDelayed(this, 55)
        }
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val iconCache = mutableMapOf<Int, android.graphics.drawable.Drawable?>()

    private val keyCorner = dpF(8.5f)
    private val outerPadding = dpF(4f)
    private val keyGap = dpF(3.6f)
    private val rowGap = dpF(4.5f)
    private val iconSize = dpF(22f)

    private val keyAccessibility = object : ExploreByTouchHelper(this) {
        override fun getVirtualViewAt(x: Float, y: Float): Int =
            positionedKeys.indexOfFirst { it.rect.contains(x, y) }
                .takeIf { it >= 0 } ?: INVALID_ID

        override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
            virtualViewIds.addAll(positionedKeys.indices)
        }

        override fun onPopulateNodeForVirtualView(id: Int, node: AccessibilityNodeInfoCompat) {
            val key = positionedKeys.getOrNull(id)
            if (key == null) {
                node.contentDescription = ""
                node.setBoundsInParent(Rect())
                return
            }
            node.className = Button::class.java.name
            node.contentDescription = accessibilityLabel(key.spec)
            val bounds = Rect()
            key.rect.roundOut(bounds)
            node.setBoundsInParent(bounds)
            node.isClickable = true
            node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK)
        }

        override fun onPerformActionForVirtualView(id: Int, action: Int, arguments: Bundle?): Boolean {
            if (action != AccessibilityNodeInfoCompat.ACTION_CLICK) return false
            val key = positionedKeys.getOrNull(id) ?: return false
            listener?.onKeyFeedback()
            sendEventForVirtualView(id, android.view.accessibility.AccessibilityEvent.TYPE_VIEW_CLICKED)
            performKey(key.spec)
            return true
        }
    }

    init {
        ViewCompat.setAccessibilityDelegate(this, keyAccessibility)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = context.getString(R.string.keyboard_name)
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean =
        keyAccessibility.dispatchHoverEvent(event) || super.dispatchHoverEvent(event)

    private fun accessibilityLabel(spec: KeySpec): CharSequence = when (spec.action) {
        KeyAction.TEXT -> if (spec.insertText == "\u200C") {
            context.getString(R.string.zwnj)
        } else {
            displayLabel(spec)
        }
        KeyAction.TO_SYMBOLS -> displayLabel(spec)
        KeyAction.SPACE -> context.getString(R.string.space)
        KeyAction.BACKSPACE -> context.getString(R.string.backspace)
        KeyAction.ENTER -> context.getString(R.string.enter)
        KeyAction.SHIFT -> context.getString(if (capsLock) R.string.caps_lock else R.string.shift)
        KeyAction.GLOBE -> context.getString(R.string.switch_keyboard)
        KeyAction.TO_LETTERS -> context.getString(R.string.symbols_letters)
        KeyAction.TO_MORE_SYMBOLS -> context.getString(R.string.symbols_more)
        KeyAction.LANGUAGE -> context.getString(R.string.language_button)
        KeyAction.MATH -> context.getString(R.string.math_button)
        KeyAction.EMOJI -> context.getString(R.string.emoji_button)
        KeyAction.CLIPBOARD -> context.getString(R.string.clipboard_button)
        KeyAction.SETTINGS -> context.getString(R.string.settings_button)
        KeyAction.HIDE -> context.getString(R.string.hide_keyboard)
    }

    fun setTheme(theme: KeyboardTheme) {
        this.theme = theme
        overlay?.setTheme(theme)
        invalidate()
    }

    fun setLanguage(language: String, spaceLabel: String) {
        if (this.language == language && this.spaceLabel == spaceLabel) return
        this.language = language
        this.spaceLabel = spaceLabel
        clearShiftState()
        rebuildLayout()
    }

    fun setNumberRow(enabled: Boolean) {
        if (numberRowEnabled == enabled) return
        numberRowEnabled = enabled
        rebuildLayout()
    }

    fun setPreviewEnabled(enabled: Boolean) {
        if (previewEnabled == enabled) return
        previewEnabled = enabled
        if (!enabled) overlay?.hide()
    }

    fun setEnterIcon(icon: SpecialIcon) {
        if (enterIcon == icon) return
        enterIcon = icon
        invalidate()
    }

    fun prepareForEditor(initialLayer: KeyboardLayer) {
        layer = initialLayer
        clearShiftState()
        cancelTouchState()
        rebuildLayout()
    }

    fun updateAutoShift(caps: Boolean) {
        val effectiveCaps = caps && language == "en"
        if (capsLock || oneShotShift) return
        if (autoShift == effectiveCaps) return
        autoShift = effectiveCaps
        keyAccessibility.invalidateRoot()
        invalidate()
    }

    fun resetShiftState() {
        clearShiftState()
        invalidate()
    }

    fun hideTransientUi() {
        overlay?.hide()
        alternateMode = false
        alternateOptions = emptyList()
        cancelTouchState()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = getDefaultSize(suggestedMinimumWidth, widthMeasureSpec)
        val height = getDefaultSize(dp(250), heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        layoutKeys(w, h)
    }

    private fun rebuildLayout() {
        layoutModel = KeyboardLayouts.build(language, layer, numberRowEnabled)
        requestLayout()
        if (width > 0 && height > 0) layoutKeys(width, height)
        invalidate()
    }

    private fun layoutKeys(w: Int, h: Int) {
        positionedKeys.clear()
        if (w <= 0 || h <= 0) return
        val rows = layoutModel.rows
        if (rows.isEmpty()) return

        val availableHeight = h - outerPadding * 2f - rowGap * (rows.size - 1)
        val rowHeight = (availableHeight / rows.size).coerceAtLeast(1f)
        var y = outerPadding

        for (row in rows) {
            val totalUnits = row.leftInset +
                row.keys.sumOf { it.weight.toDouble() }.toFloat() +
                row.rightInset
            if (totalUnits <= 0f) continue
            val unit = (w - outerPadding * 2f) / totalUnits
            var x = outerPadding + row.leftInset * unit

            for (spec in row.keys) {
                val cellLeft = x
                val cellRight = x + unit * spec.weight
                val keyRect = RectF(
                    cellLeft + keyGap / 2f,
                    y,
                    max(cellLeft + keyGap / 2f + 1f, cellRight - keyGap / 2f),
                    y + rowHeight,
                )
                positionedKeys.add(PositionedKey(spec, keyRect))
                x = cellRight
            }
            y += rowHeight + rowGap
        }
        keyAccessibility.invalidateRoot()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for (key in positionedKeys) {
            drawKey(canvas, key, key === pressedKey)
        }
    }

    private fun drawKey(canvas: Canvas, positioned: PositionedKey, pressed: Boolean) {
        val spec = positioned.spec
        val rect = positioned.rect
        val action = spec.action
        val isEnter = action == KeyAction.ENTER
        val isShift = action == KeyAction.SHIFT && capsLock
        val shiftActive = action == KeyAction.SHIFT && !capsLock &&
            (oneShotShift || shiftHeld || (language == "en" && autoShift))

        var fill = when {
            isEnter -> theme.accent
            isShift -> theme.accent
            shiftActive -> theme.accentSoft
            spec.action == KeyAction.SPACE -> theme.key
            spec.isSpecial -> theme.specialKey
            else -> theme.key
        }
        var content = when {
            isEnter || isShift -> theme.accentText
            shiftActive -> theme.accent
            else -> theme.text
        }

        if (pressed) {
            fill = when {
                isEnter -> ColorUtils.blendARGB(theme.accent, 0xFF000000.toInt(), 0.16f)
                isShift -> ColorUtils.blendARGB(theme.accent, 0xFF000000.toInt(), 0.12f)
                shiftActive -> ColorUtils.blendARGB(theme.accentSoft, theme.accent, 0.14f)
                spec.action == KeyAction.SPACE -> theme.pressedKey
                spec.isSpecial -> theme.pressedSpecialKey
                else -> theme.pressedKey
            }
        }

        if (!pressed) {
            shadowPaint.color = theme.shadow
            val shadowRect = RectF(
                rect.left,
                rect.top + dpF(1.2f),
                rect.right,
                rect.bottom + dpF(1.6f),
            )
            canvas.drawRoundRect(shadowRect, keyCorner, keyCorner, shadowPaint)
        }

        keyPaint.color = fill
        canvas.drawRoundRect(rect, keyCorner, keyCorner, keyPaint)

        val iconRes = iconFor(spec)
        if (iconRes != 0) {
            drawIcon(canvas, iconRes, content, rect.centerX(), rect.centerY())
        } else {
            val label = displayLabel(spec)
            if (label.isNotEmpty()) {
                val isSpace = action == KeyAction.SPACE
                val visualLength = label.count {
                    Character.getType(it) != Character.NON_SPACING_MARK.toInt()
                }.coerceAtLeast(1)
                val baseSp = when {
                    isSpace -> 11.5f
                    visualLength == 1 -> if (spec.isSpecial) 15f else 23f
                    visualLength <= 2 -> 17f
                    visualLength <= 3 -> 13.5f
                    else -> 12f
                }
                val labelColor = when {
                    isSpace -> theme.hint
                    else -> content
                }
                drawLabel(canvas, label, rect, baseSp, labelColor, isSpace)
            }
        }

        val cornerHint = spec.cornerHint
        if (!cornerHint.isNullOrEmpty() && !(isShifted() && !spec.shiftedText.isNullOrEmpty())) {
            drawCornerHint(canvas, cornerHint, rect)
        }
    }

    private fun drawCornerHint(canvas: Canvas, hint: String, rect: RectF) {
        hintPaint.color = ColorUtils.setAlphaComponent(theme.hint, 185)
        val targetSize = min(9.5f * resources.displayMetrics.scaledDensity, rect.height() * 0.22f)
        hintPaint.textSize = targetSize.coerceAtLeast(1f)
        val metrics = hintPaint.fontMetrics
        val x = rect.right - dpF(4f)
        val y = rect.top + dpF(3f) - metrics.ascent
        canvas.drawText(hint, x, y, hintPaint)
    }

    private fun drawLabel(
        canvas: Canvas,
        label: String,
        rect: RectF,
        baseSp: Float,
        color: Int,
        isSpace: Boolean,
    ) {
        paint.color = color
        paint.typeface = if (isSpace) {
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        } else if (label.length > 2) {
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        } else {
            Typeface.create("sans-serif", Typeface.NORMAL)
        }

        var textSize = baseSp * resources.displayMetrics.scaledDensity
        paint.textSize = textSize
        val availableWidth = rect.width() - dpF(6f)
        val measured = paint.measureText(label)
        if (measured > availableWidth && measured > 0f) {
            textSize *= availableWidth / measured
            paint.textSize = textSize
        }
        val maxHeight = rect.height() * 0.56f
        if (paint.textSize > maxHeight) {
            paint.textSize = maxHeight
        }

        val metrics = paint.fontMetrics
        val baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(label, rect.centerX(), baseline, paint)
    }

    private fun drawIcon(
        canvas: Canvas,
        resId: Int,
        color: Int,
        centerX: Float,
        centerY: Float,
    ) {
        val drawable = iconCache.getOrPut(resId) {
            ContextCompat.getDrawable(context, resId)?.mutate()
        } ?: return
        drawable.setTint(color)
        val half = iconSize / 2f
        drawable.setBounds(
            (centerX - half).toInt(),
            (centerY - half).toInt(),
            (centerX + half).toInt(),
            (centerY + half).toInt(),
        )
        drawable.draw(canvas)
    }

    private fun iconFor(spec: KeySpec): Int = when (spec.action) {
        KeyAction.SHIFT -> if (capsLock) R.drawable.ic_capslock else R.drawable.ic_shift
        KeyAction.BACKSPACE -> R.drawable.ic_backspace
        KeyAction.ENTER -> when (enterIcon) {
            SpecialIcon.SEARCH -> R.drawable.ic_search
            SpecialIcon.SEND -> R.drawable.ic_send
            SpecialIcon.NEXT -> R.drawable.ic_next
            SpecialIcon.DONE -> R.drawable.ic_check
            else -> R.drawable.ic_enter
        }
        KeyAction.GLOBE -> R.drawable.ic_globe
        KeyAction.EMOJI -> R.drawable.ic_emoji
        else -> when (spec.icon) {
            SpecialIcon.SHIFT -> R.drawable.ic_shift
            SpecialIcon.CAPS -> R.drawable.ic_capslock
            SpecialIcon.BACKSPACE -> R.drawable.ic_backspace
            SpecialIcon.ENTER -> R.drawable.ic_enter
            SpecialIcon.SEARCH -> R.drawable.ic_search
            SpecialIcon.SEND -> R.drawable.ic_send
            SpecialIcon.NEXT -> R.drawable.ic_next
            SpecialIcon.DONE -> R.drawable.ic_check
            SpecialIcon.GLOBE -> R.drawable.ic_globe
            SpecialIcon.EMOJI -> R.drawable.ic_emoji
            SpecialIcon.ZWNJ -> R.drawable.ic_zwnj
            SpecialIcon.NONE -> 0
        }
    }

    private fun isShifted(): Boolean =
        capsLock || oneShotShift || shiftHeld || (language == "en" && autoShift)

    private fun formatKeyLabel(text: String): String =
        if (text.length == 1 && isCombiningMark(text[0])) "\u25CC$text" else text

    private fun isCombiningMark(ch: Char): Boolean = when (Character.getType(ch)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> false
    }

    private fun displayLabel(spec: KeySpec, forceShift: Boolean = false): String {
        if (spec.action == KeyAction.SPACE) return spaceLabel
        if (spec.action != KeyAction.TEXT) return spec.label
        if (forceShift || isShifted()) {
            val shifted = spec.shiftedText
            if (!shifted.isNullOrEmpty()) return formatKeyLabel(shifted)
            val label = spec.label
            if (language == "en" && label.length == 1 && label[0].isLetter()) {
                return label.uppercase(Locale.ROOT)
            }
        }
        return spec.label
    }

    private fun textToCommit(spec: KeySpec, forceShift: Boolean = false): String {
        if (spec.action == KeyAction.TEXT && (forceShift || isShifted()) && !spec.shiftedText.isNullOrEmpty()) {
            return spec.shiftedText
        }
        return spec.insertText ?: displayLabel(spec, forceShift)
    }

    private fun clearShiftState() {
        capsLock = false
        oneShotShift = false
        autoShift = false
        shiftHeld = false
        shiftUsedAsChord = false
    }

    private fun afterTextCommitted() {
        if (!capsLock) {
            oneShotShift = false
            autoShift = false
        }
        keyAccessibility.invalidateRoot()
        invalidate()
    }

    private fun toggleShift() {
        if (capsLock) {
            capsLock = false
            oneShotShift = false
            autoShift = false
        } else if (oneShotShift) {
            oneShotShift = false
            capsLock = true
            autoShift = false
        } else {
            oneShotShift = true
        }
        keyAccessibility.invalidateRoot()
        invalidate()
    }

    fun findKeyAt(x: Float, y: Float): PositionedKey? {
        for (key in positionedKeys) {
            if (x >= key.rect.left - keyGap / 2f && x <= key.rect.right + keyGap / 2f &&
                y >= key.rect.top - rowGap / 2f && y <= key.rect.bottom + rowGap / 2f
            ) {
                return key
            }
        }
        return null
    }

    // Each virtual key provides its own accessibility click action.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> return onDown(event)
            MotionEvent.ACTION_MOVE -> return onMove(event)
            MotionEvent.ACTION_POINTER_DOWN -> return onSecondaryDown(event)
            MotionEvent.ACTION_POINTER_UP -> return onPointerUp(event)
            MotionEvent.ACTION_UP -> return onUp(event)
            MotionEvent.ACTION_CANCEL -> {
                cancelTouchState()
                return true
            }
        }
        return true
    }

    private fun onDown(event: MotionEvent): Boolean {
        val key = findKeyAt(event.x, event.y) ?: return false
        cancelTouchState()
        pointerId = event.getPointerId(0)
        downKey = key
        pressedKey = key
        shiftHeld = key.spec.action == KeyAction.SHIFT
        shiftUsedAsChord = false
        longPressFired = false
        alternateMode = false
        spaceMoved = false
        spaceAccumulator = 0f
        lastMoveX = event.x
        parent?.requestDisallowInterceptTouchEvent(true)

        listener?.onKeyFeedback()

        if (previewEnabled && key.spec.action == KeyAction.TEXT) {
            val previewLabel = displayLabel(key.spec)
            if (previewLabel.isNotEmpty()) {
                overlay?.showPreview(previewLabel, rectInOverlay(key.rect), theme)
            }
        }

        if (hasLongPressAction(key.spec)) {
            handler.postDelayed(longPressRunnable, longPressTimeout)
        }
        invalidate()
        return true
    }

    private fun onMove(event: MotionEvent): Boolean {
        val index = event.findPointerIndex(pointerId)
        if (index < 0) return true
        val x = event.getX(index)
        val y = event.getY(index)

        if (alternateMode) {
            val overlayView = overlay ?: return true
            updateAlternateSelection(x, y, overlayView)
            return true
        }

        val key = downKey ?: return true
        if (key.spec.action == KeyAction.SPACE && !longPressFired) {
            val dx = x - lastMoveX
            lastMoveX = x
            if (abs(dx) > 0f) {
                spaceAccumulator += dx
                val step = dpF(13f)
                while (abs(spaceAccumulator) >= step) {
                    if (!spaceMoved) {
                        // Moving the finger means cursor control, not a
                        // long-press language switch.
                        handler.removeCallbacks(longPressRunnable)
                    }
                    val direction = if (spaceAccumulator < 0f) -1 else 1
                    listener?.onMoveCursor(direction)
                    spaceAccumulator -= direction * step
                    spaceMoved = true
                    overlay?.hide()
                }
            }
        }
        return true
    }

    private fun updateAlternateSelection(x: Float, y: Float, overlayView: KeyboardOverlayView) {
        val myLocation = IntArray(2)
        getLocationOnScreen(myLocation)
        val overlayLocation = IntArray(2)
        overlayView.getLocationOnScreen(overlayLocation)
        overlayView.updateAlternateSelection(
            x + myLocation[0] - overlayLocation[0],
            y + myLocation[1] - overlayLocation[1],
        )
    }

    private fun onUp(event: MotionEvent): Boolean {
        val finalPointerId = if (event.pointerCount > 0) {
            event.getPointerId(event.actionIndex.coerceIn(0, event.pointerCount - 1))
        } else {
            MotionEvent.INVALID_POINTER_ID
        }

        if (pointerId != MotionEvent.INVALID_POINTER_ID || downKey != null || alternateMode) {
            finishPrimary()
        }

        // If the primary finger already left and the last finger was a
        // secondary (two-thumb typing), commit it now.
        secondaryKeys.remove(finalPointerId)?.let { performKey(it.key.spec, forceShift = it.shifted) }
        secondaryKeys.clear()
        overlay?.hide()
        invalidate()
        return true
    }

    private fun finishPrimary() {
        handler.removeCallbacks(longPressRunnable)
        stopBackspaceRepeat()

        if (alternateMode) {
            val item = overlay?.selectedItem()
            overlay?.hide()
            alternateMode = false
            alternateOptions = emptyList()
            if (item != null) {
                listener?.onText(item.value)
                afterTextCommitted()
            }
        } else {
            val key = downKey
            val suppressShiftTap = key?.spec?.action == KeyAction.SHIFT && shiftUsedAsChord
            shiftHeld = false
            shiftUsedAsChord = false
            if (key != null && !longPressFired && !spaceMoved && !suppressShiftTap) {
                performKey(key.spec)
            } else if (suppressShiftTap) {
                keyAccessibility.invalidateRoot()
            }
            overlay?.hide()
        }

        val openPicker = pendingImePicker
        pendingImePicker = false
        shiftHeld = false
        shiftUsedAsChord = false
        pressedKey = null
        downKey = null
        pointerId = MotionEvent.INVALID_POINTER_ID
        longPressFired = false
        spaceMoved = false
        spaceAccumulator = 0f
        invalidate()
        if (openPicker) listener?.onShowImePicker()
    }

    private fun onSecondaryDown(event: MotionEvent): Boolean {
        val index = event.actionIndex
        if (index !in 0 until event.pointerCount) return true
        val id = event.getPointerId(index)
        if (id == pointerId) return true
        if (secondaryKeys.size >= 3) return true
        val key = findKeyAt(event.getX(index), event.getY(index)) ?: return true
        if (key.spec.action == KeyAction.TEXT) {
            val chordShift = shiftHeld
            if (chordShift) {
                shiftUsedAsChord = true
                handler.removeCallbacks(longPressRunnable)
            }
            secondaryKeys[id] = SecondaryKeyPress(key, chordShift)
            listener?.onKeyFeedback()
        }
        return true
    }

    private fun onPointerUp(event: MotionEvent): Boolean {
        val index = event.actionIndex
        if (index !in 0 until event.pointerCount) return true
        val id = event.getPointerId(index)
        if (id == pointerId) {
            finishPrimary()
        } else {
            secondaryKeys.remove(id)?.let { performKey(it.key.spec, forceShift = it.shifted) }
            invalidate()
        }
        return true
    }

    private fun performKey(spec: KeySpec, forceShift: Boolean = false) {
        when (spec.action) {
            KeyAction.TEXT -> {
                val text = textToCommit(spec, forceShift)
                if (text.isNotEmpty()) {
                    listener?.onText(text)
                    afterTextCommitted()
                }
            }
            KeyAction.SPACE -> {
                listener?.onSpace()
                afterTextCommitted()
            }
            KeyAction.BACKSPACE -> {
                listener?.onBackspace()
                afterTextCommitted()
            }
            KeyAction.ENTER -> listener?.onEnter()
            KeyAction.SHIFT -> toggleShift()
            KeyAction.GLOBE -> listener?.onSwitchIme()
            KeyAction.TO_SYMBOLS -> changeLayer(KeyboardLayer.SYMBOLS)
            KeyAction.TO_MORE_SYMBOLS -> changeLayer(KeyboardLayer.MORE_SYMBOLS)
            KeyAction.TO_LETTERS -> changeLayer(KeyboardLayer.LETTERS)
            KeyAction.LANGUAGE -> listener?.onToggleLanguage()
            KeyAction.MATH -> listener?.onOpenMath()
            KeyAction.EMOJI -> listener?.onOpenEmoji()
            KeyAction.CLIPBOARD -> listener?.onOpenClipboard()
            KeyAction.SETTINGS -> listener?.onOpenSettings()
            KeyAction.HIDE -> listener?.onHideKeyboard()
        }
    }

    private fun changeLayer(newLayer: KeyboardLayer) {
        if (layer == newLayer) return
        layer = newLayer
        if (newLayer != KeyboardLayer.LETTERS) {
            clearShiftState()
        }
        rebuildLayout()
    }

    private fun hasLongPressAction(spec: KeySpec): Boolean = when (spec.action) {
        KeyAction.TEXT -> spec.alternates.isNotEmpty()
        KeyAction.SPACE, KeyAction.BACKSPACE, KeyAction.GLOBE, KeyAction.SHIFT -> true
        else -> false
    }

    private fun handleLongPress() {
        val key = downKey ?: return
        when (key.spec.action) {
            KeyAction.TEXT -> {
                val options = buildAlternateOptions(key.spec)
                val minOptions = if (key.spec.includePrimaryInAlternates) 2 else 1
                if (options.size >= minOptions) {
                    val overlayView = overlay ?: return
                    alternateMode = true
                    longPressFired = true
                    alternateOptions = options
                    val defaultIndex = key.spec.defaultAlternateIndex
                        .coerceIn(0, options.lastIndex)
                    overlayView.showAlternates(
                        options = options,
                        keyRect = rectInOverlay(key.rect),
                        theme = theme,
                        columns = key.spec.alternateColumns,
                        defaultIndex = defaultIndex,
                    )
                    invalidate()
                }
            }
            KeyAction.BACKSPACE -> {
                longPressFired = true
                overlay?.hide()
                listener?.onDeleteWord()
                backspaceRepeating = true
                handler.postDelayed(repeatRunnable, 210)
            }
            KeyAction.SPACE -> {
                longPressFired = true
                overlay?.hide()
                listener?.onToggleLanguage()
            }
            KeyAction.GLOBE -> {
                longPressFired = true
                pendingImePicker = true
                overlay?.hide()
            }
            KeyAction.SHIFT -> {
                longPressFired = true
                capsLock = true
                oneShotShift = false
                autoShift = false
                overlay?.hide()
                keyAccessibility.invalidateRoot()
                invalidate()
            }
            else -> Unit
        }
    }

    private fun buildAlternateOptions(spec: KeySpec): List<OverlayItem> {
        val maxItems = if (spec.alternateColumns > 0) MAX_GRID_ALTERNATES else MAX_STRIP_ALTERNATES
        val options = ArrayList<OverlayItem>()
        val seen = HashSet<String>()
        if (spec.includePrimaryInAlternates) {
            val primaryLabel = displayLabel(spec)
            val primaryValue = textToCommit(spec)
            if (primaryLabel.isEmpty() || primaryValue.isEmpty()) return emptyList()
            options.add(OverlayItem(primaryLabel, primaryValue))
            seen.add(primaryValue)
        }

        for (alternate in spec.alternates) {
            val value = transformAlternate(alternate)
            if (value.isEmpty() || value in seen) continue
            seen.add(value)
            options.add(OverlayItem(alternateDisplayLabel(value), value))
            if (options.size >= maxItems) break
        }
        return options
    }

    private fun alternateDisplayLabel(value: String): String =
        if (value == "\u200C") "نیم‌فاصله" else formatKeyLabel(value)

    private fun transformAlternate(alternate: String): String {
        if (language != "en" || alternate.isEmpty()) return alternate
        if (!(oneShotShift || capsLock || autoShift)) return alternate
        return if (alternate.length == 1 && alternate[0].isLetter()) {
            alternate.uppercase(Locale.ROOT)
        } else {
            alternate
        }
    }

    private fun rectInOverlay(rect: RectF): RectF {
        val overlayView = overlay ?: return RectF(rect)
        val myLocation = IntArray(2)
        getLocationOnScreen(myLocation)
        val overlayLocation = IntArray(2)
        overlayView.getLocationOnScreen(overlayLocation)
        val dx = (myLocation[0] - overlayLocation[0]).toFloat()
        val dy = (myLocation[1] - overlayLocation[1]).toFloat()
        return RectF(rect.left + dx, rect.top + dy, rect.right + dx, rect.bottom + dy)
    }

    private fun cancelTouchState() {
        handler.removeCallbacks(longPressRunnable)
        stopBackspaceRepeat()
        alternateMode = false
        alternateOptions = emptyList()
        longPressFired = false
        spaceMoved = false
        spaceAccumulator = 0f
        pendingImePicker = false
        shiftHeld = false
        shiftUsedAsChord = false
        secondaryKeys.clear()
        pressedKey = null
        downKey = null
        pointerId = MotionEvent.INVALID_POINTER_ID
        overlay?.hide()
        invalidate()
    }

    internal fun keyCenter(label: String): PointF? {
        val key = positionedKeys.firstOrNull { it.spec.label == label } ?: return null
        return PointF(key.rect.centerX(), key.rect.centerY())
    }

    internal fun keyCenterByAction(action: KeyAction): PointF? {
        val key = positionedKeys.firstOrNull { it.spec.action == action } ?: return null
        return PointF(key.rect.centerX(), key.rect.centerY())
    }

    internal fun keyCenterByInsertText(text: String): PointF? {
        val key = positionedKeys.firstOrNull { it.spec.insertText == text } ?: return null
        return PointF(key.rect.centerX(), key.rect.centerY())
    }

    private fun stopBackspaceRepeat() {
        backspaceRepeating = false
        handler.removeCallbacks(repeatRunnable)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(longPressRunnable)
        stopBackspaceRepeat()
    }

    private companion object {
        const val MAX_STRIP_ALTERNATES = 6
        const val MAX_GRID_ALTERNATES = 16
    }
}
