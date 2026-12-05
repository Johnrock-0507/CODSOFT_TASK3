package com.codsoft.alarm

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextClock

class RingActivity : Activity() {
    private val stopped = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = column(32).apply {
            gravity = Gravity.CENTER
            background = gradient(Color.parseColor("#2A1B6B"), PAGE)
        }
        val bell = label("⏰", 64f).apply {
            gravity = Gravity.CENTER
            background = gradient(ACCENT, ACCENT_END, 80)
        }
        root.addView(bell, LinearLayout.LayoutParams(dp(160), dp(160)))
        ObjectAnimator.ofPropertyValuesHolder(bell,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.12f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.12f)
        ).apply {
            duration = 700
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
        root.add(TextClock(this).apply {
            format12Hour = "h:mm"; format24Hour = "HH:mm"
            textSize = 80f; typeface = THIN; setTextColor(INK); gravity = Gravity.CENTER
        }, 28)
        root.add(label(intent.getStringExtra("name")?.ifEmpty { null } ?: "Time to wake up", 20f, MUTED).apply { gravity = Gravity.CENTER }, 0)
        root.add(button("Snooze for ${Scheduler.SNOOZE_MINUTES} minutes", false, INK) { send(AlarmService.SNOOZE) }, 48)
        root.add(button("Dismiss") { send(AlarmService.DISMISS) })
        setContentView(root)
        val filter = IntentFilter(AlarmService.STOPPED)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(stopped, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(stopped, filter)
    }

    private fun send(action: String) {
        startService(Intent(this, AlarmService::class.java).setAction(action))
        finish()
    }

    override fun onDestroy() {
        unregisterReceiver(stopped)
        super.onDestroy()
    }
}
