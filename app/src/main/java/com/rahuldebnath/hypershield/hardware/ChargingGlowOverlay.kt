package com.rahuldebnath.hypershield.hardware

import android.animation.ValueAnimator
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import com.rahuldebnath.hypershield.data.ChargingGlowMode
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Ultra-lightweight, touch-through liquid charging aura rendered cleanly beneath the top
 * system capsule/cutout when charging is active on supported devices.
 *
 * Strictly gated behind [Settings.canDrawOverlays] and [LiveCapsuleSupport.isSupported]
 * for automatic triggers, detaches cleanly on screen off / power disconnect, and uses zero
 * background timers while idle.
 */
object ChargingGlowOverlay {

    private const val BURST_HOLD_MS = 4_500L
    private const val FADE_IN_MS = 320L
    private const val FADE_OUT_MS = 420L

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var appContextRef: Context? = null

    private var glowView: ChargingGlowView? = null
    private var windowManager: WindowManager? = null
    private var activeBurstToken: Long = 0L
    private var isBurstActive: Boolean = false
    private var lastIsCharging: Boolean = false
    private var lastAccentColor: Int = LiveChargingCapsuleManager.COLOR_AQUA_EMERALD
    private var lastMode: ChargingGlowMode = ChargingGlowMode.BURST
    private var lastCapsuleEnabled: Boolean = true
    private var screenStateReceiver: BroadcastReceiver? = null

    fun onPowerConnected(
        context: Context,
        battery: BatteryTelemetry?,
        capsuleEnabled: Boolean,
        mode: ChargingGlowMode,
    ) {
        val appContext = context.applicationContext
        appContextRef = appContext
        lastCapsuleEnabled = capsuleEnabled
        lastMode = mode
        lastIsCharging = true

        if (!capsuleEnabled ||
            mode == ChargingGlowMode.OFF ||
            !LiveCapsuleSupport.isSupported(appContext) ||
            !Settings.canDrawOverlays(appContext)
        ) {
            clear(appContext)
            return
        }

        val watts = battery?.livePowerWatts?.coerceAtLeast(0f) ?: 0f
        val tempC = battery?.temperatureC ?: 0f
        val accent = LiveChargingCapsuleManager.resolveAccentColor(watts, tempC).first
        lastAccentColor = accent

        when (mode) {
            ChargingGlowMode.BURST -> triggerBurst(appContext, accent, continuousAlpha = false)
            ChargingGlowMode.CONTINUOUS -> {
                registerScreenReceiver(appContext)
                if (isScreenInteractive(appContext)) {
                    showContinuous(appContext, accent)
                } else {
                    detachViewOnly()
                }
            }
            ChargingGlowMode.OFF -> clear(appContext)
        }
    }

    fun onBatteryUpdate(
        context: Context,
        battery: BatteryTelemetry,
        capsuleEnabled: Boolean,
        mode: ChargingGlowMode,
    ) {
        val appContext = context.applicationContext
        appContextRef = appContext
        lastCapsuleEnabled = capsuleEnabled
        lastMode = mode

        if (!battery.isCharging) {
            lastIsCharging = false
            clear(appContext)
            return
        }

        val becameCharging = !lastIsCharging
        lastIsCharging = true

        if (!capsuleEnabled ||
            mode == ChargingGlowMode.OFF ||
            !LiveCapsuleSupport.isSupported(appContext) ||
            !Settings.canDrawOverlays(appContext)
        ) {
            if (!isBurstActive) {
                clear(appContext)
            }
            return
        }

        val accent = LiveChargingCapsuleManager.resolveAccentColor(
            watts = battery.livePowerWatts.coerceAtLeast(0f),
            tempC = battery.temperatureC,
        ).first
        lastAccentColor = accent

        when (mode) {
            ChargingGlowMode.BURST -> {
                unregisterScreenReceiver(appContext)
                if (becameCharging) {
                    triggerBurst(appContext, accent, continuousAlpha = false)
                } else if (isBurstActive) {
                    mainHandler.post { glowView?.updateAccentColor(accent) }
                }
            }
            ChargingGlowMode.CONTINUOUS -> {
                registerScreenReceiver(appContext)
                if (isScreenInteractive(appContext)) {
                    showContinuous(appContext, accent)
                } else {
                    detachViewOnly()
                }
            }
            ChargingGlowMode.OFF -> clear(appContext)
        }
    }

    fun onPowerDisconnected(context: Context) {
        lastIsCharging = false
        clear(context.applicationContext)
    }

    fun onModeChanged(
        context: Context,
        battery: BatteryTelemetry?,
        capsuleEnabled: Boolean,
        mode: ChargingGlowMode,
    ) {
        val appContext = context.applicationContext
        appContextRef = appContext
        lastCapsuleEnabled = capsuleEnabled
        lastMode = mode

        if (!capsuleEnabled || mode == ChargingGlowMode.OFF) {
            clear(appContext)
            return
        }

        val isCharging = battery?.isCharging == true
        lastIsCharging = isCharging
        if (!isCharging ||
            !LiveCapsuleSupport.isSupported(appContext) ||
            !Settings.canDrawOverlays(appContext)
        ) {
            clear(appContext)
            return
        }

        val accent = LiveChargingCapsuleManager.resolveAccentColor(
            watts = battery?.livePowerWatts?.coerceAtLeast(0f) ?: 0f,
            tempC = battery?.temperatureC ?: 0f,
        ).first
        lastAccentColor = accent

        when (mode) {
            ChargingGlowMode.BURST -> {
                unregisterScreenReceiver(appContext)
                triggerBurst(appContext, accent, continuousAlpha = false)
            }
            ChargingGlowMode.CONTINUOUS -> {
                registerScreenReceiver(appContext)
                if (isScreenInteractive(appContext)) {
                    showContinuous(appContext, accent)
                } else {
                    detachViewOnly()
                }
            }
            ChargingGlowMode.OFF -> clear(appContext)
        }
    }

    /**
     * Triggers a 4.5-second preview burst of the Charging Glow Aura on demand.
     * Returns false if Draw Over Other Apps permission is not granted.
     */
    fun showTestGlow(
        context: Context,
        battery: BatteryTelemetry? = null,
    ): Boolean {
        val appContext = context.applicationContext
        appContextRef = appContext
        if (!Settings.canDrawOverlays(appContext)) return false
        val watts = battery?.livePowerWatts?.takeIf { it > 0.5f } ?: 22.0f
        val tempC = battery?.temperatureC ?: 34.0f
        val accent = LiveChargingCapsuleManager.resolveAccentColor(watts, tempC).first
        lastAccentColor = accent
        triggerBurst(appContext, accent, continuousAlpha = false)
        return true
    }

    fun clear(context: Context) {
        val appContext = context.applicationContext
        isBurstActive = false
        activeBurstToken += 1L
        unregisterScreenReceiver(appContext)
        detachViewOnly()
    }

    private fun triggerBurst(
        context: Context,
        accentColor: Int,
        continuousAlpha: Boolean,
    ) {
        val token = System.nanoTime()
        activeBurstToken = token
        isBurstActive = true
        mainHandler.post {
            if (activeBurstToken != token) return@post
            val view = ensureAttachedView(context) ?: return@post
            view.setContinuousIntensity(continuousAlpha)
            view.updateAccentColor(accentColor)
            view.fadeInAndPulse(FADE_IN_MS)

            mainHandler.postDelayed(
                Runnable {
                    if (activeBurstToken != token) return@Runnable
                    val currentView = glowView
                    if (currentView == null) {
                        isBurstActive = false
                        return@Runnable
                    }
                    currentView.fadeOut(FADE_OUT_MS) {
                        if (activeBurstToken == token) {
                            isBurstActive = false
                            if (lastMode != ChargingGlowMode.CONTINUOUS || !lastIsCharging || !lastCapsuleEnabled) {
                                detachViewImmediate()
                            } else {
                                currentView.setContinuousIntensity(true)
                                currentView.fadeInAndPulse(240L)
                            }
                        }
                    }
                },
                BURST_HOLD_MS,
            )
        }
    }

    private fun showContinuous(context: Context, accentColor: Int) {
        isBurstActive = false
        activeBurstToken += 1L
        mainHandler.post {
            val view = ensureAttachedView(context) ?: return@post
            view.setContinuousIntensity(true)
            view.updateAccentColor(accentColor)
            view.ensureBreathingStarted()
        }
    }

    private fun ensureAttachedView(context: Context): ChargingGlowView? {
        if (!Settings.canDrawOverlays(context)) return null
        val existing = glowView
        if (existing != null && existing.isAttachedToWindow) {
            return existing
        }

        val wm = (windowManager ?: context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)
            ?.also { windowManager = it }
            ?: return null

        val view = existing ?: ChargingGlowView(context).also { glowView = it }
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val widthPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            300f,
            context.resources.displayMetrics,
        ).roundToInt()
        val heightPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            116f,
            context.resources.displayMetrics,
        ).roundToInt()

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        return try {
            if (!view.isAttachedToWindow) {
                wm.addView(view, params)
            }
            view
        } catch (_: Throwable) {
            glowView = null
            null
        }
    }

    private fun detachViewOnly() {
        mainHandler.post { detachViewImmediate() }
    }

    private fun detachViewImmediate() {
        val view = glowView ?: return
        glowView = null
        view.stopAnimators()
        try {
            if (view.isAttachedToWindow) {
                windowManager?.removeViewImmediate(view)
            }
        } catch (_: Throwable) {
            try {
                windowManager?.removeView(view)
            } catch (_: Throwable) {
                // Already removed
            }
        }
    }

    private fun isScreenInteractive(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isInteractive
    }

    private fun registerScreenReceiver(context: Context) {
        if (screenStateReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val appCtx = appContextRef ?: ctx?.applicationContext ?: return
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> detachViewOnly()
                    Intent.ACTION_SCREEN_ON -> {
                        if (lastIsCharging &&
                            lastCapsuleEnabled &&
                            lastMode == ChargingGlowMode.CONTINUOUS &&
                            LiveCapsuleSupport.isSupported(appCtx) &&
                            Settings.canDrawOverlays(appCtx)
                        ) {
                            showContinuous(appCtx, lastAccentColor)
                        }
                    }
                }
            }
        }
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            context.registerReceiver(receiver, filter)
            screenStateReceiver = receiver
        } catch (_: Throwable) {
            // Safe fallback
        }
    }

    private fun unregisterScreenReceiver(context: Context) {
        val receiver = screenStateReceiver ?: return
        screenStateReceiver = null
        try {
            context.unregisterReceiver(receiver)
        } catch (_: Throwable) {
            // Already unregistered
        }
    }

    private class ChargingGlowView(context: Context) : View(context) {

        private var accentColor: Int = LiveChargingCapsuleManager.COLOR_AQUA_EMERALD
        private var pulseProgress: Float = 0.5f
        private var fadeMultiplier: Float = 0f
        private var continuousSubtle: Boolean = false

        private val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)

        private var pulseAnimator: ValueAnimator? = null
        private var fadeAnimator: ValueAnimator? = null

        private val topAnchorOffsetPx = dpToPx(8f)

        init {
            isClickable = false
            isFocusable = false
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            setLayerType(LAYER_TYPE_HARDWARE, null)
        }

        fun setContinuousIntensity(continuous: Boolean) {
            continuousSubtle = continuous
            invalidate()
        }

        fun updateAccentColor(color: Int) {
            if (accentColor != color) {
                accentColor = color
                invalidate()
            }
        }

        fun fadeInAndPulse(durationMs: Long) {
            ensureBreathingStarted()
            fadeAnimator?.cancel()
            fadeAnimator = ValueAnimator.ofFloat(fadeMultiplier, 1f).apply {
                duration = durationMs
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { anim ->
                    fadeMultiplier = anim.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun fadeOut(durationMs: Long, onFinished: () -> Unit) {
            fadeAnimator?.cancel()
            fadeAnimator = ValueAnimator.ofFloat(fadeMultiplier, 0f).apply {
                duration = durationMs
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { anim ->
                    fadeMultiplier = anim.animatedValue as Float
                    invalidate()
                    if (fadeMultiplier <= 0.01f && !anim.isRunning) {
                        onFinished()
                    }
                }
                start()
            }
            mainHandler.postDelayed(onFinished, durationMs + 30L)
        }

        fun ensureBreathingStarted() {
            if (fadeMultiplier < 0.99f && fadeAnimator == null) {
                fadeInAndPulse(FADE_IN_MS)
            }
            if (pulseAnimator?.isRunning == true) return
            pulseAnimator?.cancel()
            pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 2_200L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { anim ->
                    pulseProgress = anim.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun stopAnimators() {
            pulseAnimator?.cancel()
            pulseAnimator = null
            fadeAnimator?.cancel()
            fadeAnimator = null
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 4f || h <= 4f || fadeMultiplier <= 0.01f) return

            val cx = w * 0.5f
            val cy = topAnchorOffsetPx

            val modeScale = if (continuousSubtle) 0.56f else 1.0f
            val breathAlphaFactor = (0.68f + (0.32f * pulseProgress)) * fadeMultiplier * modeScale
            val breathRadiusFactor = 0.88f + (0.12f * pulseProgress)

            val r = Color.red(accentColor)
            val g = Color.green(accentColor)
            val b = Color.blue(accentColor)

            // Stretch horizontally beneath the top status bar capsule while guaranteeing 0% alpha
            // cleanly inside both horizontal and vertical window bounds (zero hard edges).
            val baseRadius = min(w / (2f * 1.68f), (h - cy) / 0.94f) * breathRadiusFactor
            if (baseRadius <= 4f) return

            val outerAlpha = (145f * breathAlphaFactor).roundToInt().coerceIn(0, 255)
            val midAlpha = (74f * breathAlphaFactor).roundToInt().coerceIn(0, 255)
            val softAlpha = (24f * breathAlphaFactor).roundToInt().coerceIn(0, 255)

            auraPaint.shader = RadialGradient(
                cx,
                cy,
                baseRadius,
                intArrayOf(
                    Color.argb(outerAlpha, r, g, b),
                    Color.argb(midAlpha, r, g, b),
                    Color.argb(softAlpha, r, g, b),
                    Color.argb(0, r, g, b),
                ),
                floatArrayOf(0f, 0.34f, 0.70f, 1f),
                Shader.TileMode.CLAMP,
            )

            canvas.save()
            canvas.scale(1.66f, 0.92f, cx, cy)
            canvas.drawCircle(cx, cy, baseRadius, auraPaint)
            canvas.restore()

            // Crisp luminous inner halo right around the capsule edge
            val coreRadius = baseRadius * 0.52f
            val coreAlpha = (110f * breathAlphaFactor).roundToInt().coerceIn(0, 255)
            val coreMidAlpha = (38f * breathAlphaFactor).roundToInt().coerceIn(0, 255)
            corePaint.shader = RadialGradient(
                cx,
                cy,
                coreRadius,
                intArrayOf(
                    Color.argb(coreAlpha, 248, 250, 252),
                    Color.argb(coreMidAlpha, r, g, b),
                    Color.argb(0, r, g, b),
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.save()
            canvas.scale(1.50f, 0.64f, cx, cy)
            canvas.drawCircle(cx, cy, coreRadius, corePaint)
            canvas.restore()
        }

        private fun dpToPx(dp: Float): Float =
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)
    }
}
