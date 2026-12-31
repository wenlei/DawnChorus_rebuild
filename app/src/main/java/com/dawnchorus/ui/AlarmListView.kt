package com.dawnchorus.ui

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.provider.Settings
import com.dawnchorus.alarm.AlarmScheduler
import com.dawnchorus.model.AlarmItem
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings

class AlarmListView(
    context: Context,
    private val onNewAlarm: () -> Unit,
    private val onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    private val onSelectAlarm: (AlarmItem) -> Unit,
    private val onLongPressAlarm: (AlarmItem) -> Unit,
    private val onClearHighlight: (AlarmItem) -> Unit
) : FrameLayout(context) {

    private val bgImage: ImageView
    private val scrollView: ScrollView
    private val listContainer: LinearLayout
    private val emptyStateContainer: FrameLayout
    private val createBtn: TextView
    private val permissionBanner: LinearLayout
    private val permissionText: TextView

    init {
        setBackgroundColor(UiStyle.scrollGroundColor(context))

        bgImage = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(
                UiStyle.drawableId(
                    context,
                    AppSettings.themedDrawableName(context, "ui_alarm_list_branches")
                )
            )
        }
        addView(
            bgImage,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT).apply {
                topMargin = -UiStyle.dp(context, 45f)
            }
        )

        scrollView = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(
                UiStyle.dp(context, 8f),
                UiStyle.dp(context, 14f),
                UiStyle.dp(context, 8f),
                UiStyle.dp(context, 120f)
            )
        }

        listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        permissionBanner = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = UiStyle.roundedBg(UiStyle.YELLOW, 4f, context, 1f, UiStyle.GREEN)
            val pad = UiStyle.dp(context, 12f)
            setPadding(pad, pad, pad, pad)
            visibility = View.GONE
        }
        permissionText = TextView(context).apply {
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 14f
        }
        permissionBanner.addView(permissionText)

        scrollView.addView(
            listContainer,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )
        addView(scrollView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        emptyStateContainer = FrameLayout(context).apply {
            val sidePad = UiStyle.dp(context, 30f)
            setPadding(sidePad, UiStyle.dp(context, 28f), sidePad, 0)
            visibility = View.GONE
        }

        createBtn = TextView(context).apply {
            text = AppStrings.createAnAlarm(context)
            typeface = UiStyle.serifRegular(context)
            textSize = 18f
            setTextColor(UiStyle.OFFWHITE)
            gravity = Gravity.CENTER
            background = UiStyle.roundedBg(UiStyle.GREEN, 28f, context)
            elevation = UiStyle.dpF(context, 2f)
            setOnClickListener { onNewAlarm() }
        }
        emptyStateContainer.addView(
            createBtn,
            LayoutParams(LayoutParams.MATCH_PARENT, UiStyle.dp(context, 56f)).apply {
                topMargin = UiStyle.dp(context, 15f)
            }
        )

        val warbler = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(UiStyle.drawableId(context, "ui_sitting_warbler"))
        }
        emptyStateContainer.addView(
            warbler,
            LayoutParams(UiStyle.dp(context, 300f), UiStyle.dp(context, 140f)).apply {
                topMargin = UiStyle.dp(context, 105f)
                gravity = Gravity.START
            }
        )

        addView(emptyStateContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun setBottomInset(bottomInsetPx: Int) {
        scrollView.setPadding(
            UiStyle.dp(context, 8f),
            UiStyle.dp(context, 14f),
            UiStyle.dp(context, 8f),
            UiStyle.dp(context, 115f) + bottomInsetPx
        )
    }

    fun bind(alarms: List<AlarmItem>) {
        setBackgroundColor(UiStyle.scrollGroundColor(context))
        val isInk = AppSettings.isInkBranchTheme(context)
        bgImage.scaleType = if (isInk) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_XY
        bgImage.setImageResource(
            UiStyle.drawableId(
                context,
                AppSettings.themedDrawableName(context, "ui_alarm_list_branches")
            )
        )
        createBtn.text = AppStrings.createAnAlarm(context)
        listContainer.removeAllViews()

        if (alarms.isEmpty()) {
            emptyStateContainer.visibility = View.VISIBLE
            scrollView.visibility = View.GONE
            return
        }

        emptyStateContainer.visibility = View.GONE
        scrollView.visibility = View.VISIBLE

        val hasEnabledAlarm = alarms.any { it.on }
        val notifOk = AlarmScheduler.canPostNotifications(context)
        val overlayOk = AlarmScheduler.canDrawOverlays(context)
        val exactOk = AlarmScheduler.canScheduleExactAlarms(context)
        val fullScreenOk = AlarmScheduler.canUseFullScreenIntent(context)
        if (hasEnabledAlarm && (!notifOk || !overlayOk || !exactOk || !fullScreenOk)) {
            permissionBanner.visibility = View.VISIBLE
            when {
                !notifOk -> {
                    permissionText.text = AppStrings.notificationBanner(context)
                    permissionBanner.setOnClickListener {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            val i = android.content.Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(i) }.onFailure {
                                AlarmScheduler.openAppDetails(context)
                            }
                        } else {
                            AlarmScheduler.openAppDetails(context)
                        }
                    }
                }
                !overlayOk -> {
                    permissionText.text = AppStrings.overlayBanner(context)
                    permissionBanner.setOnClickListener { AlarmScheduler.openOverlayPermissionSettings(context) }
                }
                !exactOk -> {
                    permissionText.text = AppStrings.exactAlarmBanner(context)
                    permissionBanner.setOnClickListener { AlarmScheduler.openExactAlarmSettings(context) }
                }
                else -> {
                    permissionText.text = AppStrings.fullScreenBanner(context)
                    permissionBanner.setOnClickListener { AlarmScheduler.openFullScreenIntentSettings(context) }
                }
            }
            listContainer.addView(
                permissionBanner,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(UiStyle.dp(context, 12f), 0, UiStyle.dp(context, 12f), UiStyle.dp(context, 14f))
                }
            )
        } else {
            permissionBanner.visibility = View.GONE
        }

        alarms.forEachIndexed { index, alarm ->
            val row = buildAlarmRow(alarm, index, alarms.size)
            listContainer.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = UiStyle.dp(context, 10f)
                }
            )
            if (alarm.highlighted) {
                val sx = ObjectAnimator.ofFloat(row, View.SCALE_X, 1f, 1.03f, 1f, 1.03f, 1f)
                val sy = ObjectAnimator.ofFloat(row, View.SCALE_Y, 1f, 1.03f, 1f, 1.03f, 1f)
                AnimatorSet().apply {
                    playTogether(sx, sy)
                    duration = 1200L
                    start()
                }
                row.postDelayed({ onClearHighlight(alarm) }, 1300L)
            }
        }
    }

    private fun buildAlarmRow(alarm: AlarmItem, index: Int, total: Int): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setPadding(0, UiStyle.dp(context, 4f), 0, UiStyle.dp(context, 4f))
        }

        val toggleColumn = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.20f)
            setPadding(0, UiStyle.dp(context, 5f), 0, 0)
        }

        val toggleBox = FrameLayout(context).apply {
            val boxW = UiStyle.dp(context, 50f)
            val boxH = UiStyle.dp(context, 56f)
            layoutParams = LayoutParams(boxW, boxH, Gravity.CENTER_HORIZONTAL)
            background = UiStyle.roundedBg(UiStyle.trackInsetColor(context), 3f, context)
            setOnClickListener { onToggleAlarm(alarm, !alarm.on) }
        }

        val toggleBtn = TextView(context).apply {
            text = if (alarm.on) AppStrings.onLabel(context) else AppStrings.offLabel(context)
            typeface = UiStyle.serifRegular(context)
            textSize = 14.5f
            setTextColor(UiStyle.OFFWHITE)
            gravity = Gravity.CENTER
            background = UiStyle.roundedBg(if (alarm.on) UiStyle.GREEN else UiStyle.RED, 3f, context)
            elevation = UiStyle.dpF(context, 2f)
        }
        toggleBox.addView(
            toggleBtn,
            LayoutParams(UiStyle.dp(context, 40f), UiStyle.dp(context, 38f)).apply {
                gravity = (if (alarm.on) Gravity.TOP else Gravity.BOTTOM) or Gravity.CENTER_HORIZONTAL
                val m = UiStyle.dp(context, 5f)
                setMargins(m, m, m, m)
            }
        )
        toggleColumn.addView(toggleBox)
        row.addView(toggleColumn)

        val mainTapArea = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.80f)
            contentDescription = "Tap to edit alarm ${index + 1} of $total."
            setOnClickListener { onSelectAlarm(alarm) }
            setOnLongClickListener {
                onLongPressAlarm(alarm)
                true
            }
        }

        val infoCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.86f)
            setPadding(UiStyle.dp(context, 5f), 0, 0, UiStyle.dp(context, 10f))
            alpha = if (alarm.on) 1.0f else 0.30f
        }

        val timeTv = TextView(context).apply {
            text = AlarmItem.formatSpannableTime(context, alarm.hour, alarm.minute, 24)
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 46f
            includeFontPadding = false
        }
        infoCol.addView(timeTv)

        if (alarm.snoozed && alarm.snoozeHour != null && alarm.snoozeMinute != null) {
            val sTime = AlarmItem.formatPlainTime(context, alarm.snoozeHour, alarm.snoozeMinute)
            infoCol.addView(TextView(context).apply {
                text = AppStrings.snoozedUntil(context, sTime)
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 18.5f
                setPadding(0, 0, 0, UiStyle.dp(context, 2f))
            })
        }

        if (alarm.label.isNotBlank()) {
            infoCol.addView(TextView(context).apply {
                text = AlarmItem.formatLabel(alarm.label)
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 19.5f
                setPadding(0, 0, 0, UiStyle.dp(context, 2f))
            })
        }

        if (alarm.repeats) {
            infoCol.addView(TextView(context).apply {
                text = AppStrings.formatRepeatDays(context, alarm.days)
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 18.5f
                setPadding(0, 0, 0, UiStyle.dp(context, 2f))
            })
        }

        val chorusListing = ChorusListingView(
            context = context,
            birdSizeDp = 30f,
            marginDp = 8f,
            interactive = false
        ).apply {
            setPadding(0, UiStyle.dp(context, 8f), 0, UiStyle.dp(context, 6f))
            bind(alarm.chorusBirds)
        }
        infoCol.addView(chorusListing)
        mainTapArea.addView(infoCol)

        val arrowWrap = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, UiStyle.dp(context, 50f), 0.14f)
            setPadding(0, UiStyle.dp(context, 14f), UiStyle.dp(context, 16f), 0)
        }
        val editIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(UiStyle.drawableId(context, "ui_edit_button"))
            setColorFilter(UiStyle.GREEN)
        }
        arrowWrap.addView(
            editIv,
            LayoutParams(UiStyle.dp(context, 20f), UiStyle.dp(context, 20f), Gravity.END or Gravity.TOP)
        )
        mainTapArea.addView(arrowWrap)

        row.addView(mainTapArea)
        return row
    }
}
