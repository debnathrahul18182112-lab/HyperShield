package com.rahuldebnath.hypershield.gameturbo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.TypedValue
import android.view.View
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Lightweight real-time FPS sparkline graph storing the last 26 FPS readings
 * in an ArrayDeque<Int> and rendering a crisp emerald/amber/red line path
 * over a dark obsidian trough.
 */
class FpsSparklineView(context: Context) : View(context) {

    private val samples = ArrayDeque<Int>(MAX_SAMPLES)
    private var maxFpsScale: Int = 60

    private val bgRect = RectF()
    private val linePath = Path()
    private val fillPath = Path()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8C080F24")
        style = Paint.Style.FILL
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#29FFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(0.9f)
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1EFFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(0.75f)
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_EMERALD
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(4.2f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_EMERALD
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(2.2f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val cornerRadiusPx = dpToPx(8f)
    private val paddingPx = dpToPx(4f)

    fun pushSample(fps: Int, displayRefreshHz: Int) {
        val clampedScale = displayRefreshHz.coerceAtLeast(60)
        maxFpsScale = clampedScale
        val clampedFps = fps.coerceIn(0, clampedScale)
        if (samples.size >= MAX_SAMPLES) {
            samples.removeFirst()
        }
        samples.addLast(clampedFps)
        invalidate()
    }

    fun clearSamples() {
        samples.clear()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val defaultW = dpToPx(140f).roundToInt()
        val defaultH = dpToPx(32f).roundToInt()
        val w = resolveSize(defaultW, widthMeasureSpec)
        val h = resolveSize(defaultH, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w < dpToPx(24f) || h < dpToPx(14f)) return

        bgRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(bgRect, cornerRadiusPx, cornerRadiusPx, bgPaint)
        canvas.drawRoundRect(bgRect, cornerRadiusPx, cornerRadiusPx, borderPaint)

        // Subtle mid-line reference grid
        val midY = h * 0.5f
        canvas.drawLine(paddingPx, midY, w - paddingPx, midY, gridPaint)

        if (samples.isEmpty()) return

        val latestFps = samples.last()
        val safeRefresh = maxFpsScale.coerceAtLeast(30).toFloat()
        val fpsRatio = latestFps.toFloat() / safeRefresh
        val strokeColor = when {
            latestFps < 30 || fpsRatio < 0.50f -> COLOR_RED
            fpsRatio < 0.85f -> COLOR_AMBER
            else -> COLOR_EMERALD
        }
        linePaint.color = strokeColor
        glowPaint.color = Color.argb(
            64,
            Color.red(strokeColor),
            Color.green(strokeColor),
            Color.blue(strokeColor),
        )

        val plotLeft = paddingPx
        val plotRight = max(plotLeft + 2f, w - paddingPx)
        val plotTop = paddingPx + dpToPx(2f)
        val plotBottom = max(plotTop + 2f, h - paddingPx - dpToPx(1f))
        val plotWidth = max(1f, plotRight - plotLeft)
        val plotHeight = max(1f, plotBottom - plotTop)
        val scaleTop = max(60, maxFpsScale).toFloat()

        linePath.reset()
        fillPath.reset()

        val count = samples.size
        val stepX = if (count > 1) plotWidth / (MAX_SAMPLES - 1).toFloat() else 0f
        val startX = plotRight - stepX * (count - 1)

        var prevX = startX
        var prevY = plotBottom

        for (i in 0 until count) {
            val fps = samples[i].toFloat().coerceIn(0f, scaleTop)
            val x = startX + i * stepX
            val normalized = fps / scaleTop
            val y = plotBottom - (normalized * plotHeight)

            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, plotBottom)
                fillPath.lineTo(x, y)
            } else {
                val midPointX = (prevX + x) * 0.5f
                linePath.cubicTo(midPointX, prevY, midPointX, y, x, y)
                fillPath.cubicTo(midPointX, prevY, midPointX, y, x, y)
            }
            prevX = x
            prevY = y
        }

        if (count == 1) {
            canvas.drawCircle(prevX, prevY, dpToPx(2.2f), linePaint)
            return
        }

        fillPath.lineTo(prevX, plotBottom)
        fillPath.close()

        fillPaint.shader = LinearGradient(
            0f,
            plotTop,
            0f,
            plotBottom,
            Color.argb(56, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor)),
            Color.argb(0, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor)),
            Shader.TileMode.CLAMP,
        )
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, glowPaint)
        canvas.drawPath(linePath, linePaint)
    }

    private fun dpToPx(dp: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)

    companion object {
        private const val MAX_SAMPLES = 26
        private val COLOR_EMERALD = Color.parseColor("#2CE5C6")
        private val COLOR_AMBER = Color.parseColor("#F59E0B")
        private val COLOR_RED = Color.parseColor("#EF4444")
    }
}
