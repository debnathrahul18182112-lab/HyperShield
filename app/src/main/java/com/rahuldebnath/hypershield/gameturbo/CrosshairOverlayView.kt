package com.rahuldebnath.hypershield.gameturbo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import com.rahuldebnath.hypershield.data.CrosshairStyle
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Lightweight, anti-aliased, zero-touch floating gaming crosshair rendered on Canvas.
 * Supports 4 crisp styles (Dot, Plus, Circle + Dot, Tactical X) with subtle dark halo
 * outlines so it stays readable against both bright skyboxes and dark interiors.
 */
class CrosshairOverlayView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density

    private var style: CrosshairStyle = CrosshairStyle.DOT
    private var reticleColor: Int = HyperShieldSettingsState.DEFAULT_CROSSHAIR_COLOR
    private var sizeDp: Int = HyperShieldSettingsState.DEFAULT_CROSSHAIR_SIZE_DP
    private var reticleOpacity: Float = HyperShieldSettingsState.DEFAULT_CROSSHAIR_OPACITY

    private val outlineStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(185, 0, 0, 0)
    }

    private val outlineFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(185, 0, 0, 0)
    }

    private val mainStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = reticleColor
    }

    private val mainFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = reticleColor
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun updateConfig(
        style: CrosshairStyle,
        color: Int,
        sizeDp: Int,
        opacity: Float,
    ) {
        val clampedSize = sizeDp.coerceIn(
            HyperShieldSettingsState.MIN_CROSSHAIR_SIZE_DP,
            HyperShieldSettingsState.MAX_CROSSHAIR_SIZE_DP,
        )
        val clampedOpacity = opacity.coerceIn(
            HyperShieldSettingsState.MIN_CROSSHAIR_OPACITY,
            HyperShieldSettingsState.MAX_CROSSHAIR_OPACITY,
        )
        val sizeChanged = this.sizeDp != clampedSize
        this.style = style
        this.reticleColor = color
        this.sizeDp = clampedSize
        this.reticleOpacity = clampedOpacity

        val alphaByte = (clampedOpacity * 255f).roundToInt().coerceIn(0, 255)
        val outlineAlpha = (clampedOpacity * 190f).roundToInt().coerceIn(0, 255)
        mainStrokePaint.color = color
        mainStrokePaint.alpha = alphaByte
        mainFillPaint.color = color
        mainFillPaint.alpha = alphaByte
        outlineStrokePaint.color = Color.argb(outlineAlpha, 0, 0, 0)
        outlineFillPaint.color = Color.argb(outlineAlpha, 0, 0, 0)

        if (sizeChanged) {
            requestLayout()
        }
        invalidate()
    }

    fun desiredPixelSize(): Int {
        // Add a small padding margin so anti-aliased outlines never clip at view bounds.
        return ((sizeDp + 8) * density).roundToInt().coerceAtLeast(16)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val px = desiredPixelSize()
        setMeasuredDimension(px, px)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val targetDiameter = sizeDp * density
        val maxRadius = min(cx, cy) - 2f * density
        val radius = min(targetDiameter / 2f, maxRadius).coerceAtLeast(3f * density)

        val strokeWidth = (1.9f * density * (sizeDp / 24f).coerceIn(0.8f, 1.45f))
        val outlineExtra = 1.6f * density
        mainStrokePaint.strokeWidth = strokeWidth
        outlineStrokePaint.strokeWidth = strokeWidth + outlineExtra

        when (style) {
            CrosshairStyle.DOT -> {
                val dotRadius = (radius * 0.28f).coerceIn(2.2f * density, 7.5f * density)
                canvas.drawCircle(cx, cy, dotRadius + 1.15f * density, outlineFillPaint)
                canvas.drawCircle(cx, cy, dotRadius, mainFillPaint)
            }

            CrosshairStyle.PLUS -> {
                val gap = (radius * 0.24f).coerceAtLeast(2.2f * density)
                // Dark outlines first
                drawPlusArms(canvas, cx, cy, gap, radius, outlineStrokePaint)
                // Crisp reticle lines on top
                drawPlusArms(canvas, cx, cy, gap, radius, mainStrokePaint)
                // Subtle center pinpoint
                val centerDot = (1.25f * density).coerceAtMost(radius * 0.14f)
                canvas.drawCircle(cx, cy, centerDot + 0.8f * density, outlineFillPaint)
                canvas.drawCircle(cx, cy, centerDot, mainFillPaint)
            }

            CrosshairStyle.CIRCLE -> {
                val ringRadius = radius * 0.82f
                canvas.drawCircle(cx, cy, ringRadius, outlineStrokePaint)
                canvas.drawCircle(cx, cy, ringRadius, mainStrokePaint)

                val centerDot = (radius * 0.17f).coerceIn(1.8f * density, 4.2f * density)
                canvas.drawCircle(cx, cy, centerDot + 1.0f * density, outlineFillPaint)
                canvas.drawCircle(cx, cy, centerDot, mainFillPaint)
            }

            CrosshairStyle.X -> {
                val diagOuter = radius * 0.78f
                val diagGap = (radius * 0.22f).coerceAtLeast(2.0f * density)
                drawTacticalX(canvas, cx, cy, diagGap, diagOuter, outlineStrokePaint)
                drawTacticalX(canvas, cx, cy, diagGap, diagOuter, mainStrokePaint)

                val centerDot = (1.3f * density).coerceAtMost(radius * 0.14f)
                canvas.drawCircle(cx, cy, centerDot + 0.8f * density, outlineFillPaint)
                canvas.drawCircle(cx, cy, centerDot, mainFillPaint)
            }
        }
    }

    private fun drawPlusArms(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        gap: Float,
        outer: Float,
        paint: Paint,
    ) {
        canvas.drawLine(cx - outer, cy, cx - gap, cy, paint)
        canvas.drawLine(cx + gap, cy, cx + outer, cy, paint)
        canvas.drawLine(cx, cy - outer, cx, cy - gap, paint)
        canvas.drawLine(cx, cy + gap, cx, cy + outer, paint)
    }

    private fun drawTacticalX(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        gap: Float,
        outer: Float,
        paint: Paint,
    ) {
        canvas.drawLine(cx - outer, cy - outer, cx - gap, cy - gap, paint)
        canvas.drawLine(cx + gap, cy + gap, cx + outer, cy + outer, paint)
        canvas.drawLine(cx + outer, cy - outer, cx + gap, cy - gap, paint)
        canvas.drawLine(cx - gap, cy + gap, cx - outer, cy + outer, paint)
    }
}
