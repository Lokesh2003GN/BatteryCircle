package com.lokesh.batterycircle

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.min

object BatteryRingRenderer {

    private const val COLOR_GREEN = 0xFF00E676.toInt()   // > 50%
    private const val COLOR_YELLOW = 0xFFFFD600.toInt()  // 21% - 50%
    private const val COLOR_RED = 0xFFFF1744.toInt()     // 0% - 20%
    private const val COLOR_TRACK = 0x26FFFFFF           // Subtle 15% white track

    fun render(percentage: Int, widthPx: Int, heightPx: Int): Bitmap {
        val size = min(widthPx.coerceAtLeast(120), heightPx.coerceAtLeast(120))
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val ringColor = when {
            percentage > 50 -> COLOR_GREEN
            percentage in 21..50 -> COLOR_YELLOW
            else -> COLOR_RED
        }

        val strokeWidth = size * 0.085f
        val padding = strokeWidth / 2f + (size * 0.04f)
        val arcBounds = RectF(padding, padding, size - padding, size - padding)

        // Background track ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = COLOR_TRACK
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(arcBounds, 0f, 360f, false, trackPaint)

        // Active progress arc starting from 12 o'clock (-90 deg)
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = ringColor
            strokeCap = Paint.Cap.ROUND
        }
        val sweepAngle = (percentage.coerceIn(0, 100) / 100f) * 360f
        if (sweepAngle > 0f) {
            canvas.drawArc(arcBounds, -90f, sweepAngle, false, progressPaint)
        }

        // Center percentage text only (no charging bolt or extra labels)
        val text = "$percentage%"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = size * 0.24f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }

        val fontMetrics = textPaint.fontMetrics
        val textY = (size / 2f) - ((fontMetrics.ascent + fontMetrics.descent) / 2f)
        canvas.drawText(text, size / 2f, textY, textPaint)

        return bitmap
    }
}