package com.rahuldebnath.hypershield.hardware

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.LruCache
import com.example.MainActivity
import com.example.R
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import org.json.JSONObject

/**
 * Manages the Live Charging Capsule ongoing notification on supported devices
 * (Android 16+ Promoted Live Updates and HyperOS 3+ native capsules).
 *
 * Completely no-ops on unsupported devices, uses crash-proof guards around every
 * OEM / notification call, and clears immediately on power disconnect.
 */
object LiveChargingCapsuleManager {

    private const val CHANNEL_ID = "hypershield_live_charging_capsule"
    private const val NOTIFICATION_ID = 2096
    private const val UPDATE_THROTTLE_MS = 3_000L
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

    val COLOR_CHARGING_GREEN: Int = Color.parseColor("#00E676")
    val COLOR_AQUA_EMERALD: Int = COLOR_CHARGING_GREEN
    val COLOR_WARM_AMBER: Int = Color.parseColor("#F59E0B")

    private val iconBitmapCache = LruCache<Int, Bitmap>(4)

    @Volatile
    private var isCapsuleActive: Boolean = false

    @Volatile
    private var lastUpdateElapsedMs: Long = 0L

    @Volatile
    private var lastPostedPercent: Int = -1

    fun resolveAccentColor(watts: Float, tempC: Float): Pair<Int, String> =
        if (tempC >= 42.0f) {
            COLOR_WARM_AMBER to "#F59E0B"
        } else {
            COLOR_CHARGING_GREEN to "#00E676"
        }

    fun onBatteryUpdate(
        context: Context,
        battery: BatteryTelemetry? = null,
        enabled: Boolean = true,
        forceUpdate: Boolean = false,
    ): Boolean = runCatching {
        val appContext = context.applicationContext ?: return@runCatching false
        if (!LiveCapsuleSupport.isSupported(appContext)) {
            return@runCatching false
        }
        if (!enabled) {
            clear(appContext)
            return@runCatching false
        }

        val liveSnapshot = readLiveChargingSnapshot(appContext, battery)
        if (!liveSnapshot.isCharging) {
            clear(appContext)
            return@runCatching false
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        val percentChanged = liveSnapshot.percent != lastPostedPercent
        if (!forceUpdate &&
            isCapsuleActive &&
            !percentChanged &&
            (nowElapsed - lastUpdateElapsedMs) < UPDATE_THROTTLE_MS
        ) {
            return@runCatching true
        }

        postOrUpdateCapsule(appContext, liveSnapshot, nowElapsed)
    }.getOrDefault(false)

    fun showPreview(
        context: Context,
        battery: BatteryTelemetry? = null,
    ): Boolean = runCatching {
        val appContext = context.applicationContext ?: return@runCatching false
        if (!LiveCapsuleSupport.isSupported(appContext)) return@runCatching false
        val liveSnapshot = readLiveChargingSnapshot(appContext, battery)
        if (!liveSnapshot.isCharging) return@runCatching false
        postOrUpdateCapsule(appContext, liveSnapshot, SystemClock.elapsedRealtime())
    }.getOrDefault(false)

    fun clear(context: Context) {
        val appContext = context.applicationContext ?: context
        if (!isCapsuleActive && lastPostedPercent == -1) {
            if (!runCatching { LiveCapsuleSupport.isSupported(appContext) }.getOrDefault(false)) return
        }
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIFICATION_ID)
        }
        isCapsuleActive = false
        lastPostedPercent = -1
        lastUpdateElapsedMs = 0L
    }

    private data class ChargingCapsuleSnapshot(
        val percent: Int,
        val isCharging: Boolean,
        val watts: Float,
        val tempC: Float,
        val pluggedSource: String,
    )

    private fun readLiveChargingSnapshot(
        context: Context,
        fallback: BatteryTelemetry?,
    ): ChargingCapsuleSnapshot {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val batteryManager = runCatching {
            context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        }.getOrNull()

        val status = intent?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN,
        ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0

        val isCharging = when (status) {
            BatteryManager.BATTERY_STATUS_DISCHARGING,
            BatteryManager.BATTERY_STATUS_NOT_CHARGING,
            -> false
            BatteryManager.BATTERY_STATUS_CHARGING,
            BatteryManager.BATTERY_STATUS_FULL,
            -> true
            else -> plugged != 0 || (fallback?.isCharging == true)
        }

        val capProp = runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: Int.MIN_VALUE
        }.getOrDefault(Int.MIN_VALUE)
        val intentLevel = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val intentScale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val intentPercent = if (intentLevel >= 0 && intentScale > 0) {
            ((intentLevel * 100f) / intentScale).roundToInt().coerceIn(0, 100)
        } else {
            fallback?.levelPercent ?: 0
        }
        val percent = if (capProp in 0..100) capProp else intentPercent

        val rawVoltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val voltageMv = when {
            rawVoltage <= 0 -> fallback?.voltageMv ?: 0
            rawVoltage in 1..20 -> rawVoltage * 1000
            rawVoltage > 100_000 -> rawVoltage / 1000
            else -> rawVoltage
        }

        val rawCurrent = runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
        }.getOrDefault(Int.MIN_VALUE)
        val currentMa = when {
            rawCurrent == Int.MIN_VALUE || rawCurrent == 0 -> abs(fallback?.currentMa ?: 0f)
            abs(rawCurrent) > 20_000 -> abs(rawCurrent / 1000f)
            else -> abs(rawCurrent.toFloat())
        }
        val computedWatts = if (voltageMv > 0 && currentMa > 0f) {
            (voltageMv * currentMa) / 1_000_000f
        } else {
            fallback?.livePowerWatts?.coerceAtLeast(0f) ?: 0f
        }

        val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = if (rawTemp > 0) rawTemp / 10f else (fallback?.temperatureC ?: 0f)

        val pluggedSource = when {
            plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> "AC Adapter"
            plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> "USB Power"
            plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> "Wireless"
            fallback != null && fallback.pluggedSource != "On Battery" -> fallback.pluggedSource
            else -> "Charging"
        }

        return ChargingCapsuleSnapshot(
            percent = percent.coerceIn(0, 100),
            isCharging = isCharging,
            watts = computedWatts.coerceAtLeast(0f),
            tempC = tempC,
            pluggedSource = pluggedSource,
        )
    }

    private fun postOrUpdateCapsule(
        context: Context,
        snapshot: ChargingCapsuleSnapshot,
        nowElapsed: Long,
    ): Boolean {
        if (!LiveCapsuleSupport.hasPostNotificationPermission(context)) {
            return false
        }

        return runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return@runCatching false

            ensureSilentChannel(context, nm)

            val wattageText = if (snapshot.watts >= 10f) {
                "${snapshot.watts.roundToInt()}W"
            } else {
                "${"%.1f".format(Locale.US, snapshot.watts)}W"
            }
            val tempText = "${"%.1f".format(Locale.US, snapshot.tempC)}°C"
            // Ultra-compact status chip text (no spaces or wide emoji) so % never truncates
            val shortChipText = "$wattageText•${snapshot.percent}%"
            val (accentColor, accentHex) = resolveAccentColor(snapshot.watts, snapshot.tempC)
            val glowingBadgeBitmap = getOrCreateGlowingBadgeBitmap(context, accentColor)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val contentPendingIntent = runCatching {
                PendingIntent.getActivity(
                    context,
                    2097,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }.getOrNull()

            val builder = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_shield)
                .setColor(accentColor)
                .setContentTitle("Live Charging • ${snapshot.percent}%")
                .setContentText("$wattageText • $tempText • ${snapshot.pluggedSource}")
                .setSubText(snapshot.pluggedSource)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setProgress(100, snapshot.percent, false)
            if (glowingBadgeBitmap != null) {
                builder.setLargeIcon(glowingBadgeBitmap)
            }
            if (contentPendingIntent != null) {
                builder.setContentIntent(contentPendingIntent)
            }

            val extras = Bundle()

            if (LiveCapsuleSupport.supportsAndroid16LiveUpdates(context)) {
                applyAndroid16LiveUpdateFields(builder, extras, shortChipText)
            }

            if (LiveCapsuleSupport.supportsMiuiFocusCapsule()) {
                applyHyperOsFocusExtras(
                    extras = extras,
                    snapshot = snapshot,
                    wattageText = wattageText,
                    tempText = tempText,
                    shortChipText = shortChipText,
                    accentHex = accentHex,
                )
            }

            if (!extras.isEmpty) {
                builder.addExtras(extras)
            }

            nm.notify(NOTIFICATION_ID, builder.build())
            isCapsuleActive = true
            lastUpdateElapsedMs = nowElapsed
            lastPostedPercent = snapshot.percent
            true
        }.getOrDefault(false)
    }

    private fun ensureSilentChannel(context: Context, nm: NotificationManager) {
        runCatching {
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.live_capsule_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.live_capsule_channel_desc)
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun applyAndroid16LiveUpdateFields(
        builder: Notification.Builder,
        extras: Bundle,
        shortCriticalText: String,
    ) {
        extras.putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
        if (Build.VERSION.SDK_INT < 36) return

        runCatching {
            val promotedMethod = Notification.Builder::class.java.getMethod(
                "setRequestPromotedOngoing",
                Boolean::class.javaPrimitiveType,
            )
            promotedMethod.invoke(builder, true)
        }

        val setStringOk = runCatching {
            val shortTextMethod = Notification.Builder::class.java.getMethod(
                "setShortCriticalText",
                String::class.java,
            )
            shortTextMethod.invoke(builder, shortCriticalText)
            true
        }.getOrDefault(false)

        if (!setStringOk) {
            runCatching {
                val charSeqMethod = Notification.Builder::class.java.getMethod(
                    "setShortCriticalText",
                    CharSequence::class.java,
                )
                charSeqMethod.invoke(builder, shortCriticalText)
            }
        }
    }

    private fun applyHyperOsFocusExtras(
        extras: Bundle,
        snapshot: ChargingCapsuleSnapshot,
        wattageText: String,
        tempText: String,
        shortChipText: String,
        accentHex: String,
    ) {
        runCatching {
            val baseInfo = JSONObject().apply {
                put("type", 2)
                put("title", "Live Charging • ${snapshot.percent}%")
                put("content", "Charging Speed: $wattageText • Temp: $tempText")
                put("subContent", snapshot.pluggedSource)
            }
            val progressInfo = JSONObject().apply {
                put("progress", snapshot.percent)
                put("colorProgress", accentHex)
                put("isCCW", false)
            }
            val hintInfo = JSONObject().apply {
                put("type", 1)
                put("title", wattageText)
                put("content", "${snapshot.percent}% • $tempText")
            }
            val paramIsland = JSONObject().apply {
                put("islandProperty", 1)
                put(
                    "bigIslandArea",
                    JSONObject().apply {
                        put(
                            "imageTextInfoLeft",
                            JSONObject().apply {
                                put("type", 1)
                                put(
                                    "textInfo",
                                    JSONObject().apply {
                                        put("title", wattageText)
                                        put("content", tempText)
                                    },
                                )
                            },
                        )
                        put(
                            "imageTextInfoRight",
                            JSONObject().apply {
                                put("type", 1)
                                put(
                                    "textInfo",
                                    JSONObject().apply {
                                        put("title", "${snapshot.percent}%")
                                        put("content", "Charging")
                                    },
                                )
                            },
                        )
                    },
                )
                put(
                    "smallIslandArea",
                    JSONObject().apply {
                        put(
                            "combinePicInfo",
                            JSONObject().apply {
                                put("picInfo", JSONObject().put("type", 1))
                                put(
                                    "progressInfo",
                                    JSONObject().apply {
                                        put("progress", snapshot.percent)
                                        put("color", accentHex)
                                    },
                                )
                            },
                        )
                    },
                )
            }

            val paramV2 = JSONObject().apply {
                put("business", "hypershield_live_charging")
                put("ticker", shortChipText)
                put("enableFloat", false)
                put("isShowNotification", true)
                put("updatable", true)
                put("baseInfo", baseInfo)
                put("progressInfo", progressInfo)
                put("hintInfo", hintInfo)
                put("param_island", paramIsland)
            }

            val focusJson = JSONObject().apply {
                put("protocol", 1)
                put("ticker", shortChipText)
                put("enableFloat", false)
                put("isShowNotification", true)
                put("updatable", true)
                put("baseInfo", baseInfo)
                put("progressInfo", progressInfo)
                put("hintInfo", hintInfo)
                put("param_v2", paramV2)
            }

            extras.putString("miui.focus.param", focusJson.toString())
            extras.putString("miui.focus.ticker", shortChipText)
            extras.putBoolean("miui.focus.enableFloat", false)
        }
    }

    private fun getOrCreateGlowingBadgeBitmap(context: Context, accentColor: Int): Bitmap? {
        return runCatching {
            synchronized(iconBitmapCache) {
                iconBitmapCache.get(accentColor)?.let { cached ->
                    if (!cached.isRecycled) return@synchronized cached
                }
                val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
                val sizePx = (96f * density / 2f).roundToInt().coerceIn(72, 144)
                val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                val cx = sizePx * 0.5f
                val cy = sizePx * 0.5f
                val radius = sizePx * 0.46f

                val r = Color.red(accentColor)
                val g = Color.green(accentColor)
                val b = Color.blue(accentColor)

                val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx,
                        cy,
                        radius,
                        intArrayOf(
                            Color.argb(185, r, g, b),
                            Color.argb(72, r, g, b),
                            Color.argb(0, r, g, b),
                        ),
                        floatArrayOf(0.25f, 0.72f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawCircle(cx, cy, radius, haloPaint)

                val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#071610")
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, cy, radius * 0.68f, discPaint)

                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.STROKE
                    strokeWidth = sizePx * 0.048f
                }
                canvas.drawCircle(cx, cy, radius * 0.68f, ringPaint)

                val boltPath = Path().apply {
                    moveTo(cx + sizePx * 0.04f, cy - sizePx * 0.21f)
                    lineTo(cx - sizePx * 0.13f, cy + sizePx * 0.02f)
                    lineTo(cx - sizePx * 0.01f, cy + sizePx * 0.02f)
                    lineTo(cx - sizePx * 0.05f, cy + sizePx * 0.21f)
                    lineTo(cx + sizePx * 0.13f, cy - sizePx * 0.02f)
                    lineTo(cx + sizePx * 0.01f, cy - sizePx * 0.02f)
                    close()
                }
                val boltGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(150, r, g, b)
                    style = Paint.Style.FILL_AND_STROKE
                    strokeWidth = sizePx * 0.04f
                }
                canvas.drawPath(boltPath, boltGlowPaint)

                val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F8FAFC")
                    style = Paint.Style.FILL
                }
                canvas.drawPath(boltPath, boltPaint)

                iconBitmapCache.put(accentColor, bitmap)
                bitmap
            }
        }.getOrNull()
    }
}
