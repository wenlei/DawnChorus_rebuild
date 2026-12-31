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
 * Interactive Song-Dynasty Ma Lin *Layers of Icy Silk* (`马麟《层叠冰绡》绿萼白梅`)
 * live blossom breeze, petal drift, and golden stamen-pollen overlay.
 *
 * Capabilities:
 * - Uses ONLY genuine 2K-painted mineral-pigment PNG sprites (`ui_plum_petal_ink_1..3` &
 *   `ui_plum_falling_flower_ink` with `烘染托粉` tea-wash halo and `茶墨游丝` rim), never synthetic vector flowers.
 * - Drives gentle morning-breeze breathing sway on bound [InteractivePlumBlossomView] branch nodes
 *   and detaches clearly visible drifting petals directly from on-screen blossoms below [topSafeInsetPx].
 * - Supports interactive tap bursts (`点蕾绽放` / `点花颤枝落英`), scroll-wind gusts (`滑屏生风`),
 *   and fingertip wind-swirl (`指尖拨瓣 & 拂枝落英`).
 * - Completely detaches from [Choreographer] (0% CPU) when hidden, inactive, or in Watercolor theme.
 */
class SongPetalDriftOverlayView(
    context: Context,
    private val fallbackAnchorsNorm: List<Pair<Float, Float>> = DEFAULT_SCROLL_ANCHORS
) : View(context), Choreographer.FrameCallback {

    companion object {
        val DEFAULT_SCROLL_ANCHORS = listOf(
            0.51f to 0.22f,
            0.48f to 0.36f,
            0.76f to 0.28f,
            0.52f to 0.52f
        )
        val ALARM_RINGING_ANCHORS = listOf(
            0.55f to 0.16f,
            0.42f to 0.19f,
            0.75f to 0.32f,
            0.46f to 0.49f
        )

        private const val SPRITE_WHOLE_FLOWER = 3
        private const val MAX_AMBIENT_PETALS = 5
        private const val MAX_SINGING_PETALS = 9
        private const val MAX_TOTAL_PETALS = 34
        private const val AMBIENT_SPAWN_INTERVAL_SEC = 1.75f
        private const val SINGING_SPAWN_INTERVAL_SEC = 0.95f
    }

    private class DriftingPetal(
        val spriteIndex: Int,
        var x: Float,
        var y: Float,
        var vxDp: Float,
        var vyDp: Float,
        var angleDeg: Float,
        var angularVelDeg: Float,
        var tumblePhase: Float,
        val tumbleSpeed: Float,
        val swayPhase: Float,
        val swayAmpDp: Float,
        val baseSizePx: Float,
        var ageSec: Float = 0f,
        val lifeSec: Float,
        val isWholeFlower: Boolean = false
    )

    private class PollenMote(
        var x: Float,
        var y: Float,
        var vxDp: Float,
        var vyDp: Float,
        val radiusPx: Float,
        var ageSec: Float = 0f,
        val lifeSec: Float
    )

    /** Top occluded header height (e.g. EditAlarmModalView's 220dp/265dp opaque headerWrapper). */
    var topSafeInsetPx: Int = 0

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pollenGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFE3B23C.toInt()
    }
    private val pollenCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFF6D6.toInt()
    }
    private val drawMatrix = Matrix()
    private val sprites = arrayOfNulls<Bitmap>(4)
    private var spritesLoaded = false

    private val boundBlossoms = mutableListOf<InteractivePlumBlossomView>()
    private val petals = mutableListOf<DriftingPetal>()
    private val pollenMotes = mutableListOf<PollenMote>()

    private var hostActive: Boolean = true
    private var continuousSingingActive: Boolean = false
    private var elapsedSec: Float = 0f
    private var sinceLastAmbientSpawnSec: Float = 1.25f
    private var frameLoopRunning: Boolean = false
    private var lastFrameNanos: Long = 0L

    // Touch-wind & scroll-wind tracking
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
            "ui_plum_petal_ink_3",
            "ui_plum_falling_flower_ink"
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
            pollenMotes.clear()
            stopLoop()
            invalidate()
        } else {
            sinceLastAmbientSpawnSec = AMBIENT_SPAWN_INTERVAL_SEC * 0.78f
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
        } else if (petals.isEmpty() && pollenMotes.isEmpty()) {
            stopLoop()
        }
    }

    /**
     * Releases a lush interactive burst of 2K-painted petals (plus optional whole spinning plum flower
     * and golden stamen pollen motes) from a tapped or wind-brushed branch blossom.
     */
    fun spawnBurstFromScreenPoint(
        screenX: Float,
        screenY: Float,
        count: Int,
        includeWholeFlower: Boolean = false,
        withPollen: Boolean = false,
        windVxDp: Float = 0f
    ) {
        if (!AppSettings.isInkBranchTheme(context) || !isShown || width <= 0 || height <= 0) return
        ensureSpritesLoaded()
        if (sprites.all { it == null }) return

        getLocationOnScreen(overlayScreenLoc)
        val ox = (screenX - overlayScreenLoc[0]).coerceIn(width * 0.04f, width * 0.96f)
        val oy = (screenY - overlayScreenLoc[1]).coerceIn(height * 0.03f, height * 0.92f)

        // Trim oldest petals if needed so tap bursts ALWAYS respond immediately & vividly
        val needed = count + (if (includeWholeFlower) 1 else 0)
        while (petals.size + needed > MAX_TOTAL_PETALS && petals.isNotEmpty()) {
            petals.removeAt(0)
        }

        if (includeWholeFlower && sprites[SPRITE_WHOLE_FLOWER] != null) {
            val flowerSizeDp = 29f + Random.nextFloat() * 5.5f
            petals.add(
                DriftingPetal(
                    spriteIndex = SPRITE_WHOLE_FLOWER,
                    x = ox + UiStyle.dpF(context, Random.nextFloat() * 10f - 5f),
                    y = oy + UiStyle.dpF(context, Random.nextFloat() * 8f - 4f),
                    vxDp = windVxDp * 0.45f + (Random.nextFloat() - 0.35f) * 28f,
                    vyDp = -12f + Random.nextFloat() * 18f,
                    angleDeg = Random.nextFloat() * 360f,
                    angularVelDeg = (if (Random.nextBoolean()) 1f else -1f) * (72f + Random.nextFloat() * 58f),
                    tumblePhase = Random.nextFloat() * 6.28f,
                    tumbleSpeed = 1.15f + Random.nextFloat() * 0.55f,
                    swayPhase = Random.nextFloat() * 6.28f,
                    swayAmpDp = 13f,
                    baseSizePx = UiStyle.dpF(context, flowerSizeDp),
                    ageSec = 0f,
                    lifeSec = 5.6f + Random.nextFloat() * 1.4f,
                    isWholeFlower = true
                )
            )
        }

        repeat(count) { i ->
            val angleRad = (i.toFloat() / count.coerceAtLeast(1)) * 6.283185f + (Random.nextFloat() - 0.5f) * 0.65f
            val radialSpeedDp = if (count >= 5) {
                26f + Random.nextFloat() * 44f
            } else {
                12f + Random.nextFloat() * 20f
            }
            val vx = cos(angleRad) * radialSpeedDp + windVxDp * 0.55f + 8f
            val vy = sin(angleRad) * radialSpeedDp * 0.72f - (if (count >= 5) 18f else 4f)
            val sizeDp = 22.5f + Random.nextFloat() * 8.5f
            petals.add(
                DriftingPetal(
                    spriteIndex = Random.nextInt(3),
                    x = ox + UiStyle.dpF(context, cos(angleRad) * 5f),
                    y = oy + UiStyle.dpF(context, sin(angleRad) * 5f),
                    vxDp = vx,
                    vyDp = vy,
                    angleDeg = Random.nextFloat() * 360f,
                    angularVelDeg = (Random.nextFloat() - 0.5f) * 145f,
                    tumblePhase = Random.nextFloat() * 6.28f,
                    tumbleSpeed = 1.65f + Random.nextFloat() * 1.15f,
                    swayPhase = Random.nextFloat() * 6.28f,
                    swayAmpDp = 16f + Random.nextFloat() * 7f,
                    baseSizePx = UiStyle.dpF(context, sizeDp),
                    ageSec = 0f,
                    lifeSec = 4.9f + Random.nextFloat() * 1.8f,
                    isWholeFlower = false
                )
            )
        }

        if (withPollen) {
            val moteCount = 12
            while (pollenMotes.size + moteCount > 40 && pollenMotes.isNotEmpty()) {
                pollenMotes.removeAt(0)
            }
            repeat(moteCount) {
                val ang = Random.nextFloat() * 6.283185f
                val spd = 18f + Random.nextFloat() * 52f
                pollenMotes.add(
                    PollenMote(
                        x = ox,
                        y = oy,
                        vxDp = cos(ang) * spd + windVxDp * 0.3f,
                        vyDp = sin(ang) * spd - 16f,
                        radiusPx = UiStyle.dpF(context, 2.0f + Random.nextFloat() * 1.6f),
                        ageSec = 0f,
                        lifeSec = 1.05f + Random.nextFloat() * 0.55f
                    )
                )
            }
        }

        startLoopIfNeeded()
        invalidate()
    }

    /**
     * Triggers a visible resonant tremble & 3~5 petal release from visible branch blossoms
     * when a bird song preview or chorus starts.
     */
    fun triggerGentleBurst(maxCount: Int = 4) {
        if (!AppSettings.isInkBranchTheme(context) || !isShown || width <= 0 || height <= 0) return
        val visibleNodes = collectVisibleOpenOrAnyBlossoms()
        if (visibleNodes.isNotEmpty()) {
            val chosen = visibleNodes.shuffled().take(2)
            chosen.forEachIndexed { idx, node ->
                node.applyWindGust(
                    impulseDeg = if (idx % 2 == 0) 11.5f else -11.5f,
                    windVxDp = 16f,
                    shedPetals = (maxCount / chosen.size).coerceAtLeast(2),
                    respectCooldown = false
                )
            }
        } else {
            repeat(maxCount.coerceIn(1, 5)) { idx ->
                spawnAmbientPetal(initialDelayOffset = idx * 0.18f)
            }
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
            sinceLastAmbientSpawnSec = SINGING_SPAWN_INTERVAL_SEC * 0.85f
            syncLoopState()
        }
    }

    /**
     * Observes raw touch motions passively (without consuming events!) so finger swipes
     * stir airborne petals and brush petals off nearby plum blossoms.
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
                val fvxDp = ((dxPx / dp1) / dtSec).coerceIn(-680f, 680f)
                val fvyDp = ((dyPx / dp1) / dtSec).coerceIn(-680f, 680f)
                val speedDp = hypot(fvxDp, fvyDp)

                lastTouchX = tx
                lastTouchY = ty
                lastTouchMs = now

                if (speedDp > 95f) {
                    // 1. Swirl & push airborne petals near fingertip
                    val reachPx = UiStyle.dpF(context, 138f)
                    for (p in petals) {
                        if (p.ageSec < 0f) continue
                        val rx = p.x - tx
                        val ry = p.y - ty
                        val dist = hypot(rx, ry)
                        if (dist < reachPx) {
                            val falloff = (1f - dist / reachPx)
                            p.vxDp = (p.vxDp + fvxDp * 0.24f * falloff + (-ry / reachPx) * 42f * falloff)
                                .coerceIn(-220f, 220f)
                            p.vyDp = (p.vyDp + fvyDp * 0.20f * falloff - 14f * falloff)
                                .coerceIn(-160f, 180f)
                            p.angularVelDeg += (fvxDp * 0.35f * falloff)
                        }
                    }

                    // 2. Brush nearby visible branch blossoms (`指尖拂花`)
                    if (ty > topSafeInsetPx && speedDp > 175f) {
                        val brushRadiusPx = UiStyle.dpF(context, 88f)
                        for (blossom in boundBlossoms) {
                            if (!blossom.getCorollaScreenCenter(tmpCorollaScreen)) continue
                            val bx = tmpCorollaScreen[0] - overlayScreenLoc[0]
                            val by = tmpCorollaScreen[1] - overlayScreenLoc[1]
                            if (by < topSafeInsetPx) continue
                            if (hypot(bx - tx, by - ty) < brushRadiusPx) {
                                val impulse = (fvxDp * 0.026f + (if (fvxDp >= 0f) 6f else -6f))
                                    .coerceIn(-15f, 15f)
                                blossom.applyWindGust(
                                    impulseDeg = impulse,
                                    windVxDp = fvxDp * 0.18f,
                                    shedPetals = if (speedDp > 320f) 3 else 2,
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

    /**
     * Called when the host [android.widget.ScrollView] scrolls by [dyPx] (`滑屏生风`).
     */
    fun onScrollDelta(dyPx: Int) {
        if (!shouldRunAmbientBreeze() || dyPx == 0) return

        // Subtle vertical parallax on already-airborne petals
        val shiftY = -dyPx * 0.28f
        for (p in petals) {
            p.y += shiftY
        }

        val absDyDp = abs(dyPx) / UiStyle.dpF(context, 1f).coerceAtLeast(1f)
        if (absDyDp > 8f) {
            val now = SystemClock.uptimeMillis()
            val canShed = (now - lastScrollShedMs) > 420L
            val visible = collectVisibleOpenOrAnyBlossoms()
            if (visible.isNotEmpty()) {
                val gustDeg = ((if (dyPx > 0) 1f else -1f) * (5.5f + absDyDp * 0.18f)).coerceIn(-13f, 13f)
                visible.forEach { node ->
                    node.applyWindGust(
                        impulseDeg = gustDeg,
                        windVxDp = if (dyPx > 0) 20f else -14f,
                        shedPetals = 0,
                        respectCooldown = true
                    )
                }
                if (canShed && absDyDp > 15f) {
                    lastScrollShedMs = now
                    val shedder = visible[Random.nextInt(visible.size)]
                    if (shedder.getCorollaScreenCenter(tmpCorollaScreen)) {
                        spawnBurstFromScreenPoint(
                            screenX = tmpCorollaScreen[0],
                            screenY = tmpCorollaScreen[1],
                            count = if (absDyDp > 32f) 2 else 1,
                            includeWholeFlower = false,
                            withPollen = false,
                            windVxDp = 18f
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
        pollenMotes.clear()
        stopLoop()
        invalidate()
    }

    private fun collectVisibleOpenOrAnyBlossoms(): List<InteractivePlumBlossomView> {
        if (boundBlossoms.isEmpty() || width <= 0 || height <= 0) return emptyList()
        getLocationOnScreen(overlayScreenLoc)
        val minY = topSafeInsetPx + UiStyle.dpF(context, 10f)
        val maxY = height * 0.86f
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

        var startX: Float
        var startY: Float
        val visibleNodes = collectVisibleOpenOrAnyBlossoms()
        if (visibleNodes.isNotEmpty()) {
            val picked = visibleNodes[Random.nextInt(visibleNodes.size)]
            picked.applyWindGust(
                impulseDeg = if (Random.nextBoolean()) 6.2f else -6.2f,
                shedPetals = 0,
                respectCooldown = false
            )
            picked.getCorollaScreenCenter(tmpCorollaScreen)
            getLocationOnScreen(overlayScreenLoc)
            startX = tmpCorollaScreen[0] - overlayScreenLoc[0] + UiStyle.dpF(context, Random.nextFloat() * 12f - 6f)
            startY = tmpCorollaScreen[1] - overlayScreenLoc[1] + UiStyle.dpF(context, Random.nextFloat() * 10f - 5f)
        } else {
            val anchor = fallbackAnchorsNorm[Random.nextInt(fallbackAnchorsNorm.size)]
            val minTop = (topSafeInsetPx + UiStyle.dpF(context, 18f)).coerceAtMost(height * 0.65f)
            startX = (anchor.first * width + UiStyle.dpF(context, Random.nextFloat() * 20f - 10f))
                .coerceIn(width * 0.08f, width * 0.92f)
            startY = (anchor.second * height + topSafeInsetPx * 0.55f)
                .coerceIn(minTop, height * 0.72f)
        }

        val spawnWhole = continuousSingingActive && Random.nextFloat() < 0.16f && sprites[SPRITE_WHOLE_FLOWER] != null
        val sizeDp = if (spawnWhole) {
            28.5f + Random.nextFloat() * 4.5f
        } else {
            22.5f + Random.nextFloat() * 7.5f
        }
        petals.add(
            DriftingPetal(
                spriteIndex = if (spawnWhole) SPRITE_WHOLE_FLOWER else Random.nextInt(3),
                x = startX,
                y = startY,
                vxDp = 9f + Random.nextFloat() * 13f,
                vyDp = 24f + Random.nextFloat() * 12f,
                angleDeg = Random.nextFloat() * 360f,
                angularVelDeg = (Random.nextFloat() - 0.5f) * (if (spawnWhole) 78f else 52f),
                tumblePhase = Random.nextFloat() * 6.28f,
                tumbleSpeed = 1.25f + Random.nextFloat() * 0.85f,
                swayPhase = Random.nextFloat() * 6.28f,
                swayAmpDp = 15f + Random.nextFloat() * 6f,
                baseSizePx = UiStyle.dpF(context, sizeDp),
                ageSec = -initialDelayOffset,
                lifeSec = 5.8f + Random.nextFloat() * 1.8f,
                isWholeFlower = spawnWhole
            )
        )
    }

    private fun startLoopIfNeeded() {
        if (frameLoopRunning) return
        if (!shouldRunAmbientBreeze() && petals.isEmpty() && pollenMotes.isEmpty()) return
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
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        }
        lastFrameNanos = frameTimeNanos
        elapsedSec += dt

        // 1. Update live morning-breeze breathing sway on bound branch blossoms
        for (i in 0 until boundBlossoms.size) {
            val b = boundBlossoms[i]
            if (b.isShown) {
                b.updateAmbientSway(elapsedSec)
            }
        }

        // 2. Periodic gentle petal release from visible blossoms (`晨风疏落` / `鸟鸣落英`)
        if (width > 0 && height > 0) {
            val interval = if (continuousSingingActive) SINGING_SPAWN_INTERVAL_SEC else AMBIENT_SPAWN_INTERVAL_SEC
            val cap = if (continuousSingingActive) MAX_SINGING_PETALS else MAX_AMBIENT_PETALS
            sinceLastAmbientSpawnSec += dt
            if (sinceLastAmbientSpawnSec >= interval && petals.size < cap) {
                sinceLastAmbientSpawnSec = 0f
                spawnAmbientPetal()
            }
        }

        val dp1 = UiStyle.dpF(context, 1f)

        // 3. Integrate drifting petals with natural air drag, leaf-flutter sway & gravity settle
        val pIter = petals.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.ageSec += dt
            if (p.ageSec < 0f) continue

            // Smooth air resistance settles burst velocity into gentle terminal drift
            p.vxDp += (11f - p.vxDp) * (1.35f * dt).coerceAtMost(0.25f)
            val terminalVy = if (p.isWholeFlower) 36f else 28f
            p.vyDp += (terminalVy - p.vyDp) * (1.85f * dt).coerceAtMost(0.30f)

            p.tumblePhase += p.tumbleSpeed * dt
            val breezeSwayDp = sin(p.ageSec * 1.55f + p.swayPhase) * p.swayAmpDp
            p.x += (p.vxDp + breezeSwayDp) * dp1 * dt
            p.y += (p.vyDp + cos(p.tumblePhase) * 4.5f) * dp1 * dt
            p.angleDeg += (p.angularVelDeg + sin(p.ageSec * 1.35f + p.swayPhase) * 18f) * dt
            p.angularVelDeg *= (1f - 0.35f * dt).coerceAtLeast(0.85f)

            if (p.ageSec >= p.lifeSec ||
                p.y > height * 0.94f ||
                p.x < -p.baseSizePx * 3f ||
                p.x > width + p.baseSizePx * 3f
            ) {
                pIter.remove()
            }
        }

        // 4. Integrate golden stamen pollen motes
        val mIter = pollenMotes.iterator()
        while (mIter.hasNext()) {
            val m = mIter.next()
            m.ageSec += dt
            m.vxDp *= (1f - 1.9f * dt).coerceAtLeast(0.5f)
            m.vyDp += 26f * dt
            m.x += m.vxDp * dp1 * dt
            m.y += m.vyDp * dp1 * dt
            if (m.ageSec >= m.lifeSec) {
                mIter.remove()
            }
        }

        invalidate()

        if (shouldRunAmbientBreeze() || petals.isNotEmpty() || pollenMotes.isNotEmpty()) {
            Choreographer.getInstance().postFrameCallback(this)
        } else {
            stopLoop()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if ((petals.isEmpty() && pollenMotes.isEmpty()) || !AppSettings.isInkBranchTheme(context)) return

        // Draw golden stamen pollen motes
        for (m in pollenMotes) {
            val fade = (1f - (m.ageSec / m.lifeSec)).coerceIn(0f, 1f)
            val aGlow = (fade * fade * 195f).toInt().coerceIn(0, 255)
            if (aGlow <= 2) continue
            pollenGlowPaint.alpha = aGlow
            canvas.drawCircle(m.x, m.y, m.radiusPx * 1.45f, pollenGlowPaint)
            pollenCorePaint.alpha = (fade * 240f).toInt().coerceIn(0, 255)
            canvas.drawCircle(m.x, m.y, m.radiusPx * 0.68f, pollenCorePaint)
        }

        // Draw 2K-painted drifting white plum petals & whole spinning blossoms
        for (p in petals) {
            if (p.ageSec < 0f) continue
            val bmp = sprites.getOrNull(p.spriteIndex) ?: sprites.firstOrNull { it != null } ?: continue
            val bw = bmp.width.toFloat()
            val bh = bmp.height.toFloat()
            if (bw <= 0f || bh <= 0f) continue

            val fadeIn = (p.ageSec / 0.28f).coerceIn(0f, 1f)
            val fadeOut = ((p.lifeSec - p.ageSec) / 1.15f).coerceIn(0f, 1f)
            val heightFade = ((height * 0.93f - p.y) / (height * 0.12f)).coerceIn(0f, 1f)
            val alpha = (fadeIn * fadeOut * heightFade * 252f).toInt().coerceIn(0, 255)
            if (alpha <= 2) continue

            val scaleBase = p.baseSizePx / bw
            // Whole blossoms spin flat-to-tilted gently; single petals show realistic 3D clam-shell foreshortening
            val foreshortenY = if (p.isWholeFlower) {
                0.80f + 0.20f * abs(cos(p.tumblePhase))
            } else {
                0.56f + 0.44f * abs(cos(p.tumblePhase))
            }

            drawMatrix.reset()
            drawMatrix.postTranslate(-bw * 0.5f, -bh * 0.5f)
            drawMatrix.postScale(scaleBase, scaleBase * foreshortenY)
            drawMatrix.postRotate(p.angleDeg)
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
