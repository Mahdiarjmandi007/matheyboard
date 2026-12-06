package com.matheyboard.keyboard

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

/** Helpers shared by the onboarding screen and the settings screen. */
object ImeSetup {

    fun isEnabled(context: Context): Boolean {
        val imm = context.getSystemService(InputMethodManager::class.java) ?: return false
        return imm.enabledInputMethodList.any { it.packageName == context.packageName }
    }

    fun isSelected(context: Context): Boolean {
        val selected = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD,
        ) ?: return false
        return selected.startsWith(context.packageName + "/") ||
            selected == ComponentName(context, MathKeyboardService::class.java).flattenToString()
    }

    fun openEnableSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun showPicker(context: Context) {
        val imm = context.getSystemService(InputMethodManager::class.java) ?: return
        imm.showInputMethodPicker()
    }
}
