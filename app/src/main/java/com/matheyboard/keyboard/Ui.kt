package com.matheyboard.keyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

fun Context.dp(value: Float): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

fun Context.dpF(value: Float): Float = value * resources.displayMetrics.density

// Convenience overloads for code inside custom views.
fun View.dp(value: Int): Int = context.dp(value)

fun View.dp(value: Float): Int = context.dp(value)

fun View.dpF(value: Float): Float = context.dpF(value)

fun View.rippleRounded(
    radiusDp: Float,
    fillColor: Int,
    rippleColor: Int? = null,
): Drawable = context.rippleRounded(radiusDp, fillColor, rippleColor)

fun View.rippleCircle(fillColor: Int, rippleColor: Int): Drawable =
    context.rippleCircle(fillColor, rippleColor)

fun Context.color(id: Int): Int = ContextCompat.getColor(this, id)

fun Context.rippleRounded(
    radiusDp: Float,
    fillColor: Int,
    rippleColor: Int? = null,
): Drawable {
    val shape = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(fillColor)
        cornerRadius = dpF(radiusDp)
    }
    return if (rippleColor != null) {
        RippleDrawable(ColorStateList.valueOf(rippleColor), shape, null)
    } else {
        shape
    }
}

fun Context.rippleCircle(fillColor: Int, rippleColor: Int): Drawable {
    val shape = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillColor)
    }
    return RippleDrawable(ColorStateList.valueOf(rippleColor), shape, null)
}

fun ImageButton.tintIcon(color: Int) {
    ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(color))
}

fun TextView.applyStatusBadge(ok: Boolean, text: String) {
    this.text = text
    setBackgroundResource(if (ok) R.drawable.bg_status_ok else R.drawable.bg_status_idle)
    setTextColor(context.color(if (ok) R.color.status_ok_text else R.color.status_idle_text))
}

fun Context.getTintedDrawable(resId: Int, color: Int): Drawable? =
    ContextCompat.getDrawable(this, resId)?.mutate()?.apply {
        setTint(color)
    }
