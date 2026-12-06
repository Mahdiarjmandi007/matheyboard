package com.matheyboard.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class OverlayItem(val label: String, val value: String)

/**
 * Draws the Gboard-style magnified key preview and the alternate-character
 * strip above the keyboard. It is a transparent sibling of the keyboard so it
 * can draw over the toolbar without being clipped.
 */
class KeyboardOverlayView(context: Context, theme: KeyboardTheme) : View(context) {

    private enum class Mode { NONE, PREVIEW, ALTERNATES }

    private var mode = Mode.NONE
    private var theme = theme
    private val anchor = RectF()
    private var previewLabel = ""
    private var items: List<OverlayItem> = emptyList()
    private var itemRects: List<RectF> = emptyList()
    private var selectedIndex = 0
    private var stripLeft = 0f
    private var stripTop = 0f
    private var stripWidth = 0f
    private var stripHeight = 0f
    private var itemWidth = 0f

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity

    private val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = max(1f, density)
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setTheme(theme: KeyboardTheme) {
        this.theme = theme
        invalidate()
    }

    fun showPreview(label: String, keyRect: RectF, theme: KeyboardTheme) {
        this.theme = theme
        mode = Mode.PREVIEW
        previewLabel = label
        anchor.set(keyRect)
        items = emptyList()
        itemRects = emptyList()
        invalidate()
    }

    fun showAlternates(
        options: List<OverlayItem>,
        keyRect: RectF,
        theme: KeyboardTheme,
    ) {
        if (options.isEmpty()) return
        this.theme = theme
        mode = Mode.ALTERNATES
        items = options.take(6)
        anchor.set(keyRect)
        selectedIndex = 0
        invalidate()
    }

    fun updateAlternateSelection(x: Float, y: Float): Int {
        if (mode != Mode.ALTERNATES || itemRects.isEmpty()) return selectedIndex
        var index = itemRects.indexOfFirst { it.contains(x, y) }
        if (index == -1) {
            index = itemRects.indices.minByOrNull { abs(itemRects[it].centerX() - x) } ?: selectedIndex
        }
        if (index != selectedIndex) {
            selectedIndex = index
            invalidate()
        }
        return selectedIndex
    }

    fun selectedItem(): OverlayItem? = items.getOrNull(selectedIndex)

    fun hide() {
        if (mode == Mode.NONE) return
        mode = Mode.NONE
        items = emptyList()
        itemRects = emptyList()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        when (mode) {
            Mode.NONE -> return
            Mode.PREVIEW -> drawPreview(canvas)
            Mode.ALTERNATES -> drawAlternates(canvas)
        }
    }

    private fun drawPreview(canvas: Canvas) {
        if (width == 0 || height == 0) return
        val boxWidth = max(anchor.width(), 42f * density)
        val boxHeight = 50f * density
        val padding = 3f * density
        var left = anchor.centerX() - boxWidth / 2f
        left = left.coerceIn(padding, (width - boxWidth - padding).coerceAtLeast(padding))
        var top = anchor.top - boxHeight - 6f * density
        top = top.coerceIn(padding, (height - boxHeight - padding).coerceAtLeast(padding))
        val box = RectF(left, top, left + boxWidth, top + boxHeight)

        surfacePaint.color = theme.key
        surfacePaint.setShadowLayer(6f * density, 0f, 2f * density, 0x35000000)
        canvas.drawRoundRect(box, 9f * density, 9f * density, surfacePaint)
        surfacePaint.clearShadowLayer()

        borderPaint.color = theme.accent
        canvas.drawRoundRect(box, 9f * density, 9f * density, borderPaint)

        textPaint.color = theme.text
        textPaint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textPaint.textSize = if (previewLabel.length <= 2) 25f * scaledDensity else 15f * scaledDensity
        val metrics = textPaint.fontMetrics
        val baseline = box.centerY() - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(previewLabel, box.centerX(), baseline, textPaint)
    }

    private fun drawAlternates(canvas: Canvas) {
        if (width == 0 || height == 0 || items.isEmpty()) return

        val padding = 3f * density
        val desiredItem = 45f * density
        itemWidth = min(desiredItem, (width - padding * 2f) / items.size)
        itemWidth = max(itemWidth, 34f * density)
        stripWidth = itemWidth * items.size
        stripHeight = 52f * density

        stripLeft = (anchor.centerX() - stripWidth / 2f)
            .coerceIn(padding, (width - stripWidth - padding).coerceAtLeast(padding))
        stripTop = (anchor.top - stripHeight - 7f * density)
            .coerceIn(padding, (height - stripHeight - padding).coerceAtLeast(padding))

        val strip = RectF(stripLeft, stripTop, stripLeft + stripWidth, stripTop + stripHeight)

        surfacePaint.color = theme.key
        surfacePaint.setShadowLayer(7f * density, 0f, 2f * density, 0x35000000)
        canvas.drawRoundRect(strip, 11f * density, 11f * density, surfacePaint)
        surfacePaint.clearShadowLayer()

        borderPaint.color = theme.divider
        canvas.drawRoundRect(strip, 11f * density, 11f * density, borderPaint)

        val rects = ArrayList<RectF>(items.size)
        for (i in items.indices) {
            val left = stripLeft + i * itemWidth
            val rect = RectF(left, stripTop, left + itemWidth, stripTop + stripHeight)
            rects.add(rect)

            if (i == selectedIndex) {
                highlightPaint.color = theme.accentSoft
                val inset = 3f * density
                val selectedRect = RectF(
                    rect.left + inset,
                    rect.top + inset,
                    rect.right - inset,
                    rect.bottom - inset,
                )
                canvas.drawRoundRect(selectedRect, 8f * density, 8f * density, highlightPaint)
            } else if (i > 0) {
                dividerPaint.color = theme.divider
                canvas.drawLine(
                    rect.left,
                    rect.top + 10f * density,
                    rect.left,
                    rect.bottom - 10f * density,
                    dividerPaint,
                )
            }

            val label = items[i].label
            textPaint.color = if (i == selectedIndex) theme.accent else theme.text
            textPaint.typeface = Typeface.create(
                "sans-serif-medium",
                if (i == selectedIndex) Typeface.BOLD else Typeface.NORMAL,
            )
            textPaint.textSize = when {
                label.length <= 1 -> 23f * scaledDensity
                label.length == 2 -> 18f * scaledDensity
                label.length <= 4 -> 14f * scaledDensity
                else -> 9.5f * scaledDensity
            }
            val metrics = textPaint.fontMetrics
            val baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2f
            canvas.drawText(label, rect.centerX(), baseline, textPaint)
        }
        itemRects = rects
    }
}
