package com.dawnchorus.model

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import com.dawnchorus.settings.AppSettings

data class TimeStrings(
    val hourString: String,
    val minuteString: String,
    val periodString: String
)

data class AlarmItem(
    val id: Int,
    val hour: Int = 8,
    val minute: Int = 30,
    val on: Boolean = true,
    val label: String = "",
    val repeats: Boolean = false,
    // Index 0 = Monday .. Index 6 = Sunday
    val days: List<Boolean> = listOf(true, true, true, true, true, true, true),
    val chorusUuids: List<String> = emptyList(),
    val notificationTimeMillis: Long? = null,
    val snoozed: Boolean = false,
    val snoozeHour: Int? = null,
    val snoozeMinute: Int? = null,
    val snoozeTimeMillis: Long? = null,
    val sounding: Boolean = false,
    val highlighted: Boolean = false
) {
    val chorusBirds: List<Bird>
        get() = BirdCatalog.resolveBirds(chorusUuids)

    companion object {
        fun getTimeStrings(hour: Int, minute: Int, use24Hour: Boolean = false): TimeStrings {
            val mStr = if (minute < 10) "0$minute" else "$minute"
            if (use24Hour) {
                val hStr = if (hour < 10) "0$hour" else "$hour"
                return TimeStrings(hStr, mStr, "")
            }
            val (hStr, period) = when {
                hour == 0 -> "12" to "am"
                hour < 12 -> "$hour" to "am"
                hour == 12 -> "12" to "pm"
                else -> "${hour - 12}" to "pm"
            }
            return TimeStrings(hStr, mStr, period)
        }

        fun formatPlainTime(context: Context, hour: Int, minute: Int): String {
            val ts = getTimeStrings(hour, minute, AppSettings.is24Hour(context))
            return if (ts.periodString.isEmpty()) {
                "${ts.hourString}:${ts.minuteString}"
            } else {
                "${ts.hourString}:${ts.minuteString} ${ts.periodString}"
            }
        }

        fun formatSpannableTime(context: Context, hour: Int, minute: Int, amPmSizeSp: Int): CharSequence {
            val ts = getTimeStrings(hour, minute, AppSettings.is24Hour(context))
            if (ts.periodString.isEmpty()) {
                return "${ts.hourString}:${ts.minuteString}"
            }
            return SpannableStringBuilder("${ts.hourString}:${ts.minuteString} ${ts.periodString}").apply {
                val amPmStart = length - ts.periodString.length - 1
                setSpan(
                    AbsoluteSizeSpan(amPmSizeSp, true),
                    amPmStart,
                    length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        fun formatLabel(label: String): String =
            if (label.length > 25) label.substring(0, 25) + "..." else label

        fun formatLabelLong(label: String): String =
            if (label.length > 40) label.substring(0, 40) + "..." else label
    }
}
