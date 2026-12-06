package com.matheyboard.keyboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object Dialogs {

    fun showHelp(context: Context) {
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.setup_help_title)
            .setMessage(R.string.setup_help_message)
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    fun openGithub(context: Context) {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://github.com/Mahdiarjmandi007/matheyboard"),
        )
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.format_error_no_app, Toast.LENGTH_SHORT).show()
        }
    }
}
