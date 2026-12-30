package com.dawnchorus.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.dawnchorus.alarm.AlarmScheduler
import com.dawnchorus.settings.AppLanguage
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings
import com.dawnchorus.update.UpdateManager

class SettingsModalView(
    context: Context,
    private val onClose: () -> Unit,
    private val onRequestNotificationPermission: () -> Unit,
    private val onPreviewChorusAlarm: () -> Unit,
    private val onCheckForUpdates: () -> Unit
) : FrameLayout(context) {

    private val navBar: FrameLayout
    private val navTitleTv: TextView
    private val scrollView: ScrollView
    private val contentCol: LinearLayout

    init {
        setBackgroundColor(UiStyle.OFFWHITE)
        isClickable = true

        val bgIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            alpha = 0.75f
            setImageResource(UiStyle.drawableId(context, "ui_alarm_list_branches"))
        }
        addView(bgIv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val rootCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        navBar = FrameLayout(context).apply {
            setBackgroundColor(UiStyle.OFFWHITE)
        }
        val closeWrap = FrameLayout(context).apply {
            setPadding(UiStyle.dp(context, 18f), 0, UiStyle.dp(context, 18f), 0)
            setOnClickListener { onClose() }
            val xIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_cancel_button"))
                setColorFilter(UiStyle.GREEN)
            }
            addView(xIv, LayoutParams(UiStyle.dp(context, 18f), UiStyle.dp(context, 18f), Gravity.CENTER_VERTICAL))
        }
        navBar.addView(closeWrap, LayoutParams(UiStyle.dp(context, 72f), LayoutParams.MATCH_PARENT, Gravity.START))

        navTitleTv = TextView(context).apply {
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 21f
            gravity = Gravity.CENTER
        }
        navBar.addView(navTitleTv, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT, Gravity.CENTER))

        rootCol.addView(navBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 54f)))
        rootCol.addView(
            View(context).apply { setBackgroundColor(UiStyle.YELLOW) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 1.5f))
        )

        scrollView = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }
        contentCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val side = UiStyle.dp(context, 24f)
            setPadding(side, UiStyle.dp(context, 18f), side, UiStyle.dp(context, 42f))
        }
        scrollView.addView(contentCol, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        rootCol.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        addView(rootCol, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun setInsets(topInsetPx: Int, bottomInsetPx: Int) {
        navBar.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            UiStyle.dp(context, 54f) + topInsetPx
        )
        navBar.setPadding(0, topInsetPx, 0, 0)
        val side = UiStyle.dp(context, 24f)
        contentCol.setPadding(side, UiStyle.dp(context, 18f), side, UiStyle.dp(context, 42f) + bottomInsetPx)
    }

    fun open() {
        rebuildContent()
        alpha = 0f
        visibility = View.VISIBLE
        animate().alpha(1f).setDuration(180L).start()
    }

    fun rebuildContent() {
        navTitleTv.text = AppStrings.settingsTitle(context)
        contentCol.removeAllViews()

        // 1. Language selector
        val curLang = AppSettings.getLanguage(context)
        addSectionCard(
            title = AppStrings.sectionLanguage(context),
            options = listOf(
                Triple(AppStrings.langSystem(context), curLang == AppLanguage.SYSTEM) {
                    AppSettings.setLanguage(context, AppLanguage.SYSTEM)
                },
                Triple(AppStrings.langZh(), curLang == AppLanguage.ZH) {
                    AppSettings.setLanguage(context, AppLanguage.ZH)
                },
                Triple(AppStrings.langEn(), curLang == AppLanguage.EN) {
                    AppSettings.setLanguage(context, AppLanguage.EN)
                }
            )
        )

        // 2. Time Format (12h vs 24h)
        val is24 = AppSettings.is24Hour(context)
        addSectionCard(
            title = AppStrings.sectionTimeFormat(context),
            options = listOf(
                Triple(AppStrings.time12h(context), !is24) {
                    AppSettings.set24Hour(context, false)
                },
                Triple(AppStrings.time24h(context), is24) {
                    AppSettings.set24Hour(context, true)
                }
            )
        )

        // 3. Snooze Duration (5 / 10 / 15 min)
        val snoozeMins = AppSettings.getSnoozeMinutes(context)
        addSectionCard(
            title = AppStrings.sectionSnooze(context),
            options = listOf(5, 10, 15).map { mins ->
                Triple(AppStrings.minutesOption(context, mins), snoozeMins == mins) {
                    AppSettings.setSnoozeMinutes(context, mins)
                }
            }
        )

        // 4. Gentle Volume Ramp (30 / 45 / 60 sec)
        val rampSecs = AppSettings.getRampSeconds(context)
        addSectionCard(
            title = AppStrings.sectionRamp(context),
            options = listOf(30, 45, 60).map { secs ->
                Triple(AppStrings.secondsOption(context, secs), rampSecs == secs) {
                    AppSettings.setRampSeconds(context, secs)
                }
            }
        )

        // 5. Shake to Snooze
        val shakeOn = AppSettings.isShakeToSnooze(context)
        addSectionCard(
            title = AppStrings.sectionShake(context),
            options = listOf(
                Triple(AppStrings.enabledText(context), shakeOn) {
                    AppSettings.setShakeToSnooze(context, true)
                },
                Triple(AppStrings.disabledText(context), !shakeOn) {
                    AppSettings.setShakeToSnooze(context, false)
                }
            )
        )

        // 6. System Alarm Permissions status card
        addPermissionsSection()

        // 7. Version & Auto-Update card
        addVersionAndUpdateSection()

        // 8. Quick Test Chorus button
        val testBtn = TextView(context).apply {
            text = AppStrings.testChorusButton(context)
            typeface = UiStyle.serifRegular(context)
            textSize = 16f
            setTextColor(UiStyle.OFFWHITE)
            gravity = Gravity.CENTER
            background = UiStyle.roundedBg(UiStyle.OFFBLACK, 26f, context)
            elevation = UiStyle.dpF(context, 2f)
            setOnClickListener { onPreviewChorusAlarm() }
        }
        contentCol.addView(
            testBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                UiStyle.dp(context, 50f)
            ).apply {
                topMargin = UiStyle.dp(context, 4f)
            }
        )
    }

    private fun addSectionCard(
        title: String,
        options: List<Triple<String, Boolean, () -> Unit>>
    ) {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = UiStyle.roundedBg(UiStyle.OFFWHITE_TRANSPARENT, 4f, context, 1f, UiStyle.LIGHTGRAY)
            val pad = UiStyle.dp(context, 14f)
            setPadding(pad, pad, pad, pad)
        }

        card.addView(TextView(context).apply {
            text = title
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 16.5f
            setPadding(0, 0, 0, UiStyle.dp(context, 10f))
        })

        val pillTrack = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiStyle.roundedBg(UiStyle.LIGHTGRAY, 4f, context)
            val p = UiStyle.dp(context, 4f)
            setPadding(p, p, p, p)
        }

        options.forEachIndexed { idx, (label, active, onClick) ->
            val btn = TextView(context).apply {
                text = label
                typeface = if (active) UiStyle.serifRegular(context) else UiStyle.serifLight(context)
                textSize = 14.5f
                setTextColor(if (active) UiStyle.OFFWHITE else UiStyle.OFFBLACK)
                gravity = Gravity.CENTER
                background = if (active) UiStyle.roundedBg(UiStyle.GREEN, 3f, context) else null
                if (active) elevation = UiStyle.dpF(context, 1.5f)
                setPadding(UiStyle.dp(context, 6f), UiStyle.dp(context, 9f), UiStyle.dp(context, 6f), UiStyle.dp(context, 9f))
                setOnClickListener {
                    onClick()
                    rebuildContent()
                }
            }
            pillTrack.addView(
                btn,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx < options.lastIndex) rightMargin = UiStyle.dp(context, 4f)
                }
            )
        }

        card.addView(pillTrack, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        contentCol.addView(
            card,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiStyle.dp(context, 14f)
            }
        )
    }

    private fun addPermissionsSection() {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = UiStyle.roundedBg(UiStyle.OFFWHITE_TRANSPARENT, 4f, context, 1f, UiStyle.LIGHTGRAY)
            val pad = UiStyle.dp(context, 14f)
            setPadding(pad, pad, pad, pad)
        }

        card.addView(TextView(context).apply {
            text = AppStrings.sectionPermissions(context)
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 16.5f
            setPadding(0, 0, 0, UiStyle.dp(context, 8f))
        })

        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true

        val exactGranted = AlarmScheduler.canScheduleExactAlarms(context)
        val fullScreenGranted = AlarmScheduler.canUseFullScreenIntent(context)
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryUnrestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else true

        val rows = listOf(
            Triple(AppStrings.permNotifications(context), notifGranted) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    runCatching { context.startActivity(i) }.onFailure { onRequestNotificationPermission() }
                } else {
                    onRequestNotificationPermission()
                }
            },
            Triple(AppStrings.permExactAlarm(context), exactGranted) {
                AlarmScheduler.openExactAlarmSettings(context)
            },
            Triple(AppStrings.permFullScreen(context), fullScreenGranted) {
                AlarmScheduler.openFullScreenIntentSettings(context)
            },
            Triple(AppStrings.permBattery(context), batteryUnrestricted) {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                runCatching { context.startActivity(intent) }
            }
        )

        rows.forEachIndexed { idx, (name, ok, action) ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, UiStyle.dp(context, 9f), 0, UiStyle.dp(context, 9f))
                setOnClickListener { action() }
            }
            row.addView(TextView(context).apply {
                text = name
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 15f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(context).apply {
                text = if (ok) AppStrings.permGranted(context) else AppStrings.permConfigure(context)
                typeface = UiStyle.serifRegular(context)
                setTextColor(if (ok) UiStyle.GREEN else UiStyle.RED)
                textSize = 14.5f
            })
            card.addView(row)
            if (idx < rows.lastIndex) {
                card.addView(
                    View(context).apply { setBackgroundColor(UiStyle.LIGHTGRAY) },
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 1f))
                )
            }
        }

        contentCol.addView(
            card,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiStyle.dp(context, 14f)
            }
        )
    }

    private fun addVersionAndUpdateSection() {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = UiStyle.roundedBg(UiStyle.OFFWHITE_TRANSPARENT, 4f, context, 1f, UiStyle.LIGHTGRAY)
            val pad = UiStyle.dp(context, 14f)
            setPadding(pad, pad, pad, pad)
        }

        card.addView(TextView(context).apply {
            text = AppStrings.versionAndUpdateHeader(context)
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 16.5f
            setPadding(0, 0, 0, UiStyle.dp(context, 6f))
        })

        card.addView(TextView(context).apply {
            text = AppStrings.currentVersionLabel(context, UpdateManager.currentVersionDisplay())
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 14.5f
            setPadding(0, 0, 0, UiStyle.dp(context, 10f))
        })

        val autoOn = AppSettings.isAutoUpdateEnabled(context)
        val pillTrack = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiStyle.roundedBg(UiStyle.LIGHTGRAY, 4f, context)
            val p = UiStyle.dp(context, 4f)
            setPadding(p, p, p, p)
        }
        listOf(
            Triple("${AppStrings.autoCheckUpdatesLabel(context)}: ${AppStrings.enabledText(context)}", autoOn) {
                AppSettings.setAutoUpdateEnabled(context, true)
            },
            Triple(AppStrings.disabledText(context), !autoOn) {
                AppSettings.setAutoUpdateEnabled(context, false)
            }
        ).forEachIndexed { idx, (label, active, action) ->
            val weight = if (idx == 0) 2.2f else 1f
            val btn = TextView(context).apply {
                text = label
                typeface = if (active) UiStyle.serifRegular(context) else UiStyle.serifLight(context)
                textSize = 13.5f
                setTextColor(if (active) UiStyle.OFFWHITE else UiStyle.OFFBLACK)
                gravity = Gravity.CENTER
                background = if (active) UiStyle.roundedBg(UiStyle.GREEN, 3f, context) else null
                setPadding(UiStyle.dp(context, 6f), UiStyle.dp(context, 8f), UiStyle.dp(context, 6f), UiStyle.dp(context, 8f))
                setOnClickListener {
                    action()
                    rebuildContent()
                }
            }
            pillTrack.addView(btn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
                if (idx == 0) rightMargin = UiStyle.dp(context, 4f)
            })
        }
        card.addView(pillTrack, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = UiStyle.dp(context, 10f)
        })

        UpdateManager.lastCheckedSummary?.takeIf { it.isNotBlank() }?.let { summary ->
            card.addView(TextView(context).apply {
                text = summary
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.GREEN)
                textSize = 14f
                setPadding(0, 0, 0, UiStyle.dp(context, 8f))
            })
        }

        val checkBtn = TextView(context).apply {
            text = AppStrings.checkUpdatesNowBtn(context)
            typeface = UiStyle.serifRegular(context)
            textSize = 15.5f
            setTextColor(UiStyle.OFFWHITE)
            gravity = Gravity.CENTER
            background = UiStyle.roundedBg(UiStyle.GREEN, 22f, context)
            elevation = UiStyle.dpF(context, 1.5f)
            setOnClickListener { onCheckForUpdates() }
        }
        card.addView(checkBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 44f)))

        contentCol.addView(
            card,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiStyle.dp(context, 14f)
            }
        )
    }
}
