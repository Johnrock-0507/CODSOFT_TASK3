package com.codsoft.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("id", -1)
        val store = AlarmStore(context)
        val alarm = store.find(id) ?: return
        // A daily alarm is booked again; a one-time alarm is switched off.
        if (alarm.daily) Scheduler.schedule(context, alarm) else store.upsert(alarm.copy(enabled = false))
        context.startForegroundService(Intent(context, AlarmService::class.java).putExtra("id", id))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AlarmStore(context).all().filter { it.enabled }.forEach { Scheduler.schedule(context, it) }
    }
}
