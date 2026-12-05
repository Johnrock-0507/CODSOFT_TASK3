package com.codsoft.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.IBinder

class AlarmService : Service() {
    private var player: MediaPlayer? = null
    private var alarmId = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            SNOOZE -> {
                // Show the alarm as on while snoozing, so it can be switched off in the list.
                val store = AlarmStore(this)
                store.find(alarmId)?.let { store.upsert(it.copy(enabled = true)) }
                Scheduler.snooze(this, alarmId)
                finishRinging()
            }
            DISMISS -> finishRinging()
            else -> {
                alarmId = intent?.getIntExtra("id", -1) ?: -1
                ringing = true
                startForeground(1, notification())
                play(AlarmStore(this).find(alarmId)?.tone ?: "")
            }
        }
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        val channel = NotificationChannel("alarm", "Alarms", NotificationManager.IMPORTANCE_HIGH)
        channel.setSound(null, null)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val screen = PendingIntent.getActivity(this, 1,
            Intent(this, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("name", AlarmStore(this).find(alarmId)?.name ?: ""),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "alarm")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(AlarmStore(this).find(alarmId)?.name?.ifEmpty { "Alarm" } ?: "Alarm")
            .setContentText(AlarmStore(this).find(alarmId)?.timeText() ?: "Ringing")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .addAction(action("Snooze", SNOOZE, 2))
            .addAction(action("Dismiss", DISMISS, 3))
            .build()
    }

    private fun action(title: String, name: String, code: Int): Notification.Action {
        val pending = PendingIntent.getService(this, code,
            Intent(this, AlarmService::class.java).setAction(name),
            PendingIntent.FLAG_IMMUTABLE)
        return Notification.Action.Builder(null, title, pending).build()
    }

    private fun play(tone: String) {
        player?.release()
        val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val chosen = if (tone.isEmpty()) fallback else Uri.parse(tone)
        player = start(chosen) ?: start(fallback)
    }

    private fun start(uri: Uri): MediaPlayer? {
        val media = MediaPlayer()
        return try {
            media.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            media.setDataSource(this, uri)
            media.isLooping = true
            media.prepare()
            media.start()
            media
        } catch (e: Exception) {
            media.release()
            null
        }
    }

    private fun finishRinging() {
        sendBroadcast(Intent(STOPPED).setPackage(packageName))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        ringing = false
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        var ringing = false
            private set

        const val SNOOZE = "com.codsoft.alarm.SNOOZE"
        const val DISMISS = "com.codsoft.alarm.DISMISS"
        const val STOPPED = "com.codsoft.alarm.STOPPED"
    }
}
