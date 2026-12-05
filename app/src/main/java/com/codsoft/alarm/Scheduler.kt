package com.codsoft.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

object Scheduler {
    private const val SNOOZE_OFFSET = 100000
    const val SNOOZE_MINUTES = 5

    private fun operation(context: Context, id: Int, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(context, requestCode,
            Intent(context, AlarmReceiver::class.java).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun setAt(context: Context, millis: Long, operation: PendingIntent) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val show = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(millis, show), operation)
    }

    fun schedule(context: Context, alarm: Alarm) {
        val at = nextTrigger(ZonedDateTime.now(), alarm.hour, alarm.minute)
        setAt(context, at.toInstant().toEpochMilli(), operation(context, alarm.id, alarm.id))
    }

    fun snooze(context: Context, id: Int) {
        setAt(context, System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L,
            operation(context, id, id + SNOOZE_OFFSET))
    }

    fun cancel(context: Context, id: Int) {
        val manager = context.getSystemService(AlarmManager::class.java)
        manager.cancel(operation(context, id, id))
        manager.cancel(operation(context, id, id + SNOOZE_OFFSET))
    }
}
