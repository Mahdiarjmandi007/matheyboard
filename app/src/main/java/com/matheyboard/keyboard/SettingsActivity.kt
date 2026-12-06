package com.matheyboard.keyboard

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var themeGroup: MaterialButtonToggleGroup
    private lateinit var heightGroup: MaterialButtonToggleGroup
    private val swatches = mutableListOf<Pair<TextView, Int>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        themeGroup = findViewById(R.id.themeGroup)
        heightGroup = findViewById(R.id.heightGroup)

        setupTheme()
        setupAccents()
        setupTypingRows()
        setupHeight()
        setupSetupCard()
        setupAbout()
    }

    override fun onResume() {
        super.onResume()
        refreshSetupStatus()
    }

    private fun setupTheme() {
        val checked = when (prefs.themeMode) {
            "dark" -> R.id.themeDark
            "system" -> R.id.themeSystem
            else -> R.id.themeLight
        }
        themeGroup.check(checked)
        themeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            prefs.themeMode = when (checkedId) {
                R.id.themeDark -> "dark"
                R.id.themeSystem -> "system"
                else -> "light"
            }
        }
    }

    private fun setupHeight() {
        val checked = when (prefs.keyboardHeight) {
            "compact" -> R.id.heightCompact
            "tall" -> R.id.heightTall
            else -> R.id.heightNormal
        }
        heightGroup.check(checked)
        heightGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            prefs.keyboardHeight = when (checkedId) {
                R.id.heightCompact -> "compact"
                R.id.heightTall -> "tall"
                else -> "normal"
            }
        }
    }

    private fun setupAccents() {
        val row = findViewById<LinearLayout>(R.id.accentRow)
        row.removeAllViews()
        swatches.clear()

        val accents = listOf(
            R.string.accent_blue to 0xFF2F6BFF.toInt(),
            R.string.accent_violet to 0xFF7C4DFF.toInt(),
            R.string.accent_teal to 0xFF00A38A.toInt(),
            R.string.accent_orange to 0xFFF57C00.toInt(),
            R.string.accent_rose to 0xFFE5487C.toInt(),
            R.string.accent_graphite to 0xFF4B5563.toInt(),
        )

        accents.forEach { (nameRes, colorValue) ->
            val swatch = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(38)).apply {
                    weight = 1f
                    marginStart = dp(3)
                    marginEnd = dp(3)
                }
                gravity = Gravity.CENTER
                background = rippleCircle(
                    colorValue,
                    ColorUtils.setAlphaComponent(Color.WHITE, 110),
                )
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                contentDescription = getString(nameRes)
                setOnClickListener {
                    prefs.accentColor = colorValue
                    updateAccentSwatches()
                }
            }
            row.addView(swatch)
            swatches.add(swatch to colorValue)
        }
        updateAccentSwatches()
    }

    private fun updateAccentSwatches() {
        swatches.forEach { (swatch, colorValue) ->
            val selected = colorValue == prefs.accentColor
            swatch.text = if (selected) "✓" else ""
            swatch.setTextColor(
                if (ColorUtils.calculateLuminance(colorValue) > 0.6) Color.BLACK else Color.WHITE,
            )
        }
    }

    private fun setupTypingRows() {
        val container = findViewById<LinearLayout>(R.id.typingContainer)
        container.removeAllViews()

        addSwitchRow(
            container,
            R.string.sound,
            R.string.sound_desc,
            prefs.soundEnabled,
        ) { prefs.soundEnabled = it }

        addSwitchRow(
            container,
            R.string.haptics,
            R.string.haptics_desc,
            prefs.hapticsEnabled,
        ) { prefs.hapticsEnabled = it }

        addSwitchRow(
            container,
            R.string.key_preview,
            R.string.key_preview_desc,
            prefs.keyPreviewEnabled,
        ) { prefs.keyPreviewEnabled = it }

        addSwitchRow(
            container,
            R.string.number_row,
            R.string.number_row_desc,
            prefs.numberRow,
        ) { prefs.numberRow = it }

        addSwitchRow(
            container,
            R.string.auto_capitalize,
            R.string.auto_capitalize_desc,
            prefs.autoCapitalize,
        ) { prefs.autoCapitalize = it }

        addSwitchRow(
            container,
            R.string.double_space_period,
            R.string.double_space_period_desc,
            prefs.doubleSpacePeriod,
            addDivider = false,
        ) { prefs.doubleSpacePeriod = it }
    }

    private fun addSwitchRow(
        container: LinearLayout,
        titleRes: Int,
        descriptionRes: Int,
        checked: Boolean,
        addDivider: Boolean = true,
        onChange: (Boolean) -> Unit,
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }

        val textColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textColumn.addView(
            TextView(this).apply {
                setText(titleRes)
                textSize = 14f
                setTextColor(color(R.color.text_primary))
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            },
        )
        textColumn.addView(
            TextView(this).apply {
                setText(descriptionRes)
                textSize = 11.5f
                setTextColor(color(R.color.text_secondary))
                setPadding(0, dp(2), 0, 0)
            },
        )

        row.addView(
            textColumn,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )

        val switch = MaterialSwitch(this).apply {
            isChecked = checked
            contentDescription = getString(titleRes)
            setOnCheckedChangeListener { _, value -> onChange(value) }
        }
        row.addView(
            switch,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { marginStart = dp(12) },
        )

        container.addView(row)

        if (addDivider) {
            val divider = View(this).apply {
                setBackgroundColor(color(R.color.divider))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(1),
                ).apply {
                    marginStart = dp(18)
                    marginEnd = dp(18)
                }
            }
            container.addView(divider)
        }
    }

    private fun setupSetupCard() {
        findViewById<MaterialButton>(R.id.btnEnableSettings).setOnClickListener {
            ImeSetup.openEnableSettings(this)
        }
        findViewById<MaterialButton>(R.id.btnSelectSettings).setOnClickListener {
            if (ImeSetup.isEnabled(this)) {
                ImeSetup.showPicker(this)
            } else {
                Toast.makeText(this, R.string.enable_first, Toast.LENGTH_LONG).show()
                ImeSetup.openEnableSettings(this)
            }
        }
        refreshSetupStatus()
    }

    private fun refreshSetupStatus() {
        val enabled = ImeSetup.isEnabled(this)
        val selected = ImeSetup.isSelected(this)

        findViewById<TextView>(R.id.statusEnabled).applyStatusBadge(
            enabled,
            getString(
                if (enabled) R.string.enabled_keyboard_status
                else R.string.disabled_keyboard_status,
            ),
        )
        findViewById<TextView>(R.id.statusSelected).applyStatusBadge(
            selected,
            getString(
                if (selected) R.string.selected_keyboard_status
                else R.string.not_selected_keyboard_status,
            ),
        )

        findViewById<MaterialButton>(R.id.btnEnableSettings).text =
            getString(if (enabled) R.string.enabled else R.string.enable_keyboard)
        findViewById<MaterialButton>(R.id.btnSelectSettings).text =
            getString(if (selected) R.string.selected else R.string.select_keyboard)
    }

    private fun setupAbout() {
        findViewById<TextView>(R.id.aboutVersion).text =
            "${getString(R.string.version_label)} ${BuildConfig.VERSION_NAME}"
        findViewById<MaterialButton>(R.id.btnSource).setOnClickListener {
            Dialogs.openGithub(this)
        }
        findViewById<MaterialButton>(R.id.btnHelpSettings).setOnClickListener {
            Dialogs.showHelp(this)
        }
    }
}
