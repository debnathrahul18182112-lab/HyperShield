package com.rahuldebnath.hypershield.gameturbo

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Manages the Left-Edge Glowing Cyan Handle overlay and the tap-to-open
 * Dark Obsidian "HyperShield HUD" floating sidebar panel.
 */
class HudSidebarController(
    private val context: Context,
    private val windowManager: WindowManager,
) {
    private var handleView: View? = null
    private var handleParams: WindowManager.LayoutParams? = null
    private var isHandleAdded: Boolean = false

    private var panelView: LinearLayout? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var isPanelAdded: Boolean = false

    private var panelFpsValueView: TextView? = null
    private var panelTempValueView: TextView? = null
    private var dndToggleButton: TextView? = null
    private var brightnessLabelView: TextView? = null
    private var brightnessSeekBar: SeekBar? = null

    private var latestFps: Int = 0
    private var latestTempC: Float = 0f

    fun setVisible(visible: Boolean) {
        if (visible) {
            ensureHandleAttached()
            handleView?.let { view ->
                if (view.visibility != View.VISIBLE) {
                    view.visibility = View.VISIBLE
                }
            }
        } else {
            handleView?.let { view ->
                if (view.visibility != View.GONE) {
                    view.visibility = View.GONE
                }
            }
            closePanel()
        }
    }

    fun updateLiveMetrics(fps: Int, tempC: Float) {
        latestFps = fps
        latestTempC = tempC
        if (!isPanelAdded) return

        val fpsColor = when {
            fps >= 55 -> COLOR_EMERALD
            fps >= 35 -> COLOR_AMBER
            else -> COLOR_RED
        }
        panelFpsValueView?.apply {
            text = "$fps FPS"
            setTextColor(fpsColor)
        }
        val tempColor = when {
            tempC >= 42f -> COLOR_RED
            tempC >= 38f -> COLOR_AMBER
            else -> COLOR_CYAN
        }
        panelTempValueView?.apply {
            text = "%.1f°C".format(tempC)
            setTextColor(tempColor)
        }
        refreshDndButtonUi()
    }

    fun onConfigurationChanged() {
        val handle = handleView
        val lp = handleParams
        if (isHandleAdded && handle != null && lp != null) {
            val screenHeight = getDisplayHeightPx()
            val maxOffsetY = ((screenHeight / 2) - dpToPx(48f)).coerceAtLeast(0)
            lp.gravity = Gravity.START or Gravity.CENTER_VERTICAL
            lp.x = 0
            lp.y = lp.y.coerceIn(-maxOffsetY, maxOffsetY)
            try {
                windowManager.updateViewLayout(handle, lp)
            } catch (_: Exception) {
                // Ignore if detached during rotation
            }
        }

        val panel = panelView
        val pLp = panelParams
        if (isPanelAdded && panel != null && pLp != null) {
            pLp.gravity = Gravity.START or Gravity.CENTER_VERTICAL
            pLp.x = dpToPx(12f)
            pLp.y = 0
            try {
                windowManager.updateViewLayout(panel, pLp)
            } catch (_: Exception) {
                // Ignore if detached during rotation
            }
        }
    }

    fun destroy() {
        closePanel()
        if (isHandleAdded) {
            handleView?.let { view ->
                try {
                    windowManager.removeView(view)
                } catch (_: Exception) {
                    // Already detached
                }
            }
            isHandleAdded = false
        }
        handleView = null
        handleParams = null
    }

    private fun ensureHandleAttached() {
        if (isHandleAdded && handleView != null) return
        if (!Settings.canDrawOverlays(context)) return

        val radius = dpToPx(5f).toFloat()
        val handleDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(COLOR_HANDLE_CYAN)
            cornerRadii = floatArrayOf(
                0f, 0f,
                radius, radius,
                radius, radius,
                0f, 0f,
            )
            setStroke(dpToPx(0.8f), Color.parseColor("#66FFFFFF"))
        }

        val bar = View(context).apply {
            background = handleDrawable
            alpha = HANDLE_IDLE_ALPHA
            isClickable = true
            contentDescription = "Open HyperShield HUD"
        }

        val params = WindowManager.LayoutParams(
            dpToPx(5f),
            dpToPx(56f),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val touchSlopPx = dpToPx(8f)
        bar.setOnTouchListener(object : View.OnTouchListener {
            private var startY = 0
            private var startTouchY = 0f
            private var moved = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                val lp = handleParams ?: return false
                return when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startY = lp.y
                        startTouchY = event.rawY
                        moved = false
                        v.alpha = 0.9f
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val deltaY = event.rawY - startTouchY
                        if (abs(deltaY) > touchSlopPx) {
                            moved = true
                        }
                        if (moved && isHandleAdded) {
                            val maxOffsetY = ((getDisplayHeightPx() / 2) - dpToPx(48f)).coerceAtLeast(0)
                            lp.x = 0
                            lp.y = (startY + deltaY.roundToInt()).coerceIn(-maxOffsetY, maxOffsetY)
                            try {
                                windowManager.updateViewLayout(bar, lp)
                            } catch (_: Exception) {
                                // Ignore if detached
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.alpha = HANDLE_IDLE_ALPHA
                        if (!moved) {
                            v.performClick()
                            togglePanel()
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        v.alpha = HANDLE_IDLE_ALPHA
                        true
                    }
                    else -> false
                }
            }
        })

        handleView = bar
        handleParams = params
        try {
            windowManager.addView(bar, params)
            isHandleAdded = true
        } catch (_: Exception) {
            isHandleAdded = false
            handleView = null
        }
    }

    private fun togglePanel() {
        if (isPanelAdded) {
            closePanel()
        } else {
            openPanel()
        }
    }

    private fun openPanel() {
        if (isPanelAdded) return
        if (!Settings.canDrawOverlays(context)) return

        val panel = buildHudPanelView()
        val params = WindowManager.LayoutParams(
            dpToPx(276f),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            x = dpToPx(12f)
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        panelView = panel
        panelParams = params
        try {
            windowManager.addView(panel, params)
            isPanelAdded = true
            updateLiveMetrics(latestFps, latestTempC)
        } catch (_: Exception) {
            isPanelAdded = false
            panelView = null
        }
    }

    fun closePanel() {
        if (!isPanelAdded) return
        panelView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
                // Already detached
            }
        }
        isPanelAdded = false
        panelView = null
        panelParams = null
        panelFpsValueView = null
        panelTempValueView = null
        dndToggleButton = null
        brightnessLabelView = null
        brightnessSeekBar = null
    }

    private fun buildHudPanelView(): LinearLayout {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dpToPx(16f)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(24f).toFloat()
                setColor(COLOR_PANEL_BG)
                setStroke(dpToPx(1.5f), COLOR_CYAN_BORDER)
            }
        }

        // Header Row: "HyperShield HUD" + Close (✕)
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        val titleView = TextView(context).apply {
            text = "HyperShield HUD"
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeButton = TextView(context).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            background = roundedChipDrawable(COLOR_CARD_BG, COLOR_BORDER, 14f)
            val size = dpToPx(30f)
            layoutParams = LinearLayout.LayoutParams(size, size)
            setOnClickListener { closePanel() }
        }
        headerRow.addView(titleView)
        headerRow.addView(closeButton)
        root.addView(headerRow)

        root.addView(verticalSpacer(12f))

        // Two Live Metric Cards Side-by-Side: Display FPS & Battery Temp (°C)
        val metricsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        val (fpsCard, fpsValueTv) = buildMetricCard("DISPLAY FPS / Hz", "$latestFps FPS", COLOR_EMERALD)
        val (tempCard, tempValueTv) = buildMetricCard("BATTERY TEMP", "%.1f°C".format(latestTempC), COLOR_CYAN)
        panelFpsValueView = fpsValueTv
        panelTempValueView = tempValueTv

        fpsCard.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dpToPx(6f)
        }
        tempCard.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dpToPx(6f)
        }
        metricsRow.addView(fpsCard)
        metricsRow.addView(tempCard)
        root.addView(metricsRow)

        root.addView(verticalSpacer(12f))

        // DND Mode Toggle Button
        val dndButton = TextView(context).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
            val padV = dpToPx(11f)
            val padH = dpToPx(12f)
            setPadding(padH, padV, padH, padV)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            setOnClickListener { handleDndToggle() }
        }
        dndToggleButton = dndButton
        refreshDndButtonUi()
        root.addView(dndButton)

        root.addView(verticalSpacer(8f))

        // Trim Background RAM Button
        val trimRamButton = TextView(context).apply {
            text = "Trim Background RAM"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#001F24"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
            val padV = dpToPx(11f)
            val padH = dpToPx(12f)
            setPadding(padH, padV, padH, padV)
            background = roundedChipDrawable(COLOR_CYAN, COLOR_CYAN, 12f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            setOnClickListener { trimBackgroundRam() }
        }
        root.addView(trimRamButton)

        root.addView(verticalSpacer(12f))

        // Brightness Slider Section (10–100%)
        val brightnessBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dpToPx(10f)
            setPadding(pad, pad, pad, pad)
            background = roundedChipDrawable(COLOR_CARD_BG, COLOR_BORDER, 14f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        val initialPercent = readCurrentBrightnessPercent()
        val brightLabel = TextView(context).apply {
            text = "Brightness  •  $initialPercent%"
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        }
        brightnessLabelView = brightLabel

        val seekBar = SeekBar(context).apply {
            max = 90 // represents 10%..100% (progress + 10)
            progress = (initialPercent - 10).coerceIn(0, 90)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val percent = (progress + 10).coerceIn(10, 100)
                    brightnessLabelView?.text = "Brightness  •  $percent%"
                    if (fromUser) {
                        applyScreenBrightness(percent)
                    }
                }

                override fun onStartTrackingTouch(sb: SeekBar?) = Unit

                override fun onStopTrackingTouch(sb: SeekBar?) {
                    if (!Settings.System.canWrite(context)) {
                        openWriteSettingsPermission()
                    }
                }
            })
        }
        brightnessSeekBar = seekBar

        brightnessBox.addView(brightLabel)
        brightnessBox.addView(verticalSpacer(4f))
        brightnessBox.addView(seekBar)
        root.addView(brightnessBox)

        return root
    }

    private fun buildMetricCard(
        label: String,
        initialValue: String,
        valueColor: Int,
    ): Pair<LinearLayout, TextView> {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dpToPx(10f)
            setPadding(pad, pad, pad, pad)
            background = roundedChipDrawable(COLOR_CARD_BG, COLOR_BORDER, 14f)
        }
        val labelTv = TextView(context).apply {
            text = label
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val valueTv = TextView(context).apply {
            text = initialValue
            setTextColor(valueColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        }
        card.addView(labelTv)
        card.addView(verticalSpacer(4f))
        card.addView(valueTv)
        return card to valueTv
    }

    private fun handleDndToggle() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            SystemSettingsNavigator.openDndAccessSettings(context)
            Toast.makeText(
                context,
                "Grant Do Not Disturb access to toggle DND from HUD",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        val currentlyOn = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        val nextEnable = !currentlyOn
        try {
            nm.setInterruptionFilter(
                if (nextEnable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            refreshDndButtonUi()
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to change DND mode", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshDndButtonUi() {
        val btn = dndToggleButton ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val hasAccess = nm?.isNotificationPolicyAccessGranted == true
        val isOn = hasAccess && nm?.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        if (isOn) {
            btn.text = "DND Mode: ON"
            btn.setTextColor(COLOR_AMBER)
            btn.background = roundedChipDrawable(Color.parseColor("#2E220D"), COLOR_AMBER, 12f)
        } else {
            btn.text = if (hasAccess) "DND Mode: OFF" else "DND Mode (Grant Access)"
            btn.setTextColor(COLOR_TEXT_PRIMARY)
            btn.background = roundedChipDrawable(COLOR_CARD_BG, COLOR_BORDER, 12f)
        }
    }

    private fun trimBackgroundRam() {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        val beforeInfo = ActivityManager.MemoryInfo()
        try {
            am.getMemoryInfo(beforeInfo)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to read memory info right now", Toast.LENGTH_SHORT).show()
            return
        }

        var permissionRestricted = false
        try {
            val running = am.runningAppProcesses.orEmpty()
            for (proc in running) {
                val isBackground = proc.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND
                if (!isBackground) continue
                for (pkg in proc.pkgList.orEmpty()) {
                    if (pkg != context.packageName && !pkg.startsWith("com.android.systemui")) {
                        try {
                            am.killBackgroundProcesses(pkg)
                        } catch (_: SecurityException) {
                            permissionRestricted = true
                        } catch (_: IllegalStateException) {
                            // Process state changed
                        } catch (_: Exception) {
                            // Skip protected system process
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
            permissionRestricted = true
        } catch (_: IllegalStateException) {
            // Safe fallback on restricted Android versions
        } catch (_: Exception) {
            // Safe fallback on restricted Android versions
        }

        val afterInfo = ActivityManager.MemoryInfo()
        try {
            am.getMemoryInfo(afterInfo)
        } catch (_: Exception) {
            return
        }
        val freedBytes = (afterInfo.availMem - beforeInfo.availMem).coerceAtLeast(0L)
        val availText = HardwareTelemetry.formatBytes(afterInfo.availMem)
        val msg = when {
            freedBytes > 1_048_576L ->
                "Freed ${HardwareTelemetry.formatBytes(freedBytes)} RAM • Available: $availText"
            permissionRestricted ->
                "Background RAM trim restricted by OS • Available: $availText"
            else ->
                "Available RAM: $availText (0 MB reclaimed)"
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    private fun readCurrentBrightnessPercent(): Int {
        return try {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            ((raw / 255f) * 100f).roundToInt().coerceIn(10, 100)
        } catch (_: Exception) {
            50
        }
    }

    private fun applyScreenBrightness(percent: Int) {
        if (!Settings.System.canWrite(context)) return
        try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            val value = ((percent.coerceIn(10, 100) / 100f) * 255f).roundToInt().coerceIn(25, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value,
            )
        } catch (_: Exception) {
            // Ignore write failure
        }
    }

    private fun openWriteSettingsPermission() {
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Toast.makeText(
                context,
                "Allow 'Modify system settings' to control brightness from HUD",
                Toast.LENGTH_SHORT,
            ).show()
        } catch (_: Exception) {
            // Ignore if settings unavailable
        }
    }

    private fun roundedChipDrawable(fillColor: Int, strokeColor: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(radiusDp).toFloat()
            setColor(fillColor)
            setStroke(dpToPx(1f), strokeColor)
        }

    private fun verticalSpacer(dp: Float): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(dp))
    }

    private fun getDisplayHeightPx(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                windowManager.currentWindowMetrics.bounds.height()
            } catch (_: Exception) {
                context.resources.displayMetrics.heightPixels
            }
        } else {
            context.resources.displayMetrics.heightPixels
        }
    }

    private fun dpToPx(dp: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics).roundToInt()

    companion object {
        private const val HANDLE_IDLE_ALPHA = 0.45f
        private val COLOR_PANEL_BG = Color.parseColor("#F20B0F17")
        private val COLOR_CARD_BG = Color.parseColor("#141B26")
        private val COLOR_BORDER = Color.parseColor("#1E293B")
        private val COLOR_CYAN = Color.parseColor("#00E5FF")
        private val COLOR_CYAN_BORDER = Color.parseColor("#8800E5FF")
        private val COLOR_HANDLE_CYAN = Color.parseColor("#CC00E5FF")
        private val COLOR_EMERALD = Color.parseColor("#10B981")
        private val COLOR_AMBER = Color.parseColor("#F59E0B")
        private val COLOR_RED = Color.parseColor("#EF4444")
        private val COLOR_TEXT_PRIMARY = Color.parseColor("#F1F5F9")
        private val COLOR_TEXT_SECONDARY = Color.parseColor("#94A3B8")
    }
}
