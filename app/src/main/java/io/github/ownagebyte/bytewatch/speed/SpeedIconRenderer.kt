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
    private val numberPaint = textPaint(Typeface.create("sans-serif-condensed", Typeface.BOLD), 75f)
    // The unit is drawn slightly wider and heavier than plain bold so it stays readable
    // at its small height.
    private val unitPaint = textPaint(Typeface.create("sans-serif", Typeface.BOLD), 40f).apply {
        style = Paint.Style.FILL_AND_STROKE
        strokeWidth = 0.5f
    }
    private const val UNIT_WIDTH_SCALE = 1.1f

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
        drawFitted(canvas, value, numberPaint, baseline = 55.5f)
        drawFitted(canvas, unit, unitPaint, baseline = 93.5f, widthScale = UNIT_WIDTH_SCALE)
        return bitmap
    }

    /**
     * Draws [text] centred, stretched sideways by [widthScale]. If it is too wide, it is
     * squeezed sideways instead, so its height stays the same.
     */
    private fun drawFitted(
        canvas: Canvas,
        text: String,
        paint: Paint,
        baseline: Float,
        widthScale: Float = 1f,
    ) {
        paint.textScaleX = widthScale
        val width = paint.measureText(text)
        if (width > SIZE) {
            paint.textScaleX = widthScale * SIZE / width
        }
        canvas.drawText(text, SIZE / 2f, baseline, paint)
    }
}
