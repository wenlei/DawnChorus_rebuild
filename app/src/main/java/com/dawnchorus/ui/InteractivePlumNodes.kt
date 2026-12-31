package com.dawnchorus.ui

import android.animation.ValueAnimator
import android.content.Context
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class PlumNodeKind(val drawableName: String) {
    OPEN("ui_plum_node_open_ink"),
    BUD("ui_plum_node_bud_ink"),
    DORSAL("ui_plum_node_dorsal_ink")
}

data class PlumNodeSpec(
    val kind: PlumNodeKind,
    val nx: Float,
    val ny: Float,
    val rotDeg: Float,
    val touchBoxDp: Float = 48f
)

/**
 * Harmonized Song-Dynasty Ma Lin *Layers of Icy Silk* (`马麟《层叠冰绡》没骨淡墨绿萼白梅`)
 * interactive branch-node placements & restrained spring-physics views.
 *
 * Visual flowers occupy a delicate ~14-24dp Song painting scale inside a comfortable 48dp
 * transparent touch box, using the exact tea-ink & warm Xuan-ivory color gamut of the scroll.
 */
object InteractivePlumNodes {

    // Woody pedicel base inside every 184x184 sprite (`ui_plum_node_*_ink.png`)
    const val PIVOT_X_NORM = 0.50f
    const val PIVOT_Y_NORM = 0.72f

    val SECTION_SPECS: List<List<PlumNodeSpec>> = listOf(
        // Section 1 (起卷 · ui_branches_ink_1)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5127f, 0.1421f, 68.0f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.5867f, 0.2155f, 54.8f),
            PlumNodeSpec(PlumNodeKind.DORSAL, 0.8493f, 0.1799f, -25.1f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5220f, 0.5525f, -53.3f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.5253f, 0.7826f, -52.7f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.8893f, 0.4100f, 52.2f)
        ),
        // Section 2 (承卷 · ui_branches_ink_2)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN, 0.4940f, 0.1496f, -56.5f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.5440f, 0.0701f, -68.0f),
            PlumNodeSpec(PlumNodeKind.DORSAL, 0.5073f, 0.4175f, -18.4f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.8067f, 0.7166f, -68.0f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.1413f, 0.6889f, 18.7f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.7307f, 0.8302f, -30.3f)
        ),
        // Section 3 (转卷 · ui_branches_ink_3)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5553f, 0.1957f, 31.6f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.5387f, 0.3467f, 59.2f),
            PlumNodeSpec(PlumNodeKind.DORSAL, 0.7053f, 0.3351f, -51.8f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.4953f, 0.5821f, -60.9f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.8727f, 0.6248f, -19.1f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.4887f, 0.8639f, 21.1f)
        ),
        // Section 4 (合卷 · ui_branches_ink_4)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5780f, 0.0971f, -32.3f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.4660f, 0.2785f, 59.8f),
            PlumNodeSpec(PlumNodeKind.DORSAL, 0.9080f, 0.2639f, -6.5f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5100f, 0.3891f, -41.5f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.3407f, 0.6214f, -68.0f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.2200f, 0.8699f, 43.0f)
        )
    )

    val ALARM_SPECS: List<PlumNodeSpec> = listOf(
        PlumNodeSpec(PlumNodeKind.OPEN, 0.5500f, 0.1600f, 13.3f),
        PlumNodeSpec(PlumNodeKind.BUD, 0.4207f, 0.1930f, -10.7f),
        PlumNodeSpec(PlumNodeKind.OPEN, 0.7547f, 0.3242f, 57.2f),
        PlumNodeSpec(PlumNodeKind.DORSAL, 0.4573f, 0.4906f, -19.2f),
        PlumNodeSpec(PlumNodeKind.BUD, 0.5407f, 0.6109f, 8.6f)
    )
}

class InteractivePlumBlossomView(
    context: Context,
    val spec: PlumNodeSpec,
    branchAlpha: Float = 1.0f,
    private val onEmitPetals: (
        screenX: Float,
        screenY: Float,
        count: Int,
        windVxDp: Float
    ) -> Unit
) : FrameLayout(context) {

    val sizePx: Int = UiStyle.dp(context, spec.touchBoxDp)
    var currentKind: PlumNodeKind = spec.kind
        private set

    private val blossomIv: ImageView
    private val swayPhase: Float = Random.nextFloat() * 6.283185f
    private val swayRate: Float = 0.85f + Random.nextFloat() * 0.35f

    private var ambientOffsetDeg: Float = 0f
    private var springOffsetDeg: Float = 0f
    private var settledScale: Float = 1.0f
    private var springAnimator: ValueAnimator? = null
    private var lastGustElapsedMs: Long = 0L
    private val parentScreenLoc = IntArray(2)
    private val tmpCorollaOut = FloatArray(2)

    init {
        clipChildren = false
        clipToPadding = false
        isClickable = true
        isFocusable = false
        alpha = branchAlpha

        pivotX = sizePx * InteractivePlumNodes.PIVOT_X_NORM
        pivotY = sizePx * InteractivePlumNodes.PIVOT_Y_NORM
        rotation = spec.rotDeg

        blossomIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            bindSprite(currentKind)
        }
        addView(blossomIv, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        setOnClickListener {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            handleUserTap()
        }
    }

    fun computeLeftMargin(canvasWidth: Int): Int =
        (spec.nx * canvasWidth - sizePx * InteractivePlumNodes.PIVOT_X_NORM).toInt()

    fun computeTopMargin(segmentTopPx: Int, segmentHeight: Int): Int =
        (segmentTopPx + spec.ny * segmentHeight - sizePx * InteractivePlumNodes.PIVOT_Y_NORM).toInt()

    private fun ImageView.bindSprite(kind: PlumNodeKind) {
        val bmp = UiStyle.loadScaledBitmap(context, kind.drawableName, sizePx, sizePx)
        if (bmp != null) {
            setImageBitmap(bmp)
        } else {
            setImageResource(UiStyle.drawableId(context, kind.drawableName))
        }
    }

    /**
     * Exact screen coordinates `(screenX, screenY)` of the delicate corolla center (~0.13 * sizePx above pedicel).
     */
    fun getCorollaScreenCenter(outXY: FloatArray): Boolean {
        if (!isShown || width <= 0 || height <= 0) return false
        val p = parent as? View ?: return false
        p.getLocationOnScreen(parentScreenLoc)
        val pedicelParentX = left + pivotX
        val pedicelParentY = top + pivotY
        val stemLen = sizePx * 0.13f
        val rad = Math.toRadians(rotation.toDouble())
        val dx = (stemLen * sin(rad)).toFloat()
        val dy = (-stemLen * cos(rad)).toFloat()
        outXY[0] = parentScreenLoc[0] + pedicelParentX + dx
        outXY[1] = parentScreenLoc[1] + pedicelParentY + dy
        return true
    }

    /**
     * Very quiet, subtle Song-painting breath (~±1.1°) so blossoms never look busy or restless.
     */
    fun updateAmbientSway(timeSec: Float) {
        ambientOffsetDeg =
            sin(timeSec * swayRate + swayPhase) * 0.78f +
                sin(timeSec * (swayRate * 0.52f) + swayPhase * 1.7f) * 0.35f
        rotation = spec.rotDeg + ambientOffsetDeg + springOffsetDeg
    }

    private fun handleUserTap() {
        val hasCenter = getCorollaScreenCenter(tmpCorollaOut)
        if (currentKind == PlumNodeKind.BUD) {
            // 点蕾轻绽: Graceful, restrained unfurl from pearl bud to delicate white plum blossom
            currentKind = PlumNodeKind.OPEN
            settledScale = 1.0f
            blossomIv.bindSprite(PlumNodeKind.OPEN)
            startSpringAnimation(
                durationMs = 660L,
                rotAmpDeg = 5.2f,
                isBloomUnfurl = true
            )
            if (hasCenter) {
                onEmitPetals(tmpCorollaOut[0], tmpCorollaOut[1], 2, 0f)
            }
        } else {
            // 点花微颤落瓣: Subtle woody stem tremor releasing 3~4 petals into pendulum-glide descent
            startSpringAnimation(
                durationMs = 680L,
                rotAmpDeg = 6.5f,
                isBloomUnfurl = false
            )
            if (hasCenter) {
                onEmitPetals(tmpCorollaOut[0], tmpCorollaOut[1], 3, 0f)
            }
        }
    }

    fun applyWindGust(
        impulseDeg: Float,
        windVxDp: Float = 0f,
        shedPetals: Int = 0,
        respectCooldown: Boolean = true
    ) {
        val now = SystemClock.uptimeMillis()
        if (respectCooldown && now - lastGustElapsedMs < 420L) return
        lastGustElapsedMs = now

        val clampedAmp = impulseDeg.coerceIn(-5.8f, 5.8f)
        startSpringAnimation(
            durationMs = 720L,
            rotAmpDeg = clampedAmp,
            isBloomUnfurl = false,
            subtlePulse = true
        )
        if (shedPetals > 0 && getCorollaScreenCenter(tmpCorollaOut)) {
            onEmitPetals(
                tmpCorollaOut[0],
                tmpCorollaOut[1],
                shedPetals.coerceAtMost(2),
                windVxDp
            )
        }
    }

    private fun startSpringAnimation(
        durationMs: Long,
        rotAmpDeg: Float,
        isBloomUnfurl: Boolean,
        subtlePulse: Boolean = false
    ) {
        springAnimator?.cancel()
        springAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                val decay = exp(-4.2f * t)
                springOffsetDeg = rotAmpDeg * decay * sin(18.5f * t)
                rotation = spec.rotDeg + ambientOffsetDeg + springOffsetDeg

                val sc = when {
                    isBloomUnfurl -> {
                        if (t < 0.36f) {
                            val u = t / 0.36f
                            0.84f + (1.04f - 0.84f) * (1f - (1f - u) * (1f - u))
                        } else {
                            val u = (t - 0.36f) / 0.64f
                            settledScale + (1.04f - settledScale) * exp(-4.5f * u) * cos(6.0f * u)
                        }
                    }
                    subtlePulse -> {
                        settledScale * (1f + 0.018f * decay * sin(11f * t))
                    }
                    else -> {
                        settledScale * (1f + 0.036f * decay * sin(13f * t))
                    }
                }
                scaleX = sc
                scaleY = sc
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        springAnimator?.cancel()
        springAnimator = null
        springOffsetDeg = 0f
        super.onDetachedFromWindow()
    }
}
