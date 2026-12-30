package com.dawnchorus.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.dawnchorus.model.Bird
import com.dawnchorus.model.BirdCatalog
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings
import com.dawnchorus.update.UpdateManager
import kotlin.math.max

class AboutBirdsView(
    context: Context,
    private val onBirdSelected: (Bird, Int) -> Unit,
    private val onCheckForUpdates: () -> Unit
) : FrameLayout(context) {

    private val scrollView: ScrollView
    private val treeCanvas: FrameLayout
    private var updateStatusTv: TextView? = null
    private var lastBuiltWidth = 0
    private var lastBuiltHeight = 0
    private var bottomInsetPx = 0

    init {
        setBackgroundColor(UiStyle.OFFWHITE)

        scrollView = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
        }
        treeCanvas = FrameLayout(context)
        scrollView.addView(treeCanvas, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(scrollView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val overlayWidth = UiStyle.dp(context, 35f)
        val leftOverlay = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(UiStyle.drawableId(context, "ui_branches_overlay_left"))
            isClickable = false
            isFocusable = false
        }
        addView(leftOverlay, LayoutParams(overlayWidth, LayoutParams.MATCH_PARENT, Gravity.START))

        val rightOverlay = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(UiStyle.drawableId(context, "ui_branches_overlay_right"))
            isClickable = false
            isFocusable = false
        }
        addView(rightOverlay, LayoutParams(overlayWidth, LayoutParams.MATCH_PARENT, Gravity.END))
    }

    fun setBottomInset(insetPx: Int) {
        if (bottomInsetPx != insetPx) {
            bottomInsetPx = insetPx
            if (width > 0 && height > 0) {
                rebuildCanvas(width, height)
            }
        }
    }

    fun refreshLocalization() {
        if (width > 0 && height > 0) {
            rebuildCanvas(width, height)
        }
    }

    fun refreshUpdateStatusText() {
        updateStatusTv?.let { tv ->
            val summary = UpdateManager.lastCheckedSummary
            if (summary.isNullOrBlank()) {
                tv.visibility = View.GONE
            } else {
                tv.text = summary
                tv.visibility = View.VISIBLE
            }
        }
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

        val topOffset = -UiStyle.dp(context, 45f)

        // Build Credits + Original Author GitHub + Version & Auto-Update footer first so we measure its exact height!
        val creditsBox = buildCreditsAndVersionFooter()
        creditsBox.measure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
        val totalHeight = max((h * 4.7f).toInt() + topOffset, (4 * h) + creditsBox.measuredHeight)
        treeCanvas.layoutParams = LayoutParams(w, totalHeight)

        for (segment in 0..3) {
            val branchIv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_XY
                val bmp = UiStyle.loadScaledBitmap(context, "ui_branches", w, h)
                if (bmp != null) setImageBitmap(bmp)
                else setImageResource(UiStyle.drawableId(context, "ui_branches"))
            }
            treeCanvas.addView(
                branchIv,
                LayoutParams(w, h).apply {
                    topMargin = (segment * h) + topOffset
                }
            )
        }
        val bottomBranchIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            val bmp = UiStyle.loadScaledBitmap(context, "ui_branches_bottom", w, h)
            if (bmp != null) setImageBitmap(bmp)
            else setImageResource(UiStyle.drawableId(context, "ui_branches_bottom"))
        }
        treeCanvas.addView(
            bottomBranchIv,
            LayoutParams(w, h).apply {
                topMargin = (4 * h) + topOffset
            }
        )

        val labelWidthPx = UiStyle.dp(context, 128f)
        val labelHeightPx = UiStyle.dp(context, 49f)

        BirdCatalog.birds.forEachIndexed { index, bird ->
            val birdW = (bird.about.iconWidth * w).toInt()
            val birdH = (bird.about.iconHeight * w).toInt()
            val birdTop = (bird.about.top * h).toInt() + topOffset
            val birdLeft = (bird.about.left * w).toInt()

            val drawableName = if (bird.about.mirrored) bird.iconMirroredImage else bird.iconImage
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

            val labelTop = (birdTop + birdH) - UiStyle.dp(context, bird.about.labelBottomDp)
            val labelLeft = (birdLeft - ((labelWidthPx - birdW) / 2)).coerceIn(
                UiStyle.dp(context, 8f),
                (w - labelWidthPx - UiStyle.dp(context, 8f)).coerceAtLeast(UiStyle.dp(context, 8f))
            )

            val labelBox = FrameLayout(context).apply {
                background = UiStyle.roundedBg(UiStyle.OFFWHITE_TRANSPARENT, 3f, context)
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
                topMargin = 4 * h
            }
        )
    }

    private fun buildCreditsAndVersionFooter(): LinearLayout {
        val creditsBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val sidePad = UiStyle.dp(context, 38f)
            setPadding(sidePad, UiStyle.dp(context, 92f), sidePad, UiStyle.dp(context, 54f) + bottomInsetPx)
        }

        val zh = AppSettings.isChinese(context)
        val creditEntries = if (zh) {
            listOf(
                Triple(
                    "Dawn Chorus 由卡内基自然历史博物馆、匹兹堡护鸟行动（BirdSafe Pittsburgh）与卡内基博物馆创新工作室联合出品。",
                    "carnegiemnh.org",
                    "https://carnegiemnh.org/"
                ),
                Triple(
                    "鸟类水彩插画由 Sam Ticknor 绘制。",
                    "samt.xyz",
                    "https://www.samt.xyz/"
                ),
                Triple(
                    "花卉与枝叶插画由卡内基自然历史博物馆驻馆艺术家 Ashley Cecil 绘制。",
                    "ashleycecil.com",
                    "https://www.ashleycecil.com/"
                ),
                Triple(
                    "本现代版开放授权鸟鸣（经频谱降噪重制）与物种照片源自 iNaturalist 与维基共享资源（原版鸣谢：康奈尔大学麦考利图书馆及摄影师 Steve Gosser）。",
                    "inaturalist.org",
                    "https://www.inaturalist.org/"
                ),
                Triple(
                    AppStrings.originalAuthorIntro(context),
                    "github.com/CMP-Studio/DawnChorus",
                    UpdateManager.ORIGINAL_AUTHOR_GITHUB_URL
                ),
                Triple(
                    AppStrings.modernForkIntro(context),
                    "github.com/wenlei/DawnChorus_rebuild",
                    UpdateManager.FORK_GITHUB_URL
                )
            )
        } else {
            listOf(
                Triple(
                    "Dawn Chorus is a collaboration between Carnegie Museum of Natural History, BirdSafe Pittsburgh, and the Innovation Studio at Carnegie Museums of Pittsburgh.",
                    "carnegiemnh.org",
                    "https://carnegiemnh.org/"
                ),
                Triple(
                    "Bird illustrations by Sam Ticknor.",
                    "samt.xyz",
                    "https://www.samt.xyz/"
                ),
                Triple(
                    "Flower illustrations by Ashley Cecil, artist-in-residence at Carnegie Museum of Natural History.",
                    "ashleycecil.com",
                    "https://www.ashleycecil.com/"
                ),
                Triple(
                    "Open-licensed studio-denoised bird songs & photographs curated from iNaturalist & Wikimedia Commons (original release credits: Macaulay Library & Steve Gosser).",
                    "inaturalist.org",
                    "https://www.inaturalist.org/"
                ),
                Triple(
                    AppStrings.originalAuthorIntro(context),
                    "github.com/CMP-Studio/DawnChorus",
                    UpdateManager.ORIGINAL_AUTHOR_GITHUB_URL
                ),
                Triple(
                    AppStrings.modernForkIntro(context),
                    "github.com/wenlei/DawnChorus_rebuild",
                    UpdateManager.FORK_GITHUB_URL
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
                background = UiStyle.roundedBg(UiStyle.OFFWHITE, 3f, context, 1f, UiStyle.LIGHTGRAY)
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

        // Bottom Version & Auto-Update Footer Card (at the very end of the Birds page)
        val versionCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = UiStyle.roundedBg(UiStyle.OFFWHITE_TRANSPARENT, 4f, context, 1f, UiStyle.LIGHTGRAY)
            val pad = UiStyle.dp(context, 14f)
            setPadding(pad, pad, pad, pad)
        }

        versionCard.addView(TextView(context).apply {
            text = "Dawn Chorus · ${UpdateManager.currentVersionDisplay()}"
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 16.5f
        })

        // Auto-check updates toggle row
        val autoRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiStyle.dp(context, 10f), 0, UiStyle.dp(context, 10f))
        }
        autoRow.addView(TextView(context).apply {
            text = AppStrings.autoCheckUpdatesLabel(context)
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 14.5f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })

        val autoOn = AppSettings.isAutoUpdateEnabled(context)
        val autoPill = TextView(context).apply {
            text = if (autoOn) AppStrings.enabledText(context) else AppStrings.disabledText(context)
            typeface = UiStyle.serifRegular(context)
            textSize = 13.5f
            setTextColor(UiStyle.OFFWHITE)
            gravity = Gravity.CENTER
            background = UiStyle.roundedBg(if (autoOn) UiStyle.GREEN else UiStyle.RED, 3f, context)
            setPadding(UiStyle.dp(context, 12f), UiStyle.dp(context, 5f), UiStyle.dp(context, 12f), UiStyle.dp(context, 5f))
            setOnClickListener {
                AppSettings.setAutoUpdateEnabled(context, !AppSettings.isAutoUpdateEnabled(context))
            }
        }
        autoRow.addView(autoPill)
        versionCard.addView(autoRow)

        val statusTv = TextView(context).apply {
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.GREEN)
            textSize = 14f
            setPadding(0, 0, 0, UiStyle.dp(context, 8f))
            val sum = UpdateManager.lastCheckedSummary
            if (sum.isNullOrBlank()) {
                visibility = View.GONE
            } else {
                text = sum
                visibility = View.VISIBLE
            }
        }
        updateStatusTv = statusTv
        versionCard.addView(statusTv)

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
        versionCard.addView(
            checkBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(context, 44f))
        )

        creditsBox.addView(
            versionCard,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = UiStyle.dp(context, 6f)
            }
        )

        return creditsBox
    }
}
