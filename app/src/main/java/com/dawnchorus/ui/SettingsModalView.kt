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
import com.dawnchorus.BuildConfig
import com.dawnchorus.alarm.AlarmScheduler
import com.dawnchorus.settings.AppLanguage
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings
import com.dawnchorus.settings.BranchTheme
import com.dawnchorus.update.UpdateManager

class SettingsModalView(
    context: Context,
    private val onClose: () -> Unit,
    private val onRequestNotificationPermission: () -> Unit,
    private val onTestFiveSecLockscreenAlarm: () -> Unit,
    private val onPreviewChorusAlarm: () -> Unit,
    private val onCheckForUpdates: () -> Unit
) : FrameLayout(context) {

    private val bgIv: ImageView
    private val navBar: FrameLayout
    private val navHairline: View
    private val navTitleTv: TextView
    private val scrollView: ScrollView
    private val contentCol: LinearLayout

    init {
        setBackgroundColor(UiStyle.scrollGroundColor(context))
        isClickable = true

        bgIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            alpha = 0.75f
            setImageResource(
                UiStyle.drawableId(
                    context,
                    AppSettings.themedDrawableName(context, "ui_alarm_list_branches")
                )
            )
        }
        addView(bgIv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val rootCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        navBar = FrameLayout(context).apply {
            setBackgroundColor(UiStyle.headerPaperColor(context))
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
        navHairline = View(context).apply { setBackgroundColor(UiStyle.hairlineColor(context)) }
        rootCol.addView(
            navHairline,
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
        val isInk = AppSettings.isInkBranchTheme(context)
        setBackgroundColor(UiStyle.scrollGroundColor(context))
        navBar.setBackgroundColor(UiStyle.headerPaperColor(context))
        navHairline.setBackgroundColor(UiStyle.hairlineColor(context))
        bgIv.scaleType = if (isInk) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_XY
        bgIv.alpha = if (isInk) 0.78f else 0.75f
        bgIv.setImageResource(
            UiStyle.drawableId(
                context,
                AppSettings.themedDrawableName(context, "ui_alarm_list_branches")
            )
        )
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

        // 2. Scroll Branch Theme (Song-Yuan Ink-Wash vs Original Watercolor)
        val curTheme = AppSettings.getBranchTheme(context)
        addSectionCard(
            title = AppStrings.sectionBranchTheme(context),
            options = listOf(
                Triple(AppStrings.themeInkWash(context), curTheme == BranchTheme.INK) {
                    AppSettings.setBranchTheme(context, BranchTheme.INK)
                },
                Triple(AppStrings.themeWatercolor(context), curTheme == BranchTheme.WATERCOLOR) {
                    AppSettings.setBranchTheme(context, BranchTheme.WATERCOLOR)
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

        // 6. Auto-check updates on launch + compact rectangular "检查更新" button right underneath (GitHub flavor only)
        if (BuildConfig.ENABLE_SELF_UPDATE) {
            addAutoUpdateSectionCard()
        }

        // 7. System Alarm Permissions status card
        addPermissionsSection()

        // 8. Real 5-Second System AlarmManager Lockscreen / Background Popup Test
        addPrimaryActionButton(
            label = AppStrings.testFiveSecAlarmButton(context),
            onClick = { onTestFiveSecLockscreenAlarm() }
        )

        // 9. Instant Test Chorus primary button
        addPrimaryActionButton(
            label = AppStrings.testChorusButton(context),
            onClick = { onPreviewChorusAlarm() }
        )
    }

    private fun addAutoUpdateSectionCard() {
        val autoOn = AppSettings.isAutoUpdateEnabled(context)
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = UiStyle.roundedBg(UiStyle.birdPillColor(context), 4f, context, 1f, UiStyle.trackInsetColor(context))
            val pad = UiStyle.dp(context, 14f)
            setPadding(pad, pad, pad, pad)
        }

        card.addView(TextView(context).apply {
            text = AppStrings.autoCheckUpdatesLabel(context)
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 16.5f
            setPadding(0, 0, 0, UiStyle.dp(context, 10f))
        })

        val pillTrack = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiStyle.roundedBg(UiStyle.trackInsetColor(context), 4f, context)
            val p = UiStyle.dp(context, 4f)
            setPadding(p, p, p, p)
        }

        val options = listOf(
            Triple(AppStrings.enabledText(context), autoOn) {
                AppSettings.setAutoUpdateEnabled(context, true)
            },
            Triple(AppStrings.disabledText(context), !autoOn) {
                AppSettings.setAutoUpdateEnabled(context, false)
            }
        )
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

        // Compact row underneath: version label on left + modest rectangular "检查更新" button on right
        val checkRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiStyle.dp(context, 12f), 0, 0)
        }

        val verTextCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = UiStyle.dp(context, 10f)
            }
        }
        verTextCol.addView(TextView(context).apply {
            text = AppStrings.currentVersionLabel(context, "v${com.dawnchorus.BuildConfig.VERSION_NAME}")
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.GRAY)
            textSize = 13.5f
        })
        UpdateManager.lastCheckedSummary?.takeIf { it.isNotBlank() }?.let { summary ->
            verTextCol.addView(TextView(context).apply {
                text = summary
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.GREEN)
                textSize = 12.5f
                setPadding(0, UiStyle.dp(context, 2f), 0, 0)
            })
        }
        checkRow.addView(verTextCol)

        val checkBtn = TextView(context).apply {
            text = AppStrings.checkUpdatesNowBtn(context)
            typeface = UiStyle.serifRegular(context)
            textSize = 14f
            setTextColor(UiStyle.OFFWHITE)
            gravity = Gravity.CENTER
            background = UiStyle.roundedBg(UiStyle.GREEN, 3f, context)
            elevation = UiStyle.dpF(context, 1.5f)
            setPadding(UiStyle.dp(context, 16f), 0, UiStyle.dp(context, 16f), 0)
            setOnClickListener { onCheckForUpdates() }
        }
        checkRow.addView(
            checkBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                UiStyle.dp(context, 36f)
            )
        )

        card.addView(checkRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        contentCol.addView(
            card,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiStyle.dp(context, 14f)
            }
        )
    }

    private fun addPrimaryActionButton(label: String, onClick: () -> Unit) {
        val btn = TextView(context).apply {
            text = label
            typeface = UiStyle.serifRegular(context)
            textSize = 17f
            setTextColor(UiStyle.OFFWHITE)
            gravity = Gravity.CENTER
            background = UiStyle.roundedBg(UiStyle.GREEN, 28f, context)
            elevation = UiStyle.dpF(context, 2f)
            setOnClickListener { onClick() }
        }
        contentCol.addView(
            btn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                UiStyle.dp(context, 54f)
            ).apply {
                bottomMargin = UiStyle.dp(context, 12f)
            }
        )
    }

    private fun addSectionCard(
        title: String,
        options: List<Triple<String, Boolean, () -> Unit>>
    ) {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = UiStyle.roundedBg(UiStyle.birdPillColor(context), 4f, context, 1f, UiStyle.trackInsetColor(context))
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
            background = UiStyle.roundedBg(UiStyle.trackInsetColor(context), 4f, context)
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
            background = UiStyle.roundedBg(UiStyle.birdPillColor(context), 4f, context, 1f, UiStyle.trackInsetColor(context))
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

        val notifGranted = AlarmScheduler.canPostNotifications(context)
        val overlayGranted = AlarmScheduler.canDrawOverlays(context)
        val exactGranted = AlarmScheduler.canScheduleExactAlarms(context)
        val fullScreenGranted = AlarmScheduler.canUseFullScreenIntent(context)
        val batteryUnrestricted = AlarmScheduler.isIgnoringBatteryOptimizations(context)

        val rows = buildList {
            add(
                Triple(AppStrings.permNotifications(context), notifGranted) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                        runCatching { context.startActivity(i) }.onFailure { onRequestNotificationPermission() }
                    } else {
                        onRequestNotificationPermission()
                    }
                }
            )
            if (!BuildConfig.IS_PLAY_STORE) {
                add(
                    Triple(AppStrings.permOverlay(context), overlayGranted) {
                        AlarmScheduler.openOverlayPermissionSettings(context)
                    }
                )
            }
            add(
                Triple(AppStrings.permExactAlarm(context), exactGranted) {
                    AlarmScheduler.openExactAlarmSettings(context)
                }
            )
            add(
                Triple(AppStrings.permFullScreen(context), fullScreenGranted) {
                    AlarmScheduler.openFullScreenIntentSettings(context)
                }
            )
            add(
                Triple(AppStrings.permBattery(context), batteryUnrestricted) {
                    AlarmScheduler.requestIgnoreBatteryOptimizations(context)
                }
            )
        }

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
                    View(context).apply { setBackgroundColor(UiStyle.trackInsetColor(context)) },
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 1f))
                )
            }
        }

        contentCol.addView(
            card,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiStyle.dp(context, 16f)
            }
        )
    }
}
