package com.dawnchorus.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import com.dawnchorus.model.Bird

/**
 * 1:1 port of ChorusListing (5 circular bird face slots + dashed empty slots).
 */
class ChorusListingView(
    context: Context,
    private val birdSizeDp: Float,
    private val marginDp: Float,
    private val interactive: Boolean,
    private val onBirdTap: ((Bird) -> Unit)? = null
) : LinearLayout(context) {

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun bind(chorus: List<Bird>) {
        removeAllViews()
        val sizePx = UiStyle.dp(context, birdSizeDp)
        val leftMarginPx = UiStyle.dp(context, 3f)
        val rightMarginPx = UiStyle.dp(context, (marginDp - 3f).coerceAtLeast(2f))
        val vertMarginPx = UiStyle.dp(context, 3f)

        for (i in 0 until 5) {
            val bird = chorus.getOrNull(i)
            val slot = FrameLayout(context)
            val lp = LayoutParams(sizePx, sizePx).apply {
                setMargins(leftMarginPx, vertMarginPx, if (i < 4) rightMarginPx else 0, vertMarginPx)
            }
            slot.layoutParams = lp

            if (bird != null) {
                slot.background = UiStyle.circleBg(UiStyle.trackInsetColor(context), context)
                slot.clipToOutline = true
                slot.outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setOval(0, 0, view.width, view.height)
                    }
                }
                if (interactive) {
                    slot.elevation = UiStyle.dpF(context, 2f)
                    slot.contentDescription = "Chorus bird ${i + 1} of 5. ${bird.name}. Tap to remove."
                    slot.setOnClickListener { onBirdTap?.invoke(bird) }
                }
                val faceDrawable = bird.themedFaceDrawable(context)
                val iv = ImageView(context).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    val bmp = UiStyle.loadScaledBitmap(context, faceDrawable, sizePx, sizePx)
                    if (bmp != null) setImageBitmap(bmp)
                    else setImageResource(UiStyle.drawableId(context, faceDrawable))
                }
                slot.addView(iv, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            } else {
                if (interactive) {
                    slot.background = UiStyle.circleBg(
                        fillColor = Color.TRANSPARENT,
                        context = context,
                        strokeWidthDp = 2f,
                        strokeColor = UiStyle.trackInsetColor(context),
                        dashed = true
                    )
                } else {
                    slot.visibility = View.INVISIBLE
                }
            }
            addView(slot)
        }
    }
}
