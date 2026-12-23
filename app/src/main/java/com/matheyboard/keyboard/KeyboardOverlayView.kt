package com.matheyboard.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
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
    private var defaultAnchorIndex = 0
    private var gridColumns = 0
    private var gridCols = 1
    private var gridRows = 1
    private var stripLeft = 0f
    private var stripTop = 0f
    private var stripWidth = 0f
    private var stripHeight = 0f
    private var itemWidth = 0f
    private var rowHeight = 0f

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
        columns: Int = 0,
        defaultIndex: Int = 0,
    ) {
        if (options.isEmpty()) return
        this.theme = theme
        mode = Mode.ALTERNATES
        val maxItems = if (columns > 0) MAX_GRID_ITEMS else MAX_STRIP_ITEMS
        items = options.take(maxItems)
        gridColumns = columns
        anchor.set(keyRect)
        defaultAnchorIndex = defaultIndex.coerceIn(0, items.lastIndex)
        selectedIndex = defaultAnchorIndex
        computeAlternateLayout()
        invalidate()
    }

    fun updateAlternateSelection(x: Float, y: Float): Int {
        if (mode != Mode.ALTERNATES || items.isEmpty()) return selectedIndex
        if (itemRects.size != items.size) computeAlternateLayout()
        if (itemRects.isEmpty()) return selectedIndex

        var index = itemRects.indexOfFirst { it.contains(x, y) }
        if (index == -1) {
            index = itemRects.indices.minByOrNull { i ->
                val rect = itemRects[i]
                val clampedX = x.coerceIn(rect.left, rect.right)
                val clampedY = y.coerceIn(rect.top, rect.bottom)
                val dx = x - clampedX
                val dy = y - clampedY
                dx * dx + dy * dy
            } ?: selectedIndex
        }
        if (index != selectedIndex) {
            selectedIndex = index
            invalidate()
        }
        return selectedIndex
    }

    fun selectedItem(): OverlayItem? = items.getOrNull(selectedIndex)

    internal fun alternateItems(): List<OverlayItem> = items

    internal fun alternateRect(index: Int): RectF? = itemRects.getOrNull(index)?.let(::RectF)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (mode == Mode.ALTERNATES) computeAlternateLayout()
    }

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

    private fun computeAlternateLayout() {
        if (width == 0 || height == 0 || items.isEmpty()) {
            itemRects = emptyList()
            return
        }

        val padding = 3f * density
        val cols = when {
            gridColumns > 0 -> min(gridColumns, items.size)
            items.size > MAX_STRIP_ITEMS -> min(8, (items.size + 1) / 2)
            else -> items.size
        }.coerceAtLeast(1)
        val rows = (items.size + cols - 1) / cols
        gridCols = cols
        gridRows = rows

        val desiredItem = (if (rows > 1) 44f else 45f) * density
        val maxItemForWidth = (width - padding * 2f) / cols
        itemWidth = min(desiredItem, maxItemForWidth).coerceAtLeast(1f)
        rowHeight = (if (rows > 1) 46f else 52f) * density
        stripWidth = itemWidth * cols
        stripHeight = rowHeight * rows

        val desiredLeft = if (rows > 1) {
            val defaultCol = defaultAnchorIndex % cols
            anchor.centerX() - (defaultCol + 0.5f) * itemWidth
        } else {
            anchor.centerX() - stripWidth / 2f
        }
        stripLeft = desiredLeft.coerceIn(padding, (width - stripWidth - padding).coerceAtLeast(padding))
        stripTop = (anchor.top - stripHeight - 7f * density)
            .coerceIn(padding, (height - stripHeight - padding).coerceAtLeast(padding))

        val rects = ArrayList<RectF>(items.size)
        for (i in items.indices) {
            val row = i / cols
            val col = i % cols
            val left = stripLeft + col * itemWidth
            val top = stripTop + row * rowHeight
            rects.add(RectF(left, top, left + itemWidth, top + rowHeight))
        }
        itemRects = rects
    }

    private fun drawAlternates(canvas: Canvas) {
        if (width == 0 || height == 0 || items.isEmpty()) return
        if (itemRects.size != items.size) computeAlternateLayout()
        if (itemRects.isEmpty()) return

        val strip = RectF(stripLeft, stripTop, stripLeft + stripWidth, stripTop + stripHeight)

        surfacePaint.color = theme.key
        surfacePaint.setShadowLayer(7f * density, 0f, 2f * density, 0x35000000)
        canvas.drawRoundRect(strip, 11f * density, 11f * density, surfacePaint)
        surfacePaint.clearShadowLayer()

        borderPaint.color = theme.divider
        canvas.drawRoundRect(strip, 11f * density, 11f * density, borderPaint)

        dividerPaint.color = theme.divider
        for (row in 1 until gridRows) {
            val y = stripTop + row * rowHeight
            canvas.drawLine(
                stripLeft + 8f * density,
                y,
                stripLeft + stripWidth - 8f * density,
                y,
                dividerPaint,
            )
        }

        for (i in items.indices) {
            val rect = itemRects[i]
            val col = i % gridCols
            if (col > 0 && i != selectedIndex && i - 1 != selectedIndex) {
                canvas.drawLine(
                    rect.left,
                    rect.top + 9f * density,
                    rect.left,
                    rect.bottom - 9f * density,
                    dividerPaint,
                )
            }
        }

        for (i in items.indices) {
            val rect = itemRects[i]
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
            }

            val label = items[i].label
            textPaint.color = if (i == selectedIndex) theme.accent else theme.text
            textPaint.typeface = Typeface.create(
                "sans-serif-medium",
                if (i == selectedIndex) Typeface.BOLD else Typeface.NORMAL,
            )
            val visualLength = label.count {
                Character.getType(it) != Character.NON_SPACING_MARK.toInt()
            }.coerceAtLeast(1)
            val baseSize = when {
                visualLength <= 1 -> (if (gridRows > 1) 21f else 23f) * scaledDensity
                visualLength == 2 -> 18f * scaledDensity
                visualLength <= 4 -> 14f * scaledDensity
                else -> 9.5f * scaledDensity
            }
            textPaint.textSize = baseSize
            val maxTextWidth = rect.width() - 6f * density
            val measured = textPaint.measureText(label)
            if (measured > maxTextWidth && measured > 0f) {
                textPaint.textSize = baseSize * (maxTextWidth / measured)
            }
            val metrics = textPaint.fontMetrics
            val baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2f
            canvas.drawText(label, rect.centerX(), baseline, textPaint)
        }
    }

    private companion object {
        const val MAX_STRIP_ITEMS = 6
        const val MAX_GRID_ITEMS = 16
    }
}
