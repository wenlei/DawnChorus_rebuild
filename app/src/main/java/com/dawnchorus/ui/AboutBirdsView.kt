package com.dawnchorus.ui

import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.dawnchorus.BuildConfig
import com.dawnchorus.model.Bird
import com.dawnchorus.model.BirdCatalog
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings
import com.dawnchorus.update.UpdateManager
import kotlin.math.ceil
import kotlin.math.max

class AboutBirdsView(
    context: Context,
    private val onBirdSelected: (Bird, Int) -> Unit
) : FrameLayout(context) {

    private val scrollView: ScrollView
    private val treeCanvas: FrameLayout
    private val petalOverlay: SongPetalDriftOverlayView
    private val topEdgeOverlay: View
    private val leftOverlay: ImageView
    private val rightOverlay: ImageView
    private var lastBuiltWidth = 0
    private var lastBuiltHeight = 0
    private var bottomInsetPx = 0
    private var lastScrollY = 0
    private val plumViews = mutableListOf<InteractivePlumBlossomView>()

    init {
        setBackgroundColor(UiStyle.scrollGroundColor(context))

        scrollView = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
        }
        treeCanvas = FrameLayout(context)
        scrollView.addView(treeCanvas, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(scrollView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        petalOverlay = SongPetalDriftOverlayView(context).apply {
            setHostActive(false)
        }
        addView(petalOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        scrollView.viewTreeObserver.addOnScrollChangedListener {
            val curY = scrollView.scrollY
            val dy = curY - lastScrollY
            lastScrollY = curY
            if (dy != 0) {
                petalOverlay.onScrollDelta(dy)
            }
        }

        val overlayWidth = UiStyle.dp(context, 35f)
        leftOverlay = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(UiStyle.drawableId(context, "ui_branches_overlay_left"))
            isClickable = false
            isFocusable = false
        }
        addView(leftOverlay, LayoutParams(overlayWidth, LayoutParams.MATCH_PARENT, Gravity.START))

        rightOverlay = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(UiStyle.drawableId(context, "ui_branches_overlay_right"))
            isClickable = false
            isFocusable = false
        }
        addView(rightOverlay, LayoutParams(overlayWidth, LayoutParams.MATCH_PARENT, Gravity.END))

        topEdgeOverlay = View(context).apply {
            isClickable = false
            isFocusable = false
        }
        addView(topEdgeOverlay, LayoutParams(LayoutParams.MATCH_PARENT, UiStyle.dp(context, 22f), Gravity.TOP))
        syncEdgeGradientMasks()
    }

    fun setBottomInset(insetPx: Int) {
        if (bottomInsetPx != insetPx) {
            bottomInsetPx = insetPx
            if (width > 0 && height > 0) {
                rebuildCanvas(width, height)
            }
        }
    }

    fun setPageActive(active: Boolean) {
        petalOverlay.setHostActive(active)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (AppSettings.isInkBranchTheme(context)) {
            petalOverlay.observeTouchEvent(ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    fun refreshLocalization() {
        if (!AppSettings.isInkBranchTheme(context)) {
            petalOverlay.clearImmediately()
        }
        if (width > 0 && height > 0) {
            rebuildCanvas(width, height)
        }
        petalOverlay.syncLoopState()
    }

    fun onBirdSongPreviewStateChanged(isSinging: Boolean, newlyStarted: Boolean) {
        if (newlyStarted) {
            petalOverlay.triggerGentleBurst(2)
        }
        petalOverlay.setContinuousSinging(isSinging)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && (w != lastBuiltWidth || h != lastBuiltHeight)) {
            post { rebuildCanvas(w, h) }
        }
    }

    private fun rebuildCanvas(w: Int, h: Int) {
        lastBuiltWidth = w
        lastBuiltHeight = h
        treeCanvas.removeAllViews()
        plumViews.clear()

        val topOffset = -UiStyle.dp(context, 45f)
        // ui_branches.png & ui_branches_bottom.png are native 750x1334 (16:9).
        // Locking segment height to native aspect ratio prevents 20:9 tall screens from
        // stretching branches vertically away from width-scaled bird claws!
        val tileH = (w * 1334f / 750f).toInt()
        val maxBirdTop = BirdCatalog.birds.maxOfOrNull { it.layoutForTheme(context).top } ?: 3.85f
        val branchSegments = ceil((maxBirdTop + 0.24f).toDouble()).toInt().coerceAtLeast(4)

        val creditsBox = buildCreditsFooter()
        creditsBox.measure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
        val totalHeight = max(
            (tileH * (branchSegments + 0.7f)).toInt() + topOffset,
            (branchSegments * tileH) + creditsBox.measuredHeight
        )
        treeCanvas.layoutParams = LayoutParams(w, totalHeight)

        val isInk = AppSettings.isInkBranchTheme(context)
        setBackgroundColor(UiStyle.scrollGroundColor(context))
        syncEdgeGradientMasks()
        val bottomBranchDrawable = AppSettings.themedDrawableName(context, "ui_branches_bottom")

        for (segment in 0 until branchSegments) {
            val segBranchDrawable = AppSettings.themedBranchSegmentDrawable(context, segment)
            val branchIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_XY
                val bmp = UiStyle.loadScaledBitmap(context, segBranchDrawable, w, tileH)
                if (bmp != null) setImageBitmap(bmp)
                else setImageResource(UiStyle.drawableId(context, segBranchDrawable))
            }
            treeCanvas.addView(
                branchIv,
                LayoutParams(w, tileH).apply {
                    topMargin = (segment * tileH) + topOffset
                }
            )
        }
        val bottomBranchIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            val bmp = UiStyle.loadScaledBitmap(context, bottomBranchDrawable, w, tileH)
            if (bmp != null) setImageBitmap(bmp)
            else setImageResource(UiStyle.drawableId(context, bottomBranchDrawable))
        }
        treeCanvas.addView(
            bottomBranchIv,
            LayoutParams(w, tileH).apply {
                topMargin = (branchSegments * tileH) + topOffset
            }
        )

        if (isInk) {
            for (segment in 0 until branchSegments) {
                val segTop = (segment * tileH) + topOffset
                val specs = InteractivePlumNodes.SECTION_SPECS[segment % InteractivePlumNodes.SECTION_SPECS.size]
                for (spec in specs) {
                    val plumView = InteractivePlumBlossomView(
                        context = context,
                        spec = spec,
                        branchAlpha = 1.0f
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

        val labelWidthPx = UiStyle.dp(context, 128f)
        val labelHeightPx = UiStyle.dp(context, 49f)

        BirdCatalog.birds.forEachIndexed { index, bird ->
            val layout = bird.layoutForTheme(context)
            val birdW = (layout.iconWidth * w).toInt()
            val birdH = (layout.iconHeight * w).toInt()
            val birdTop = (layout.top * tileH).toInt() + topOffset
            val birdLeft = (layout.left * w).toInt()

            val drawableName = bird.themedIconDrawable(context, layout.mirrored)
            val birdIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val bmp = UiStyle.loadScaledBitmap(context, drawableName, birdW, birdH)
                if (bmp != null) setImageBitmap(bmp)
                else setImageResource(UiStyle.drawableId(context, drawableName))
                setOnClickListener { onBirdSelected(bird, index) }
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
                UiStyle.dp(context, 8f),
                (w - labelWidthPx - UiStyle.dp(context, 8f)).coerceAtLeast(UiStyle.dp(context, 8f))
            )

            val labelBox = FrameLayout(context).apply {
                background = UiStyle.roundedBg(UiStyle.birdPillColor(context), 3f, context)
                contentDescription = "${bird.displayName(context)}. Tap for more info."
                setOnClickListener { onBirdSelected(bird, index) }
            }
            val labelTv = TextView(context).apply {
                text = bird.displayName(context)
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 15.5f
                gravity = Gravity.CENTER
                setPadding(UiStyle.dp(context, 5f), 0, UiStyle.dp(context, 5f), 0)
            }
            labelBox.addView(labelTv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            treeCanvas.addView(
                labelBox,
                LayoutParams(labelWidthPx, labelHeightPx).apply {
                    leftMargin = labelLeft
                    topMargin = labelTop
                }
            )
        }

        treeCanvas.addView(
            creditsBox,
            LayoutParams(w, LayoutParams.WRAP_CONTENT).apply {
                topMargin = branchSegments * tileH
            }
        )
    }

    private fun syncEdgeGradientMasks() {
        val isInk = AppSettings.isInkBranchTheme(context)
        if (isInk) {
            // Soft Xuan-paper scroll-edge gradient masks (#EFE6D2 -> transparent) so off-edge branches
            // and scrolling top transitions dissolve smoothly into the mounted Xuan ground instead of cutting sharply.
            val solid = UiStyle.INK_SCROLL_GROUND
            val mid = 0x99EFE6D2.toInt()
            val clear = 0x00EFE6D2
            leftOverlay.setImageDrawable(
                GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(solid, mid, clear)
                )
            )
            rightOverlay.setImageDrawable(
                GradientDrawable(
                    GradientDrawable.Orientation.RIGHT_LEFT,
                    intArrayOf(solid, mid, clear)
                )
            )
            leftOverlay.layoutParams = (leftOverlay.layoutParams as LayoutParams).apply {
                width = UiStyle.dp(context, 22f)
            }
            rightOverlay.layoutParams = (rightOverlay.layoutParams as LayoutParams).apply {
                width = UiStyle.dp(context, 22f)
            }
            leftOverlay.alpha = 1.0f
            rightOverlay.alpha = 1.0f

            topEdgeOverlay.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(solid, 0x88EFE6D2.toInt(), clear)
            )
            topEdgeOverlay.visibility = View.VISIBLE
        } else {
            leftOverlay.setImageResource(UiStyle.drawableId(context, "ui_branches_overlay_left"))
            rightOverlay.setImageResource(UiStyle.drawableId(context, "ui_branches_overlay_right"))
            leftOverlay.layoutParams = (leftOverlay.layoutParams as LayoutParams).apply {
                width = UiStyle.dp(context, 35f)
            }
            rightOverlay.layoutParams = (rightOverlay.layoutParams as LayoutParams).apply {
                width = UiStyle.dp(context, 35f)
            }
            leftOverlay.alpha = 1.0f
            rightOverlay.alpha = 1.0f
            topEdgeOverlay.visibility = View.GONE
        }
    }

    private fun buildCreditsFooter(): LinearLayout {
        val creditsBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val sidePad = UiStyle.dp(context, 38f)
            setPadding(sidePad, UiStyle.dp(context, 92f), sidePad, UiStyle.dp(context, 48f) + bottomInsetPx)
        }

        val zh = AppSettings.isChinese(context)
        val attributionDocUrl = "https://github.com/wenlei/DawnChorus_rebuild/blob/master/MEDIA_ATTRIBUTION.md"
        val creditEntries = if (zh) {
            listOf(
                Triple(
                    "Dawn Chorus 原版由卡内基自然历史博物馆、匹兹堡护鸟行动（BirdSafe Pittsburgh）与卡内基博物馆创新工作室联合出品。",
                    "carnegiemnh.org",
                    "https://carnegiemnh.org/"
                ),
                Triple(
                    "“原版水彩”主题下的 20 种北美鸟类插画由 Sam Ticknor 绘制（6 种东亚鸟类为同风格水粉重制）；“宋院腊梅”主题下的全部 26 种鸟类立绘均为借鉴宋代画院工笔丝毛设色技法创作的数字绘本。",
                    "samt.xyz",
                    "https://www.samt.xyz/"
                ),
                Triple(
                    "原版水彩树枝与花卉长卷由卡内基自然历史博物馆驻馆艺术家 Ashley Cecil 绘制；新增“宋院腊梅”树枝长卷与可交互磬口腊梅为借鉴宋代院体《蜡梅山禽图》笔意创作的数字画卷。",
                    "ashleycecil.com",
                    "https://www.ashleycecil.com/"
                ),
                Triple(
                    "原版商业发布曾采用康奈尔大学麦考利图书馆录音与 Steve Gosser 摄影（开源仓库已移除）；本现代重构版全部 26 种物种照片与频谱降噪鸟鸣均采用 Wikimedia Commons 与 iNaturalist 开放授权（CC0 / CC BY / CC BY-SA），每张鸟类卡片底部均附作者署名。",
                    "查看完整开放授权与作者清单",
                    attributionDocUrl
                ),
                Triple(
                    AppStrings.originalAuthorIntro(context),
                    "github.com/CMP-Studio/DawnChorus",
                    UpdateManager.ORIGINAL_AUTHOR_GITHUB_URL
                )
            )
        } else {
            listOf(
                Triple(
                    "Dawn Chorus was originally created by Carnegie Museum of Natural History, BirdSafe Pittsburgh, and the Innovation Studio at Carnegie Museums of Pittsburgh.",
                    "carnegiemnh.org",
                    "https://carnegiemnh.org/"
                ),
                Triple(
                    "In the Original Watercolor theme, the 20 North American bird illustrations are by Sam Ticknor (with 6 East Asian gouache homages); in the Song Court Wintersweet theme, all 26 bird paintings are newly rendered in Song-dynasty Imperial Academy gongbi brushwork.",
                    "samt.xyz",
                    "https://www.samt.xyz/"
                ),
                Triple(
                    "Original watercolor branch and flora scroll illustrations by Ashley Cecil, artist-in-residence at Carnegie Museum of Natural History; the added Song Court Wintersweet scroll and interactive wintersweet blossoms are digital paintings inspired by Song-dynasty court wintersweet studies.",
                    "ashleycecil.com",
                    "https://www.ashleycecil.com/"
                ),
                Triple(
                    "Original 2017 release credited Macaulay Library & Steve Gosser (removed upon open-sourcing). All 26 photographs & studio-denoised bird songs in this rebuild use open Creative Commons media (CC0 / CC BY / CC BY-SA) from Wikimedia Commons & iNaturalist, credited on each bird card.",
                    "Full Media Attribution (GitHub)",
                    attributionDocUrl
                ),
                Triple(
                    AppStrings.originalAuthorIntro(context),
                    "github.com/CMP-Studio/DawnChorus",
                    UpdateManager.ORIGINAL_AUTHOR_GITHUB_URL
                )
            )
        }

        creditEntries.forEach { (desc, linkLabel, url) ->
            val itemLayout = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setOnClickListener {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
            }

            val descTv = TextView(context).apply {
                text = desc
                typeface = UiStyle.serifRegular(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 15.5f
                setLineSpacing(UiStyle.dpF(context, 2f), 1.0f)
            }
            itemLayout.addView(descTv)

            val urlBtn = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = UiStyle.roundedBg(
                    UiStyle.headerPaperColor(context),
                    3f,
                    context,
                    1f,
                    UiStyle.trackInsetColor(context)
                )
                val pad = UiStyle.dp(context, 10f)
                setPadding(pad, pad, pad, pad)
            }
            val urlTv = TextView(context).apply {
                text = linkLabel
                typeface = UiStyle.serifLight(context)
                setTextColor(UiStyle.OFFBLACK)
                textSize = 15f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val arrowIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_right_arrow"))
                setColorFilter(UiStyle.OFFBLACK)
            }
            urlBtn.addView(urlTv)
            urlBtn.addView(arrowIv, LinearLayout.LayoutParams(UiStyle.dp(context, 11f), UiStyle.dp(context, 11f)))

            itemLayout.addView(
                urlBtn,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = UiStyle.dp(context, 7f)
                    bottomMargin = UiStyle.dp(context, 20f)
                }
            )
            creditsBox.addView(itemLayout)
        }

        // Subtle plain version caption at the very bottom (no box, no auto-update controls)
        creditsBox.addView(TextView(context).apply {
            text = "${AppStrings.appDisplayName(context)} v${BuildConfig.VERSION_NAME}"
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.GRAY)
            textSize = 13.5f
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, UiStyle.dp(context, 6f), 0, 0)
        })

        return creditsBox
    }
}
