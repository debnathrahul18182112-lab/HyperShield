package com.rahuldebnath.hypershield.gameturbo

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Choreographer
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.rahuldebnath.hypershield.data.FpsOverlayPreset
import com.rahuldebnath.hypershield.data.HyperShieldPreferences
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class FloatingFpsService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var preferences: HyperShieldPreferences
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var reloadJob: Job? = null

    private var overlayRoot: LinearLayout? = null
    private var overlayBackground: GradientDrawable? = null
    private var primaryTextView: TextView? = null
    private var secondaryTextView: TextView? = null
    private var tertiaryTextView: TextView? = null
    private var sparklineView: FpsSparklineView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var hudSidebarController: HudSidebarController? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val choreographer: Choreographer by lazy { Choreographer.getInstance() }

    private var alwaysShowNormalUse: Boolean = false
    private var autoSelectedGamesOnly: Boolean = false
    private var showEdgeSidebarHandle: Boolean = true
    private var activePreset: FpsOverlayPreset = FpsOverlayPreset.MINI
    private var activeWidthDp: Int = HyperShieldSettingsState.DEFAULT_OVERLAY_WIDTH_DP
    private var activeHeightDp: Int = HyperShieldSettingsState.DEFAULT_OVERLAY_HEIGHT_DP
    private var activeScale: Float = 1.0f
    private var activeOpacity: Float = 0.88f
    private var edgeHandleWidthDp: Int = HyperShieldSettingsState.DEFAULT_EDGE_HANDLE_WIDTH_DP
    private var edgeHandleHeightDp: Int = HyperShieldSettingsState.DEFAULT_EDGE_HANDLE_HEIGHT_DP
    private var edgeHandleOpacity: Float = HyperShieldSettingsState.DEFAULT_EDGE_HANDLE_OPACITY
    private var autoGamePackages: Set<String> = emptySet()

    private var hasLoadedInitialState: Boolean = false
    private var activeSelectedGamePkg: String? = null
    private var lastProcessedUsageEventTs: Long = 0L
    private var isChoreographerActive = false
    private var isOverlayAdded = false

    private val applyStylingRunnable = Runnable {
        hudSidebarController?.updateHandleAppearance(
            edgeHandleWidthDp,
            edgeHandleHeightDp,
            edgeHandleOpacity,
        )
        if (isOverlayAdded) {
            applyOverlayStyling()
            updateOverlayMetrics()
        }
        evaluateOverlayVisibility()
    }

    // Real 1-second sliding-window Choreographer frame timing (zero fake/random numbers)
    private val frameTimestamps = ArrayDeque<Long>()
    private var lastUiUpdateNs: Long = 0L
    private var latestFps: Int = 0
    private var latestFrameMs: Float = 0f

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isChoreographerActive) return

            frameTimestamps.addLast(frameTimeNanos)
            val cutoffNs = frameTimeNanos - FPS_WINDOW_NS
            while (frameTimestamps.isNotEmpty() && frameTimestamps.first() < cutoffNs) {
                frameTimestamps.removeFirst()
            }

            if (lastUiUpdateNs == 0L || (frameTimeNanos - lastUiUpdateNs) >= UI_UPDATE_INTERVAL_NS) {
                val refreshHz = getRealRefreshRateHz()
                latestFps = frameTimestamps.size.coerceIn(0, refreshHz)
                latestFrameMs = if (frameTimestamps.size >= 2) {
                    val spanNs = (frameTimestamps.last() - frameTimestamps.first()).coerceAtLeast(1L)
                    (spanNs.toDouble() / (frameTimestamps.size - 1) / 1_000_000.0).toFloat()
                } else {
                    0f
                }
                lastUiUpdateNs = frameTimeNanos
                updateOverlayMetrics(refreshHz)
            }

            choreographer.postFrameCallback(this)
        }
    }

    private val usagePollRunnable = object : Runnable {
        override fun run() {
            evaluateOverlayVisibility()
            if (autoSelectedGamesOnly) {
                mainHandler.postDelayed(this, USAGE_POLL_INTERVAL_MS)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        preferences = HyperShieldPreferences(applicationContext)
        hudSidebarController = HudSidebarController(
            context = this,
            windowManager = windowManager,
            activeGamePackageProvider = { activeSelectedGamePkg },
            onPanelOpenChanged = {
                evaluateOverlayVisibility()
                if (hudSidebarController?.isPanelOpen == true) {
                    updateOverlayMetrics()
                }
            },
        )
        ensureNotificationChannel()
        startForegroundNotif()
        _isServiceRunning.value = true

        // Preload persisted settings immediately from DataStore so OS restarts never lose state
        reloadJob = serviceScope.launch {
            val stored = readPersistedSettings() ?: return@launch
            applySettingsState(stored)
            hasLoadedInitialState = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        // Fast path for live UI slider / toggle updates once initial DataStore state is already loaded
        if (intent != null && intent.action == ACTION_UPDATE && hasLoadedInitialState) {
            applyIntentExtras(intent)
            if (!alwaysShowNormalUse && !autoSelectedGamesOnly && !showEdgeSidebarHandle) {
                stopSelf()
                return START_NOT_STICKY
            }
            if (!isOverlayAdded || overlayRoot == null) {
                activateOrStopOverlay()
            } else {
                mainHandler.removeCallbacks(applyStylingRunnable)
                mainHandler.post(applyStylingRunnable)
                mainHandler.removeCallbacks(usagePollRunnable)
                if (autoSelectedGamesOnly) {
                    mainHandler.post(usagePollRunnable)
                }
            }
            return START_STICKY
        }

        reloadJob?.cancel()
        reloadJob = serviceScope.launch {
            // Always load persisted DataStore state first (handles intent == null START_STICKY restarts)
            readPersistedSettings()?.let { stored ->
                applySettingsState(stored)
                hasLoadedInitialState = true
            }

            if (intent != null) {
                applyIntentExtras(intent)
            }

            activateOrStopOverlay()
        }

        return START_STICKY
    }

    private fun applyIntentExtras(intent: Intent) {
        if (intent.hasExtra(EXTRA_ALWAYS_SHOW)) {
            alwaysShowNormalUse = intent.getBooleanExtra(EXTRA_ALWAYS_SHOW, alwaysShowNormalUse)
        }
        if (intent.hasExtra(EXTRA_AUTO_GAMES_ONLY)) {
            autoSelectedGamesOnly = intent.getBooleanExtra(EXTRA_AUTO_GAMES_ONLY, autoSelectedGamesOnly)
        }
        if (intent.hasExtra(EXTRA_SHOW_EDGE_SIDEBAR)) {
            showEdgeSidebarHandle = intent.getBooleanExtra(EXTRA_SHOW_EDGE_SIDEBAR, showEdgeSidebarHandle)
        }
        intent.getStringExtra(EXTRA_PRESET)?.let {
            activePreset = FpsOverlayPreset.fromId(it)
        }
        if (intent.hasExtra(EXTRA_WIDTH_DP)) {
            activeWidthDp = intent.getIntExtra(EXTRA_WIDTH_DP, activeWidthDp).coerceIn(
                HyperShieldSettingsState.MIN_OVERLAY_WIDTH_DP,
                HyperShieldSettingsState.MAX_OVERLAY_WIDTH_DP,
            )
        }
        if (intent.hasExtra(EXTRA_HEIGHT_DP)) {
            activeHeightDp = intent.getIntExtra(EXTRA_HEIGHT_DP, activeHeightDp).coerceIn(
                HyperShieldSettingsState.MIN_OVERLAY_HEIGHT_DP,
                HyperShieldSettingsState.MAX_OVERLAY_HEIGHT_DP,
            )
        }
        if (intent.hasExtra(EXTRA_SCALE)) {
            activeScale = intent.getFloatExtra(EXTRA_SCALE, activeScale).coerceIn(
                HyperShieldSettingsState.MIN_OVERLAY_SCALE,
                HyperShieldSettingsState.MAX_OVERLAY_SCALE,
            )
        }
        if (intent.hasExtra(EXTRA_OPACITY)) {
            activeOpacity = intent.getFloatExtra(EXTRA_OPACITY, activeOpacity).coerceIn(
                HyperShieldSettingsState.MIN_OVERLAY_OPACITY,
                HyperShieldSettingsState.MAX_OVERLAY_OPACITY,
            )
        }
        if (intent.hasExtra(EXTRA_EDGE_HANDLE_WIDTH_DP)) {
            edgeHandleWidthDp = intent.getIntExtra(EXTRA_EDGE_HANDLE_WIDTH_DP, edgeHandleWidthDp).coerceIn(
                HyperShieldSettingsState.MIN_EDGE_HANDLE_WIDTH_DP,
                HyperShieldSettingsState.MAX_EDGE_HANDLE_WIDTH_DP,
            )
        }
        if (intent.hasExtra(EXTRA_EDGE_HANDLE_HEIGHT_DP)) {
            edgeHandleHeightDp = intent.getIntExtra(EXTRA_EDGE_HANDLE_HEIGHT_DP, edgeHandleHeightDp).coerceIn(
                HyperShieldSettingsState.MIN_EDGE_HANDLE_HEIGHT_DP,
                HyperShieldSettingsState.MAX_EDGE_HANDLE_HEIGHT_DP,
            )
        }
        if (intent.hasExtra(EXTRA_EDGE_HANDLE_OPACITY)) {
            edgeHandleOpacity = intent.getFloatExtra(EXTRA_EDGE_HANDLE_OPACITY, edgeHandleOpacity).coerceIn(
                HyperShieldSettingsState.MIN_EDGE_HANDLE_OPACITY,
                HyperShieldSettingsState.MAX_EDGE_HANDLE_OPACITY,
            )
        }
        intent.getStringArrayListExtra(EXTRA_AUTO_GAME_PACKAGES)?.let { list ->
            autoGamePackages = list.toSet()
            if (activeSelectedGamePkg != null && activeSelectedGamePkg !in autoGamePackages) {
                activeSelectedGamePkg = null
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (alwaysShowNormalUse || autoSelectedGamesOnly || showEdgeSidebarHandle) {
            scheduleRestartBroadcast()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hudSidebarController?.onConfigurationChanged()
        clampFpsPillToScreenBounds()
    }

    override fun onDestroy() {
        reloadJob?.cancel()
        serviceScope.cancel()
        stopFrameTracking()
        mainHandler.removeCallbacks(applyStylingRunnable)
        mainHandler.removeCallbacks(usagePollRunnable)
        hudSidebarController?.destroy()
        hudSidebarController = null
        if (isOverlayAdded) {
            overlayRoot?.let { view ->
                try {
                    windowManager.removeView(view)
                } catch (_: Exception) {
                    // View already detached
                }
            }
            isOverlayAdded = false
        }
        overlayRoot = null
        overlayBackground = null
        sparklineView = null
        _isServiceRunning.value = false
        super.onDestroy()
    }

    private suspend fun readPersistedSettings(): HyperShieldSettingsState? {
        return try {
            withContext(Dispatchers.IO) {
                preferences.readSnapshot()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun applySettingsState(state: HyperShieldSettingsState) {
        alwaysShowNormalUse = state.fpsAlwaysShow
        autoSelectedGamesOnly = state.fpsAutoGamesOnly
        showEdgeSidebarHandle = state.fpsEdgeSidebarEnabled
        activePreset = state.fpsOverlayPreset
        activeWidthDp = state.fpsOverlayWidthDp.coerceIn(
            HyperShieldSettingsState.MIN_OVERLAY_WIDTH_DP,
            HyperShieldSettingsState.MAX_OVERLAY_WIDTH_DP,
        )
        activeHeightDp = state.fpsOverlayHeightDp.coerceIn(
            HyperShieldSettingsState.MIN_OVERLAY_HEIGHT_DP,
            HyperShieldSettingsState.MAX_OVERLAY_HEIGHT_DP,
        )
        activeScale = state.fpsOverlayScale.coerceIn(
            HyperShieldSettingsState.MIN_OVERLAY_SCALE,
            HyperShieldSettingsState.MAX_OVERLAY_SCALE,
        )
        activeOpacity = state.fpsOverlayOpacity.coerceIn(
            HyperShieldSettingsState.MIN_OVERLAY_OPACITY,
            HyperShieldSettingsState.MAX_OVERLAY_OPACITY,
        )
        edgeHandleWidthDp = state.edgeHandleWidthDp.coerceIn(
            HyperShieldSettingsState.MIN_EDGE_HANDLE_WIDTH_DP,
            HyperShieldSettingsState.MAX_EDGE_HANDLE_WIDTH_DP,
        )
        edgeHandleHeightDp = state.edgeHandleHeightDp.coerceIn(
            HyperShieldSettingsState.MIN_EDGE_HANDLE_HEIGHT_DP,
            HyperShieldSettingsState.MAX_EDGE_HANDLE_HEIGHT_DP,
        )
        edgeHandleOpacity = state.edgeHandleOpacity.coerceIn(
            HyperShieldSettingsState.MIN_EDGE_HANDLE_OPACITY,
            HyperShieldSettingsState.MAX_EDGE_HANDLE_OPACITY,
        )
        autoGamePackages = state.autoFpsGamePackages
        if (activeSelectedGamePkg != null && activeSelectedGamePkg !in autoGamePackages) {
            activeSelectedGamePkg = null
        }
    }

    private fun activateOrStopOverlay() {
        if (!alwaysShowNormalUse && !autoSelectedGamesOnly && !showEdgeSidebarHandle) {
            stopSelf()
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        if (!isOverlayAdded || overlayRoot == null) {
            createOverlayView()
        }

        hudSidebarController?.updateHandleAppearance(
            edgeHandleWidthDp,
            edgeHandleHeightDp,
            edgeHandleOpacity,
        )

        if (isOverlayAdded) {
            applyOverlayStyling()
            updateOverlayMetrics()
        }
        evaluateOverlayVisibility()

        mainHandler.removeCallbacks(usagePollRunnable)
        if (autoSelectedGamesOnly) {
            mainHandler.post(usagePollRunnable)
        }
    }

    private fun scheduleRestartBroadcast() {
        val restartIntent = Intent(applicationContext, FpsServiceRestartReceiver::class.java)
        try {
            val pendingIntent = PendingIntent.getBroadcast(
                applicationContext,
                105,
                restartIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            if (alarmManager != null) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 1_200L,
                    pendingIntent,
                )
                return
            }
        } catch (_: Exception) {
            // Fall back to direct broadcast below
        }
        try {
            sendBroadcast(restartIntent)
        } catch (_: Exception) {
            // Ignore if broadcast cannot be sent
        }
    }

    private fun getScreenBounds(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val bounds = windowManager.currentWindowMetrics.bounds
                bounds.width() to bounds.height()
            } catch (_: Exception) {
                resources.displayMetrics.widthPixels to resources.displayMetrics.heightPixels
            }
        } else {
            resources.displayMetrics.widthPixels to resources.displayMetrics.heightPixels
        }
    }

    private fun clampFpsPillToScreenBounds() {
        val root = overlayRoot ?: return
        val lp = layoutParams ?: return
        if (!isOverlayAdded) return

        val (screenW, screenH) = getScreenBounds()
        val pillW = lp.width.takeIf { it > 0 } ?: root.width.takeIf { it > 0 } ?: dpToPx(activeWidthDp.toFloat())
        val pillH = lp.height.takeIf { it > 0 } ?: root.height.takeIf { it > 0 } ?: dpToPx(activeHeightDp.toFloat())
        val maxX = (screenW - pillW).coerceAtLeast(0)
        val maxY = (screenH - pillH).coerceAtLeast(0)

        lp.x = lp.x.coerceIn(0, maxX)
        lp.y = lp.y.coerceIn(0, maxY)
        try {
            windowManager.updateViewLayout(root, lp)
        } catch (_: Exception) {
            // Ignore if detached during rotation
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundNotif() {
        try {
            val notif = buildNotification()
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notif, serviceType)
            _lastOverlayError.value = null
        } catch (_: SecurityException) {
            _lastOverlayError.value = "Notification or foreground permission missing — enable notifications for HyperShield."
            stopSelf()
        } catch (_: IllegalStateException) {
            _lastOverlayError.value = "Android blocked starting the floating HUD in the background. Open HyperShield to start it."
            stopSelf()
        } catch (_: Exception) {
            _lastOverlayError.value = "Unable to start Floating FPS HUD service right now."
            stopSelf()
        }
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.fps_service_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.fps_service_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, FloatingFpsService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(getString(R.string.fps_notification_title))
            .setContentText(getString(R.string.fps_notification_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "Stop HUD", stopPending)
            .build()
    }

    private fun createOverlayView() {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(18f).toFloat()
            setColor(Color.parseColor("#E60B0F17"))
            setStroke(dpToPx(1.5f), Color.parseColor("#8000E5FF"))
        }
        overlayBackground = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            clipChildren = true
            clipToPadding = true
            isClickable = true
            background = bg
            alpha = activeOpacity
        }

        val primary = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            setTextColor(COLOR_EMERALD)
            includeFontPadding = false
            maxLines = 1
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }

        val secondary = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#CBD5E1"))
            includeFontPadding = false
            maxLines = 1
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dpToPx(2.5f)
            }
        }

        val tertiary = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#94A3B8"))
            includeFontPadding = false
            maxLines = 1
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dpToPx(2.5f)
            }
        }

        val sparkline = FpsSparklineView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f,
            ).apply {
                topMargin = dpToPx(5f)
            }
        }

        root.addView(primary)
        root.addView(secondary)
        root.addView(tertiary)
        root.addView(sparkline)

        val initialWidthPx = dpToPx(activeWidthDp.toFloat())
        val initialHeightPx = dpToPx(activeHeightDp.toFloat())
        val (screenW, _) = getScreenBounds()
        val topRightX = (screenW - initialWidthPx - dpToPx(16f)).coerceAtLeast(dpToPx(16f))

        val params = WindowManager.LayoutParams(
            initialWidthPx,
            initialHeightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = topRightX
            y = dpToPx(88f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        root.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                val lp = layoutParams ?: return false
                return when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = lp.x
                        initialY = lp.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val (curScreenW, curScreenH) = getScreenBounds()
                        val boxW = lp.width.takeIf { it > 0 } ?: root.width
                        val boxH = lp.height.takeIf { it > 0 } ?: root.height
                        val maxX = (curScreenW - boxW).coerceAtLeast(0)
                        val maxY = (curScreenH - boxH).coerceAtLeast(0)
                        lp.x = (initialX + (event.rawX - initialTouchX).roundToInt()).coerceIn(0, maxX)
                        lp.y = (initialY + (event.rawY - initialTouchY).roundToInt()).coerceIn(0, maxY)
                        if (isOverlayAdded) {
                            try {
                                windowManager.updateViewLayout(root, lp)
                            } catch (_: Exception) {
                                // Ignore if detached during drag
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.performClick()
                        true
                    }
                    else -> false
                }
            }
        })

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        overlayRoot = root
        primaryTextView = primary
        secondaryTextView = secondary
        tertiaryTextView = tertiary
        sparklineView = sparkline
        layoutParams = params

        try {
            windowManager.addView(root, params)
            isOverlayAdded = true
            _lastOverlayError.value = null
        } catch (_: SecurityException) {
            isOverlayAdded = false
            overlayRoot = null
            overlayBackground = null
            sparklineView = null
            _lastOverlayError.value = "Display over other apps permission is required to show the Floating FPS HUD."
            stopSelf()
        } catch (_: IllegalStateException) {
            isOverlayAdded = false
            overlayRoot = null
            overlayBackground = null
            sparklineView = null
            _lastOverlayError.value = "Overlay window could not be attached right now. Please try toggling again."
            stopSelf()
        } catch (_: Exception) {
            isOverlayAdded = false
            overlayRoot = null
            overlayBackground = null
            sparklineView = null
            _lastOverlayError.value = "Unable to display the Floating FPS overlay on this screen."
            stopSelf()
        }
    }

    private fun applyOverlayStyling() {
        val root = overlayRoot ?: return
        val primary = primaryTextView ?: return
        val secondary = secondaryTextView ?: return
        val tertiary = tertiaryTextView ?: return

        // Reuse the persistent rounded GradientDrawable so background never disappears or flashes
        val bg = overlayBackground ?: GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(18f).toFloat()
            setColor(Color.parseColor("#E60B0F17"))
            setStroke(dpToPx(1.5f), Color.parseColor("#8000E5FF"))
        }.also { overlayBackground = it }

        if (root.background !== bg) {
            root.background = bg
        }
        root.alpha = activeOpacity

        val padH = dpToPx(12f)
        val padV = dpToPx(if (activeHeightDp <= 68) 6f else 8f)
        root.setPadding(padH, padV, padH, padV)

        val targetWidthPx = dpToPx(activeWidthDp.toFloat())
        val requestedHeightPx = dpToPx(activeHeightDp.toFloat())

        val primarySp: Float
        val secondarySp: Float
        val tertiarySp: Float
        when (activePreset) {
            FpsOverlayPreset.MINI -> {
                primarySp = 13f * activeScale
                secondarySp = 0f
                tertiarySp = 0f
                primary.setTextSize(TypedValue.COMPLEX_UNIT_SP, primarySp)
                secondary.visibility = View.GONE
                tertiary.visibility = View.GONE
            }
            FpsOverlayPreset.MEDIUM -> {
                primarySp = 14f * activeScale
                secondarySp = 11f * activeScale
                tertiarySp = 0f
                primary.setTextSize(TypedValue.COMPLEX_UNIT_SP, primarySp)
                secondary.setTextSize(TypedValue.COMPLEX_UNIT_SP, secondarySp)
                secondary.visibility = View.VISIBLE
                tertiary.visibility = View.GONE
            }
            FpsOverlayPreset.LARGE -> {
                primarySp = 14.5f * activeScale
                secondarySp = 11f * activeScale
                tertiarySp = 10.5f * activeScale
                primary.setTextSize(TypedValue.COMPLEX_UNIT_SP, primarySp)
                secondary.setTextSize(TypedValue.COMPLEX_UNIT_SP, secondarySp)
                tertiary.setTextSize(TypedValue.COMPLEX_UNIT_SP, tertiarySp)
                secondary.visibility = View.VISIBLE
                tertiary.visibility = View.VISIBLE
            }
        }

        // Calculate exact minimum height needed for visible single-line text so lines never clip or overlap
        val lineSpacingPx = dpToPx(3f)
        val estimatedTextHeightPx = when (activePreset) {
            FpsOverlayPreset.MINI -> spToPx(primarySp * 1.25f)
            FpsOverlayPreset.MEDIUM -> spToPx(primarySp * 1.25f) + spToPx(secondarySp * 1.25f) + lineSpacingPx
            FpsOverlayPreset.LARGE -> spToPx(primarySp * 1.25f) +
                spToPx(secondarySp * 1.25f) +
                spToPx(tertiarySp * 1.25f) +
                lineSpacingPx * 2
        }
        val minTextContainerHeightPx = estimatedTextHeightPx + (padV * 2)
        val finalHeightPx = maxOf(requestedHeightPx, minTextContainerHeightPx)

        // Expand/shrink sparkline dynamically to fill all remaining height in Medium & Large modes
        val remainingForSparklinePx = finalHeightPx - minTextContainerHeightPx - dpToPx(5f)
        sparklineView?.let { graph ->
            val showSparkline = activePreset != FpsOverlayPreset.MINI && remainingForSparklinePx >= dpToPx(18f)
            graph.visibility = if (showSparkline) View.VISIBLE else View.GONE
        }

        root.gravity = if (sparklineView?.visibility == View.VISIBLE) {
            Gravity.TOP or Gravity.START
        } else {
            Gravity.CENTER_VERTICAL or Gravity.START
        }

        if (isOverlayAdded) {
            layoutParams?.let { lp ->
                val (screenW, screenH) = getScreenBounds()
                lp.width = targetWidthPx
                lp.height = finalHeightPx
                val maxX = (screenW - lp.width).coerceAtLeast(0)
                val maxY = (screenH - lp.height).coerceAtLeast(0)
                lp.x = lp.x.coerceIn(0, maxX)
                lp.y = lp.y.coerceIn(0, maxY)
                try {
                    windowManager.updateViewLayout(root, lp)
                } catch (_: Exception) {
                    // View not attached yet
                }
            }
        }
    }

    private fun evaluateOverlayVisibility() {
        if (autoSelectedGamesOnly) {
            pollSelectedGameLifecycle()
        }

        // All 3 toggles work independently:
        // 1) FPS Pill shows whenever Always Show is ON, or Auto Games is ON and a selected game is active.
        val showFpsPill = alwaysShowNormalUse || (autoSelectedGamesOnly && activeSelectedGamePkg != null)

        // 2) Edge Handle shows whenever its toggle is ON:
        //    - follows Selected Games mode when Always Show is OFF and Auto Games is ON
        //    - otherwise always visible (when Always Show is ON, or when both FPS toggles are OFF)
        val showEdgeHandle = showEdgeSidebarHandle && when {
            alwaysShowNormalUse -> true
            autoSelectedGamesOnly -> activeSelectedGamePkg != null
            else -> true
        }

        overlayRoot?.let { root ->
            val targetVisibility = if (showFpsPill) View.VISIBLE else View.GONE
            if (root.visibility != targetVisibility) {
                root.visibility = targetVisibility
            }
        }
        if (!showFpsPill) {
            sparklineView?.clearSamples()
        }

        hudSidebarController?.setVisible(showEdgeHandle)

        val needsLiveMetrics = showFpsPill || (showEdgeHandle && hudSidebarController?.isPanelOpen == true)
        if (needsLiveMetrics) {
            startFrameTracking()
        } else {
            stopFrameTracking()
        }
    }

    private fun pollSelectedGameLifecycle() {
        if (!HardwareTelemetry.hasUsageStatsPermission(this)) {
            activeSelectedGamePkg = null
            return
        }
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return
        val now = System.currentTimeMillis()
        val queryStart = if (lastProcessedUsageEventTs > 0L) {
            (lastProcessedUsageEventTs - 500L).coerceAtLeast(now - 10_000L)
        } else {
            now - 6_000L
        }
        val events = try {
            usm.queryEvents(queryStart, now)
        } catch (_: Exception) {
            return
        }

        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.timeStamp <= lastProcessedUsageEventTs) continue
            lastProcessedUsageEventTs = event.timeStamp

            val pkg = event.packageName ?: continue
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            val isStopped = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_STOPPED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            }

            if (isResumed && pkg in autoGamePackages) {
                activeSelectedGamePkg = pkg
            } else if (isStopped && pkg == activeSelectedGamePkg) {
                activeSelectedGamePkg = null
            }
        }
    }

    private fun startFrameTracking() {
        if (isChoreographerActive) return
        isChoreographerActive = true
        frameTimestamps.clear()
        lastUiUpdateNs = 0L
        latestFps = 0
        latestFrameMs = 0f
        choreographer.postFrameCallback(frameCallback)
    }

    private fun stopFrameTracking() {
        if (!isChoreographerActive) return
        isChoreographerActive = false
        choreographer.removeFrameCallback(frameCallback)
        frameTimestamps.clear()
    }

    private fun updateOverlayMetrics(refreshHz: Int = getRealRefreshRateHz()) {
        val clampedFps = latestFps.coerceIn(0, refreshHz)
        val tempC = getRealBatteryTempC()

        val primary = primaryTextView
        val secondary = secondaryTextView
        val tertiary = tertiaryTextView
        if (primary != null && secondary != null && tertiary != null) {
            val freeRamGb = getRealFreeRamGb()
            val fpsColor = when {
                clampedFps >= 55 -> COLOR_EMERALD
                clampedFps >= 35 -> COLOR_AMBER
                else -> COLOR_RED
            }

            primary.setTextColor(fpsColor)

            when (activePreset) {
                FpsOverlayPreset.MINI -> {
                    primary.text = "%d FPS/Hz • %.1f°C".format(clampedFps, tempC)
                }
                FpsOverlayPreset.MEDIUM -> {
                    primary.text = "Display: %d FPS / %dHz".format(clampedFps, refreshHz)
                    secondary.text = "%.1f ms • %.1f°C".format(latestFrameMs, tempC)
                }
                FpsOverlayPreset.LARGE -> {
                    primary.text = "Display FPS: %d / %dHz".format(clampedFps, refreshHz)
                    secondary.text = "Frame: %.1f ms • Temp: %.1f°C".format(latestFrameMs, tempC)
                    tertiary.text = "Free RAM: %.2f GB".format(freeRamGb)
                }
            }

            if (isChoreographerActive && frameTimestamps.isNotEmpty() && overlayRoot?.visibility == View.VISIBLE) {
                sparklineView?.pushSample(clampedFps, refreshHz)
            }
        }
        hudSidebarController?.updateLiveMetrics(clampedFps, tempC)
    }

    private fun getRealRefreshRateHz(): Int {
        return try {
            (getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)
                ?.getDisplay(Display.DEFAULT_DISPLAY)
                ?.refreshRate
                ?.roundToInt()
                ?.coerceAtLeast(30) ?: 60
        } catch (_: Exception) {
            60
        }
    }

    private fun getRealBatteryTempC(): Float {
        val intent = try {
            registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }
        val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return rawTemp / 10f
    }

    private fun getRealFreeRamGb(): Float {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0f
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return (info.availMem / 1_073_741_824.0).toFloat()
    }

    private fun dpToPx(dp: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics).roundToInt()

    private fun spToPx(sp: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics).roundToInt()

    companion object {
        private const val CHANNEL_ID = "hypershield_fps_hud_channel"
        private const val NOTIFICATION_ID = 1042
        private const val USAGE_POLL_INTERVAL_MS = 1_000L
        private const val FPS_WINDOW_NS = 1_000_000_000L
        private const val UI_UPDATE_INTERVAL_NS = 300_000_000L

        const val ACTION_UPDATE = "com.rahuldebnath.hypershield.fps.ACTION_UPDATE"
        const val ACTION_STOP = "com.rahuldebnath.hypershield.fps.ACTION_STOP"

        const val EXTRA_ALWAYS_SHOW = "extra_always_show"
        const val EXTRA_AUTO_GAMES_ONLY = "extra_auto_games_only"
        const val EXTRA_SHOW_EDGE_SIDEBAR = "extra_show_edge_sidebar"
        const val EXTRA_PRESET = "extra_preset"
        const val EXTRA_WIDTH_DP = "extra_width_dp"
        const val EXTRA_HEIGHT_DP = "extra_height_dp"
        const val EXTRA_SCALE = "extra_scale"
        const val EXTRA_OPACITY = "extra_opacity"
        const val EXTRA_EDGE_HANDLE_WIDTH_DP = "extra_edge_handle_width_dp"
        const val EXTRA_EDGE_HANDLE_HEIGHT_DP = "extra_edge_handle_height_dp"
        const val EXTRA_EDGE_HANDLE_OPACITY = "extra_edge_handle_opacity"
        const val EXTRA_AUTO_GAME_PACKAGES = "extra_auto_game_packages"

        private val COLOR_EMERALD = Color.parseColor("#10B981")
        private val COLOR_AMBER = Color.parseColor("#F59E0B")
        private val COLOR_RED = Color.parseColor("#EF4444")

        private val _isServiceRunning = MutableStateFlow(false)
        val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

        private val _lastOverlayError = MutableStateFlow<String?>(null)
        val lastOverlayError: StateFlow<String?> = _lastOverlayError.asStateFlow()

        fun clearOverlayError() {
            _lastOverlayError.value = null
        }

        fun syncWithSettings(context: Context, state: HyperShieldSettingsState) {
            val wantsService = state.fpsAlwaysShow || state.fpsAutoGamesOnly || state.fpsEdgeSidebarEnabled
            if (!wantsService) {
                _lastOverlayError.value = null
                stop(context)
                return
            }

            if (!HardwareTelemetry.hasOverlayPermission(context)) {
                _lastOverlayError.value = "Grant 'Display over other apps' permission to enable the Floating HUD & Edge Sidebar."
                stop(context)
                return
            }

            val intent = Intent(context, FloatingFpsService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_ALWAYS_SHOW, state.fpsAlwaysShow)
                putExtra(EXTRA_AUTO_GAMES_ONLY, state.fpsAutoGamesOnly)
                putExtra(EXTRA_SHOW_EDGE_SIDEBAR, state.fpsEdgeSidebarEnabled)
                putExtra(EXTRA_PRESET, state.fpsOverlayPreset.id)
                putExtra(EXTRA_WIDTH_DP, state.fpsOverlayWidthDp)
                putExtra(EXTRA_HEIGHT_DP, state.fpsOverlayHeightDp)
                putExtra(EXTRA_SCALE, state.fpsOverlayScale)
                putExtra(EXTRA_OPACITY, state.fpsOverlayOpacity)
                putExtra(EXTRA_EDGE_HANDLE_WIDTH_DP, state.edgeHandleWidthDp)
                putExtra(EXTRA_EDGE_HANDLE_HEIGHT_DP, state.edgeHandleHeightDp)
                putExtra(EXTRA_EDGE_HANDLE_OPACITY, state.edgeHandleOpacity)
                putStringArrayListExtra(
                    EXTRA_AUTO_GAME_PACKAGES,
                    ArrayList(state.autoFpsGamePackages),
                )
            }
            try {
                if (_isServiceRunning.value) {
                    try {
                        context.startService(intent)
                    } catch (_: IllegalStateException) {
                        ContextCompat.startForegroundService(context, intent)
                    }
                } else {
                    ContextCompat.startForegroundService(context, intent)
                }
                _lastOverlayError.value = null
            } catch (_: SecurityException) {
                _isServiceRunning.value = false
                _lastOverlayError.value = "Permission required: allow Display over other apps and Notifications in Settings."
            } catch (_: IllegalStateException) {
                _isServiceRunning.value = false
                _lastOverlayError.value = "Android restricted starting the FPS HUD from the background. Toggle it again from inside HyperShield."
            } catch (_: Exception) {
                _isServiceRunning.value = false
                _lastOverlayError.value = "Unable to start Floating FPS HUD service."
            }
        }

        fun stop(context: Context) {
            if (!_isServiceRunning.value) return
            val intent = Intent(context, FloatingFpsService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.stopService(intent)
            } catch (_: Exception) {
                // Ignore if already stopped
            }
        }
    }
}
