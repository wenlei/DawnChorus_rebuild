package com.dawnchorus.ui

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.LruCache
import android.util.TypedValue
import android.view.View
import com.dawnchorus.settings.AppSettings

object UiStyle {
    // Exact original Dawn Chorus palette (converted from CSS #RRGGBBAA to Android 0xAARRGGBB)
    const val OFFBLACK = 0xFF4C4B48.toInt()
    const val OFFBLACK_TRANSPARENT = 0x66000000
    const val LIGHTGRAY = 0xFFF2ECD9.toInt()
    const val GRAY = 0xFFA09C8D.toInt()
    const val TEAL = 0xFF097D8D.toInt()
    const val RED = 0xFFB95444.toInt()
    const val GREEN = 0xFF6D7646.toInt()
    const val DARKGREEN = 0xFF9C8E53.toInt()
    const val YELLOW = 0xFFFFF4DA.toInt()
    const val OFFWHITE = 0xFFFEFCF6.toInt()
    const val OFFWHITE_TRANSPARENT = 0xAAFEFCF6.toInt()

    // Song Court Wintersweet ("宋院腊梅") unified Xuan-paper palette — 方案 B · 熟宣同韵 (locked to H = 41.2°)
    const val INK_HEADER_PAPER = 0xFFF4ECDA.toInt()            // H=41.2°, S=10.7%, V=95.7% (config area, top nav bar, card paper)
    const val INK_SCROLL_GROUND = 0xFFEFE6D2.toInt()           // H=41.2°, S=12.1%, V=93.7% (lower scroll Xuan-paper base)
    const val INK_ELEVATED_CIRCLE = 0xFFF9F4E8.toInt()         // H=41.2°, S=6.8%,  V=97.6% (tactile raised circular play buttons)
    const val INK_TRACK_INSET = 0xFFE6DBC3.toInt()             // H=41.2°, S=15.2%, V=90.2% (recessed switch tracks & card borders)
    const val INK_HAIRLINE = 0xFFDDD2BA.toInt()                // H=41.2°, S=15.8%, V=86.7% (1dp album mounting hairline divider)
    const val INK_TAB_INDICATOR = 0xFFD6C295.toInt()           // H=41.5°, S=30.3%, V=83.9% (warm Song beeswax-gold active tab bar)
    const val INK_BIRD_PILL = 0xCCF5EEE0.toInt()               // H=41.2°, S=8.6%,  V=96.1% @ 80% alpha (branch name slip 签条)
    const val INK_BIRD_PILL_SELECTED = 0xF2F7EED6.toInt()      // H=42.8°, S=13.3%, V=96.9% @ 95% alpha (selected chorus bird slip)
    const val INK_MODAL_VEIL = 0xCCF2E9D5.toInt()              // H=41.2° translucent Xuan-paper veil behind info cards

    fun headerPaperColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_HEADER_PAPER else OFFWHITE

    fun scrollGroundColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_SCROLL_GROUND else OFFWHITE

    fun elevatedCircleColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_ELEVATED_CIRCLE else OFFWHITE

    fun trackInsetColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_TRACK_INSET else LIGHTGRAY

    fun hairlineColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_HAIRLINE else YELLOW

    fun tabIndicatorColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_TAB_INDICATOR else YELLOW

    fun birdPillColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_BIRD_PILL else OFFWHITE_TRANSPARENT

    fun birdPillSelectedColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_BIRD_PILL_SELECTED else 0xE8FFF6DC.toInt()

    fun modalVeilColor(context: Context): Int =
        if (AppSettings.isInkBranchTheme(context)) INK_MODAL_VEIL else OFFWHITE_TRANSPARENT

    private var regularTf: Typeface? = null
    private var lightTf: Typeface? = null
    private var semiboldTf: Typeface? = null
    private var boldTf: Typeface? = null

    fun serifRegular(context: Context): Typeface =
        regularTf ?: Typeface.createFromAsset(context.assets, "fonts/SourceSerifPro-Regular.otf")
            .also { regularTf = it }

    fun serifLight(context: Context): Typeface =
        lightTf ?: Typeface.createFromAsset(context.assets, "fonts/SourceSerifPro-Light.otf")
            .also { lightTf = it }

    fun serifSemibold(context: Context): Typeface =
        semiboldTf ?: Typeface.createFromAsset(context.assets, "fonts/SourceSerifPro-Semibold.otf")
            .also { semiboldTf = it }

    fun serifBold(context: Context): Typeface =
        boldTf ?: Typeface.createFromAsset(context.assets, "fonts/SourceSerifPro-Bold.otf")
            .also { boldTf = it }

    fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        ).toInt()

    fun dpF(context: Context, value: Float): Float =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        )

    fun roundedBg(
        fillColor: Int,
        radiusDp: Float,
        context: Context,
        strokeWidthDp: Float = 0f,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(context, radiusDp)
        setColor(fillColor)
        if (strokeWidthDp > 0f) {
            setStroke(dp(context, strokeWidthDp).coerceAtLeast(1), strokeColor)
        }
    }

    fun circleBg(
        fillColor: Int,
        context: Context,
        strokeWidthDp: Float = 0f,
        strokeColor: Int = Color.TRANSPARENT,
        dashed: Boolean = false
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillColor)
        if (strokeWidthDp > 0f) {
            val sw = dp(context, strokeWidthDp).coerceAtLeast(1)
            if (dashed) {
                setStroke(sw, strokeColor, dpF(context, 4f), dpF(context, 3f))
            } else {
                setStroke(sw, strokeColor)
            }
        }
    }

    fun shakeView(view: View, durationMs: Long = 350L) {
        val delta = dpF(view.context, 8f)
        ObjectAnimator.ofFloat(
            view,
            View.TRANSLATION_X,
            0f, -delta, delta, -delta * 0.7f, delta * 0.7f, -delta * 0.35f, delta * 0.35f, 0f
        ).apply {
            duration = durationMs
            start()
        }
    }

    private val resIdCache = HashMap<String, Int>()
    private val boundsCache = HashMap<String, Pair<Int, Int>>()
    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024) { // 24 MB cache in KB
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun drawableId(context: Context, name: String): Int =
        resIdCache.getOrPut("drawable:$name") {
            context.resources.getIdentifier(name, "drawable", context.packageName)
        }

    fun drawableBounds(context: Context, drawableName: String): Pair<Int, Int>? {
        boundsCache[drawableName]?.let { return it }
        val resId = drawableId(context, drawableName)
        if (resId == 0) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        return (opts.outWidth to opts.outHeight).also { boundsCache[drawableName] = it }
    }

    fun computeAdaptivePhotoHeight(
        context: Context,
        drawableName: String,
        photoWidthPx: Int,
        minHeightRatio: Float = 0.56f,
        maxHeightRatio: Float = 1.365f
    ): Int {
        val (srcW, srcH) = drawableBounds(context, drawableName)
            ?: return dp(context, 220f)
        val ratio = (srcH.toFloat() / srcW.toFloat()).coerceIn(minHeightRatio, maxHeightRatio)
        return (photoWidthPx * ratio).toInt().coerceAtLeast(dp(context, 160f))
    }

    fun rawId(context: Context, name: String): Int =
        resIdCache.getOrPut("raw:$name") {
            context.resources.getIdentifier(name, "raw", context.packageName)
        }

    fun loadScaledBitmap(context: Context, drawableName: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        val resId = drawableId(context, drawableName)
        if (resId == 0) return null
        val bucketW = (reqWidth.coerceAtLeast(64) / 64) * 64
        val cacheKey = "$drawableName@$bucketW"
        bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return it }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        var sampleSize = 1
        val targetW = reqWidth.coerceAtLeast(64)
        val targetH = reqHeight.coerceAtLeast(64)
        while ((bounds.outWidth / (sampleSize * 2)) >= targetW &&
            (bounds.outHeight / (sampleSize * 2)) >= targetH
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeResource(context.resources, resId, decodeOpts)?.also {
            bitmapCache.put(cacheKey, it)
        }
    }
}
