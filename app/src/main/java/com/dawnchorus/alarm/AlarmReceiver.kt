package com.dawnchorus.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.dawnchorus.MainActivity

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        if (alarmId == -1 && action == AlarmScheduler.ACTION_ALARM_TRIGGER) return

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val cpuWakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "dawnchorus:alarm_receiver_cpu"
        ).apply {
            setReferenceCounted(false)
            acquire(15_000L)
        }

        if (action == AlarmScheduler.ACTION_ALARM_TRIGGER) {
            // Physically wake the screen immediately from lockscreen / deep sleep on ColorOS & AOSP
            @Suppress("DEPRECATION")
            runCatching {
                pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "dawnchorus:alarm_receiver_screen"
                ).apply {
                    setReferenceCounted(false)
                    acquire(15_000L)
                }
            }
        }

        val serviceIntent = Intent(context, AlarmPlaybackService::class.java).apply {
            this.action = action
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }

        try {
            if (action == AlarmScheduler.ACTION_ALARM_TRIGGER) {
                ContextCompat.startForegroundService(context, serviceIntent)

                // Direct activity popup during AlarmClock temporary BAL allowlist / SYSTEM_ALERT_WINDOW exemption
                val ringActivityIntent = Intent(context, MainActivity::class.java).apply {
                    this.action = AlarmScheduler.ACTION_ALARM_TRIGGER
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    )
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_FROM_ALARM_TRIGGER, true)
                }
                runCatching {
                    val opts = AlarmScheduler.senderBalBundle()
                    if (opts != null) {
                        context.startActivity(ringActivityIntent, opts)
                    } else {
                        context.startActivity(ringActivityIntent)
                    }
                }
            } else {
                context.startService(serviceIntent)
            }
        } catch (_: Exception) {
            if (cpuWakeLock.isHeld) cpuWakeLock.release()
        }
    }
}
