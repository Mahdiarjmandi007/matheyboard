package com.matheyboard.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppSmokeTest {

    @Test
    fun doubleSpaceRequiresOneSpaceAfterText() {
        assertTrue(shouldReplaceSpaceWithPeriod("d "))
        assertTrue(shouldReplaceSpaceWithPeriod("م "))
        assertTrue(!shouldReplaceSpaceWithPeriod("rd"))
        assertTrue(!shouldReplaceSpaceWithPeriod("  "))
        assertTrue(!shouldReplaceSpaceWithPeriod(". "))
        assertTrue(!shouldReplaceSpaceWithPeriod(null))
    }

    @Test
    fun mathCatalogueIsBroad() {
        assertTrue(MathCatalog.categories.size >= 10)
        val symbolCount = MathCatalog.categories.sumOf { it.symbols.size }
        assertTrue("Expected a large math catalogue, got $symbolCount", symbolCount > 300)
    }

    @Test
    fun keyboardLayoutsCoverAllLayers() {
        assertEquals(4, KeyboardLayouts.build("en", KeyboardLayer.LETTERS, false).rows.size)
        assertEquals(5, KeyboardLayouts.build("en", KeyboardLayer.LETTERS, true).rows.size)
        assertEquals(4, KeyboardLayouts.build("fa", KeyboardLayer.LETTERS, false).rows.size)
        assertEquals(5, KeyboardLayouts.build("fa", KeyboardLayer.LETTERS, true).rows.size)
        assertTrue(KeyboardLayouts.build("en", KeyboardLayer.SYMBOLS, false).rows.isNotEmpty())
        assertTrue(KeyboardLayouts.build("en", KeyboardLayer.MORE_SYMBOLS, false).rows.isNotEmpty())
        assertTrue(KeyboardLayouts.build("fa", KeyboardLayer.SYMBOLS, false).rows.isNotEmpty())
        assertTrue(KeyboardLayouts.build("en", KeyboardLayer.NUMERIC, false).rows.isNotEmpty())
    }

    @Test
    fun phoneEditorsGetTelephoneSymbols() {
        val layer = initialKeyboardLayer(android.text.InputType.TYPE_CLASS_PHONE)
        val phoneKeys = KeyboardLayouts.build("en", layer, false).rows.flatMap { it.keys }
        assertTrue(phoneKeys.map { it.label }.containsAll(listOf("*", "#", "+")))
        assertEquals(KeyboardLayer.NUMERIC, initialKeyboardLayer(android.text.InputType.TYPE_CLASS_NUMBER))
    }

    @Test
    fun activitiesStart() {
        Robolectric.buildActivity(MainActivity::class.java).setup()
        Robolectric.buildActivity(SettingsActivity::class.java).setup()
    }

    @Test
    fun inputViewMeasuresAndDraws() {
        val service = Robolectric.buildService(MathKeyboardService::class.java).create().get()
        val view = service.onCreateInputView()
        assertNotNull(view)
        drawAtPhoneSize(view)
    }

    @Test
    fun panelsMeasureAndDraw() {
        val service = Robolectric.buildService(MathKeyboardService::class.java).create().get()
        val prefs = Prefs(service)
        val theme = KeyboardTheme.from(service, prefs)

        val math = MathPanelView(service, theme, prefs)
        drawAtPhoneSize(math)
        val mathGrid = findGrid(math)
        assertNotNull("Math grid was not created", mathGrid)
        assertTrue("Math grid has too few keys", (mathGrid?.childCount ?: 0) > 10)
        assertTrue("Math grid cells have no width", (mathGrid?.getChildAt(0)?.width ?: 0) > 0)

        val emoji = EmojiPanelView(service, theme, prefs)
        drawAtPhoneSize(emoji)
        val emojiGrid = findGrid(emoji)
        assertNotNull("Emoji grid was not created", emojiGrid)
        assertTrue("Emoji grid has too few keys", (emojiGrid?.childCount ?: 0) > 10)
        assertTrue("Emoji grid cells have no width", (emojiGrid?.getChildAt(0)?.width ?: 0) > 0)

        drawAtPhoneSize(ClipboardPanelView(service, theme, prefs))
    }

    @Test
    fun rejectedDeletionUsesFallbackOnce() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var accepted = false
        var calls = 0
        var fallbackCalls = 0
        val connection = object : android.view.inputmethod.BaseInputConnection(View(context), true) {
            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                assertEquals(2, beforeLength)
                assertEquals(0, afterLength)
                calls++
                return accepted
            }
        }

        deleteBeforeCursor(connection, 2) { fallbackCalls++ }
        assertEquals(1, fallbackCalls)

        accepted = true
        deleteBeforeCursor(connection, 2) { fallbackCalls++ }
        assertEquals(2, calls)
        assertEquals(1, fallbackCalls)
    }

    @Test
    fun twoThumbTypingCommitsBothTouches() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = Prefs(context)
        val keyboard = KeyboardView(context, KeyboardTheme.from(context, prefs))
        val typed = mutableListOf<String>()
        keyboard.listener = RecordingListener(typed)
        val width = 1080
        val height = 800
        keyboard.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
        keyboard.layout(0, 0, width, height)

        val q = keyboard.keyCenter("q") ?: error("q key not laid out")
        val w = keyboard.keyCenter("w") ?: error("w key not laid out")

        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_DOWN,
                intArrayOf(0),
                floatArrayOf(q.x),
                floatArrayOf(q.y),
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_DOWN,
                intArrayOf(0, 1),
                floatArrayOf(q.x, w.x),
                floatArrayOf(q.y, w.y),
                1,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_UP,
                intArrayOf(0, 1),
                floatArrayOf(q.x, w.x),
                floatArrayOf(q.y, w.y),
                0,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_UP,
                intArrayOf(1),
                floatArrayOf(w.x),
                floatArrayOf(w.y),
            ),
        )

        assertEquals(listOf("q", "w"), typed)
    }

    private fun findGrid(view: View): GridLayout? {
        if (view is GridLayout) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findGrid(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun motionEvent(
        action: Int,
        ids: IntArray,
        xs: FloatArray,
        ys: FloatArray,
        actionIndex: Int = 0,
    ): MotionEvent {
        val properties = Array(ids.size) { index ->
            MotionEvent.PointerProperties().apply {
                id = ids[index]
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coords = Array(ids.size) { index ->
            MotionEvent.PointerCoords().apply {
                x = xs[index]
                y = ys[index]
                pressure = 1f
                size = 1f
            }
        }
        val maskedAction = if (action == MotionEvent.ACTION_POINTER_DOWN ||
            action == MotionEvent.ACTION_POINTER_UP
        ) {
            action or (actionIndex shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
        } else {
            action
        }
        return MotionEvent.obtain(
            0,
            0,
            maskedAction,
            ids.size,
            properties,
            coords,
            0,
            0,
            1f,
            1f,
            0,
            0,
            0,
            0,
        )
    }

    @Test
    fun bottomPaddingOnlyCoversOverlappingInset() {
        assertEquals(0, bottomInsetOverlap(24, 24))
        assertEquals(14, bottomInsetOverlap(24, 10))
        assertEquals(24, bottomInsetOverlap(24, 0))
        assertEquals(0, bottomInsetOverlap(0, 0))
    }

    private fun drawAtPhoneSize(view: View) {
        val width = 1080
        view.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(2400, MeasureSpec.AT_MOST),
        )
        val height = view.measuredHeight
        assertTrue("View did not get a usable height", height > 0)
        view.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
    }

    private class RecordingListener(
        private val typed: MutableList<String>,
    ) : KeyboardView.Listener {
        override fun onText(text: String) {
            typed.add(text)
        }

        override fun onSpace() = Unit
        override fun onBackspace() = Unit
        override fun onDeleteWord() = Unit
        override fun onEnter() = Unit
        override fun onSwitchIme() = Unit
        override fun onShowImePicker() = Unit
        override fun onToggleLanguage() = Unit
        override fun onMoveCursor(direction: Int) = Unit
        override fun onOpenMath() = Unit
        override fun onOpenEmoji() = Unit
        override fun onOpenClipboard() = Unit
        override fun onOpenSettings() = Unit
        override fun onHideKeyboard() = Unit
        override fun onKeyFeedback() = Unit
    }
}
