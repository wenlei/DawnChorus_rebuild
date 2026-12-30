package com.dawnchorus.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        if (alarmId == -1 && action == AlarmScheduler.ACTION_ALARM_TRIGGER) return

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "dawnchorus:alarm_receiver_wakelock"
        ).apply {
            setReferenceCounted(false)
            acquire(10_000L)
        }

        val serviceIntent = Intent(context, AlarmPlaybackService::class.java).apply {
            this.action = action
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }

        try {
            if (action == AlarmScheduler.ACTION_ALARM_TRIGGER) {
                ContextCompat.startForegroundService(context, serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (_: Exception) {
            if (wakeLock.isHeld) wakeLock.release()
        }
    }
}
