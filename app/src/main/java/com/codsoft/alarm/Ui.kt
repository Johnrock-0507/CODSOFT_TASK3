package com.codsoft.alarm

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

val ACCENT = Color.parseColor("#7C6CFF")
val ACCENT_END = Color.parseColor("#C06CF0")
val PAGE = Color.parseColor("#0B1026")
val SURFACE = Color.parseColor("#18203F")
val INK = Color.parseColor("#F4F5FF")
val MUTED = Color.parseColor("#9AA3C7")
val LINE = Color.parseColor("#2E3964")
val DANGER = Color.parseColor("#FF7A90")

val MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
val THIN: Typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun Context.rounded(fill: Int, radius: Int = 20, stroke: Int? = null): GradientDrawable =
    GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

fun Context.gradient(from: Int, to: Int, radius: Int = 0): GradientDrawable =
    GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(from, to))
        .apply { cornerRadius = dp(radius).toFloat() }

fun Context.column(padding: Int = 16): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    setPadding(dp(padding), dp(padding), dp(padding), dp(padding))
}

fun Context.card(): LinearLayout = column(18).apply {
    background = rounded(SURFACE)
    elevation = dp(3).toFloat()
}

fun Context.label(value: CharSequence, size: Float = 16f, color: Int = INK): TextView =
    TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        setPadding(0, dp(3), 0, dp(3))
    }

fun Context.button(value: String, primary: Boolean = true, tint: Int = ACCENT, onClick: (View) -> Unit): Button =
    Button(this).apply {
        text = value
        textSize = 15f
        isAllCaps = false
        typeface = MEDIUM
        stateListAnimator = null
        minHeight = dp(52)
        setPadding(dp(14), dp(8), dp(14), dp(8))
        setTextColor(if (primary) Color.WHITE else tint)
        val shape = if (primary) gradient(tint, if (tint == ACCENT) ACCENT_END else tint, 26)
        else rounded(Color.TRANSPARENT, 26, tint)
        background = RippleDrawable(ColorStateList.valueOf(Color.argb(60, 128, 128, 128)), shape, rounded(Color.WHITE, 26))
        setOnClickListener(onClick)
    }

fun Context.input(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText =
    EditText(this).apply {
        hint = hintText
        inputType = type
        textSize = 16f
        setTextColor(INK)
        setHintTextColor(MUTED)
        background = rounded(PAGE, 14, LINE)
        setPadding(dp(16), dp(15), dp(16), dp(15))
    }

fun LinearLayout.add(view: View, top: Int = 12) {
    addView(view, LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = context.dp(top) })
}

/** Puts views side by side with equal widths. */
fun Context.row(vararg views: View): LinearLayout = LinearLayout(this).apply {
    views.forEachIndexed { i, view ->
        addView(view, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            .apply { if (i > 0) marginStart = dp(8) })
    }
}
