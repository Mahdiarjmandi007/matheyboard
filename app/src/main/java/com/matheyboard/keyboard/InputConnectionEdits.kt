package com.matheyboard.keyboard

import android.view.inputmethod.InputConnection

internal fun deleteBeforeCursor(connection: InputConnection, count: Int, fallback: () -> Unit) {
    if (count <= 0 || !connection.deleteSurroundingText(count, 0)) fallback()
}
