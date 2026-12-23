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
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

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
    fun sensitiveClipDetectionWorksOnAndroid13Plus() {
        val plain = android.content.ClipDescription("text", arrayOf("text/plain"))
        assertTrue(!isSensitiveClip(plain))

        val sensitive = android.content.ClipDescription("secret", arrayOf("text/plain")).apply {
            extras = android.os.PersistableBundle().apply {
                putBoolean(EXTRA_IS_SENSITIVE_COMPAT, true)
            }
        }
        assertTrue(isSensitiveClip(sensitive))
    }

    @Test
    @Config(sdk = [26])
    fun sensitiveClipDetectionWorksOnAndroid8() {
        val sensitive = android.content.ClipDescription("secret", arrayOf("text/plain")).apply {
            extras = android.os.PersistableBundle().apply {
                putBoolean(EXTRA_IS_SENSITIVE_COMPAT, true)
            }
        }
        assertTrue(isSensitiveClip(sensitive))
        assertTrue(!isSensitiveClip(null))
    }

    @Test
    fun mathCatalogueIsBroad() {
        assertTrue(MathCatalog.categories.size >= 10)
        val symbolCount = MathCatalog.categories.sumOf { it.symbols.size }
        assertTrue("Expected a large math catalogue, got $symbolCount", symbolCount > 300)
    }

    @Test
    fun mathCatalogCategoriesHaveNoDuplicateSymbols() {
        for (category in MathCatalog.categories) {
            val duplicates = category.symbols.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
            assertTrue(
                "Category '${category.tab}' has duplicate symbols: $duplicates",
                duplicates.isEmpty(),
            )
        }
    }

    @Test
    fun mathCatalogIncludesEssentialSymbolsAndLatexCursorOffsets() {
        val allSymbols = MathCatalog.categories.flatMap { it.symbols }.toSet()
        assertTrue(allSymbols.containsAll(listOf("ᵢ", "ⱼ", "ᶠ", "ᵀ", "⌊", "⌋", "⌈", "⌉", "⟨", "⟩", "‖", "⋃", "⋂", "﷼", "\u20D7", "\u0304", "\u0302")))
        assertTrue("Archaic non-math Greek glyphs should be absent", listOf("Ͱ", "ͱ", "Ͳ", "ͳ", "％").none { it in allSymbols })

        assertEquals(3, MathCatalog.latexCursorLeftOffset("\\frac{}{}"))
        assertEquals(1, MathCatalog.latexCursorLeftOffset("\\sqrt{}"))
        assertEquals(3, MathCatalog.latexCursorLeftOffset("\\binom{}{}"))
        assertEquals(12, MathCatalog.latexCursorLeftOffset("\\begin{cases}  \\end{cases}"))
        assertEquals(1, MathCatalog.latexCursorLeftOffset("\\lim_{x \\to }"))
        assertEquals(0, MathCatalog.latexCursorLeftOffset("\\infty"))
    }

    @Test
    fun mathPanelFormatsCombiningAccentsAndPassesLatexCursorOffset() {
        val service = Robolectric.buildService(MathKeyboardService::class.java).create().get()
        val prefs = Prefs(service)
        val theme = KeyboardTheme.from(service, prefs)
        val panel = MathPanelView(service, theme, prefs)
        val inserted = mutableListOf<Pair<String, Int>>()
        panel.listener = object : MathPanelView.Listener {
            override fun onSymbol(symbol: String, cursorBackSteps: Int) {
                inserted.add(symbol to cursorBackSteps)
            }

            override fun onLetters() = Unit
            override fun onSpace() = Unit
            override fun onBackspace() = Unit
            override fun onEnter() = Unit
            override fun onKeyFeedback() = Unit
        }
        drawAtPhoneSize(panel)

        // Find tabs HorizontalScrollView -> LinearLayout -> click x² (index 2) and TeX (last tab).
        val tabsRow = ((panel.getChildAt(0) as ViewGroup).getChildAt(0) as ViewGroup)
        tabsRow.getChildAt(2).performClick() // x² tab
        val powerGrid = findGrid(panel) ?: error("Power grid missing")
        val vectorTile = (0 until powerGrid.childCount)
            .map { powerGrid.getChildAt(it) as android.widget.TextView }
            .firstOrNull { it.text.toString() == "\u25CC\u20D7" }
            ?: error("Combining vector arrow tile missing")
        vectorTile.performClick()

        tabsRow.getChildAt(tabsRow.childCount - 1).performClick() // TeX tab
        val texGrid = findGrid(panel) ?: error("TeX grid missing")
        assertEquals(2, texGrid.columnCount)
        texGrid.getChildAt(0).performClick() // \frac{}{}

        assertEquals(listOf("\u20D7" to 0, "\\frac{}{}" to 3), inserted)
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
    @Config(qualifiers = "fa")
    fun persianOnboardingStepTitlesDoNotDuplicateNumbers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stepOne = context.getString(R.string.step_enable_title)
        val stepTwo = context.getString(R.string.step_select_title)
        assertTrue("Expected step 1 title without leading number, got: $stepOne", !stepOne.startsWith("۱"))
        assertTrue("Expected step 2 title without leading number, got: $stepTwo", !stepTwo.startsWith("۲"))
    }

    @Test
    fun debugBuildUsesSeparateApplicationId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("com.matheyboard.keyboard.debug", BuildConfig.APPLICATION_ID)
        assertEquals("com.matheyboard.keyboard.debug", context.packageName)
    }

    @Test
    fun inputViewMeasuresAndDraws() {
        val service = Robolectric.buildService(MathKeyboardService::class.java).create().get()
        val view = service.onCreateInputView()
        assertNotNull(view)
        drawAtPhoneSize(view)
    }

    @Test
    fun configurationChangesUpdateKeyboardHeightAndSystemThemeLive() {
        val service = Robolectric.buildService(MathKeyboardService::class.java).create().get()
        Prefs(service).themeMode = "system"
        val root = service.onCreateInputView() as KeyboardRootView
        val portraitHeight = root.keyboardHostHeight()
        assertTrue(!root.currentTheme().isDark)

        val landscapeDark = android.content.res.Configuration(service.resources.configuration).apply {
            orientation = android.content.res.Configuration.ORIENTATION_LANDSCAPE
            uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
        service.onConfigurationChanged(landscapeDark)
        assertTrue("Expected dark theme after night-mode change", root.currentTheme().isDark)
        assertTrue(
            "Expected shorter keyboard in landscape (${root.keyboardHostHeight()} vs $portraitHeight)",
            root.keyboardHostHeight() < portraitHeight,
        )
        drawAtPhoneSize(root)

        val portraitLight = android.content.res.Configuration(landscapeDark).apply {
            orientation = android.content.res.Configuration.ORIENTATION_PORTRAIT
            uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or
                android.content.res.Configuration.UI_MODE_NIGHT_NO
        }
        service.onConfigurationChanged(portraitLight)
        assertTrue("Expected light theme after day-mode change", !root.currentTheme().isDark)
        assertEquals(portraitHeight, root.keyboardHostHeight())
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

    @Test
    fun topRowLongPressCommitsDigitsAndShowsCornerHintsWhenNumberRowHidden() {
        val enNoNum = KeyboardLayouts.build("en", KeyboardLayer.LETTERS, numberRow = false)
        assertEquals(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            enNoNum.rows.first().keys.map { it.cornerHint },
        )
        assertEquals("?", enNoNum.rows.last().keys.first { it.label == "." }.cornerHint)

        val enWithNum = KeyboardLayouts.build("en", KeyboardLayer.LETTERS, numberRow = true)
        assertTrue(enWithNum.rows[1].keys.all { it.cornerHint == null })

        val faNoNum = KeyboardLayouts.build("fa", KeyboardLayer.LETTERS, numberRow = false)
        assertEquals(
            listOf("۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰"),
            faNoNum.rows.first().keys.take(10).map { it.cornerHint },
        )
        assertEquals("؟", faNoNum.rows.last().keys.first { it.label == "." }.cornerHint)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val theme = KeyboardTheme.from(context, Prefs(context))
        val keyboard = KeyboardView(context, theme)
        val overlay = KeyboardOverlayView(context, theme)
        keyboard.overlay = overlay
        val typed = mutableListOf<String>()
        keyboard.listener = RecordingListener(typed)
        layoutView(keyboard, 1080, 800)
        layoutView(overlay, 1080, 800)

        fun longPress(label: String) {
            val pt = keyboard.keyCenter(label) ?: error("$label key not laid out")
            keyboard.dispatchTouchEvent(
                motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(pt.x), floatArrayOf(pt.y)),
            )
            ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
            keyboard.dispatchTouchEvent(
                motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(pt.x), floatArrayOf(pt.y)),
            )
        }

        keyboard.draw(Canvas(Bitmap.createBitmap(1080, 800, Bitmap.Config.ARGB_8888)))
        longPress("q")
        longPress("e")

        keyboard.setLanguage("fa", "فارسی")
        keyboard.draw(Canvas(Bitmap.createBitmap(1080, 800, Bitmap.Config.ARGB_8888)))
        longPress("ض")

        assertEquals(listOf("1", "3", "۱"), typed)
    }

    @Test
    fun twoThumbShiftChordCapitalizesLettersAndReleasesCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = Prefs(context)
        val keyboard = KeyboardView(context, KeyboardTheme.from(context, prefs))
        val typed = mutableListOf<String>()
        keyboard.listener = RecordingListener(typed)
        layoutView(keyboard, 1080, 800)

        val shift = keyboard.keyCenterByAction(KeyAction.SHIFT) ?: error("Shift key not laid out")
        val a = keyboard.keyCenter("a") ?: error("a key not laid out")
        val b = keyboard.keyCenter("b") ?: error("b key not laid out")
        val c = keyboard.keyCenter("c") ?: error("c key not laid out")

        // Scenario 1: Hold Shift, tap 'a' and 'b' (holding past long-press timeout), release Shift, tap 'c'.
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(shift.x), floatArrayOf(shift.y)),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_DOWN,
                intArrayOf(0, 1),
                floatArrayOf(shift.x, a.x),
                floatArrayOf(shift.y, a.y),
                1,
            ),
        )
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_UP,
                intArrayOf(0, 1),
                floatArrayOf(shift.x, a.x),
                floatArrayOf(shift.y, a.y),
                1,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_DOWN,
                intArrayOf(0, 1),
                floatArrayOf(shift.x, b.x),
                floatArrayOf(shift.y, b.y),
                1,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_UP,
                intArrayOf(0, 1),
                floatArrayOf(shift.x, b.x),
                floatArrayOf(shift.y, b.y),
                1,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(shift.x), floatArrayOf(shift.y)),
        )
        // Shift must not stay stuck on or locked after chording.
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(c.x), floatArrayOf(c.y)),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(c.x), floatArrayOf(c.y)),
        )

        // Scenario 2: Hold Shift, press 'a', release Shift first, then release 'a', then tap 'b'.
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(shift.x), floatArrayOf(shift.y)),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_DOWN,
                intArrayOf(0, 1),
                floatArrayOf(shift.x, a.x),
                floatArrayOf(shift.y, a.y),
                1,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_UP,
                intArrayOf(0, 1),
                floatArrayOf(shift.x, a.x),
                floatArrayOf(shift.y, a.y),
                0,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(1), floatArrayOf(a.x), floatArrayOf(a.y)),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(b.x), floatArrayOf(b.y)),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(b.x), floatArrayOf(b.y)),
        )

        assertEquals(listOf("A", "B", "c", "A", "b"), typed)

        // Scenario 3: Persian two-thumb Shift chord (Shift + ا -> آ, then normal ا).
        typed.clear()
        keyboard.setLanguage("fa", "فارسی")
        val faShift = keyboard.keyCenterByAction(KeyAction.SHIFT) ?: error("FA Shift key not laid out")
        val alef = keyboard.keyCenter("ا") ?: error("ا key not laid out")
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(faShift.x), floatArrayOf(faShift.y)),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_DOWN,
                intArrayOf(0, 1),
                floatArrayOf(faShift.x, alef.x),
                floatArrayOf(faShift.y, alef.y),
                1,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_POINTER_UP,
                intArrayOf(0, 1),
                floatArrayOf(faShift.x, alef.x),
                floatArrayOf(faShift.y, alef.y),
                1,
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(faShift.x), floatArrayOf(faShift.y)),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(alef.x), floatArrayOf(alef.y)),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(alef.x), floatArrayOf(alef.y)),
        )

        assertEquals(listOf("آ", "ا"), typed)
    }

    @Test
    fun englishPeriodLongPressDefaultsToQuestionMarkAndSupports2DSelection() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val theme = KeyboardTheme.from(context, Prefs(context))
        val keyboard = KeyboardView(context, theme)
        val overlay = KeyboardOverlayView(context, theme)
        keyboard.overlay = overlay
        val typed = mutableListOf<String>()
        keyboard.listener = RecordingListener(typed)

        val width = 1080
        val height = 800
        layoutView(keyboard, width, height)
        layoutView(overlay, width, height)

        val period = keyboard.keyCenter(".") ?: error(". key not laid out")

        // Long-press and release without dragging should commit '?'.
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(period.x), floatArrayOf(period.y)),
        )
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)

        val items = overlay.alternateItems()
        assertEquals(16, items.size)
        assertEquals("?", overlay.selectedItem()?.value)

        val topRowRect = overlay.alternateRect(0) ?: error("Top row rect missing")
        val bottomRowRect = overlay.alternateRect(8) ?: error("Bottom row rect missing")
        assertTrue("Expected 2-row popup", topRowRect.centerY() < bottomRowRect.centerY())

        // Drawing the 2-row overlay must succeed cleanly.
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        overlay.draw(Canvas(bitmap))

        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(period.x), floatArrayOf(period.y)),
        )

        // Drag right onto '!' on bottom row (index 15).
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(period.x), floatArrayOf(period.y)),
        )
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        val exclamationRect = overlay.alternateRect(15) ?: error("Exclamation rect missing")
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_MOVE,
                intArrayOf(0),
                floatArrayOf(exclamationRect.centerX()),
                floatArrayOf(exclamationRect.centerY()),
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_UP,
                intArrayOf(0),
                floatArrayOf(exclamationRect.centerX()),
                floatArrayOf(exclamationRect.centerY()),
            ),
        )

        // Drag up to '&' on top row (index 0).
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(period.x), floatArrayOf(period.y)),
        )
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        val ampersandRect = overlay.alternateRect(0) ?: error("Ampersand rect missing")
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_MOVE,
                intArrayOf(0),
                floatArrayOf(ampersandRect.centerX()),
                floatArrayOf(ampersandRect.centerY()),
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_UP,
                intArrayOf(0),
                floatArrayOf(ampersandRect.centerX()),
                floatArrayOf(ampersandRect.centerY()),
            ),
        )

        assertEquals(listOf("?", "!", "&"), typed)
    }

    @Test
    fun persianPeriodLongPressShowsDiacriticsWithDottedCircleAndCommitsPureMark() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val theme = KeyboardTheme.from(context, Prefs(context))
        val keyboard = KeyboardView(context, theme)
        val overlay = KeyboardOverlayView(context, theme)
        keyboard.overlay = overlay
        keyboard.setLanguage("fa", "فارسی")
        val typed = mutableListOf<String>()
        keyboard.listener = RecordingListener(typed)

        val width = 1080
        val height = 800
        layoutView(keyboard, width, height)
        layoutView(overlay, width, height)

        val period = keyboard.keyCenter(".") ?: error(". key not laid out")

        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(period.x), floatArrayOf(period.y)),
        )
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)

        val items = overlay.alternateItems()
        assertEquals(16, items.size)
        assertEquals("؟", overlay.selectedItem()?.value)

        val fathaIndex = items.indexOfFirst { it.value == "\u064E" }
        assertTrue("Expected Fatha diacritic in Persian period popup", fathaIndex in 0..7)
        assertEquals("\u25CC\u064E", items[fathaIndex].label)
        assertTrue(items.any { it.value == "\u0650" && it.label == "\u25CC\u0650" })
        assertTrue(items.any { it.value == "\u064F" && it.label == "\u25CC\u064F" })
        assertTrue(items.any { it.value == "\u0651" && it.label == "\u25CC\u0651" })
        assertTrue(items.any { it.value == "\u0652" && it.label == "\u25CC\u0652" })
        assertTrue(items.any { it.value == "!" })

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        overlay.draw(Canvas(bitmap))

        // Release without moving -> commits Persian question mark '؟'.
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(period.x), floatArrayOf(period.y)),
        )

        // Long-press and drag up to Fatha -> commits pure combining mark without dotted circle.
        keyboard.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(period.x), floatArrayOf(period.y)),
        )
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        val fathaRect = overlay.alternateRect(fathaIndex) ?: error("Fatha rect missing")
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_MOVE,
                intArrayOf(0),
                floatArrayOf(fathaRect.centerX()),
                floatArrayOf(fathaRect.centerY()),
            ),
        )
        keyboard.dispatchTouchEvent(
            motionEvent(
                MotionEvent.ACTION_UP,
                intArrayOf(0),
                floatArrayOf(fathaRect.centerX()),
                floatArrayOf(fathaRect.centerY()),
            ),
        )

        assertEquals(listOf("؟", "\u064E"), typed)
    }

    @Test
    fun persianShiftLayerAndDirectZwnjWorkWithoutAutoShift() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = Prefs(context)
        val keyboard = KeyboardView(context, KeyboardTheme.from(context, prefs))
        keyboard.setLanguage("fa", "فارسی")
        val typed = mutableListOf<String>()
        keyboard.listener = RecordingListener(typed)

        val width = 1080
        val height = 800
        layoutView(keyboard, width, height)

        val shift = keyboard.keyCenterByAction(KeyAction.SHIFT) ?: error("Shift key not laid out")
        val alef = keyboard.keyCenter("ا") ?: error("ا key not laid out")
        val ze = keyboard.keyCenter("ز") ?: error("ز key not laid out")
        val eyn = keyboard.keyCenter("ع") ?: error("ع key not laid out")
        val ye = keyboard.keyCenter("ی") ?: error("ی key not laid out")
        val vav = keyboard.keyCenter("و") ?: error("و key not laid out")
        val zwnj = keyboard.keyCenterByInsertText("\u200C") ?: error("ZWNJ key not laid out")

        fun tap(p: android.graphics.PointF) {
            keyboard.dispatchTouchEvent(
                motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(p.x), floatArrayOf(p.y)),
            )
            keyboard.dispatchTouchEvent(
                motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(p.x), floatArrayOf(p.y)),
            )
        }

        // Auto-capitalize must not shift Persian letters.
        keyboard.updateAutoShift(true)
        tap(alef)

        // One-shot Shift: ا -> آ, then returns to normal ا.
        tap(shift)
        keyboard.draw(Canvas(Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)))
        tap(alef)
        tap(alef)

        // One-shot Shift: ز -> ژ and ع -> pure Fatha (U+064E).
        tap(shift)
        tap(ze)
        tap(shift)
        tap(eyn)

        // Caps lock via double tap Shift: ی -> ئ, و -> ؤ.
        tap(shift)
        tap(shift)
        tap(ye)
        tap(vav)

        // Dedicated ZWNJ key commits U+200C directly.
        tap(zwnj)

        assertEquals(listOf("ا", "آ", "ا", "ژ", "\u064E", "ئ", "ؤ", "\u200C"), typed)
    }

    @Test
    fun panelBottomBarTriggersFeedbackAndRepeatsBackspaceOnHold() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val theme = KeyboardTheme.from(context, Prefs(context))
        val bar = PanelBottomBar(context, theme)
        var feedbackCalls = 0
        var lettersCalls = 0
        var spaceCalls = 0
        var backspaceCalls = 0
        var enterCalls = 0

        bar.listener = object : PanelBottomBar.Listener {
            override fun onLetters() {
                lettersCalls++
            }

            override fun onSpace() {
                spaceCalls++
            }

            override fun onBackspace() {
                backspaceCalls++
            }

            override fun onEnter() {
                enterCalls++
            }

            override fun onKeyFeedback() {
                feedbackCalls++
            }
        }

        layoutView(bar, 1080, 160)

        bar.getChildAt(0).performClick() // ABC
        bar.getChildAt(1).performClick() // Space
        bar.getChildAt(3).performClick() // Enter

        assertEquals(1, lettersCalls)
        assertEquals(1, spaceCalls)
        assertEquals(1, enterCalls)
        assertEquals(3, feedbackCalls)

        // Hold Backspace to trigger immediate delete plus repeat deletes.
        val backspace = bar.getChildAt(2)
        val cx = backspace.width / 2f
        val cy = backspace.height / 2f
        backspace.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(cx), floatArrayOf(cy)),
        )
        assertEquals(1, backspaceCalls)
        assertEquals(4, feedbackCalls)

        ShadowLooper.idleMainLooper(550, TimeUnit.MILLISECONDS)
        assertTrue("Expected repeated backspace calls while held, got $backspaceCalls", backspaceCalls > 2)

        backspace.dispatchTouchEvent(
            motionEvent(MotionEvent.ACTION_UP, intArrayOf(0), floatArrayOf(cx), floatArrayOf(cy)),
        )
        val countAtRelease = backspaceCalls
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        assertEquals(countAtRelease, backspaceCalls)

        // Accessibility / TalkBack click path still fires feedback + single backspace.
        backspace.performClick()
        assertEquals(countAtRelease + 1, backspaceCalls)
        assertEquals(5, feedbackCalls)
    }

    private fun layoutView(view: View, width: Int, height: Int) {
        view.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, width, height)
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
