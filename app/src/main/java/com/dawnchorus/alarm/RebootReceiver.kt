package com.dawnchorus.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.dawnchorus.MainActivity
import com.dawnchorus.R
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings

class RebootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val now = System.currentTimeMillis()
        val alarms = AlarmRepository.getAlarms(context)
        if (alarms.isEmpty()) return

        val missedIds = mutableListOf<Int>()
        val updatedAlarms = alarms.map { alarm ->
            if (!alarm.on) {
                alarm
            } else {
                val expected = alarm.snoozeTimeMillis ?: alarm.notificationTimeMillis
                if (expected != null && expected <= now) {
                    missedIds.add(alarm.id)
                    if (alarm.repeats) {
                        val next = AlarmScheduler.computeNextTriggerMillis(alarm, now)
                        if (next != null) {
                            AlarmScheduler.scheduleExactAt(context, alarm.id, next)
                        }
                        alarm.copy(
                            snoozed = false,
                            snoozeHour = null,
                            snoozeMinute = null,
                            snoozeTimeMillis = null,
                            sounding = false,
                            highlighted = true,
                            notificationTimeMillis = next,
                            on = next != null
                        )
                    } else {
                        alarm.copy(
                            on = false,
                            snoozed = false,
                            snoozeHour = null,
                            snoozeMinute = null,
                            snoozeTimeMillis = null,
                            sounding = false,
                            highlighted = true,
                            notificationTimeMillis = null
                        )
                    }
                } else {
                    val target = expected ?: AlarmScheduler.computeNextTriggerMillis(alarm, now)
                    if (target != null) {
                        AlarmScheduler.scheduleExactAt(context, alarm.id, target)
                        alarm.copy(notificationTimeMillis = if (alarm.snoozed) alarm.notificationTimeMillis else target)
                    } else {
                        alarm.copy(on = false)
                    }
                }
            }
        }

        AlarmRepository.saveAlarms(context, updatedAlarms)
        if (missedIds.isNotEmpty()) {
            postMissedAlarmNotification(context, missedIds)
        }
    }

    companion object {
        private const val MISSED_CHANNEL_ID = "dawn_chorus_missed_alarms"

        fun postMissedAlarmNotification(context: Context, missedIds: List<Int>) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    MISSED_CHANNEL_ID,
                    if (AppSettings.isChinese(context)) "错过的闹钟提醒" else "Missed Alarms",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(channel)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(AlarmScheduler.EXTRA_MISSED_ALARM_IDS, missedIds.toIntArray())
            }
            val contentPending = PendingIntent.getActivity(
                context,
                9991,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, MISSED_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(AppStrings.missedAlarmTitle(context))
                .setContentText(AppStrings.missedAlarmBody(context))
                .setAutoCancel(true)
                .setContentIntent(contentPending)
                .build()

            runCatching { nm.notify(9991, notification) }
        }
    }
}
