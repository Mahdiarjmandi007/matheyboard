package com.matheyboard.keyboard

import android.content.Context
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private lateinit var testInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        testInput = findViewById(R.id.testInput)
        val btnEnable = findViewById<MaterialButton>(R.id.btnEnable)
        val btnSelect = findViewById<MaterialButton>(R.id.btnSelect)
        val btnOpenKeyboard = findViewById<MaterialButton>(R.id.btnOpenKeyboard)

        btnEnable.setOnClickListener { ImeSetup.openEnableSettings(this) }

        btnSelect.setOnClickListener {
            if (ImeSetup.isEnabled(this)) {
                ImeSetup.showPicker(this)
            } else {
                Toast.makeText(this, R.string.enable_first, Toast.LENGTH_LONG).show()
                ImeSetup.openEnableSettings(this)
            }
        }

        btnOpenKeyboard.setOnClickListener {
            testInput.requestFocus()
            testInput.postDelayed({
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showSoftInput(testInput, InputMethodManager.SHOW_IMPLICIT)
            }, 140)
        }

        findViewById<MaterialButton>(R.id.btnSettings).setOnClickListener {
            startActivity(android.content.Intent(this, SettingsActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnHelp).setOnClickListener {
            Dialogs.showHelp(this)
        }

        findViewById<TextView>(R.id.versionText).text =
            getString(R.string.footer_version, BuildConfig.VERSION_NAME)
    }

    override fun onResume() {
        super.onResume()
        refreshSetupState()
    }

    private fun refreshSetupState() {
        val enabled = ImeSetup.isEnabled(this)
        val selected = ImeSetup.isSelected(this)

        findViewById<TextView>(R.id.stepEnableStatus).applyStatusBadge(
            enabled,
            getString(if (enabled) R.string.enabled else R.string.not_enabled),
        )
        findViewById<TextView>(R.id.stepSelectStatus).applyStatusBadge(
            selected,
            getString(if (selected) R.string.selected else R.string.not_selected),
        )

        findViewById<MaterialButton>(R.id.btnEnable).text =
            getString(if (enabled) R.string.enabled else R.string.enable_keyboard)
        findViewById<MaterialButton>(R.id.btnSelect).text =
            getString(if (selected) R.string.selected else R.string.select_keyboard)

        findViewById<TextView>(R.id.setupReady).isVisible = enabled && selected
    }
}
