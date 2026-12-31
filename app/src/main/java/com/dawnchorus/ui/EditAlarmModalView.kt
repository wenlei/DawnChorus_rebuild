package com.dawnchorus.ui

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.dawnchorus.model.AlarmItem
import com.dawnchorus.model.Bird
import com.dawnchorus.model.BirdCatalog
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings

class EditAlarmModalView(
    context: Context,
    private val soundManager: PreviewSoundManager,
    private val onCancel: () -> Unit,
    private val onSave: (AlarmItem) -> Unit,
    private val onDelete: (AlarmItem) -> Unit
) : FrameLayout(context) {

    private var draft: AlarmItem = AlarmItem(id = 0)
    private var isNewAlarm: Boolean = true

    private val navBar: FrameLayout
    private val navHairline: View
    private val deleteBtn: TextView
    private val headerWrapper: LinearLayout
    private val repeatTrack: FrameLayout
    private val bottomEdgeIv: ImageView
    private val timeTextView: TextView
    private val labelInput: EditText
    private val repeatToggleBtn: TextView
    private val daysRow: LinearLayout
    private val dayTextViews = mutableListOf<TextView>()
    private val dayBoxes = mutableListOf<FrameLayout>()
    private val sampleBtnCircle: FrameLayout
    private val sampleBtnIcon: ImageView
    private val chorusListingView: ChorusListingView
    private val saveFabHolder: FrameLayout
    private val saveFabCircle: FrameLayout
    private val saveFabIcon: ImageView

    private val treeScrollView: ScrollView
    private val treeCanvas: FrameLayout
    private val petalOverlay: SongPetalDriftOverlayView
    private var wasAnyBirdSinging = false
    private var lastTreeW = 0
    private var lastTreeH = 0
    private var bottomInsetPx = 0
    private var lastScrollY = 0
    private val plumViews = mutableListOf<InteractivePlumBlossomView>()

    private class BirdEditorSlot(
        val bird: Bird,
        val birdImage: ImageView,
        val haloImage: ImageView,
        val playCircle: FrameLayout,
        val playIcon: ImageView,
        val nameTv: TextView,
        val pillRow: LinearLayout
    )
    private val birdSlots = mutableListOf<BirdEditorSlot>()

    init {
        setBackgroundColor(UiStyle.scrollGroundColor(context))
        isClickable = true

        val rootColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        navBar = FrameLayout(context).apply {
            setBackgroundColor(UiStyle.headerPaperColor(context))
        }
        val cancelWrap = FrameLayout(context).apply {
            setPadding(UiStyle.dp(context, 18f), 0, UiStyle.dp(context, 18f), 0)
            contentDescription = "Tap to cancel edits to this alarm."
            setOnClickListener {
                hideKeyboard()
                soundManager.stopAll()
                onCancel()
            }
            val xIcon = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_cancel_button"))
                setColorFilter(UiStyle.GREEN)
            }
            addView(xIcon, LayoutParams(UiStyle.dp(context, 18f), UiStyle.dp(context, 18f), Gravity.CENTER_VERTICAL))
        }
        navBar.addView(cancelWrap, LayoutParams(UiStyle.dp(context, 72f), LayoutParams.MATCH_PARENT, Gravity.START))

        deleteBtn = TextView(context).apply {
            text = AppStrings.delete(context)
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.RED)
            textSize = 19f
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            setPadding(UiStyle.dp(context, 16f), 0, UiStyle.dp(context, 20f), 0)
            setOnClickListener {
                hideKeyboard()
                AlertDialog.Builder(context)
                    .setTitle(AppStrings.deleteAlarmTitle(context))
                    .setMessage(AppStrings.deleteAlarmConfirm(context))
                    .setNegativeButton(AppStrings.cancel(context), null)
                    .setPositiveButton(AppStrings.delete(context)) { _, _ ->
                        soundManager.stopAll()
                        onDelete(draft)
                    }
                    .show()
            }
        }
        navBar.addView(deleteBtn, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT, Gravity.END))
        rootColumn.addView(navBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 52f)))

        navHairline = View(context).apply { setBackgroundColor(UiStyle.hairlineColor(context)) }
        rootColumn.addView(
            navHairline,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 1f))
        )

        val bodyFrame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        treeScrollView = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }
        treeCanvas = FrameLayout(context)
        treeScrollView.addView(treeCanvas, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        bodyFrame.addView(treeScrollView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        petalOverlay = SongPetalDriftOverlayView(context).apply {
            overlayAlphaScale = 0.78f
            setHostActive(false)
        }
        bodyFrame.addView(petalOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        treeScrollView.viewTreeObserver.addOnScrollChangedListener {
            val curY = treeScrollView.scrollY
            val dy = curY - lastScrollY
            lastScrollY = curY
            if (dy != 0) {
                petalOverlay.onScrollDelta(dy)
            }
        }

        headerWrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(UiStyle.headerPaperColor(context))
            val sidePad = UiStyle.dp(context, 32f)
            setPadding(sidePad, UiStyle.dp(context, 6f), sidePad, UiStyle.dp(context, 14f))
        }

        timeTextView = TextView(context).apply {
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 46f
            includeFontPadding = false
            setOnClickListener {
                hideKeyboard()
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        draft = draft.copy(hour = hourOfDay, minute = minute)
                        refreshHeaderUi()
                    },
                    draft.hour,
                    draft.minute,
                    AppSettings.is24Hour(context)
                ).show()
            }
        }
        headerWrapper.addView(
            timeTextView,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )

        val labelRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiStyle.dp(context, 4f), 0, UiStyle.dp(context, 4f))
        }
        val tagIcon = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(UiStyle.drawableId(context, "ui_label_icon"))
        }
        labelRow.addView(
            tagIcon,
            LinearLayout.LayoutParams(UiStyle.dp(context, 22f), UiStyle.dp(context, 16f)).apply {
                rightMargin = UiStyle.dp(context, 12f)
            }
        )
        labelInput = EditText(context).apply {
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.OFFBLACK)
            setHintTextColor(UiStyle.GRAY)
            hint = AppStrings.alarmLabelHint(context)
            textSize = 19f
            isSingleLine = true
            background = null
            setPadding(0, UiStyle.dp(context, 4f), 0, UiStyle.dp(context, 4f))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    val txt = s?.toString() ?: ""
                    if (draft.label != txt) {
                        draft = draft.copy(label = txt)
                    }
                }
            })
        }
        labelRow.addView(labelInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        headerWrapper.addView(labelRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        headerWrapper.addView(
            View(context).apply { setBackgroundColor(UiStyle.GREEN) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 1.5f)).apply {
                bottomMargin = UiStyle.dp(context, 12f)
            }
        )

        repeatTrack = FrameLayout(context).apply {
            background = UiStyle.roundedBg(UiStyle.trackInsetColor(context), 3f, context)
            setOnClickListener {
                hideKeyboard()
                val nextRepeats = !draft.repeats
                val nextDays = if (nextRepeats && draft.days.none { it }) {
                    listOf(true, true, true, true, true, true, true)
                } else {
                    draft.days
                }
                draft = draft.copy(repeats = nextRepeats, days = nextDays)
                refreshHeaderUi()
                updateTreeTopPadding()
            }
        }
        repeatToggleBtn = TextView(context).apply {
            typeface = UiStyle.serifRegular(context)
            textSize = 15f
            setTextColor(UiStyle.OFFWHITE)
            gravity = Gravity.CENTER
            elevation = UiStyle.dpF(context, 2f)
        }
        repeatTrack.addView(
            repeatToggleBtn,
            LayoutParams(UiStyle.dp(context, 100f), UiStyle.dp(context, 38f), Gravity.CENTER)
        )
        headerWrapper.addView(
            repeatTrack,
            LinearLayout.LayoutParams(UiStyle.dp(context, 110f), UiStyle.dp(context, 48f)).apply {
                bottomMargin = UiStyle.dp(context, 8f)
            }
        )

        daysRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val dayLabels = AppStrings.dayShortLabels(context)
        dayLabels.forEachIndexed { dayIdx, sym ->
            val dayBox = FrameLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, UiStyle.dp(context, 38f), 1f)
                setOnClickListener {
                    hideKeyboard()
                    val mDays = draft.days.toMutableList()
                    mDays[dayIdx] = !mDays[dayIdx]
                    if (mDays.none { it }) {
                        draft = draft.copy(repeats = false, days = mDays)
                    } else {
                        draft = draft.copy(days = mDays)
                    }
                    refreshHeaderUi()
                    updateTreeTopPadding()
                }
            }
            val tv = TextView(context).apply {
                text = sym
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 17.5f
                gravity = Gravity.CENTER
            }
            val underline = View(context).apply {
                tag = "underline"
                setBackgroundColor(UiStyle.GREEN)
            }
            dayBox.addView(tv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            dayBox.addView(underline, LayoutParams(LayoutParams.MATCH_PARENT, UiStyle.dp(context, 2f), Gravity.BOTTOM))
            dayTextViews.add(tv)
            dayBoxes.add(dayBox)
            daysRow.addView(dayBox)
        }
        headerWrapper.addView(
            daysRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiStyle.dp(context, 10f)
            }
        )

        val chorusRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        sampleBtnCircle = FrameLayout(context).apply {
            background = UiStyle.circleBg(UiStyle.elevatedCircleColor(context), context)
            elevation = UiStyle.dpF(context, 2f)
            setOnClickListener {
                hideKeyboard()
                val birds = draft.chorusBirds
                if (birds.isNotEmpty()) {
                    if (soundManager.isSamplingChorus) {
                        soundManager.stopAll()
                    } else {
                        soundManager.startSampleChorus(birds)
                    }
                }
            }
        }
        sampleBtnIcon = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(UiStyle.drawableId(context, "ui_play_button"))
        }
        sampleBtnCircle.addView(sampleBtnIcon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        val sampleSize = UiStyle.dp(context, 40f)
        chorusRow.addView(
            sampleBtnCircle,
            LinearLayout.LayoutParams(sampleSize, sampleSize).apply {
                rightMargin = UiStyle.dp(context, 10f)
            }
        )

        chorusListingView = ChorusListingView(
            context = context,
            birdSizeDp = 40f,
            marginDp = 9f,
            interactive = true,
            onBirdTap = { clickedBird ->
                hideKeyboard()
                val nextUuids = draft.chorusUuids.filter { it != clickedBird.uuid }
                draft = draft.copy(chorusUuids = nextUuids)
                if (soundManager.isSamplingChorus) {
                    soundManager.syncSampleChorus(draft.chorusBirds)
                } else {
                    soundManager.stopBird(clickedBird.uuid)
                }
                refreshHeaderUi()
                refreshBirdTreeVisuals()
            }
        )
        chorusRow.addView(chorusListingView)
        headerWrapper.addView(chorusRow)

        val headerColumnWithEdge = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        headerColumnWithEdge.addView(headerWrapper)
        bottomEdgeIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(
                UiStyle.drawableId(
                    context,
                    AppSettings.themedDrawableName(context, "ui_edit_alarm_bottom")
                )
            )
        }
        headerColumnWithEdge.addView(
            bottomEdgeIv,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 24f))
        )

        bodyFrame.addView(
            headerColumnWithEdge,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP)
        )

        saveFabHolder = FrameLayout(context).apply {
            elevation = UiStyle.dpF(context, 6f)
        }
        val fabSize = UiStyle.dp(context, 56f)
        saveFabCircle = FrameLayout(context).apply {
            elevation = UiStyle.dpF(context, 4f)
            setOnClickListener {
                hideKeyboard()
                if (draft.chorusUuids.isNotEmpty()) {
                    soundManager.stopAll()
                    onSave(draft.copy(on = true))
                }
            }
        }
        saveFabIcon = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        saveFabCircle.addView(saveFabIcon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        saveFabHolder.addView(saveFabCircle, LayoutParams(fabSize, fabSize))
        bodyFrame.addView(
            saveFabHolder,
            LayoutParams(fabSize, fabSize, Gravity.END or Gravity.TOP).apply {
                rightMargin = UiStyle.dp(context, 26f)
            }
        )

        headerColumnWithEdge.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, _ ->
            if (bottom > 0) {
                petalOverlay.topSafeInsetPx = bottom
            }
            val targetTop = (bottom - (fabSize / 2) - UiStyle.dp(context, 6f)).coerceAtLeast(0)
            val lp = saveFabHolder.layoutParams as LayoutParams
            if (lp.topMargin != targetTop) {
                lp.topMargin = targetTop
                saveFabHolder.layoutParams = lp
            }
        }

        rootColumn.addView(bodyFrame)
        addView(rootColumn, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun setInsets(topInsetPx: Int, bottomInsetPx: Int) {
        this.bottomInsetPx = bottomInsetPx
        navBar.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            UiStyle.dp(context, 52f) + topInsetPx
        )
        navBar.setPadding(0, topInsetPx, 0, 0)
        updateTreeTopPadding()
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        petalOverlay.setHostActive(visibility == View.VISIBLE)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (AppSettings.isInkBranchTheme(context)) {
            petalOverlay.observeTouchEvent(ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun updateTreeTopPadding() {
        val topPad = UiStyle.dp(context, if (draft.repeats) 265f else 220f)
        treeScrollView.setPadding(0, topPad, 0, UiStyle.dp(context, 40f) + bottomInsetPx)
        petalOverlay.topSafeInsetPx = topPad
    }

    fun refreshLocalization() {
        setBackgroundColor(UiStyle.scrollGroundColor(context))
        navBar.setBackgroundColor(UiStyle.headerPaperColor(context))
        navHairline.setBackgroundColor(UiStyle.hairlineColor(context))
        headerWrapper.setBackgroundColor(UiStyle.headerPaperColor(context))
        repeatTrack.background = UiStyle.roundedBg(UiStyle.trackInsetColor(context), 3f, context)
        bottomEdgeIv.setImageResource(
            UiStyle.drawableId(
                context,
                AppSettings.themedDrawableName(context, "ui_edit_alarm_bottom")
            )
        )
        deleteBtn.text = AppStrings.delete(context)
        labelInput.hint = AppStrings.alarmLabelHint(context)
        val dayLabels = AppStrings.dayShortLabels(context)
        dayTextViews.forEachIndexed { idx, tv ->
            tv.text = dayLabels.getOrElse(idx) { "" }
        }
        birdSlots.forEach { slot ->
            val selected = slot.bird.uuid in draft.chorusUuids
            val baseName = slot.bird.displayName(context)
            slot.nameTv.text = if (selected) "✓ $baseName" else baseName
        }
        if (lastTreeW > 0 && lastTreeH > 0) {
            rebuildChorusTree(lastTreeW, lastTreeH)
        }
        refreshHeaderUi()
    }

    fun openWith(alarm: AlarmItem, isNew: Boolean) {
        this.draft = alarm
        this.isNewAlarm = isNew
        deleteBtn.visibility = if (isNew) View.GONE else View.VISIBLE
        if (labelInput.text.toString() != alarm.label) {
            labelInput.setText(alarm.label)
        }
        refreshLocalization()
        updateTreeTopPadding()
        treeScrollView.scrollTo(0, 0)
        if (treeScrollView.width > 0 && treeScrollView.height > 0 && birdSlots.isEmpty()) {
            rebuildChorusTree(treeScrollView.width, treeScrollView.height)
        } else {
            refreshBirdTreeVisuals()
        }

        alpha = 0f
        visibility = View.VISIBLE
        animate().alpha(1f).setDuration(200L).start()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && (w != lastTreeW || h != lastTreeH)) {
            post { rebuildChorusTree(w, h) }
        }
    }

    private fun rebuildChorusTree(w: Int, h: Int) {
        lastTreeW = w
        lastTreeH = h
        treeCanvas.removeAllViews()
        birdSlots.clear()
        plumViews.clear()

        val tileH = (w * 1334f / 750f).toInt()
        val isInk = AppSettings.isInkBranchTheme(context)
        val maxBirdTop = BirdCatalog.birds.maxOfOrNull { it.layoutForTheme(context).top } ?: 3.85f
        val branchSegments = kotlin.math.ceil((maxBirdTop + 0.24f).toDouble()).toInt().coerceAtLeast(4)
        val totalHeight = (tileH * branchSegments) + UiStyle.dp(context, 180f)
        treeCanvas.layoutParams = LayoutParams(w, totalHeight)

        val branchAlpha = if (isInk) 0.78f else 0.50f
        for (seg in 0..branchSegments) {
            val segDrawable = if (isInk && seg == branchSegments) {
                "ui_branches_bottom_ink"
            } else {
                AppSettings.themedBranchSegmentDrawable(context, seg)
            }
            val branchIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_XY
                alpha = branchAlpha
                val bmp = UiStyle.loadScaledBitmap(context, segDrawable, w, tileH)
                if (bmp != null) setImageBitmap(bmp)
                else setImageResource(UiStyle.drawableId(context, segDrawable))
            }
            treeCanvas.addView(
                branchIv,
                LayoutParams(w, tileH).apply {
                    topMargin = seg * tileH
                }
            )
        }

        if (isInk) {
            for (seg in 0 until branchSegments) {
                val segTop = seg * tileH
                val specs = InteractivePlumNodes.SECTION_SPECS[seg % InteractivePlumNodes.SECTION_SPECS.size]
                for (spec in specs) {
                    val plumView = InteractivePlumBlossomView(
                        context = context,
                        spec = spec,
                        branchAlpha = branchAlpha
                    ) { sx, sy, count, vx ->
                        petalOverlay.spawnPetalsFromScreenPoint(sx, sy, count, vx)
                    }
                    treeCanvas.addView(
                        plumView,
                        LayoutParams(plumView.sizePx, plumView.sizePx).apply {
                            leftMargin = plumView.computeLeftMargin(w)
                            topMargin = plumView.computeTopMargin(segTop, tileH)
                        }
                    )
                    plumViews.add(plumView)
                }
            }
        }
        petalOverlay.bindBlossoms(plumViews)

        val haloSizePx = UiStyle.dp(context, 50f)
        val labelWidthPx = UiStyle.dp(context, 165f)
        val labelHeightPx = UiStyle.dp(context, 48f)

        BirdCatalog.birds.forEach { bird ->
            val layout = bird.layoutForTheme(context)
            val birdW = (layout.iconWidth * w).toInt()
            val birdH = (layout.iconHeight * w).toInt()
            val birdTop = (layout.top * tileH).toInt()
            val birdLeft = (layout.left * w).toInt()

            val haloLeft = (birdLeft + (layout.haloLeft * birdW)).toInt()
            val haloRight = ((birdLeft + birdW) - haloSizePx - (layout.haloLeft * birdW)).toInt()
            val haloX = if (layout.mirrored) haloLeft else haloRight
            val haloY = (birdTop + (layout.haloTop * birdH)).toInt()

            val haloIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_halo"))
                visibility = View.GONE
            }
            treeCanvas.addView(
                haloIv,
                LayoutParams(haloSizePx, haloSizePx).apply {
                    leftMargin = haloX
                    topMargin = haloY
                }
            )

            val drawableName = bird.themedIconDrawable(context, layout.mirrored)
            val birdIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val bmp = UiStyle.loadScaledBitmap(context, drawableName, birdW, birdH)
                if (bmp != null) setImageBitmap(bmp)
                else setImageResource(UiStyle.drawableId(context, drawableName))
                setOnClickListener { toggleBirdInChorus(bird) }
            }
            treeCanvas.addView(
                birdIv,
                LayoutParams(birdW, birdH).apply {
                    leftMargin = birdLeft
                    topMargin = birdTop
                }
            )

            val labelTop = (birdTop + birdH) - UiStyle.dp(context, layout.labelBottomDp)
            val labelLeft = (birdLeft - ((labelWidthPx - birdW) / 2)).coerceIn(
                UiStyle.dp(context, 6f),
                (w - labelWidthPx - UiStyle.dp(context, 6f)).coerceAtLeast(UiStyle.dp(context, 6f))
            )

            val pillBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                val r24 = UiStyle.dpF(context, 24f)
                val r3 = UiStyle.dpF(context, 3f)
                cornerRadii = floatArrayOf(r24, r24, r3, r3, r3, r3, r24, r24)
                setColor(UiStyle.birdPillColor(context))
            }
            val pillRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = pillBg
                setPadding(UiStyle.dp(context, 4f), 0, UiStyle.dp(context, 6f), 0)
                setOnClickListener { toggleBirdInChorus(bird) }
            }

            val playCircle = FrameLayout(context).apply {
                elevation = UiStyle.dpF(context, 2f)
                setOnClickListener {
                    hideKeyboard()
                    soundManager.toggleSingleBird(bird)
                }
            }
            val playIcon = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            playCircle.addView(playIcon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            val btnPx = UiStyle.dp(context, 38f)
            pillRow.addView(playCircle, LinearLayout.LayoutParams(btnPx, btnPx))

            val nameTv = TextView(context).apply {
                text = bird.displayName(context)
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 14.5f
                gravity = Gravity.CENTER
                setPadding(UiStyle.dp(context, 4f), 0, UiStyle.dp(context, 2f), 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            pillRow.addView(nameTv)

            treeCanvas.addView(
                pillRow,
                LayoutParams(labelWidthPx, labelHeightPx).apply {
                    leftMargin = labelLeft
                    topMargin = labelTop
                }
            )

            birdSlots.add(BirdEditorSlot(bird, birdIv, haloIv, playCircle, playIcon, nameTv, pillRow))
        }

        refreshBirdTreeVisuals()
    }

    private fun toggleBirdInChorus(bird: Bird) {
        hideKeyboard()
        val isSelected = bird.uuid in draft.chorusUuids
        if (!isSelected) {
            if (draft.chorusUuids.size < 5) {
                draft = draft.copy(chorusUuids = draft.chorusUuids + bird.uuid)
                if (soundManager.isSamplingChorus) {
                    soundManager.syncSampleChorus(draft.chorusBirds)
                } else {
                    soundManager.playSingleBirdOnce(bird)
                }
            } else {
                UiStyle.shakeView(chorusListingView)
            }
        } else {
            draft = draft.copy(chorusUuids = draft.chorusUuids.filter { it != bird.uuid })
            if (soundManager.isSamplingChorus) {
                soundManager.syncSampleChorus(draft.chorusBirds)
            } else {
                soundManager.stopBird(bird.uuid)
            }
        }
        refreshHeaderUi()
        refreshBirdTreeVisuals()
    }

    fun refreshHeaderUi() {
        timeTextView.text = AlarmItem.formatSpannableTime(context, draft.hour, draft.minute, 24)

        repeatToggleBtn.text = if (draft.repeats) AppStrings.repeatOn(context) else AppStrings.repeatOff(context)
        repeatToggleBtn.background = UiStyle.roundedBg(
            if (draft.repeats) UiStyle.GREEN else UiStyle.RED,
            3f,
            context
        )

        daysRow.visibility = if (draft.repeats) View.VISIBLE else View.GONE
        dayBoxes.forEachIndexed { index, box ->
            val active = draft.days.getOrElse(index) { false }
            box.alpha = if (active) 1.0f else 0.50f
            box.findViewWithTag<View>("underline")?.visibility = if (active) View.VISIBLE else View.INVISIBLE
        }

        val hasChorus = draft.chorusUuids.isNotEmpty()
        sampleBtnCircle.alpha = if (hasChorus) 1.0f else 0.30f
        sampleBtnCircle.isEnabled = hasChorus
        sampleBtnCircle.background = UiStyle.circleBg(
            if (soundManager.isSamplingChorus) UiStyle.OFFBLACK else UiStyle.elevatedCircleColor(context),
            context
        )
        sampleBtnIcon.setImageResource(
            UiStyle.drawableId(
                context,
                if (soundManager.isSamplingChorus) "ui_stop_button" else "ui_play_button"
            )
        )

        chorusListingView.bind(draft.chorusBirds)

        saveFabCircle.isEnabled = hasChorus
        if (hasChorus) {
            saveFabCircle.background = UiStyle.circleBg(UiStyle.GREEN, context)
            saveFabIcon.setImageResource(UiStyle.drawableId(context, "ui_save_button"))
        } else {
            saveFabCircle.background = UiStyle.circleBg(Color.TRANSPARENT, context)
            saveFabIcon.setImageResource(UiStyle.drawableId(context, "ui_disabled_save"))
        }
    }

    fun refreshBirdTreeVisuals() {
        val selectedSet = draft.chorusUuids.toSet()
        val r24 = UiStyle.dpF(context, 24f)
        val r3 = UiStyle.dpF(context, 3f)
        val strokePx = UiStyle.dp(context, 1.5f).coerceAtLeast(2)
        birdSlots.forEach { slot ->
            val selected = slot.bird.uuid in selectedSet
            // Preserve true vivid bird plumage colors instead of darkening unselected birds with black SRC_ATOP mud!
            slot.birdImage.clearColorFilter()
            slot.birdImage.alpha = if (selected) 1.0f else 0.95f

            val pillBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = floatArrayOf(r24, r24, r3, r3, r3, r3, r24, r24)
                if (selected) {
                    setColor(UiStyle.birdPillSelectedColor(context))
                    setStroke(strokePx, UiStyle.GREEN)
                } else {
                    setColor(UiStyle.birdPillColor(context))
                }
            }
            slot.pillRow.background = pillBg
            val baseName = slot.bird.displayName(context)
            slot.nameTv.text = if (selected) "✓ $baseName" else baseName
            slot.nameTv.setTextColor(if (selected) UiStyle.GREEN else UiStyle.OFFBLACK)
            slot.nameTv.typeface = if (selected) UiStyle.serifRegular(context) else UiStyle.serifLight(context)

            val haloOn = soundManager.isBirdAudibleHalo(slot.bird.uuid)
            slot.haloImage.visibility = if (haloOn) View.VISIBLE else View.GONE

            val singleSinging = !soundManager.isSamplingChorus && soundManager.isBirdSinging(slot.bird.uuid)
            slot.playCircle.background = UiStyle.circleBg(
                if (singleSinging) UiStyle.OFFBLACK else UiStyle.elevatedCircleColor(context),
                context
            )
            slot.playIcon.setImageResource(
                UiStyle.drawableId(context, if (singleSinging) "ui_stop_button" else "ui_play_button")
            )
        }
    }

    fun refreshAudioIndicators() {
        refreshHeaderUi()
        refreshBirdTreeVisuals()
        val singing = soundManager.hasAnySingingBird()
        if (singing && !wasAnyBirdSinging) {
            petalOverlay.triggerGentleBurst(if (soundManager.isSamplingChorus) 2 else 1)
        }
        petalOverlay.setContinuousSinging(singing)
        wasAnyBirdSinging = singing
    }

    private fun hideKeyboard() {
        labelInput.clearFocus()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(windowToken, 0)
    }
}
