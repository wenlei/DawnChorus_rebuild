package com.dawnchorus.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.os.SystemClock
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.dawnchorus.settings.AppSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Song-Dynasty `没骨淡墨` green-calyx white plum petal drift engine governed by the
 * **Tanabe–Kaneko / Pesavento–Wang coupled aerodynamic falling-plate equations**
 * (anisotropic normal/tangential drag + Kutta–Zhukovsky circulation lift + leading-edge
 * center-of-pressure pitching flutter torque):
 *
 *   v_∥ = (v_x - w_x) cos θ + (v_y - w_y) sin θ
 *   v_⊥ = -(v_x - w_x) sin θ + (v_y - w_y) cos θ
 *   L   = C_L · |v| · sin(2α)
 *   a_∥ = -C_∥ v_∥ + L (v_⊥ / |v|),   a_⊥ = -C_⊥ v_⊥ - L (v_∥ / |v|)
 *   ω̇   = -k_θ sin θ - γ_θ ω - μ_cp v_∥ v_⊥
 *
 * Produces authentic `斜掠滑翔 → 弧端驻点微悬 → 折返飘落` pendulum-flutter arcs without
 * artificial sine-wave position wiggles or 360° pinwheel spinning.
 */
class SongPetalDriftOverlayView(
    context: Context,
    private val fallbackAnchorsNorm: List<Pair<Float, Float>> = DEFAULT_SCROLL_ANCHORS
) : View(context), Choreographer.FrameCallback {

    companion object {
        val DEFAULT_SCROLL_ANCHORS = listOf(
            0.51f to 0.22f,
            0.49f to 0.38f,
            0.74f to 0.30f,
            0.52f to 0.54f
        )
        val ALARM_RINGING_ANCHORS = listOf(
            0.55f to 0.16f,
            0.42f to 0.19f,
            0.75f to 0.32f,
            0.46f to 0.49f
        )

        private const val MAX_AMBIENT_PETALS = 2
        private const val MAX_SINGING_PETALS = 4
        private const val MAX_TOTAL_PETALS = 14
        private const val AMBIENT_SPAWN_INTERVAL_SEC = 3.8f
        private const val SINGING_SPAWN_INTERVAL_SEC = 2.1f

        // Dimensionless / dp-scaled Tanabe-Kaneko aerodynamic constants for a concave plum petal
        private const val G_EFF_DP = 118f        // Buoyant effective gravity (dp/s^2) -> ~19 dp/s serene mean sink
        private const val C_PAR = 1.18f          // Low tangential skin-friction drag (1/s)
        private const val C_PERP = 8.4f          // High normal pressure drag (1/s)
        private const val C_LIFT = 2.55f         // Kutta-Zhukovsky circulation lift coefficient
        private const val K_THETA = 7.6f         // Concave petal cup static restoring torque (rad/s^2)
        private const val GAMMA_THETA = 0.90f    // Rotational air damping (1/s)
        private const val MU_CP = 0.025f         // Center-of-pressure nose-up flutter coupling
    }

    private class AerodynamicPetal(
        val spriteIndex: Int,
        var x: Float,
        var y: Float,
        var vxDp: Float,
        var vyDp: Float,
        var thetaRad: Float,
        var omegaRad: Float,
        var gustVxDp: Float = 0f,
        var gustVyDp: Float = 0f,
        var rollPhase: Float,
        val rollSpeed: Float,
        val restAngleBiasDeg: Float,
        val baseSizePx: Float,
        var ageSec: Float = 0f,
        val lifeSec: Float
    )

    /** Top occluded header height (e.g. EditAlarmModalView's 220dp/265dp opaque headerWrapper). */
    var topSafeInsetPx: Int = 0

    /** Matches host branch alpha (1.0f on Birds/AlarmRinging, 0.78f on EditAlarm veiled backdrop). */
    var overlayAlphaScale: Float = 1.0f

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val drawMatrix = Matrix()
    private val sprites = arrayOfNulls<Bitmap>(3)
    private var spritesLoaded = false

    private val boundBlossoms = mutableListOf<InteractivePlumBlossomView>()
    private val petals = mutableListOf<AerodynamicPetal>()

    private var hostActive: Boolean = true
    private var continuousSingingActive: Boolean = false
    private var elapsedSec: Float = 0f
    private var sinceLastAmbientSpawnSec: Float = 2.4f
    private var frameLoopRunning: Boolean = false
    private var lastFrameNanos: Long = 0L

    private val overlayScreenLoc = IntArray(2)
    private val tmpCorollaScreen = FloatArray(2)
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var lastTouchMs = 0L
    private var isTrackingTouch = false
    private var lastScrollShedMs = 0L

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun ensureSpritesLoaded() {
        if (spritesLoaded) return
        spritesLoaded = true
        val names = arrayOf(
            "ui_plum_petal_ink_1",
            "ui_plum_petal_ink_2",
            "ui_plum_petal_ink_3"
        )
        for (i in names.indices) {
            val resId = UiStyle.drawableId(context, names[i])
            if (resId != 0) {
                val opts = BitmapFactory.Options().apply { inScaled = false }
                sprites[i] = runCatching { BitmapFactory.decodeResource(resources, resId, opts) }.getOrNull()
            }
        }
    }

    fun bindBlossoms(blossoms: List<InteractivePlumBlossomView>) {
        boundBlossoms.clear()
        boundBlossoms.addAll(blossoms)
        syncLoopState()
    }

    fun setHostActive(active: Boolean) {
        if (hostActive == active) return
        hostActive = active
        if (!active) {
            petals.clear()
            stopLoop()
            invalidate()
        } else {
            sinceLastAmbientSpawnSec = AMBIENT_SPAWN_INTERVAL_SEC * 0.72f
            syncLoopState()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post { syncLoopState() }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        syncLoopState()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            syncLoopState()
        }
    }

    private fun shouldRunAmbientBreeze(): Boolean =
        hostActive &&
            isAttachedToWindow &&
            isShown &&
            width > 0 &&
            height > 0 &&
            AppSettings.isInkBranchTheme(context)

    fun syncLoopState() {
        if (shouldRunAmbientBreeze()) {
            startLoopIfNeeded()
        } else if (petals.isEmpty()) {
            stopLoop()
        }
    }

    /**
     * Releases 1~3 delicate 1:1-scale petals from a tapped or wind-brushed plum blossom.
     * Instead of exploding radially, each petal detaches softly near rest with a distinct
     * initial pitch angle so it glides naturally into a left or right pendulum-flutter arc.
     */
    fun spawnPetalsFromScreenPoint(
        screenX: Float,
        screenY: Float,
        count: Int,
        windVxDp: Float = 0f
    ) {
        if (!AppSettings.isInkBranchTheme(context) || !isShown || width <= 0 || height <= 0) return
        ensureSpritesLoaded()
        if (sprites.all { it == null }) return

        getLocationOnScreen(overlayScreenLoc)
        val ox = (screenX - overlayScreenLoc[0]).coerceIn(width * 0.04f, width * 0.96f)
        val oy = (screenY - overlayScreenLoc[1]).coerceIn(height * 0.03f, height * 0.92f)

        val clampedCount = count.coerceIn(1, 4)
        while (petals.size + clampedCount > MAX_TOTAL_PETALS && petals.isNotEmpty()) {
            petals.removeAt(0)
        }

        val initialPitches = floatArrayOf(0.46f, -0.44f, 0.30f, -0.32f)
        repeat(clampedCount) { i ->
            val sign = if (i % 2 == 0) 1f else -1f
            val jitterX = UiStyle.dpF(context, sign * (2.5f + i * 1.8f) + (Random.nextFloat() - 0.5f) * 3f)
            val jitterY = UiStyle.dpF(context, (Random.nextFloat() - 0.3f) * 4f)
            // Sprite canvas is 64x64 with painted petal occupying ~68% -> 12.6..14.8dp box = 8.6..10.1dp visible petal!
            val spriteBoxDp = 12.6f + Random.nextFloat() * 2.2f
            val theta0 = initialPitches[i % initialPitches.size] + (Random.nextFloat() - 0.5f) * 0.14f

            petals.add(
                AerodynamicPetal(
                    spriteIndex = Random.nextInt(3),
                    x = ox + jitterX,
                    y = oy + jitterY,
                    vxDp = sign * (3.5f + Random.nextFloat() * 4.5f),
                    vyDp = 1.5f + Random.nextFloat() * 4.0f,
                    thetaRad = theta0,
                    omegaRad = (Random.nextFloat() - 0.5f) * 0.6f,
                    gustVxDp = windVxDp.coerceIn(-45f, 45f),
                    gustVyDp = 0f,
                    rollPhase = Random.nextFloat() * 6.283f,
                    rollSpeed = 0.95f + Random.nextFloat() * 0.50f,
                    restAngleBiasDeg = (Random.nextFloat() - 0.5f) * 18f,
                    baseSizePx = UiStyle.dpF(context, spriteBoxDp),
                    ageSec = -(i * 0.11f),
                    lifeSec = 6.8f + Random.nextFloat() * 2.0f
                )
            )
        }

        startLoopIfNeeded()
        invalidate()
    }

    fun triggerGentleBurst(maxCount: Int = 2) {
        if (!AppSettings.isInkBranchTheme(context) || !isShown || width <= 0 || height <= 0) return
        val visibleNodes = collectVisibleOpenOrAnyBlossoms()
        if (visibleNodes.isNotEmpty()) {
            val chosen = visibleNodes.shuffled().take(maxCount.coerceIn(1, 2))
            chosen.forEachIndexed { idx, node ->
                node.applyWindGust(
                    impulseDeg = if (idx % 2 == 0) 4.8f else -4.8f,
                    windVxDp = 8f,
                    shedPetals = 1,
                    respectCooldown = false
                )
            }
        } else {
            spawnAmbientPetal(initialDelayOffset = 0f)
        }
        startLoopIfNeeded()
    }

    fun setContinuousSinging(active: Boolean) {
        val shouldSing = active && AppSettings.isInkBranchTheme(context)
        if (continuousSingingActive == shouldSing) {
            syncLoopState()
            return
        }
        continuousSingingActive = shouldSing
        if (shouldSing) {
            sinceLastAmbientSpawnSec = SINGING_SPAWN_INTERVAL_SEC * 0.82f
            syncLoopState()
        }
    }

    /**
     * Passively observes finger movement so swipes introduce a realistic local airflow gust `(gustVxDp, gustVyDp)`
     * into the aerodynamic equations of nearby petals and gently brush passing blossoms.
     */
    fun observeTouchEvent(ev: MotionEvent) {
        if (!shouldRunAmbientBreeze()) return
        getLocationOnScreen(overlayScreenLoc)
        val tx = ev.rawX - overlayScreenLoc[0]
        val ty = ev.rawY - overlayScreenLoc[1]
        val now = SystemClock.uptimeMillis()

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = tx
                lastTouchY = ty
                lastTouchMs = now
                isTrackingTouch = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isTrackingTouch) {
                    lastTouchX = tx
                    lastTouchY = ty
                    lastTouchMs = now
                    isTrackingTouch = true
                    return
                }
                val dtSec = ((now - lastTouchMs).coerceAtLeast(4L)) / 1000f
                val dxPx = tx - lastTouchX
                val dyPx = ty - lastTouchY
                if (hypot(dxPx, dyPx) < UiStyle.dpF(context, 4f)) return

                val dp1 = UiStyle.dpF(context, 1f).coerceAtLeast(1f)
                val fvxDp = ((dxPx / dp1) / dtSec).coerceIn(-480f, 480f)
                val fvyDp = ((dyPx / dp1) / dtSec).coerceIn(-480f, 480f)
                val speedDp = hypot(fvxDp, fvyDp)

                lastTouchX = tx
                lastTouchY = ty
                lastTouchMs = now

                if (speedDp > 110f) {
                    val reachPx = UiStyle.dpF(context, 115f)
                    for (p in petals) {
                        if (p.ageSec < 0f) continue
                        val dist = hypot(p.x - tx, p.y - ty)
                        if (dist < reachPx) {
                            val falloff = (1f - dist / reachPx)
                            p.gustVxDp = (p.gustVxDp + fvxDp * 0.16f * falloff).coerceIn(-65f, 65f)
                            p.gustVyDp = (p.gustVyDp + fvyDp * 0.12f * falloff).coerceIn(-45f, 45f)
                        }
                    }

                    if (ty > topSafeInsetPx && speedDp > 210f) {
                        val brushRadiusPx = UiStyle.dpF(context, 62f)
                        for (blossom in boundBlossoms) {
                            if (!blossom.getCorollaScreenCenter(tmpCorollaScreen)) continue
                            val bx = tmpCorollaScreen[0] - overlayScreenLoc[0]
                            val by = tmpCorollaScreen[1] - overlayScreenLoc[1]
                            if (by < topSafeInsetPx) continue
                            if (hypot(bx - tx, by - ty) < brushRadiusPx) {
                                val impulse = (fvxDp * 0.012f + (if (fvxDp >= 0f) 3.5f else -3.5f))
                                    .coerceIn(-5.8f, 5.8f)
                                blossom.applyWindGust(
                                    impulseDeg = impulse,
                                    windVxDp = (fvxDp * 0.08f).coerceIn(-24f, 24f),
                                    shedPetals = 1,
                                    respectCooldown = true
                                )
                            }
                        }
                    }
                    startLoopIfNeeded()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isTrackingTouch = false
            }
        }
    }

    fun onScrollDelta(dyPx: Int) {
        if (!shouldRunAmbientBreeze() || dyPx == 0) return

        val shiftY = -dyPx * 0.24f
        for (p in petals) {
            p.y += shiftY
        }

        val absDyDp = abs(dyPx) / UiStyle.dpF(context, 1f).coerceAtLeast(1f)
        if (absDyDp > 12f) {
            val now = SystemClock.uptimeMillis()
            val canShed = (now - lastScrollShedMs) > 850L
            val visible = collectVisibleOpenOrAnyBlossoms()
            if (visible.isNotEmpty()) {
                val gustDeg = ((if (dyPx > 0) 1f else -1f) * (2.6f + absDyDp * 0.07f)).coerceIn(-5.2f, 5.2f)
                visible.forEach { node ->
                    node.applyWindGust(
                        impulseDeg = gustDeg,
                        windVxDp = 8f,
                        shedPetals = 0,
                        respectCooldown = true
                    )
                }
                if (canShed && absDyDp > 26f) {
                    lastScrollShedMs = now
                    val shedder = visible[Random.nextInt(visible.size)]
                    if (shedder.getCorollaScreenCenter(tmpCorollaScreen)) {
                        spawnPetalsFromScreenPoint(
                            screenX = tmpCorollaScreen[0],
                            screenY = tmpCorollaScreen[1],
                            count = 1,
                            windVxDp = 10f
                        )
                    }
                }
            }
        }
        invalidate()
    }

    fun clearImmediately() {
        continuousSingingActive = false
        petals.clear()
        stopLoop()
        invalidate()
    }

    private fun collectVisibleOpenOrAnyBlossoms(): List<InteractivePlumBlossomView> {
        if (boundBlossoms.isEmpty() || width <= 0 || height <= 0) return emptyList()
        getLocationOnScreen(overlayScreenLoc)
        val minY = topSafeInsetPx + UiStyle.dpF(context, 10f)
        val maxY = height * 0.84f
        val openVisible = mutableListOf<InteractivePlumBlossomView>()
        val anyVisible = mutableListOf<InteractivePlumBlossomView>()
        for (b in boundBlossoms) {
            if (!b.getCorollaScreenCenter(tmpCorollaScreen)) continue
            val lx = tmpCorollaScreen[0] - overlayScreenLoc[0]
            val ly = tmpCorollaScreen[1] - overlayScreenLoc[1]
            if (lx in 0f..width.toFloat() && ly in minY..maxY) {
                anyVisible.add(b)
                if (b.currentKind != PlumNodeKind.BUD) {
                    openVisible.add(b)
                }
            }
        }
        return if (openVisible.isNotEmpty()) openVisible else anyVisible
    }

    private fun spawnAmbientPetal(initialDelayOffset: Float = 0f) {
        if (width <= 0 || height <= 0) return
        ensureSpritesLoaded()
        if (sprites.all { it == null }) return

        val startX: Float
        val startY: Float
        val visibleNodes = collectVisibleOpenOrAnyBlossoms()
        if (visibleNodes.isNotEmpty()) {
            val picked = visibleNodes[Random.nextInt(visibleNodes.size)]
            picked.applyWindGust(
                impulseDeg = if (Random.nextBoolean()) 2.8f else -2.8f,
                shedPetals = 0,
                respectCooldown = false
            )
            picked.getCorollaScreenCenter(tmpCorollaScreen)
            getLocationOnScreen(overlayScreenLoc)
            startX = tmpCorollaScreen[0] - overlayScreenLoc[0] + UiStyle.dpF(context, Random.nextFloat() * 6f - 3f)
            startY = tmpCorollaScreen[1] - overlayScreenLoc[1] + UiStyle.dpF(context, Random.nextFloat() * 4f - 2f)
        } else {
            val anchor = fallbackAnchorsNorm[Random.nextInt(fallbackAnchorsNorm.size)]
            val minTop = (topSafeInsetPx + UiStyle.dpF(context, 18f)).coerceAtMost(height * 0.65f)
            startX = (anchor.first * width + UiStyle.dpF(context, Random.nextFloat() * 16f - 8f))
                .coerceIn(width * 0.08f, width * 0.92f)
            startY = (anchor.second * height + topSafeInsetPx * 0.55f)
                .coerceIn(minTop, height * 0.72f)
        }

        val spriteBoxDp = 12.6f + Random.nextFloat() * 2.2f
        val theta0 = (if (Random.nextBoolean()) 1f else -1f) * (0.34f + Random.nextFloat() * 0.22f)
        petals.add(
            AerodynamicPetal(
                spriteIndex = Random.nextInt(3),
                x = startX,
                y = startY,
                vxDp = 0.5f,
                vyDp = 0.5f,
                thetaRad = theta0,
                omegaRad = 0f,
                rollPhase = Random.nextFloat() * 6.283f,
                rollSpeed = 0.90f + Random.nextFloat() * 0.45f,
                restAngleBiasDeg = (Random.nextFloat() - 0.5f) * 16f,
                baseSizePx = UiStyle.dpF(context, spriteBoxDp),
                ageSec = -initialDelayOffset,
                lifeSec = 7.4f + Random.nextFloat() * 2.2f
            )
        )
    }

    private fun startLoopIfNeeded() {
        if (frameLoopRunning) return
        if (!shouldRunAmbientBreeze() && petals.isEmpty()) return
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
        if (!isShown || !hostActive || !AppSettings.isInkBranchTheme(context)) {
            clearImmediately()
            return
        }

        val dt = if (lastFrameNanos == 0L) {
            0.016f
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.036f)
        }
        lastFrameNanos = frameTimeNanos
        elapsedSec += dt

        // 1. Quiet breathing sway on bound branch blossoms (~±1.1°)
        for (i in 0 until boundBlossoms.size) {
            val b = boundBlossoms[i]
            if (b.isShown) {
                b.updateAmbientSway(elapsedSec)
            }
        }

        // 2. Restrained ambient petal release (`晨风疏落`)
        if (width > 0 && height > 0) {
            val interval = if (continuousSingingActive) SINGING_SPAWN_INTERVAL_SEC else AMBIENT_SPAWN_INTERVAL_SEC
            val cap = if (continuousSingingActive) MAX_SINGING_PETALS else MAX_AMBIENT_PETALS
            sinceLastAmbientSpawnSec += dt
            if (sinceLastAmbientSpawnSec >= interval && petals.size < cap) {
                sinceLastAmbientSpawnSec = 0f
                spawnAmbientPetal()
            }
        }

        // 3. Integrate Tanabe-Kaneko / Pesavento-Wang coupled aerodynamic falling-petal ODE (2 substeps for precision)
        val dp1 = UiStyle.dpF(context, 1f)
        val subSteps = 2
        val h = dt / subSteps
        val pIter = petals.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.ageSec += dt
            if (p.ageSec < 0f) continue

            p.rollPhase += p.rollSpeed * dt

            for (s in 0 until subSteps) {
                // Decay local finger-wind gust smoothly into the ambient morning draft
                p.gustVxDp *= (1f - 2.2f * h).coerceAtLeast(0.6f)
                p.gustVyDp *= (1f - 2.6f * h).coerceAtLeast(0.6f)

                val ambientWxDp = 3.6f + 1.6f * sin(elapsedSec * 0.65f + (p.y / dp1.coerceAtLeast(1f)) * 0.012f)
                val wx = ambientWxDp + p.gustVxDp
                val wy = p.gustVyDp

                val rvx = p.vxDp - wx
                val rvy = p.vyDp - wy
                val ct = cos(p.thetaRad)
                val st = sin(p.thetaRad)

                val vPar = rvx * ct + rvy * st
                val vPerp = -rvx * st + rvy * ct
                val vMag = hypot(vPar, vPerp) + 1e-3f
                val sin2Alpha = 2f * (vPar * vPerp) / (vMag * vMag)
                val lift = C_LIFT * vMag * sin2Alpha

                val aPar = -C_PAR * vPar + lift * (vPerp / vMag)
                val aPerp = -C_PERP * vPerp - lift * (vPar / vMag)

                val ax = aPar * ct - aPerp * st
                val ay = G_EFF_DP + aPar * st + aPerp * ct

                val alphaTheta = -K_THETA * sin(p.thetaRad) - GAMMA_THETA * p.omegaRad - MU_CP * vPar * vPerp
                p.omegaRad = (p.omegaRad + alphaTheta * h).coerceIn(-3.6f, 3.6f)
                p.thetaRad = (p.thetaRad + p.omegaRad * h).coerceIn(-1.12f, 1.12f)

                p.vxDp += ax * h
                p.vyDp += ay * h
                p.x += p.vxDp * dp1 * h
                p.y += p.vyDp * dp1 * h
            }

            if (p.ageSec >= p.lifeSec ||
                p.y > height * 0.93f ||
                p.x < -p.baseSizePx * 3f ||
                p.x > width + p.baseSizePx * 3f
            ) {
                pIter.remove()
            }
        }

        invalidate()

        if (shouldRunAmbientBreeze() || petals.isNotEmpty()) {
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
            val bmp = sprites.getOrNull(p.spriteIndex) ?: sprites.firstOrNull { it != null } ?: continue
            val bw = bmp.width.toFloat()
            val bh = bmp.height.toFloat()
            if (bw <= 0f || bh <= 0f) continue

            val fadeIn = (p.ageSec / 0.35f).coerceIn(0f, 1f)
            val fadeOut = ((p.lifeSec - p.ageSec) / 1.35f).coerceIn(0f, 1f)
            val heightFade = ((height * 0.92f - p.y) / (height * 0.14f)).coerceIn(0f, 1f)
            val alpha = (fadeIn * fadeOut * heightFade * overlayAlphaScale * 242f).toInt().coerceIn(0, 255)
            if (alpha <= 2) continue

            val scaleBase = p.baseSizePx / bw
            // Subtle concave-cup 3D foreshortening coupled to gentle roll + aerodynamic pitch
            val foreshortenY = 0.64f + 0.36f * abs(cos(p.rollPhase))
            val renderAngleDeg = Math.toDegrees(p.thetaRad.toDouble()).toFloat() * 0.85f + p.restAngleBiasDeg

            drawMatrix.reset()
            drawMatrix.postTranslate(-bw * 0.5f, -bh * 0.5f)
            drawMatrix.postScale(scaleBase, scaleBase * foreshortenY)
            drawMatrix.postRotate(renderAngleDeg)
            drawMatrix.postTranslate(p.x, p.y)

            bitmapPaint.alpha = alpha
            canvas.drawBitmap(bmp, drawMatrix, bitmapPaint)
        }
    }

    override fun onDetachedFromWindow() {
        clearImmediately()
        boundBlossoms.clear()
        super.onDetachedFromWindow()
    }
}
