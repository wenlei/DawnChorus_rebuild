package com.dawnchorus.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.dawnchorus.alarm.AlarmPlaybackService
import com.dawnchorus.model.AlarmItem
import com.dawnchorus.model.Bird
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings
import java.util.Calendar

class AlarmRingingView(
    context: Context,
    private val onSnooze: (AlarmItem) -> Unit,
    private val onStop: (AlarmItem) -> Unit
) : FrameLayout(context) {

    companion object {
        private val LEFT_POSITIONS = floatArrayOf(0.73f, 0.27f, 0.55f, 0.30f, 0.73f)
        private val TOP_POSITIONS = floatArrayOf(0.18f, 0.21f, 0.38f, 0.52f, 0.625f)
    }

    private val bgIv: ImageView
    private val birdsLayer: FrameLayout
    private val petalOverlay: SongPetalDriftOverlayView
    private val bottomInfoColumn: LinearLayout
    private val clockTextView: TextView
    private val labelTextView: TextView
    private val labelUnderline: View
    private val statusTextView: TextView
    private val actionsRow: LinearLayout
    private val snoozeBtnCircle: FrameLayout
    private val snoozeBtnIcon: ImageView
    private val stopBtnCircle: FrameLayout

    private var currentAlarm: AlarmItem? = null
    private var previousSnoozedState: Boolean = false
    private var bottomInsetPx: Int = 0
    private val plumViews = mutableListOf<InteractivePlumBlossomView>()

    private class PerchedBirdHolder(
        val bird: Bird,
        val birdIv: ImageView,
        val haloIv: ImageView,
        val zzzTv: TextView,
        var zzzAnimator: ObjectAnimator? = null
    )
    private val perchedHolders = mutableListOf<PerchedBirdHolder>()

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockTicker = object : Runnable {
        override fun run() {
            if (visibility == View.VISIBLE) {
                updateLiveClockText()
                clockHandler.postDelayed(this, 1_000L)
            }
        }
    }

    init {
        setBackgroundColor(UiStyle.scrollGroundColor(context))
        isClickable = true

        bgIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(
                UiStyle.drawableId(
                    context,
                    AppSettings.themedDrawableName(context, "ui_alarm_background")
                )
            )
        }
        addView(bgIv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        birdsLayer = FrameLayout(context)
        addView(birdsLayer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        petalOverlay = SongPetalDriftOverlayView(
            context,
            SongPetalDriftOverlayView.ALARM_RINGING_ANCHORS
        ).apply {
            setHostActive(false)
        }
        addView(petalOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        bottomInfoColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        clockTextView = TextView(context).apply {
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 48f
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        bottomInfoColumn.addView(clockTextView)

        labelTextView = TextView(context).apply {
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(0, UiStyle.dp(context, 4f), 0, UiStyle.dp(context, 6f))
        }
        bottomInfoColumn.addView(labelTextView)

        labelUnderline = View(context).apply {
            setBackgroundColor(UiStyle.GREEN)
        }
        bottomInfoColumn.addView(
            labelUnderline,
            LinearLayout.LayoutParams(UiStyle.dp(context, 160f), UiStyle.dp(context, 2f)).apply {
                bottomMargin = UiStyle.dp(context, 8f)
            }
        )

        statusTextView = TextView(context).apply {
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 19.5f
            gravity = Gravity.CENTER
        }
        bottomInfoColumn.addView(statusTextView)

        addView(
            bottomInfoColumn,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
                leftMargin = UiStyle.dp(context, 20f)
                rightMargin = UiStyle.dp(context, 20f)
                bottomMargin = UiStyle.dp(context, 108f)
            }
        )

        actionsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val fabSize = UiStyle.dp(context, 56f)

        snoozeBtnCircle = FrameLayout(context).apply {
            elevation = UiStyle.dpF(context, 3f)
            contentDescription = "Tap to Snooze Alarm."
            setOnClickListener {
                currentAlarm?.let { alarm ->
                    if (!alarm.snoozed) onSnooze(alarm)
                }
            }
        }
        snoozeBtnIcon = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        snoozeBtnCircle.addView(snoozeBtnIcon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        actionsRow.addView(
            snoozeBtnCircle,
            LinearLayout.LayoutParams(fabSize, fabSize).apply {
                rightMargin = UiStyle.dp(context, 14f)
            }
        )

        stopBtnCircle = FrameLayout(context).apply {
            background = UiStyle.circleBg(UiStyle.OFFBLACK, context)
            elevation = UiStyle.dpF(context, 3f)
            contentDescription = "Tap to Stop Alarm."
            setOnClickListener {
                currentAlarm?.let { onStop(it) }
            }
            val stopIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_stop_alarm_button"))
            }
            addView(stopIv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        }
        actionsRow.addView(stopBtnCircle, LinearLayout.LayoutParams(fabSize, fabSize))

        addView(
            actionsRow,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
                bottomMargin = UiStyle.dp(context, 32f)
            }
        )
    }

    fun setBottomInset(insetPx: Int) {
        bottomInsetPx = insetPx
        (actionsRow.layoutParams as LayoutParams).bottomMargin = UiStyle.dp(context, 30f) + insetPx
        (bottomInfoColumn.layoutParams as LayoutParams).bottomMargin = UiStyle.dp(context, 106f) + insetPx
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (AppSettings.isInkBranchTheme(context)) {
            petalOverlay.observeTouchEvent(ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    fun refreshTheme() {
        val isInk = AppSettings.isInkBranchTheme(context)
        setBackgroundColor(UiStyle.scrollGroundColor(context))
        bgIv.setImageResource(
            UiStyle.drawableId(
                context,
                AppSettings.themedDrawableName(context, "ui_alarm_background")
            )
        )
        if (!isInk) {
            petalOverlay.clearImmediately()
        } else if (visibility == View.VISIBLE && currentAlarm?.snoozed == false) {
            petalOverlay.setContinuousSinging(true)
        }
        if (visibility == View.VISIBLE && currentAlarm != null) {
            post { rebuildPerchedBirds() }
        }
    }

    fun showAlarm(alarm: AlarmItem) {
        refreshTheme()
        val prevUuids = currentAlarm?.chorusUuids
        val newlySnoozed = !previousSnoozedState && alarm.snoozed
        currentAlarm = alarm
        previousSnoozedState = alarm.snoozed

        if (visibility != View.VISIBLE) {
            visibility = View.VISIBLE
            clockHandler.removeCallbacks(clockTicker)
            clockHandler.post(clockTicker)
        }
        petalOverlay.setHostActive(true)

        updateLiveClockText()

        if (alarm.label.isNotBlank()) {
            labelTextView.text = AlarmItem.formatLabelLong(alarm.label)
            labelTextView.visibility = View.VISIBLE
            labelUnderline.visibility = View.VISIBLE
        } else {
            labelTextView.visibility = View.GONE
            labelUnderline.visibility = View.GONE
        }

        if (alarm.snoozed && alarm.snoozeHour != null && alarm.snoozeMinute != null) {
            petalOverlay.setContinuousSinging(false)
            val sTime = AlarmItem.formatPlainTime(context, alarm.snoozeHour, alarm.snoozeMinute)
            statusTextView.text = AppStrings.snoozedUntil(context, sTime, withPeriodDot = true)
            snoozeBtnCircle.isEnabled = false
            snoozeBtnCircle.background = UiStyle.circleBg(Color.TRANSPARENT, context)
            snoozeBtnIcon.setImageResource(UiStyle.drawableId(context, "ui_disabled_snooze"))
        } else {
            petalOverlay.setContinuousSinging(true)
            statusTextView.text = AppStrings.shakeToSnoozeHint(context)
            snoozeBtnCircle.isEnabled = true
            snoozeBtnCircle.background = UiStyle.circleBg(UiStyle.OFFBLACK, context)
            snoozeBtnIcon.setImageResource(UiStyle.drawableId(context, "ui_snooze_button"))
        }

        if (prevUuids != alarm.chorusUuids || perchedHolders.isEmpty()) {
            post { rebuildPerchedBirds() }
        } else {
            syncBirdStates(triggerShake = newlySnoozed)
        }
    }

    fun hideAlarm() {
        clockHandler.removeCallbacks(clockTicker)
        petalOverlay.setHostActive(false)
        petalOverlay.clearImmediately()
        perchedHolders.forEach { it.zzzAnimator?.cancel() }
        perchedHolders.clear()
        plumViews.clear()
        birdsLayer.removeAllViews()
        currentAlarm = null
        previousSnoozedState = false
        visibility = View.GONE
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && currentAlarm != null) {
            post { rebuildPerchedBirds() }
        }
    }

    private fun rebuildPerchedBirds() {
        val alarm = currentAlarm ?: return
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        perchedHolders.forEach { it.zzzAnimator?.cancel() }
        perchedHolders.clear()
        plumViews.clear()
        birdsLayer.removeAllViews()

        if (AppSettings.isInkBranchTheme(context)) {
            for (spec in InteractivePlumNodes.ALARM_SPECS) {
                val plumView = InteractivePlumBlossomView(
                    context = context,
                    spec = spec,
                    branchAlpha = 1.0f
                ) { sx, sy, count, vx ->
                    petalOverlay.spawnPetalsFromScreenPoint(sx, sy, count, vx)
                }
                birdsLayer.addView(
                    plumView,
                    LayoutParams(plumView.sizePx, plumView.sizePx).apply {
                        leftMargin = plumView.computeLeftMargin(w)
                        topMargin = plumView.computeTopMargin(0, h)
                    }
                )
                plumViews.add(plumView)
            }
        }
        petalOverlay.bindBlossoms(plumViews)

        val haloSizePx = UiStyle.dp(context, 45f)

        alarm.chorusBirds.take(5).forEachIndexed { index, bird ->
            val mirror = (index % 2 == 0)
            val posLeft = LEFT_POSITIONS[index]
            val posTop = TOP_POSITIONS[index]

            val birdW = (bird.alarm.iconWidth * w * 0.90f).toInt()
            val birdH = (bird.alarm.iconHeight * w * 0.90f).toInt()

            val birdTop = (posTop * h - (bird.alarm.perchTop * birdH)).toInt()
            val birdLeft = (posLeft * w - (bird.alarm.perchLeft * birdW)).toInt()
            val birdRight = (posLeft * w - ((1f - bird.alarm.perchLeft) * birdW)).toInt()
            val actualX = if (mirror) birdLeft else birdRight

            val haloLeft = (birdLeft + (bird.about.haloLeft * birdW)).toInt()
            val haloRight = ((birdRight + birdW) - haloSizePx - (bird.about.haloLeft * birdW)).toInt()
            val haloX = if (mirror) haloLeft else haloRight
            val haloY = (birdTop + (bird.about.haloTop * birdH)).toInt()

            val haloIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_halo"))
                visibility = View.GONE
            }
            birdsLayer.addView(
                haloIv,
                LayoutParams(haloSizePx, haloSizePx).apply {
                    leftMargin = haloX
                    topMargin = haloY
                }
            )

            val drawableName = bird.themedIconDrawable(context, mirror)
            val birdIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val bmp = UiStyle.loadScaledBitmap(context, drawableName, birdW, birdH)
                if (bmp != null) setImageBitmap(bmp)
                else setImageResource(UiStyle.drawableId(context, drawableName))
                contentDescription = "${bird.displayName(context)}. Alarm chorus bird."
                setOnClickListener {
                    currentAlarm?.let { cur ->
                        if (!cur.snoozed) onSnooze(cur)
                    }
                }
            }
            birdsLayer.addView(
                birdIv,
                LayoutParams(birdW, birdH).apply {
                    leftMargin = actualX
                    topMargin = birdTop
                }
            )

            val zzzTv = TextView(context).apply {
                text = if (mirror) "zzz..." else "...zzz"
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 14f
                gravity = Gravity.CENTER
                visibility = View.GONE
            }
            val zzzW = UiStyle.dp(context, 60f)
            val zzzX = (if (mirror) haloLeft - UiStyle.dp(context, 24f) else haloRight + UiStyle.dp(context, 18f))
                .coerceIn(UiStyle.dp(context, 4f), (w - zzzW - UiStyle.dp(context, 4f)).coerceAtLeast(4))
            birdsLayer.addView(
                zzzTv,
                LayoutParams(zzzW, LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = zzzX
                    topMargin = haloY.coerceAtLeast(UiStyle.dp(context, 24f))
                }
            )

            perchedHolders.add(PerchedBirdHolder(bird, birdIv, haloIv, zzzTv))
        }

        syncBirdStates(triggerShake = false)
        if (!alarm.snoozed && AppSettings.isInkBranchTheme(context)) {
            petalOverlay.triggerGentleBurst(2)
        }
    }

    fun syncBirdStates(triggerShake: Boolean = false) {
        val alarm = currentAlarm ?: return
        perchedHolders.forEachIndexed { index, holder ->
            if (alarm.snoozed) {
                holder.haloIv.visibility = View.GONE
                if (triggerShake) {
                    UiStyle.shakeView(holder.birdIv, 500L)
                }
                if (holder.zzzTv.visibility != View.VISIBLE) {
                    holder.zzzTv.visibility = View.VISIBLE
                    holder.zzzAnimator?.cancel()
                    holder.zzzAnimator = ObjectAnimator.ofFloat(holder.zzzTv, View.ALPHA, 0.15f, 1.0f).apply {
                        duration = 2_200L
                        startDelay = index * 450L
                        repeatCount = ValueAnimator.INFINITE
                        repeatMode = ValueAnimator.REVERSE
                        start()
                    }
                }
            } else {
                holder.zzzAnimator?.cancel()
                holder.zzzAnimator = null
                holder.zzzTv.visibility = View.GONE
                val audible = AlarmPlaybackService.isBirdAudible(holder.bird.uuid)
                holder.haloIv.visibility = if (audible) View.VISIBLE else View.GONE
            }
        }
    }

    private fun updateLiveClockText() {
        val cal = Calendar.getInstance()
        clockTextView.text = AlarmItem.formatSpannableTime(
            context,
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            28
        )
    }
}
