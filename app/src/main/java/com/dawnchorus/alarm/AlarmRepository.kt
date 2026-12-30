package com.dawnchorus.alarm

import android.content.Context
import com.dawnchorus.model.AlarmItem
import com.dawnchorus.model.BirdCatalog
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.concurrent.CopyOnWriteArraySet

object AlarmRepository {

    private const val PREF_NAME = "dawn_chorus_alarms_v2"
    private const val KEY_ALARMS = "alarms_json"
    private const val KEY_NEXT_ID = "next_alarm_id"

    private val gson = Gson()
    private val listeners = CopyOnWriteArraySet<() -> Unit>()

    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        listeners.forEach { it.invoke() }
    }

    @Synchronized
    fun getAlarms(context: Context): List<AlarmItem> {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_ALARMS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<AlarmItem>>() {}.type
            val parsed: List<AlarmItem> = gson.fromJson(json, type) ?: emptyList()
            sortAlarms(parsed)
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun getAlarmById(context: Context, id: Int): AlarmItem? =
        getAlarms(context).firstOrNull { it.id == id }

    @Synchronized
    fun createNewDraftAlarm(context: Context): AlarmItem {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val nextId = prefs.getInt(KEY_NEXT_ID, 1)
        prefs.edit().putInt(KEY_NEXT_ID, nextId + 1).apply()
        val randomBirds = BirdCatalog.randomBirds(3).map { it.uuid }
        return AlarmItem(
            id = nextId,
            hour = 8,
            minute = 30,
            on = true,
            label = "",
            repeats = false,
            days = listOf(true, true, true, true, true, true, true),
            chorusUuids = randomBirds
        )
    }

    @Synchronized
    fun saveAlarms(context: Context, alarms: List<AlarmItem>) {
        val sorted = sortAlarms(alarms)
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ALARMS, gson.toJson(sorted)).commit()
        notifyListeners()
    }

    @Synchronized
    fun upsertAndSchedule(context: Context, alarm: AlarmItem): AlarmItem {
        AlarmScheduler.cancel(context, alarm.id)
        val updated = if (alarm.on) {
            if (alarm.snoozed && alarm.snoozeTimeMillis != null && alarm.snoozeTimeMillis > System.currentTimeMillis()) {
                AlarmScheduler.scheduleExactAt(context, alarm.id, alarm.snoozeTimeMillis)
                alarm
            } else {
                val triggerAt = AlarmScheduler.computeNextTriggerMillis(alarm)
                if (triggerAt != null) {
                    AlarmScheduler.scheduleExactAt(context, alarm.id, triggerAt)
                    alarm.copy(
                        notificationTimeMillis = triggerAt,
                        snoozed = false,
                        snoozeHour = null,
                        snoozeMinute = null,
                        snoozeTimeMillis = null
                    )
                } else {
                    alarm.copy(on = false, notificationTimeMillis = null)
                }
            }
        } else {
            alarm.copy(
                sounding = false,
                snoozed = false,
                snoozeHour = null,
                snoozeMinute = null,
                snoozeTimeMillis = null,
                notificationTimeMillis = null
            )
        }

        val current = getAlarms(context).toMutableList()
        val idx = current.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            current[idx] = updated
        } else {
            current.add(updated)
        }
        saveAlarms(context, current)
        return updated
    }

    @Synchronized
    fun deleteAlarm(context: Context, alarmId: Int) {
        AlarmScheduler.cancel(context, alarmId)
        val remaining = getAlarms(context).filter { it.id != alarmId }
        saveAlarms(context, remaining)
    }

    fun sortAlarms(list: List<AlarmItem>): List<AlarmItem> =
        list.sortedWith(compareBy<AlarmItem> { it.hour }.thenBy { it.minute }.thenBy { it.id })
}
