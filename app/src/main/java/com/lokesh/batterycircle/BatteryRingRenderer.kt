package com.lokesh.batterycircle

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.min

object BatteryRingRenderer {

    private const val COLOR_CHARGING = 0xFF00E5FF.toInt()   // Neon Cyan
    private const val COLOR_VERY_HAPPY = 0xFF00E676.toInt() // Bright Green (91-100)
    private const val COLOR_HAPPY = 0xFF69F0AE.toInt()      // Mint Green (71-90)
    private const val COLOR_NORMAL = 0xFFFFD600.toInt()     // Warm Yellow (41-70)
    private const val COLOR_TIRED = 0xFFFF9100.toInt()      // Orange (21-40)
    private const val COLOR_VERY_SAD = 0xFFFF1744.toInt()   // Red (11-20)
    private const val COLOR_DEAD = 0xFFD50000.toInt()       // Deep Red (0-10)
    private const val COLOR_TRACK = 0x26FFFFFF

    fun getMoodLabel(percentage: Int, isCharging: Boolean): String {
        if (isCharging) return if (percentage >= 100) "Full! Unplug me" else "Yum! Charging..."
        return when {
            percentage > 90 -> "Full power!"
            percentage > 70 -> "Feeling good!"
            percentage > 40 -> "All chill."
            percentage > 20 -> "Getting sleepy..."
            percentage > 10 -> "Need juice!"
            else -> "Plug me in!"
        }
    }

    fun render(
        percentage: Int,
        isCharging: Boolean,
        widthPx: Int,
        heightPx: Int,
        animFrame: Int = 0
    ): Bitmap {
        val size = min(widthPx.coerceAtLeast(140), heightPx.coerceAtLeast(140))
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val ringColor = when {
            isCharging -> COLOR_CHARGING
            percentage > 90 -> COLOR_VERY_HAPPY
            percentage > 70 -> COLOR_HAPPY
            percentage > 40 -> COLOR_NORMAL
            percentage > 20 -> COLOR_TIRED
            percentage > 10 -> COLOR_VERY_SAD
            else -> COLOR_DEAD
        }

        val cx = size / 2f
        val strokeWidth = size * 0.075f
        val padding = strokeWidth / 2f + (size * 0.06f)
        val arcBounds = RectF(padding, padding, size - padding, size - padding)

        // Subtle outer neon glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth * 2.1f
            color = (ringColor and 0x00FFFFFF) or 0x33000000
            strokeCap = Paint.Cap.ROUND
        }
        val sweepAngle = (percentage.coerceIn(0, 100) / 100f) * 360f
        if (sweepAngle > 0f) {
            canvas.drawArc(arcBounds, -90f, sweepAngle, false, glowPaint)
        }

        // Background track ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = COLOR_TRACK
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(arcBounds, 0f, 360f, false, trackPaint)

        // Active progress arc
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = ringColor
            strokeCap = Paint.Cap.ROUND
        }
        if (sweepAngle > 0f) {
            canvas.drawArc(arcBounds, -90f, sweepAngle, false, progressPaint)
        }

        // Draw expressive mood character in upper-center
        val faceY = size * 0.37f
        val bounce = if (isCharging && animFrame % 2 == 1) -size * 0.015f else 0f
        drawMoodCharacter(canvas, cx, faceY + bounce, size.toFloat(), percentage, isCharging, ringColor, animFrame)

        // Draw charging lightning bolt at top when charging
        if (isCharging) {
            val boltScale = if (animFrame % 2 == 1) 1.15f else 1.0f
            drawLightningBolt(canvas, cx, padding * 0.95f, size * 0.07f * boltScale, ringColor)
        }

        // Percentage text
        val pctText = "$percentage%"
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = size * 0.20f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        val pctMetrics = pctPaint.fontMetrics
        val pctY = (size * 0.63f) - ((pctMetrics.ascent + pctMetrics.descent) / 2f)
        canvas.drawText(pctText, cx, pctY, pctPaint)

        // Mood caption (shown cleanly for medium/large widgets)
        if (size >= 190) {
            val moodText = getMoodLabel(percentage, isCharging)
            val moodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ringColor
                textAlign = Paint.Align.CENTER
                textSize = size * 0.072f
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            }
            val moodMetrics = moodPaint.fontMetrics
            val moodY = (size * 0.77f) - ((moodMetrics.ascent + moodMetrics.descent) / 2f)
            canvas.drawText(moodText, cx, moodY, moodPaint)
        }

        return bitmap
    }

    private fun drawMoodCharacter(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        percentage: Int,
        isCharging: Boolean,
        accentColor: Int,
        animFrame: Int
    ) {
        val eyeOffsetX = size * 0.095f
        val eyeRadius = size * 0.028f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = size * 0.022f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when {
            isCharging -> {
                // Happy winking/smiling face + juice box with straw
                val wink = animFrame % 2 == 1
                canvas.drawCircle(cx - eyeOffsetX, cy, eyeRadius, fillPaint)
                if (wink) {
                    canvas.drawArc(
                        RectF(cx + eyeOffsetX - eyeRadius, cy - eyeRadius, cx + eyeOffsetX + eyeRadius, cy + eyeRadius),
                        180f, 180f, false, strokePaint
                    )
                } else {
                    canvas.drawCircle(cx + eyeOffsetX, cy, eyeRadius, fillPaint)
                }
                // Happy mouth
                canvas.drawArc(
                    RectF(cx - size * 0.06f, cy + size * 0.01f, cx + size * 0.06f, cy + size * 0.09f),
                    0f, 180f, false, strokePaint
                )
                // Mini juice box on the right
                val boxLeft = cx + size * 0.145f
                val boxTop = cy - size * 0.01f
                val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = accentColor
                }
                canvas.drawRoundRect(
                    RectF(boxLeft, boxTop, boxLeft + size * 0.065f, boxTop + size * 0.085f),
                    size * 0.01f, size * 0.01f, boxPaint
                )
                // Straw going toward mouth
                val strawPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.WHITE
                    strokeWidth = size * 0.012f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(
                    boxLeft + size * 0.032f, boxTop,
                    cx + size * 0.05f, cy + size * 0.055f,
                    strawPaint
                )
            }

            percentage > 90 -> {
                // Very Happy: big sparkly eyes + huge grin + sparkles
                canvas.drawArc(
                    RectF(cx - eyeOffsetX - eyeRadius * 1.2f, cy - eyeRadius, cx - eyeOffsetX + eyeRadius * 1.2f, cy + eyeRadius * 1.2f),
                    180f, 180f, false, strokePaint
                )
                canvas.drawArc(
                    RectF(cx + eyeOffsetX - eyeRadius * 1.2f, cy - eyeRadius, cx + eyeOffsetX + eyeRadius * 1.2f, cy + eyeRadius * 1.2f),
                    180f, 180f, false, strokePaint
                )
                val smilePath = Path().apply {
                    addArc(RectF(cx - size * 0.08f, cy + size * 0.01f, cx + size * 0.08f, cy + size * 0.11f), 0f, 180f)
                }
                canvas.drawPath(smilePath, strokePaint)
                // Sparkles
                val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx - size * 0.19f, cy - size * 0.06f, size * 0.018f, sparkPaint)
                canvas.drawCircle(cx + size * 0.19f, cy - size * 0.06f, size * 0.018f, sparkPaint)
            }

            percentage > 70 -> {
                // Happy / Chill: Cool sunglasses + smirk
                val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.FILL
                }
                val leftLens = RectF(cx - eyeOffsetX - size * 0.055f, cy - size * 0.032f, cx - size * 0.015f, cy + size * 0.032f)
                val rightLens = RectF(cx + size * 0.015f, cy - size * 0.032f, cx + eyeOffsetX + size * 0.055f, cy + size * 0.032f)
                canvas.drawRoundRect(leftLens, size * 0.018f, size * 0.018f, glassPaint)
                canvas.drawRoundRect(rightLens, size * 0.018f, size * 0.018f, glassPaint)
                canvas.drawLine(cx - size * 0.018f, cy - size * 0.005f, cx + size * 0.018f, cy - size * 0.005f, strokePaint)
                canvas.drawArc(
                    RectF(cx - size * 0.055f, cy + size * 0.025f, cx + size * 0.055f, cy + size * 0.095f),
                    15f, 140f, false, strokePaint
                )
            }

            percentage > 40 -> {
                // Normal: calm dots + straight smile
                canvas.drawCircle(cx - eyeOffsetX, cy, eyeRadius, fillPaint)
                canvas.drawCircle(cx + eyeOffsetX, cy, eyeRadius, fillPaint)
                canvas.drawLine(cx - size * 0.055f, cy + size * 0.065f, cx + size * 0.055f, cy + size * 0.065f, strokePaint)
            }

            percentage > 20 -> {
                // Tired: half-closed sleepy eyes + slight frown
                canvas.drawLine(cx - eyeOffsetX - eyeRadius, cy, cx - eyeOffsetX + eyeRadius, cy + size * 0.008f, strokePaint)
                canvas.drawLine(cx + eyeOffsetX - eyeRadius, cy + size * 0.008f, cx + eyeOffsetX + eyeRadius, cy, strokePaint)
                canvas.drawArc(
                    RectF(cx - size * 0.055f, cy + size * 0.055f, cx + size * 0.055f, cy + size * 0.115f),
                    195f, 150f, false, strokePaint
                )
            }

            percentage > 10 -> {
                // Very Sad: worried eyes + blue teardrop + sad mouth
                canvas.drawCircle(cx - eyeOffsetX, cy, eyeRadius, fillPaint)
                canvas.drawCircle(cx + eyeOffsetX, cy, eyeRadius, fillPaint)
                val tearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF40C4FF.toInt()
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx + eyeOffsetX + size * 0.01f, cy + size * 0.055f, size * 0.018f, tearPaint)
                canvas.drawArc(
                    RectF(cx - size * 0.06f, cy + size * 0.055f, cx + size * 0.06f, cy + size * 0.12f),
                    190f, 160f, false, strokePaint
                )
            }

            else -> {
                // Dead / Critical: X_X eyes + dizzy mouth
                val d = eyeRadius * 1.15f
                canvas.drawLine(cx - eyeOffsetX - d, cy - d, cx - eyeOffsetX + d, cy + d, strokePaint)
                canvas.drawLine(cx - eyeOffsetX + d, cy - d, cx - eyeOffsetX - d, cy + d, strokePaint)
                canvas.drawLine(cx + eyeOffsetX - d, cy - d, cx + eyeOffsetX + d, cy + d, strokePaint)
                canvas.drawLine(cx + eyeOffsetX + d, cy - d, cx + eyeOffsetX - d, cy + d, strokePaint)
                canvas.drawOval(
                    RectF(cx - size * 0.032f, cy + size * 0.045f, cx + size * 0.032f, cy + size * 0.095f),
                    strokePaint
                )
            }
        }
    }

    private fun drawLightningBolt(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        val path = Path().apply {
            moveTo(cx + radius * 0.15f, cy - radius * 0.9f)
            lineTo(cx - radius * 0.55f, cy + radius * 0.05f)
            lineTo(cx - radius * 0.02f, cy + radius * 0.05f)
            lineTo(cx - radius * 0.2f, cy + radius * 0.9f)
            lineTo(cx + radius * 0.55f, cy - radius * 0.1f)
            lineTo(cx + radius * 0.02f, cy - radius * 0.1f)
            close()
        }
        canvas.drawPath(path, boltPaint)
    }
}
