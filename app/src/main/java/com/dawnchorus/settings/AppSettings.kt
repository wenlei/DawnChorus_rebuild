package com.dawnchorus.settings

import android.content.Context
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    ZH("zh"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class BranchTheme(val code: String) {
    INK("ink"),
    WATERCOLOR("watercolor");

    companion object {
        fun fromCode(code: String?): BranchTheme =
            entries.firstOrNull { it.code == code } ?: INK
    }
}

object AppSettings {

    private const val PREF_NAME = "dawn_chorus_settings_v1"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_BRANCH_THEME = "branch_theme"
    private const val KEY_USE_24H = "use_24h"
    private const val KEY_SNOOZE_MINUTES = "snooze_minutes"
    private const val KEY_RAMP_SECONDS = "ramp_seconds"
    private const val KEY_SHAKE_TO_SNOOZE = "shake_to_snooze"
    private const val KEY_AUTO_UPDATE = "auto_update_enabled"
    private const val KEY_LAST_UPDATE_CHECK = "last_update_check_ms"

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

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getLanguage(context: Context): AppLanguage =
        AppLanguage.fromCode(prefs(context).getString(KEY_LANGUAGE, AppLanguage.SYSTEM.code))

    fun setLanguage(context: Context, lang: AppLanguage) {
        prefs(context).edit().putString(KEY_LANGUAGE, lang.code).apply()
        notifyListeners()
    }

    fun getBranchTheme(context: Context): BranchTheme =
        BranchTheme.fromCode(prefs(context).getString(KEY_BRANCH_THEME, BranchTheme.INK.code))

    fun setBranchTheme(context: Context, theme: BranchTheme) {
        prefs(context).edit().putString(KEY_BRANCH_THEME, theme.code).apply()
        notifyListeners()
    }

    fun isInkBranchTheme(context: Context): Boolean =
        getBranchTheme(context) == BranchTheme.INK

    fun themedDrawableName(context: Context, baseName: String): String =
        if (isInkBranchTheme(context)) "${baseName}_ink" else baseName

    fun themedBranchSegmentDrawable(context: Context, segmentIndex: Int): String =
        if (isInkBranchTheme(context)) "ui_branches_ink_${(segmentIndex % 4) + 1}" else "ui_branches"

    fun isChinese(context: Context): Boolean {
        return when (getLanguage(context)) {
            AppLanguage.ZH -> true
            AppLanguage.EN -> false
            AppLanguage.SYSTEM -> Locale.getDefault().language.lowercase(Locale.ROOT).startsWith("zh")
        }
    }

    fun is24Hour(context: Context): Boolean =
        prefs(context).getBoolean(KEY_USE_24H, false)

    fun set24Hour(context: Context, use24h: Boolean) {
        prefs(context).edit().putBoolean(KEY_USE_24H, use24h).apply()
        notifyListeners()
    }

    fun getSnoozeMinutes(context: Context): Int =
        prefs(context).getInt(KEY_SNOOZE_MINUTES, 10).coerceIn(1, 30)

    fun setSnoozeMinutes(context: Context, minutes: Int) {
        prefs(context).edit().putInt(KEY_SNOOZE_MINUTES, minutes).apply()
        notifyListeners()
    }

    fun getRampSeconds(context: Context): Int =
        prefs(context).getInt(KEY_RAMP_SECONDS, 45).coerceIn(10, 120)

    fun setRampSeconds(context: Context, seconds: Int) {
        prefs(context).edit().putInt(KEY_RAMP_SECONDS, seconds).apply()
        notifyListeners()
    }

    fun isShakeToSnooze(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHAKE_TO_SNOOZE, true)

    fun setShakeToSnooze(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHAKE_TO_SNOOZE, enabled).apply()
        notifyListeners()
    }

    fun isAutoUpdateEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_UPDATE, true)

    fun setAutoUpdateEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_UPDATE, enabled).apply()
        notifyListeners()
    }

    fun getLastUpdateCheckMillis(context: Context): Long =
        prefs(context).getLong(KEY_LAST_UPDATE_CHECK, 0L)

    fun setLastUpdateCheckMillis(context: Context, millis: Long) {
        prefs(context).edit().putLong(KEY_LAST_UPDATE_CHECK, millis).apply()
    }
}
