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
    val sizeDp: Float
)

/**
 * 2K-painted Southern Song Ma Lin *Layers of Icy Silk* (`马麟《层叠冰绡》绿萼白梅`)
 * interactive branch-node placements & spring-physics blossom views.
 *
 * Every coordinate `(nx, ny)` is snapped 0.0px onto an actual boneless tea-ink branch pixel
 * and verified for zero overlap against all 26 bird icons and label pills across all 6 scroll segments.
 */
object InteractivePlumNodes {

    // Woody pedicel base inside every 2K sprite (`ui_plum_node_*_ink.png`)
    const val PIVOT_X_NORM = 0.50f
    const val PIVOT_Y_NORM = 0.84f

    val SECTION_SPECS: List<List<PlumNodeSpec>> = listOf(
        // Section 1 (起卷 · ui_branches_ink_1)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5127f, 0.1421f, 68.0f, 70f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.5867f, 0.2155f, 54.8f, 58f),
            PlumNodeSpec(PlumNodeKind.DORSAL, 0.8493f, 0.1799f, -25.1f, 62f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5220f, 0.5525f, -53.3f, 68f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.5253f, 0.7826f, -52.7f, 58f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.8893f, 0.4100f, 52.2f, 66f)
        ),
        // Section 2 (承卷 · ui_branches_ink_2)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN, 0.4940f, 0.1496f, -56.5f, 70f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.5440f, 0.0701f, -68.0f, 58f),
            PlumNodeSpec(PlumNodeKind.DORSAL, 0.5073f, 0.4175f, -18.4f, 62f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.8067f, 0.7166f, -68.0f, 68f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.1413f, 0.6889f, 18.7f, 58f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.7307f, 0.8302f, -30.3f, 66f)
        ),
        // Section 3 (转卷 · ui_branches_ink_3)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5553f, 0.1957f, 31.6f, 70f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.5387f, 0.3467f, 59.2f, 58f),
            PlumNodeSpec(PlumNodeKind.DORSAL, 0.7053f, 0.3351f, -51.8f, 62f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.4953f, 0.5821f, -60.9f, 68f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.8727f, 0.6248f, -19.1f, 58f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.4887f, 0.8639f, 21.1f, 66f)
        ),
        // Section 4 (合卷 · ui_branches_ink_4)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5780f, 0.0971f, -32.3f, 70f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.4660f, 0.2785f, 59.8f, 58f),
            PlumNodeSpec(PlumNodeKind.DORSAL, 0.9080f, 0.2639f, -6.5f, 62f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.5100f, 0.3891f, -41.5f, 68f),
            PlumNodeSpec(PlumNodeKind.BUD, 0.3407f, 0.6214f, -68.0f, 58f),
            PlumNodeSpec(PlumNodeKind.OPEN, 0.2200f, 0.8699f, 43.0f, 66f)
        )
    )

    // Alarm Ringing screen interactive nodes (clear of all 5 chorus bird perches)
    val ALARM_SPECS: List<PlumNodeSpec> = listOf(
        PlumNodeSpec(PlumNodeKind.OPEN, 0.5500f, 0.1600f, 13.3f, 70f),
        PlumNodeSpec(PlumNodeKind.BUD, 0.4207f, 0.1930f, -10.7f, 58f),
        PlumNodeSpec(PlumNodeKind.OPEN, 0.7547f, 0.3242f, 57.2f, 68f),
        PlumNodeSpec(PlumNodeKind.DORSAL, 0.4573f, 0.4906f, -19.2f, 62f),
        PlumNodeSpec(PlumNodeKind.BUD, 0.5407f, 0.6109f, 8.6f, 58f)
    )
}

class InteractivePlumBlossomView(
    context: Context,
    val spec: PlumNodeSpec,
    branchAlpha: Float = 1.0f,
    private val onEmitBurst: (
        screenX: Float,
        screenY: Float,
        count: Int,
        includeWholeFlower: Boolean,
        withPollen: Boolean,
        windVxDp: Float
    ) -> Unit
) : FrameLayout(context) {

    val sizePx: Int = UiStyle.dp(context, spec.sizeDp)
    var currentKind: PlumNodeKind = spec.kind
        private set

    private val blossomIv: ImageView
    private val swayPhase: Float = Random.nextFloat() * 6.283185f
    private val swayRate: Float = 1.25f + Random.nextFloat() * 0.45f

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

        val pivotPxX = sizePx * InteractivePlumNodes.PIVOT_X_NORM
        val pivotPxY = sizePx * InteractivePlumNodes.PIVOT_Y_NORM
        pivotX = pivotPxX
        pivotY = pivotPxY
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
     * Computes the exact live screen coordinates `(screenX, screenY)` of the rotated plum corolla center,
     * immune to child view rotation/scale matrix offsets.
     */
    fun getCorollaScreenCenter(outXY: FloatArray): Boolean {
        if (!isShown || width <= 0 || height <= 0) return false
        val p = parent as? View ?: return false
        p.getLocationOnScreen(parentScreenLoc)
        val pedicelParentX = left + pivotX
        val pedicelParentY = top + pivotY
        val stemLen = sizePx * 0.40f
        val rad = Math.toRadians(rotation.toDouble())
        val dx = (stemLen * sin(rad)).toFloat()
        val dy = (-stemLen * cos(rad)).toFloat()
        outXY[0] = parentScreenLoc[0] + pedicelParentX + dx
        outXY[1] = parentScreenLoc[1] + pedicelParentY + dy
        return true
    }

    /**
     * Called each frame by [SongPetalDriftOverlayView] while visible in `没骨淡墨` mode
     * so blossoms on the branch gently breathe and sway in the morning air.
     */
    fun updateAmbientSway(timeSec: Float) {
        ambientOffsetDeg =
            sin(timeSec * swayRate + swayPhase) * 3.1f +
                sin(timeSec * (swayRate * 0.53f) + swayPhase * 1.7f) * 1.5f
        rotation = spec.rotDeg + ambientOffsetDeg + springOffsetDeg
    }

    private fun handleUserTap() {
        val hasCenter = getCorollaScreenCenter(tmpCorollaOut)
        if (currentKind == PlumNodeKind.BUD) {
            // 点蕾绽放: Unfurl green-calyx bud into double-tiered Ma Lin white plum blossom!
            currentKind = PlumNodeKind.OPEN
            settledScale = 1.06f
            blossomIv.bindSprite(PlumNodeKind.OPEN)
            startSpringAnimation(
                durationMs = 740L,
                rotAmpDeg = 14.5f,
                isBloomUnfurl = true
            )
            if (hasCenter) {
                onEmitBurst(tmpCorollaOut[0], tmpCorollaOut[1], 8, false, true, 0f)
            }
        } else {
            // 点花颤枝落英: Damped spring tremble around woody pedicel + lush petal & whole-flower shower!
            startSpringAnimation(
                durationMs = 800L,
                rotAmpDeg = 17.5f,
                isBloomUnfurl = false
            )
            if (hasCenter) {
                onEmitBurst(tmpCorollaOut[0], tmpCorollaOut[1], 9, true, true, 0f)
            }
        }
    }

    /**
     * Applies a directional wind impulse from finger swipe, scroll breeze, or nearby bird song.
     */
    fun applyWindGust(
        impulseDeg: Float,
        windVxDp: Float = 0f,
        shedPetals: Int = 0,
        respectCooldown: Boolean = true
    ) {
        val now = SystemClock.uptimeMillis()
        if (respectCooldown && now - lastGustElapsedMs < 300L) return
        lastGustElapsedMs = now

        val clampedAmp = impulseDeg.coerceIn(-16f, 16f)
        startSpringAnimation(
            durationMs = 840L,
            rotAmpDeg = clampedAmp,
            isBloomUnfurl = false,
            subtlePulse = true
        )
        if (shedPetals > 0 && getCorollaScreenCenter(tmpCorollaOut)) {
            onEmitBurst(
                tmpCorollaOut[0],
                tmpCorollaOut[1],
                shedPetals,
                false,
                false,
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
                val decay = exp(-3.9f * t)
                springOffsetDeg = rotAmpDeg * decay * sin(20.5f * t)
                rotation = spec.rotDeg + ambientOffsetDeg + springOffsetDeg

                val sc = when {
                    isBloomUnfurl -> {
                        if (t < 0.32f) {
                            val u = t / 0.32f
                            0.64f + (1.20f - 0.64f) * (1f - (1f - u) * (1f - u))
                        } else {
                            val u = (t - 0.32f) / 0.68f
                            settledScale + (1.20f - settledScale) * exp(-4.2f * u) * cos(7.5f * u)
                        }
                    }
                    subtlePulse -> {
                        settledScale * (1f + 0.045f * decay * sin(12f * t))
                    }
                    else -> {
                        settledScale * (1f + 0.10f * decay * sin(14f * t))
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
