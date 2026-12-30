package com.dawnchorus.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.view.Choreographer
import android.view.View
import com.dawnchorus.settings.AppSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Restrained Song-Dynasty painted white-plum petal overlay (`马麟《层叠冰绡》真画肌理疏瓣微落层`).
 *
 * Design principles:
 * - Uses ONLY genuine 2K-supersampled clam-shell mineral pigment PNG sprites (`ui_plum_petal_ink_1..3`),
 *   NEVER synthetic vector shapes, preserving 100% museum painting texture.
 * - Completely motionless (0% CPU, Choreographer detached) during normal browsing/scrolling or in Watercolor theme.
 * - Only releases 1~2 solitary drifting petals when an alarm is actively ringing or a bird song is being previewed.
 */
class SongPetalDriftOverlayView(
    context: Context,
    private val anchorPointsNorm: List<Pair<Float, Float>> = DEFAULT_SCROLL_ANCHORS
) : View(context), Choreographer.FrameCallback {

    companion object {
        val DEFAULT_SCROLL_ANCHORS = listOf(
            0.53f to 0.17f,
            0.43f to 0.18f,
            0.78f to 0.19f,
            0.56f to 0.24f,
            0.40f to 0.34f
        )
        val ALARM_RINGING_ANCHORS = listOf(
            0.57f to 0.16f,
            0.42f to 0.19f,
            0.75f to 0.31f,
            0.45f to 0.49f
        )
        private const val MAX_ACTIVE_PETALS = 2
        private const val CONTINUOUS_SPAWN_INTERVAL_SEC = 5.6f
    }

    private class DriftingPetal(
        val spriteIndex: Int,
        var x: Float,
        var y: Float,
        var vxDp: Float,
        var vyDp: Float,
        var angleDeg: Float,
        val angularVelDeg: Float,
        var tumblePhase: Float,
        val tumbleSpeed: Float,
        val swayPhase: Float,
        val baseSizePx: Float,
        var ageSec: Float = 0f,
        val lifeSec: Float
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val drawMatrix = Matrix()
    private val sprites = arrayOfNulls<Bitmap>(3)
    private var spritesLoaded = false

    private val petals = mutableListOf<DriftingPetal>()
    private var continuousSingingActive = false
    private var sinceLastContinuousSpawnSec = 0f
    private var frameLoopRunning = false
    private var lastFrameNanos = 0L

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun ensureSpritesLoaded() {
        if (spritesLoaded) return
        spritesLoaded = true
        val names = arrayOf("ui_plum_petal_ink_1", "ui_plum_petal_ink_2", "ui_plum_petal_ink_3")
        for (i in names.indices) {
            val resId = UiStyle.drawableId(context, names[i])
            if (resId != 0) {
                val opts = BitmapFactory.Options().apply { inScaled = false }
                sprites[i] = runCatching { BitmapFactory.decodeResource(resources, resId, opts) }.getOrNull()
            }
        }
    }

    /**
     * Triggers a restrained 1~2 petal release when the user taps to preview a bird song.
     */
    fun triggerGentleBurst(maxCount: Int = 2) {
        if (!AppSettings.isInkBranchTheme(context) || !isShown || width <= 0 || height <= 0) return
        ensureSpritesLoaded()
        if (sprites.all { it == null }) return

        val available = (MAX_ACTIVE_PETALS - petals.size).coerceAtLeast(0)
        val toSpawn = available.coerceAtMost(maxCount.coerceIn(1, 2))
        repeat(toSpawn) { idx ->
            spawnSinglePetal(initialDelayOffset = idx * 0.45f)
        }
        startLoopIfNeeded()
    }

    /**
     * Enables or disables periodic solitary petal drift (1 petal every ~5.6s, max 2 concurrent)
     * while an alarm is actively ringing or a bird chorus is continuously singing.
     */
    fun setContinuousSinging(active: Boolean) {
        val shouldRun = active && AppSettings.isInkBranchTheme(context)
        if (continuousSingingActive == shouldRun) {
            if (!shouldRun && petals.isEmpty()) stopLoop()
            return
        }
        continuousSingingActive = shouldRun
        if (shouldRun) {
            sinceLastContinuousSpawnSec = CONTINUOUS_SPAWN_INTERVAL_SEC * 0.82f
            startLoopIfNeeded()
        }
    }

    fun clearImmediately() {
        continuousSingingActive = false
        petals.clear()
        stopLoop()
        invalidate()
    }

    private fun spawnSinglePetal(initialDelayOffset: Float = 0f) {
        if (width <= 0 || height <= 0 || anchorPointsNorm.isEmpty()) return
        val anchor = anchorPointsNorm[Random.nextInt(anchorPointsNorm.size)]
        val jitterX = UiStyle.dpF(context, Random.nextFloat() * 16f - 8f)
        val jitterY = UiStyle.dpF(context, Random.nextFloat() * 12f - 6f)
        val startX = (anchor.first * width + jitterX).coerceIn(width * 0.08f, width * 0.92f)
        val startY = (anchor.second * height + jitterY).coerceIn(height * 0.06f, height * 0.62f)

        val sizeDp = 15.5f + Random.nextFloat() * 4.5f
        petals.add(
            DriftingPetal(
                spriteIndex = Random.nextInt(3),
                x = startX,
                y = startY,
                vxDp = 7.5f + Random.nextFloat() * 8.5f,
                vyDp = 22f + Random.nextFloat() * 9.5f,
                angleDeg = Random.nextFloat() * 360f,
                angularVelDeg = (Random.nextFloat() - 0.5f) * 34f,
                tumblePhase = Random.nextFloat() * 6.28f,
                tumbleSpeed = 1.05f + Random.nextFloat() * 0.65f,
                swayPhase = Random.nextFloat() * 6.28f,
                baseSizePx = UiStyle.dpF(context, sizeDp),
                ageSec = -initialDelayOffset,
                lifeSec = 5.4f + Random.nextFloat() * 1.6f
            )
        )
    }

    private fun startLoopIfNeeded() {
        if (frameLoopRunning) return
        if (!continuousSingingActive && petals.isEmpty()) return
        frameLoopRunning = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun stopLoop() {
        if (!frameLoopRunning) return
        frameLoopRunning = false
        lastFrameNanos = 0L
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!frameLoopRunning) return
        if (!isShown || !AppSettings.isInkBranchTheme(context)) {
            clearImmediately()
            return
        }

        val dt = if (lastFrameNanos == 0L) {
            0.016f
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        }
        lastFrameNanos = frameTimeNanos

        if (continuousSingingActive && width > 0 && height > 0) {
            ensureSpritesLoaded()
            sinceLastContinuousSpawnSec += dt
            if (sinceLastContinuousSpawnSec >= CONTINUOUS_SPAWN_INTERVAL_SEC && petals.size < MAX_ACTIVE_PETALS) {
                sinceLastContinuousSpawnSec = 0f
                spawnSinglePetal()
            }
        }

        val dp1 = UiStyle.dpF(context, 1f)
        val iter = petals.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.ageSec += dt
            if (p.ageSec < 0f) continue

            p.tumblePhase += p.tumbleSpeed * dt
            val breezeSwayDp = sin(p.ageSec * 1.25f + p.swayPhase) * 11f
            p.x += (p.vxDp + breezeSwayDp) * dp1 * dt
            p.y += (p.vyDp + cos(p.tumblePhase) * 3.5f) * dp1 * dt
            p.angleDeg += (p.angularVelDeg + sin(p.ageSec * 1.1f + p.swayPhase) * 14f) * dt

            if (p.ageSec >= p.lifeSec || p.y > height * 0.86f || p.x > width + p.baseSizePx * 2f) {
                iter.remove()
            }
        }

        invalidate()

        if (continuousSingingActive || petals.isNotEmpty()) {
            Choreographer.getInstance().postFrameCallback(this)
        } else {
            stopLoop()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (petals.isEmpty() || !AppSettings.isInkBranchTheme(context)) return

        for (p in petals) {
            if (p.ageSec < 0f) continue
            val bmp = sprites[p.spriteIndex] ?: sprites.firstOrNull { it != null } ?: continue
            val bw = bmp.width.toFloat()
            val bh = bmp.height.toFloat()
            if (bw <= 0f || bh <= 0f) continue

            val fadeIn = (p.ageSec / 0.55f).coerceIn(0f, 1f)
            val fadeOut = ((p.lifeSec - p.ageSec) / 1.35f).coerceIn(0f, 1f)
            val heightFade = ((height * 0.84f - p.y) / (height * 0.16f)).coerceIn(0f, 1f)
            val alpha = (fadeIn * fadeOut * heightFade * 238f).toInt().coerceIn(0, 255)
            if (alpha <= 2) continue

            val scaleBase = p.baseSizePx / bw
            // Subtle 3D foreshortening as the painted clam-white petal gently turns in morning air
            val foreshortenY = 0.62f + 0.38f * abs(cos(p.tumblePhase))

            drawMatrix.reset()
            drawMatrix.postTranslate(-bw * 0.5f, -bh * 0.5f)
            drawMatrix.postScale(scaleBase, scaleBase * foreshortenY)
            drawMatrix.postRotate(p.angleDeg)
            drawMatrix.postTranslate(p.x, p.y)

            paint.alpha = alpha
            canvas.drawBitmap(bmp, drawMatrix, paint)
        }
    }

    override fun onDetachedFromWindow() {
        clearImmediately()
        super.onDetachedFromWindow()
    }
}
