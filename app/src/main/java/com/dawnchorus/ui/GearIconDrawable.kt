package com.dawnchorus.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Clean, crisp vector gear icon matching Dawn Chorus stroke aesthetic.
 */
class GearIconDrawable(
    private val strokeColor: Int = UiStyle.OFFBLACK
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val size = min(b.width(), b.height()).toFloat()
        if (size <= 0f) return

        paint.strokeWidth = size * 0.085f
        val outerR = size * 0.31f
        val toothOuterR = size * 0.43f
        val innerR = size * 0.13f

        // 8 gear teeth
        for (i in 0 until 8) {
            val angle = i * (Math.PI / 4.0)
            val x1 = cx + (outerR * cos(angle)).toFloat()
            val y1 = cy + (outerR * sin(angle)).toFloat()
            val x2 = cx + (toothOuterR * cos(angle)).toFloat()
            val y2 = cy + (toothOuterR * sin(angle)).toFloat()
            canvas.drawLine(x1, y1, x2, y2, paint)
        }

        // Gear body ring and center axle circle
        canvas.drawCircle(cx, cy, outerR, paint)
        canvas.drawCircle(cx, cy, innerR, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
