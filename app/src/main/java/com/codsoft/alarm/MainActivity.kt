package com.codsoft.alarm

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private lateinit var store: AlarmStore
    private lateinit var list: LinearLayout
    private lateinit var nextView: TextView
    private var toneFor = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = AlarmStore(this)
        toneFor = savedInstanceState?.getInt("toneFor", -1) ?: -1
        val root = column(0).apply { background = gradient(Color.parseColor("#1B1450"), PAGE) }

        val hero = column(20).apply { gravity = Gravity.CENTER_HORIZONTAL }
        hero.addView(TextClock(this).apply {
            format12Hour = "h:mm"; format24Hour = "HH:mm"
            textSize = 84f; typeface = THIN; setTextColor(INK); gravity = Gravity.CENTER
        })
        hero.addView(TextClock(this).apply {
            format12Hour = "EEEE, d MMMM  •  a"; format24Hour = "EEEE, d MMMM"
            textSize = 16f; setTextColor(MUTED); gravity = Gravity.CENTER
        })
        nextView = label("", 14f, INK).apply {
            gravity = Gravity.CENTER
            background = rounded(SURFACE, 20, LINE)
            setPadding(dp(18), dp(9), dp(18), dp(9))
        }
        hero.addView(nextView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(14) })
        root.addView(hero)

        list = column(16)
        root.addView(ScrollView(this).apply { addView(list) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val bottom = column(16)
        bottom.add(button("+  New alarm") { pickTime(null) }, 0)
        root.addView(bottom)
        setContentView(root)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        if (AlarmService.ringing) startActivity(Intent(this, RingActivity::class.java))
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("toneFor", toneFor)
    }

    private fun pickTime(existing: Alarm?) {
        val now = ZonedDateTime.now().plusMinutes(1)
        TimePickerDialog(this, { _, h, m ->
            val alarm = existing?.copy(hour = h, minute = m, enabled = true) ?: Alarm(store.nextId(), h, m)
            enable(alarm)
        }, existing?.hour ?: now.hour, existing?.minute ?: now.minute, false).show()
    }

    private fun enable(alarm: Alarm) {
        store.upsert(alarm.copy(enabled = true))
        Scheduler.cancel(this, alarm.id)
        Scheduler.schedule(this, alarm)
        val now = ZonedDateTime.now()
        val minutes = (Duration.between(now, nextTrigger(now, alarm.hour, alarm.minute)).seconds + 59) / 60
        Toast.makeText(this, "Rings in ${minutes / 60} h ${minutes % 60} min", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun clockText(hour: Int, minute: Int): String =
        LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern("h:mm a"))

    private fun render() {
        list.removeAllViews()
        val alarms = store.all()
        val now = ZonedDateTime.now()
        val next = alarms.filter { it.enabled }.minByOrNull { nextTrigger(now, it.hour, it.minute).toEpochSecond() }
        nextView.text = if (next == null) "No active alarms" else "⏰  Next alarm at ${clockText(next.hour, next.minute)}"
        if (alarms.isEmpty()) {
            val empty = card()
            empty.addView(label("☾  All quiet", 22f).apply { gravity = Gravity.CENTER })
            empty.addView(label("Add an alarm to get started.", 14f, MUTED).apply { gravity = Gravity.CENTER })
            list.add(empty, 0)
        }
        alarms.forEach { alarm ->
            val card = card()
            val toggle = Switch(this).apply {
                text = clockText(alarm.hour, alarm.minute)
                textSize = 36f
                typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
                setTextColor(if (alarm.enabled) INK else MUTED)
                isChecked = alarm.enabled
                val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
                thumbTintList = ColorStateList(states, intArrayOf(ACCENT, MUTED))
                trackTintList = ColorStateList(states, intArrayOf(ACCENT_END, LINE))
                setOnCheckedChangeListener { _, on ->
                    list.post {
                        if (on) enable(alarm)
                        else {
                            Scheduler.cancel(this@MainActivity, alarm.id)
                            store.upsert(alarm.copy(enabled = false))
                            render()
                        }
                    }
                }
            }
            card.addView(toggle)
            val repeat = if (alarm.daily) "Every day" else "Once"
            val state = if (alarm.enabled) repeat else "Off  •  $repeat"
            card.add(label(if (alarm.name.isEmpty()) state else "${alarm.name}  •  $state", 13f, MUTED), 0)
            card.add(row(
                button("Edit", false, INK) { pickTime(store.find(alarm.id)) },
                button("Tone", false, INK) { pickTone(alarm) },
                button("Delete", false, DANGER) {
                    Scheduler.cancel(this, alarm.id); store.delete(alarm.id); render()
                }
            ))
            card.add(row(
                button("Name", false, INK) { rename(alarm.id) },
                button(if (alarm.daily) "Repeat: daily" else "Repeat: once", false, ACCENT_END) {
                    store.find(alarm.id)?.let { store.upsert(it.copy(daily = !it.daily)) }
                    render()
                }
            ), 8)
            list.add(card)
        }
    }

    private fun rename(id: Int) {
        val alarm = store.find(id) ?: return
        val field = EditText(this).apply { setText(alarm.name); hint = "e.g. Morning class"; setSingleLine() }
        AlertDialog.Builder(this).setTitle("Alarm name").setView(field)
            .setPositiveButton("Save") { _, _ ->
                store.find(id)?.let { store.upsert(it.copy(name = field.text.toString().trim())) }
                render()
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun pickTone(alarm: Alarm) {
        toneFor = alarm.id
        val current = if (alarm.tone.isEmpty()) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        else Uri.parse(alarm.tone)
        startActivityForResult(Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current), 2)
    }

    @Deprecated("Framework Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 2 || resultCode != RESULT_OK) return
        @Suppress("DEPRECATION")
        val uri = data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI) ?: return
        store.find(toneFor)?.let { store.upsert(it.copy(tone = uri.toString())) }
        Toast.makeText(this, "Alarm tone saved", Toast.LENGTH_SHORT).show()
        render()
    }
}
