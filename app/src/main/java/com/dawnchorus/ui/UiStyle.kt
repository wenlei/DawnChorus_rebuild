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
    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024) { // 24 MB cache in KB
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun drawableId(context: Context, name: String): Int =
        resIdCache.getOrPut("drawable:$name") {
            context.resources.getIdentifier(name, "drawable", context.packageName)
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
