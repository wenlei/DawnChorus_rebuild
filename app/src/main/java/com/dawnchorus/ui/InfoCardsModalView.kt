package com.dawnchorus.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Outline
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import com.dawnchorus.model.Bird
import com.dawnchorus.model.BirdCatalog
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings

class InfoCardsModalView(
    context: Context,
    private val soundManager: PreviewSoundManager,
    private val onClose: () -> Unit
) : FrameLayout(context) {

    private val viewPager: ViewPager
    private val dismissWrap: FrameLayout
    private val playButtonUpdaters = HashMap<String, () -> Unit>()

    init {
        setBackgroundColor(UiStyle.modalVeilColor(context))
        isClickable = true

        viewPager = ViewPager(context).apply {
            offscreenPageLimit = 1
            addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageSelected(position: Int) {
                    soundManager.stopAll()
                }
            })
        }
        addView(viewPager, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        dismissWrap = FrameLayout(context)
        val dismissBtn = FrameLayout(context).apply {
            background = UiStyle.circleBg(UiStyle.OFFBLACK, context)
            elevation = UiStyle.dpF(context, 3f)
            contentDescription = "Close Info Cards. Button."
            setOnClickListener {
                soundManager.stopAll()
                onClose()
            }
            val iv = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_dismiss_button"))
            }
            addView(iv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        }
        val fabSize = UiStyle.dp(context, 56f)
        dismissWrap.addView(dismissBtn, LayoutParams(fabSize, fabSize, Gravity.CENTER))
        addView(
            dismissWrap,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
                bottomMargin = UiStyle.dp(context, 30f)
            }
        )
    }

    fun setInsets(topInsetPx: Int, bottomInsetPx: Int) {
        viewPager.setPadding(0, topInsetPx + UiStyle.dp(context, 10f), 0, bottomInsetPx + UiStyle.dp(context, 96f))
        viewPager.clipToPadding = false
        (dismissWrap.layoutParams as LayoutParams).bottomMargin = UiStyle.dp(context, 26f) + bottomInsetPx
    }

    fun refreshPlayButtons() {
        playButtonUpdaters.values.forEach { it.invoke() }
    }

    fun refreshLocalization() {
        setBackgroundColor(UiStyle.modalVeilColor(context))
        if (viewPager.adapter != null) {
            val cur = viewPager.currentItem
            playButtonUpdaters.clear()
            viewPager.adapter = BirdCardsPagerAdapter()
            viewPager.setCurrentItem(cur, false)
        }
    }

    fun openAt(birdIndex: Int) {
        setBackgroundColor(UiStyle.modalVeilColor(context))
        playButtonUpdaters.clear()
        viewPager.adapter = BirdCardsPagerAdapter()
        viewPager.setCurrentItem(birdIndex.coerceIn(0, BirdCatalog.birds.lastIndex), false)
        alpha = 0f
        visibility = View.VISIBLE
        animate().alpha(1f).setDuration(200L).start()
    }

    private inner class BirdCardsPagerAdapter : PagerAdapter() {
        override fun getCount(): Int = BirdCatalog.birds.size

        override fun isViewFromObject(view: View, obj: Any): Boolean = view === obj

        override fun instantiateItem(container: ViewGroup, position: Int): Any {
            val bird = BirdCatalog.birds[position]
            val page = buildFlippableCardPage(bird)
            container.addView(page, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            return page
        }

        override fun destroyItem(container: ViewGroup, position: Int, obj: Any) {
            val bird = BirdCatalog.birds.getOrNull(position)
            if (bird != null) playButtonUpdaters.remove(bird.uuid)
            container.removeView(obj as View)
        }
    }

    private fun buildFlippableCardPage(bird: Bird): FrameLayout {
        val outer = FrameLayout(context)
        val screenW = resources.displayMetrics.widthPixels
        val cardWidth = (screenW * 0.90f).toInt()

        val flipHolder = FrameLayout(context).apply {
            cameraDistance = 12000f * resources.displayMetrics.density
        }

        var showingBirdSide = true
        lateinit var birdFace: View
        lateinit var orgFace: View

        fun flipCard() {
            soundManager.stopBird(bird.uuid)
            refreshPlayButtons()
            val outAnim = ObjectAnimator.ofFloat(flipHolder, View.ROTATION_Y, 0f, 90f).apply {
                duration = 120L
                interpolator = AccelerateInterpolator()
            }
            outAnim.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    showingBirdSide = !showingBirdSide
                    birdFace.visibility = if (showingBirdSide) View.VISIBLE else View.GONE
                    orgFace.visibility = if (showingBirdSide) View.GONE else View.VISIBLE
                    flipHolder.rotationY = -90f
                    ObjectAnimator.ofFloat(flipHolder, View.ROTATION_Y, -90f, 0f).apply {
                        duration = 120L
                        interpolator = DecelerateInterpolator()
                        start()
                    }
                }
            })
            outAnim.start()
        }

        birdFace = buildBirdSide(bird, cardWidth) { flipCard() }
        orgFace = buildOrgSide(bird, cardWidth) { flipCard() }.apply { visibility = View.GONE }

        flipHolder.addView(birdFace, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        flipHolder.addView(orgFace, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        outer.addView(
            flipHolder,
            LayoutParams(cardWidth, LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL).apply {
                topMargin = UiStyle.dp(context, 8f)
                bottomMargin = UiStyle.dp(context, 8f)
            }
        )
        return outer
    }

    private fun buildBirdSide(bird: Bird, cardWidth: Int, onFlip: () -> Unit): FrameLayout {
        val card = FrameLayout(context).apply {
            background = UiStyle.roundedBg(UiStyle.headerPaperColor(context), 3f, context)
            elevation = UiStyle.dpF(context, 3f)
        }

        val p = UiStyle.dp(context, 15f)
        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            setPadding(p, p, p, UiStyle.dp(context, 24f))
            clipToPadding = false
        }
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val photoWidth = (cardWidth - p * 2).coerceAtLeast(UiStyle.dp(context, 160f))
        val photoHeight = UiStyle.computeAdaptivePhotoHeight(context, bird.infoCardImage, photoWidth)
        val photoBox = FrameLayout(context).apply {
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, UiStyle.dpF(context, 3f))
                }
            }
            contentDescription = "Tap to hear ${bird.displayName(context)} song."
            setOnClickListener {
                soundManager.toggleSingleBird(bird, maxDurationMs = bird.chirpLengthMs)
            }
        }

        val photoIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            val bmp = UiStyle.loadScaledBitmap(context, bird.infoCardImage, photoWidth, photoHeight)
            if (bmp != null) setImageBitmap(bmp)
            else setImageResource(UiStyle.drawableId(context, bird.infoCardImage))
        }
        photoBox.addView(photoIv, LayoutParams(LayoutParams.MATCH_PARENT, photoHeight))

        val playCircle = FrameLayout(context).apply {
            elevation = UiStyle.dpF(context, 2f)
        }
        val playIcon = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        playCircle.addView(playIcon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        fun syncPlayUi() {
            val singing = soundManager.isBirdSinging(bird.uuid)
            playCircle.background = UiStyle.circleBg(
                if (singing) UiStyle.OFFBLACK else UiStyle.elevatedCircleColor(context),
                context
            )
            playIcon.setImageResource(
                UiStyle.drawableId(context, if (singing) "ui_stop_button" else "ui_play_button")
            )
        }
        syncPlayUi()
        playButtonUpdaters[bird.uuid] = ::syncPlayUi

        val btnSize = UiStyle.dp(context, 40f)
        photoBox.addView(
            playCircle,
            LayoutParams(btnSize, btnSize, Gravity.BOTTOM or Gravity.START).apply {
                val m = UiStyle.dp(context, 10f)
                setMargins(m, m, m, m)
            }
        )
        col.addView(
            photoBox,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, photoHeight).apply {
                bottomMargin = UiStyle.dp(context, 15f)
            }
        )

        val zh = AppSettings.isChinese(context)
        col.addView(TextView(context).apply {
            text = if (zh) bird.nameZh else bird.name.uppercase()
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 20f
            gravity = Gravity.CENTER_HORIZONTAL
        })

        col.addView(TextView(context).apply {
            text = if (zh) "${bird.name} · ${bird.latinName}" else bird.latinName
            setTypeface(UiStyle.serifRegular(context), Typeface.ITALIC)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 14.5f
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, UiStyle.dp(context, 3f), 0, UiStyle.dp(context, 15f))
        })

        col.addView(TextView(context).apply {
            text = bird.displayText(context)
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 16f
            setLineSpacing(UiStyle.dpF(context, 3.5f), 1.0f)
            setPadding(0, 0, 0, UiStyle.dp(context, 15f))
        })

        col.addView(TextView(context).apply {
            text = AppStrings.groupIntro(context, bird.group)
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 15.5f
            setLineSpacing(UiStyle.dpF(context, 2.5f), 1.0f)
            setPadding(0, 0, 0, UiStyle.dp(context, 10f))
        })

        val flipBtn = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiStyle.roundedBg(
                UiStyle.elevatedCircleColor(context),
                3f,
                context,
                1f,
                UiStyle.trackInsetColor(context)
            )
            val pad = UiStyle.dp(context, 10f)
            setPadding(pad, pad, pad, pad)
            setOnClickListener { onFlip() }
        }
        flipBtn.addView(TextView(context).apply {
            text = AppStrings.moreAboutGroup(context, bird.group)
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 15.5f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        flipBtn.addView(
            ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_right_arrow"))
                setColorFilter(UiStyle.OFFBLACK)
            },
            LinearLayout.LayoutParams(UiStyle.dp(context, 11f), UiStyle.dp(context, 11f))
        )
        col.addView(flipBtn)

        col.addView(TextView(context).apply {
            text = bird.credit.formatCaption(context)
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.GRAY)
            textSize = 12f
            setLineSpacing(UiStyle.dpF(context, 2f), 1.0f)
            setPadding(UiStyle.dp(context, 2f), UiStyle.dp(context, 12f), UiStyle.dp(context, 2f), 0)
        })

        scroll.addView(col)
        card.addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val cardBottom = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(
                UiStyle.drawableId(
                    context,
                    AppSettings.themedDrawableName(context, "ui_card_bottom")
                )
            )
        }
        card.addView(
            cardBottom,
            LayoutParams(LayoutParams.MATCH_PARENT, UiStyle.dp(context, 12f), Gravity.BOTTOM)
        )
        return card
    }

    private fun buildOrgSide(bird: Bird, cardWidth: Int, onFlipBack: () -> Unit): FrameLayout {
        val card = FrameLayout(context).apply {
            background = UiStyle.roundedBg(UiStyle.headerPaperColor(context), 3f, context)
            elevation = UiStyle.dpF(context, 3f)
        }

        val p = UiStyle.dp(context, 15f)
        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            setPadding(p, p, p, UiStyle.dp(context, 24f))
            clipToPadding = false
        }
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val (orgDrawable, orgTitle, orgBody) = AppStrings.orgCardContent(context, bird.group)

        val photoWidth = (cardWidth - p * 2).coerceAtLeast(UiStyle.dp(context, 160f))
        val photoHeight = UiStyle.computeAdaptivePhotoHeight(context, orgDrawable, photoWidth)
        val photoIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, UiStyle.dpF(context, 3f))
                }
            }
            val bmp = UiStyle.loadScaledBitmap(context, orgDrawable, photoWidth, photoHeight)
            if (bmp != null) setImageBitmap(bmp)
            else setImageResource(UiStyle.drawableId(context, orgDrawable))
        }
        col.addView(
            photoIv,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, photoHeight).apply {
                bottomMargin = UiStyle.dp(context, 15f)
            }
        )

        col.addView(TextView(context).apply {
            text = orgTitle
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 19.5f
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(UiStyle.dp(context, 10f), 0, UiStyle.dp(context, 10f), UiStyle.dp(context, 15f))
        })

        col.addView(TextView(context).apply {
            text = orgBody
            typeface = UiStyle.serifRegular(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 16f
            setLineSpacing(UiStyle.dpF(context, 3.5f), 1.0f)
            setPadding(0, 0, 0, UiStyle.dp(context, 15f))
        })

        val backBtn = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiStyle.roundedBg(
                UiStyle.elevatedCircleColor(context),
                3f,
                context,
                1f,
                UiStyle.trackInsetColor(context)
            )
            val pad = UiStyle.dp(context, 10f)
            setPadding(pad, pad, pad, pad)
            setOnClickListener { onFlipBack() }
        }
        backBtn.addView(
            ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(context, "ui_left_arrow"))
                setColorFilter(UiStyle.OFFBLACK)
            },
            LinearLayout.LayoutParams(UiStyle.dp(context, 11f), UiStyle.dp(context, 11f)).apply {
                rightMargin = UiStyle.dp(context, 8f)
            }
        )
        backBtn.addView(TextView(context).apply {
            text = bird.displayName(context)
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        col.addView(backBtn)

        col.addView(TextView(context).apply {
            text = AppStrings.orgPhotoCredit(context, bird.group)
            typeface = UiStyle.serifLight(context)
            setTextColor(UiStyle.GRAY)
            textSize = 12f
            setPadding(UiStyle.dp(context, 2f), UiStyle.dp(context, 12f), UiStyle.dp(context, 2f), 0)
        })

        scroll.addView(col)
        card.addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val cardBottom = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            setImageResource(
                UiStyle.drawableId(
                    context,
                    AppSettings.themedDrawableName(context, "ui_card_bottom")
                )
            )
        }
        card.addView(
            cardBottom,
            LayoutParams(LayoutParams.MATCH_PARENT, UiStyle.dp(context, 12f), Gravity.BOTTOM)
        )
        return card
    }
}
