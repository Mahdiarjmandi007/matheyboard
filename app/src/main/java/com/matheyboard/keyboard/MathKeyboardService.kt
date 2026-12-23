package com.matheyboard.keyboard

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import java.text.BreakIterator
import java.util.Locale

internal fun initialKeyboardLayer(inputType: Int): KeyboardLayer =
    when (inputType and EditorInfo.TYPE_MASK_CLASS) {
        EditorInfo.TYPE_CLASS_PHONE -> KeyboardLayer.PHONE
        EditorInfo.TYPE_CLASS_NUMBER, EditorInfo.TYPE_CLASS_DATETIME -> KeyboardLayer.NUMERIC
        else -> KeyboardLayer.LETTERS
    }

class MathKeyboardService : android.inputmethodservice.InputMethodService() {

    private lateinit var prefs: Prefs
    private var root: KeyboardRootView? = null

    private var editorLayer = KeyboardLayer.LETTERS
    private var passwordField = false
    private var multiline = false
    private var enterIcon = SpecialIcon.ENTER

    private var clipboardListening = false
    private var lastHapticAt = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val capsRunnable = Runnable { updateShiftState() }

    private val clipboardManager: ClipboardManager?
        get() = getSystemService(ClipboardManager::class.java)

    private val audioManager: AudioManager?
        get() = getSystemService(AudioManager::class.java)

    private val prefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (prefs.isKeyboardAppearanceKey(key)) {
                root?.applyPreferences()
            }
        }

    private val clipboardListener =
        ClipboardManager.OnPrimaryClipChangedListener { captureClipboard() }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        prefs.raw.registerOnSharedPreferenceChangeListener(prefsListener)
    }

    override fun onCreateInputView(): View {
        val view = KeyboardRootView(this, prefs)
        root = view
        view.applyPreferences()
        view.setClipboardEnabled(!passwordField)
        view.prepareForEditor(editorLayer, enterIcon)
        return view
    }

    override fun onStartInput(attribute: EditorInfo, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        updateEditorState(attribute)
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentInputEditorInfo?.let { updateEditorState(it) }

        root?.applyPreferences()
        root?.setClipboardEnabled(!passwordField)
        root?.prepareForEditor(editorLayer, enterIcon)
        root?.setEnterIcon(enterIcon)

        if (passwordField) {
            stopClipboardListener()
        } else {
            startClipboardListener()
        }
        updateShiftState()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd,
        )
        updateShiftState()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        if (!passwordField) {
            startClipboardListener()
            captureClipboard()
        }
    }

    override fun onWindowHidden() {
        stopClipboardListener()
        root?.hideTransientUi()
        super.onWindowHidden()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        root?.hideTransientUi()
        super.onFinishInputView(finishingInput)
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        root?.handleConfigurationChange(newConfig)
    }

    override fun onDestroy() {
        handler.removeCallbacks(capsRunnable)
        stopClipboardListener()
        prefs.raw.unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onDestroy()
    }

    fun commitText(text: String, cursorBackSteps: Int = 0) {
        if (text.isEmpty()) return
        val ic = currentInputConnection ?: return
        try {
            ic.beginBatchEdit()
            ic.commitText(text, 1)
            ic.endBatchEdit()
        } catch (_: Exception) {
            try {
                ic.commitText(text, 1)
            } catch (_: Exception) {
                // Some editors reject text; there is nothing useful to do.
            }
        }
        if (cursorBackSteps > 0) {
            moveCursorBack(ic, cursorBackSteps)
        }
        scheduleShiftUpdate()
    }

    private fun moveCursorBack(ic: InputConnection, steps: Int) {
        try {
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
            if (extracted != null && extracted.selectionStart >= steps) {
                val target = extracted.selectionStart - steps
                if (ic.setSelection(target, target)) return
            }
        } catch (_: Exception) {
            // Fall back to DPAD_LEFT key events below.
        }
        repeat(steps) { moveCursor(-1) }
    }

    fun commitSpace() {
        val ic = currentInputConnection ?: return
        try {
            val before = if (prefs.doubleSpacePeriod) ic.getTextBeforeCursor(2, 0) else null
            if (shouldReplaceSpaceWithPeriod(before) && ic.getSelectedText(0).isNullOrEmpty() &&
                ic.deleteSurroundingText(1, 0)
            ) {
                ic.commitText(". ", 1)
            } else {
                ic.commitText(" ", 1)
            }
        } catch (_: Exception) {
            try {
                ic.commitText(" ", 1)
            } catch (_: Exception) {
                Unit
            }
        }
        scheduleShiftUpdate()
    }

    fun backspace() {
        val ic = currentInputConnection ?: return
        try {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                if (!ic.commitText("", 1)) sendDeleteKey()
            } else {
                val before = ic.getTextBeforeCursor(64, 0)?.toString()
                if (before.isNullOrEmpty()) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                } else {
                    val boundary = lastGraphemeBoundary(before)
                    val count = before.length - boundary
                    if (count > 0) {
                        deleteBeforeCursor(ic, count, ::sendDeleteKey)
                    } else {
                        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                    }
                }
            }
        } catch (_: Exception) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        scheduleShiftUpdate()
    }

    fun deleteWord() {
        val ic = currentInputConnection ?: return
        try {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                if (!ic.commitText("", 1)) sendDeleteKey()
            } else {
                val before = ic.getTextBeforeCursor(128, 0)?.toString()
                if (before.isNullOrEmpty()) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                } else {
                    var end = before.length
                    while (end > 0 && before[end - 1].isWhitespace()) end--
                    if (end == 0) {
                        deleteOneCharacter(ic)
                    } else {
                        val iterator = BreakIterator.getWordInstance(Locale.getDefault())
                        iterator.setText(before)
                        var start = iterator.preceding(end)
                        if (start == BreakIterator.DONE) start = 0
                        val count = before.length - start
                        if (count <= 0) {
                            deleteOneCharacter(ic)
                        } else {
                            deleteBeforeCursor(ic, count, ::sendDeleteKey)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        scheduleShiftUpdate()
    }

    private fun deleteOneCharacter(ic: InputConnection) {
        try {
            val before = ic.getTextBeforeCursor(64, 0)?.toString()
            if (before.isNullOrEmpty()) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                return
            }
            val boundary = lastGraphemeBoundary(before)
            val count = before.length - boundary
            deleteBeforeCursor(ic, count, ::sendDeleteKey)
        } catch (_: Exception) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    private fun sendDeleteKey() {
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
    }

    private fun lastGraphemeBoundary(text: String): Int {
        if (text.isEmpty()) return 0
        return try {
            val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
            iterator.setText(text)
            val boundary = iterator.preceding(text.length)
            if (boundary == BreakIterator.DONE) (text.length - 1).coerceAtLeast(0) else boundary
        } catch (_: Exception) {
            (text.length - 1).coerceAtLeast(0)
        }
    }

    fun performEnterAction() {
        val ic = currentInputConnection ?: return
        try {
            val info = currentInputEditorInfo
            if (!multiline && info != null) {
                val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
                val noAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
                if (!noAction && action != EditorInfo.IME_ACTION_NONE &&
                    action != EditorInfo.IME_ACTION_UNSPECIFIED
                ) {
                    if (ic.performEditorAction(action)) {
                        scheduleShiftUpdate()
                        return
                    }
                }
            }
            ic.commitText("\n", 1)
        } catch (_: Exception) {
            Unit
        }
        scheduleShiftUpdate()
    }

    fun moveCursor(direction: Int) {
        val keyCode = if (direction < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        try {
            sendDownUpKeyEvents(keyCode)
        } catch (_: Exception) {
            Unit
        }
    }

    fun switchToNextIme() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                if (!switchToNextInputMethod(false)) {
                    getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                }
            } else {
                // InputMethodService.switchToNextInputMethod(boolean) was
                // added in Android 9; older versions get the system picker.
                getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
            }
        } catch (_: Exception) {
            try {
                getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
            } catch (_: Exception) {
                Unit
            }
        }
    }

    fun showImePicker() {
        try {
            getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
        } catch (_: Exception) {
            Unit
        }
    }

    fun hideKeyboard() {
        requestHideSelf(0)
    }

    fun openSettings() {
        try {
            startActivity(
                Intent(this, SettingsActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) {
            Unit
        }
    }

    fun feedback() {
        if (prefs.hapticsEnabled) {
            val now = SystemClock.uptimeMillis()
            if (now - lastHapticAt > 24L) {
                lastHapticAt = now
                root?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
        if (prefs.soundEnabled) {
            try {
                audioManager?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 0.65f)
            } catch (_: Exception) {
                Unit
            }
        }
    }

    fun refreshShiftState() {
        updateShiftState()
    }

    fun captureClipboardNow() {
        captureClipboard()
    }

    fun pasteCurrentClipboard(): Boolean {
        val clip = readClipboard()
        if (clip == null) {
            Toast.makeText(this, R.string.clipboard_paste_failed, Toast.LENGTH_SHORT).show()
            return false
        }
        commitText(clip.text)
        if (!clip.sensitive) prefs.addClipboard(clip.text)
        return true
    }

    private fun updateEditorState(info: EditorInfo) {
        editorLayer = initialKeyboardLayer(info.inputType)
        passwordField = isPasswordInput(info.inputType)
        multiline = isMultilineInput(info.inputType)

        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val noAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        enterIcon = when {
            multiline || noAction -> SpecialIcon.ENTER
            action == EditorInfo.IME_ACTION_SEARCH -> SpecialIcon.SEARCH
            action == EditorInfo.IME_ACTION_SEND -> SpecialIcon.SEND
            action == EditorInfo.IME_ACTION_NEXT -> SpecialIcon.NEXT
            action == EditorInfo.IME_ACTION_DONE -> SpecialIcon.DONE
            action == EditorInfo.IME_ACTION_GO -> SpecialIcon.NEXT
            else -> SpecialIcon.ENTER
        }
    }

    private fun isMultilineInput(inputType: Int): Boolean {
        val inputClass = inputType and EditorInfo.TYPE_MASK_CLASS
        return inputClass == EditorInfo.TYPE_CLASS_TEXT &&
            (inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0
    }

    private fun isPasswordInput(inputType: Int): Boolean {
        val inputClass = inputType and EditorInfo.TYPE_MASK_CLASS
        val variation = inputType and EditorInfo.TYPE_MASK_VARIATION
        return when (inputClass) {
            EditorInfo.TYPE_CLASS_TEXT -> variation == EditorInfo.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == EditorInfo.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == EditorInfo.TYPE_TEXT_VARIATION_WEB_PASSWORD
            EditorInfo.TYPE_CLASS_NUMBER -> variation == EditorInfo.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    private fun updateShiftState() {
        val ic = currentInputConnection ?: return
        val caps = try {
            prefs.autoCapitalize && ic.getCursorCapsMode(
                EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES or
                    EditorInfo.TYPE_TEXT_FLAG_CAP_WORDS,
            ) != 0
        } catch (_: Exception) {
            false
        }
        root?.updateAutoShift(caps)
    }

    private fun scheduleShiftUpdate() {
        handler.removeCallbacks(capsRunnable)
        handler.postDelayed(capsRunnable, 20L)
    }

    private fun startClipboardListener() {
        if (clipboardListening || passwordField) return
        try {
            clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
            clipboardListening = true
        } catch (_: Exception) {
            clipboardListening = false
        }
    }

    private fun stopClipboardListener() {
        if (!clipboardListening) return
        try {
            clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        } catch (_: Exception) {
            Unit
        }
        clipboardListening = false
    }

    private fun captureClipboard() {
        if (passwordField) return
        val clip = readClipboard() ?: return
        if (clip.sensitive) return
        prefs.addClipboard(clip.text)
        root?.onClipboardChanged()
    }

    private data class ClipboardText(val text: String, val sensitive: Boolean)

    private fun readClipboard(): ClipboardText? {
        if (passwordField) return null
        return try {
            val clip = clipboardManager?.primaryClip ?: return null
            if (clip.itemCount == 0) return null
            val text = clip.getItemAt(0).coerceToText(this)?.toString()?.takeIf { it.isNotBlank() }
                ?: return null
            val sensitive = isSensitiveClip(clip.description)
            ClipboardText(text, sensitive)
        } catch (_: Exception) {
            null
        }
    }
}

internal const val EXTRA_IS_SENSITIVE_COMPAT = "android.content.extra.IS_SENSITIVE"

internal fun isSensitiveClip(description: ClipDescription?): Boolean {
    val extras = description?.extras ?: return false
    val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ClipDescription.EXTRA_IS_SENSITIVE
    } else {
        EXTRA_IS_SENSITIVE_COMPAT
    }
    return extras.getBoolean(key, false)
}

internal fun shouldReplaceSpaceWithPeriod(beforeCursor: CharSequence?): Boolean {
    if (beforeCursor?.length != 2 || beforeCursor[1] != ' ') return false
    val preceding = beforeCursor[0]
    return !preceding.isWhitespace() && preceding !in ".!?;:؟؛…"
}
