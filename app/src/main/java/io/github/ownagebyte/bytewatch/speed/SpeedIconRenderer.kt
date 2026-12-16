package io.github.ownagebyte.bytewatch.speed

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.graphics.createBitmap

/**
 * Draws the speed as a status bar icon: the number on top, the unit below.
 * The system only uses the icon's alpha channel, so it is drawn in plain white.
 */
object SpeedIconRenderer {
    private const val SIZE = 96

    // Narrow font for the number so three digits fit at full height.
    private val numberPaint = textPaint(Typeface.create("sans-serif-condensed", Typeface.BOLD), 73f)
    private val unitPaint = textPaint(Typeface.create("sans-serif", Typeface.BOLD), 39f)

    private fun textPaint(face: Typeface, size: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = face
        textSize = size
    }

    /** [value] is the number, e.g. "972", and [unit] its translated label, e.g. "KB/s". */
    fun render(value: String, unit: String): Bitmap {
        val bitmap = createBitmap(SIZE, SIZE)
        val canvas = Canvas(bitmap)
        drawFitted(canvas, value, numberPaint, baseline = 54f)
        drawFitted(canvas, unit, unitPaint, baseline = 92f)
        return bitmap
    }

    /** Draws [text] centred; if it is too wide, squeezes it sideways so its height stays the same. */
    private fun drawFitted(canvas: Canvas, text: String, paint: Paint, baseline: Float) {
        paint.textScaleX = 1f
        val width = paint.measureText(text)
        if (width > SIZE) {
            paint.textScaleX = SIZE / width
        }
        canvas.drawText(text, SIZE / 2f, baseline, paint)
    }
}
