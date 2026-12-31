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

/**
 * 8 Song-Dynasty Court Wintersweet (`宋院折枝磬口檀心蜡梅` — 赵佶《蜡梅山禽图》与《梅花喜神谱》八势) morphologies.
 */
enum class PlumNodeKind(val drawableName: String, val isBud: Boolean = false) {
    OPEN_SOLO("ui_plum_node_open_ink"),         // ① 正仰独秀
    TILT_CUP("ui_plum_node_tilt_ink"),          // ② 斜睨窥心
    HALF_BLOOM("ui_plum_node_half_ink"),        // ③ 初绽半吐
    TWIN_CLUSTER("ui_plum_node_twin_ink"),      // ④ 并蒂双清
    NODDING_BELL("ui_plum_node_bell_ink"),      // ⑤ 悬钟侧垂
    JIUYING_SPREAD("ui_plum_node_jiuying_ink"), // ⑥ 九英舒展
    DORSAL_CUPULE("ui_plum_node_dorsal_ink"),   // ⑦ 背萼反瓣
    OPPOSITE_BUDS("ui_plum_node_bud_ink", isBud = true) // ⑧ 攒粟对蕾
}

data class PlumNodeSpec(
    val kind: PlumNodeKind,
    val nx: Float,
    val ny: Float,
    val rotDeg: Float,
    val scale: Float = 1.0f,
    val touchBoxDp: Float = 48f
)

object InteractivePlumNodes {

    // Woody pedicel base inside every 184x184 sprite (`ui_plum_node_*_ink.png`)
    const val PIVOT_X_NORM = 0.50f
    const val PIVOT_Y_NORM = 0.72f

    val FULL_BLOOM_VARIANTS = arrayOf(
        PlumNodeKind.TILT_CUP,
        PlumNodeKind.OPEN_SOLO,
        PlumNodeKind.JIUYING_SPREAD
    )

    val SECTION_SPECS: List<List<PlumNodeSpec>> = listOf(
        // Section 1 (起卷 · ui_branches_ink_1)
        listOf(
            PlumNodeSpec(PlumNodeKind.TWIN_CLUSTER, 0.5100f, 0.1425f, 62.0f, scale = 1.12f),
            PlumNodeSpec(PlumNodeKind.HALF_BLOOM, 0.5534f, 0.1886f, -118.0f, scale = 0.94f),
            PlumNodeSpec(PlumNodeKind.OPPOSITE_BUDS, 0.5944f, 0.2240f, 54.0f, scale = 0.88f),
            PlumNodeSpec(PlumNodeKind.NODDING_BELL, 0.8616f, 0.1804f, 78.0f, scale = 1.00f),
            PlumNodeSpec(PlumNodeKind.TILT_CUP, 0.8497f, 0.2549f, -72.0f, scale = 1.05f),
            PlumNodeSpec(PlumNodeKind.JIUYING_SPREAD, 0.8877f, 0.4089f, 46.0f, scale = 1.08f),
            PlumNodeSpec(PlumNodeKind.OPEN_SOLO, 0.5228f, 0.5537f, -50.0f, scale = 1.04f),
            PlumNodeSpec(PlumNodeKind.OPPOSITE_BUDS, 0.5278f, 0.7832f, -52.7f, scale = 0.94f)
        ),
        // Section 2 (承卷 · ui_branches_ink_2)
        listOf(
            PlumNodeSpec(PlumNodeKind.TILT_CUP, 0.4968f, 0.1511f, -54.0f, scale = 1.08f),
            PlumNodeSpec(PlumNodeKind.OPPOSITE_BUDS, 0.5439f, 0.0701f, -68.0f, scale = 0.90f),
            PlumNodeSpec(PlumNodeKind.HALF_BLOOM, 0.5298f, 0.2546f, 58.0f, scale = 0.94f),
            PlumNodeSpec(PlumNodeKind.DORSAL_CUPULE, 0.5071f, 0.4186f, -18.4f, scale = 0.96f),
            PlumNodeSpec(PlumNodeKind.OPPOSITE_BUDS, 0.1432f, 0.6891f, 18.7f, scale = 0.92f),
            PlumNodeSpec(PlumNodeKind.TWIN_CLUSTER, 0.8098f, 0.7172f, -64.0f, scale = 1.12f),
            PlumNodeSpec(PlumNodeKind.NODDING_BELL, 0.7789f, 0.7790f, 112.0f, scale = 0.96f),
            PlumNodeSpec(PlumNodeKind.JIUYING_SPREAD, 0.7311f, 0.8300f, -30.3f, scale = 1.05f)
        ),
        // Section 3 (转卷 · ui_branches_ink_3)
        listOf(
            PlumNodeSpec(PlumNodeKind.OPEN_SOLO, 0.5537f, 0.1975f, 31.6f, scale = 1.08f),
            PlumNodeSpec(PlumNodeKind.NODDING_BELL, 0.5401f, 0.3480f, 68.0f, scale = 0.98f),
            PlumNodeSpec(PlumNodeKind.DORSAL_CUPULE, 0.7032f, 0.3341f, -51.8f, scale = 0.94f),
            PlumNodeSpec(PlumNodeKind.TWIN_CLUSTER, 0.4958f, 0.5827f, -58.0f, scale = 1.12f),
            PlumNodeSpec(PlumNodeKind.HALF_BLOOM, 0.5340f, 0.6312f, 118.0f, scale = 0.92f),
            PlumNodeSpec(PlumNodeKind.OPPOSITE_BUDS, 0.8727f, 0.6255f, -19.1f, scale = 0.92f),
            PlumNodeSpec(PlumNodeKind.TILT_CUP, 0.4888f, 0.8646f, 21.1f, scale = 1.06f)
        ),
        // Section 4 (合卷 · ui_branches_ink_4)
        listOf(
            PlumNodeSpec(PlumNodeKind.JIUYING_SPREAD, 0.5785f, 0.0962f, -32.3f, scale = 1.08f),
            PlumNodeSpec(PlumNodeKind.HALF_BLOOM, 0.4678f, 0.2801f, 59.8f, scale = 0.96f),
            PlumNodeSpec(PlumNodeKind.NODDING_BELL, 0.9080f, 0.2651f, 84.0f, scale = 0.98f),
            PlumNodeSpec(PlumNodeKind.TWIN_CLUSTER, 0.5097f, 0.3888f, -41.5f, scale = 1.10f),
            PlumNodeSpec(PlumNodeKind.DORSAL_CUPULE, 0.4480f, 0.4093f, 132.0f, scale = 0.90f),
            PlumNodeSpec(PlumNodeKind.OPPOSITE_BUDS, 0.3301f, 0.6201f, -68.0f, scale = 0.94f),
            PlumNodeSpec(PlumNodeKind.TILT_CUP, 0.2537f, 0.8439f, 43.0f, scale = 1.06f)
        )
    )

    val ALARM_SPECS: List<PlumNodeSpec> = listOf(
        PlumNodeSpec(PlumNodeKind.TWIN_CLUSTER, 0.5532f, 0.1605f, 13.3f, scale = 1.08f),
        PlumNodeSpec(PlumNodeKind.HALF_BLOOM, 0.4187f, 0.1922f, -10.7f, scale = 0.96f),
        PlumNodeSpec(PlumNodeKind.TILT_CUP, 0.7526f, 0.3247f, 57.2f, scale = 1.05f),
        PlumNodeSpec(PlumNodeKind.NODDING_BELL, 0.4550f, 0.4911f, 72.0f, scale = 0.98f),
        PlumNodeSpec(PlumNodeKind.OPPOSITE_BUDS, 0.5417f, 0.6112f, 8.6f, scale = 0.94f),
        PlumNodeSpec(PlumNodeKind.JIUYING_SPREAD, 0.6420f, 0.3050f, -34.0f, scale = 1.02f)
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
    private val variedBloomTarget: PlumNodeKind =
        InteractivePlumNodes.FULL_BLOOM_VARIANTS[
            ((spec.nx * 1000f + spec.ny * 1000f).toInt() and 0x7FFFFFFF) %
                InteractivePlumNodes.FULL_BLOOM_VARIANTS.size
        ]

    private var ambientOffsetDeg: Float = 0f
    private var springOffsetDeg: Float = 0f
    private var settledScale: Float = spec.scale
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
        scaleX = settledScale
        scaleY = settledScale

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

    fun getCorollaScreenCenter(outXY: FloatArray): Boolean {
        if (!isShown || width <= 0 || height <= 0) return false
        val p = parent as? View ?: return false
        p.getLocationOnScreen(parentScreenLoc)
        val pedicelParentX = left + pivotX
        val pedicelParentY = top + pivotY
        val stemLen = sizePx * 0.13f * settledScale
        val rad = Math.toRadians(rotation.toDouble())
        val dx = (stemLen * sin(rad)).toFloat()
        val dy = (-stemLen * cos(rad)).toFloat()
        outXY[0] = parentScreenLoc[0] + pedicelParentX + dx
        outXY[1] = parentScreenLoc[1] + pedicelParentY + dy
        return true
    }

    fun updateAmbientSway(timeSec: Float) {
        ambientOffsetDeg =
            sin(timeSec * swayRate + swayPhase) * 0.78f +
                sin(timeSec * (swayRate * 0.52f) + swayPhase * 1.7f) * 0.35f
        rotation = spec.rotDeg + ambientOffsetDeg + springOffsetDeg
    }

    private fun handleUserTap() {
        val hasCenter = getCorollaScreenCenter(tmpCorollaOut)
        when (currentKind) {
            PlumNodeKind.OPPOSITE_BUDS -> {
                // 第一段绽放：浓金粟蕾 → 初绽半吐（微露紫檀心）
                currentKind = PlumNodeKind.HALF_BLOOM
                settledScale = (spec.scale * 1.04f).coerceAtMost(1.14f)
                blossomIv.bindSprite(currentKind)
                startSpringAnimation(durationMs = 640L, rotAmpDeg = 4.8f, isBloomUnfurl = true)
                if (hasCenter) {
                    onEmitPetals(tmpCorollaOut[0], tmpCorollaOut[1], 1, 0f)
                }
            }
            PlumNodeKind.HALF_BLOOM -> {
                // 第二段异态绽放：初绽半吐 → 斜睨窥心 / 正仰独秀 / 九英舒展（不再千篇一律）
                currentKind = variedBloomTarget
                settledScale = (spec.scale * 1.08f).coerceAtMost(1.16f)
                blossomIv.bindSprite(currentKind)
                startSpringAnimation(durationMs = 680L, rotAmpDeg = 5.6f, isBloomUnfurl = true)
                if (hasCenter) {
                    onEmitPetals(tmpCorollaOut[0], tmpCorollaOut[1], 2, 0f)
                }
            }
            else -> {
                // 点花微颤落瓣：释放 3 片凝蜡花瓣进入空气动力学飘摆滑翔
                startSpringAnimation(durationMs = 680L, rotAmpDeg = 6.4f, isBloomUnfurl = false)
                if (hasCenter) {
                    onEmitPetals(tmpCorollaOut[0], tmpCorollaOut[1], 3, 0f)
                }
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
                        val peak = settledScale * 1.05f
                        val start = settledScale * 0.85f
                        if (t < 0.36f) {
                            val u = t / 0.36f
                            start + (peak - start) * (1f - (1f - u) * (1f - u))
                        } else {
                            val u = (t - 0.36f) / 0.64f
                            settledScale + (peak - settledScale) * exp(-4.5f * u) * cos(6.0f * u)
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
