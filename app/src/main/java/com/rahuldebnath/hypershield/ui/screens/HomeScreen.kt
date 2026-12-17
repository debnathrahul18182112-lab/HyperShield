package com.rahuldebnath.hypershield.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.FindingSeverity
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.SecurityDiagnosticReport
import com.rahuldebnath.hypershield.remote.EclipseRemoteManager
import com.rahuldebnath.hypershield.remote.RemoteBannerCard
import com.rahuldebnath.hypershield.ui.components.HyperGradientButton
import com.rahuldebnath.hypershield.ui.components.LiquidGlassCard
import com.rahuldebnath.hypershield.ui.components.ObsidianInnerSurface
import com.rahuldebnath.hypershield.ui.components.SectionHeader
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperBlue
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperIndigo
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.TextOnAccent
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import kotlin.math.roundToInt

enum class QuickToolDestination {
    CLEANER,
    BATTERY,
    PERMISSION_AUDIT,
    APP_MANAGER,
    FLOATING_FPS,
    CHECK_UPDATES,
}

private data class QuickToolTileData(
    val title: String,
    val subtitle: String,
    val subtitleColor: Color,
    val icon: ImageVector,
    val accent: Color,
    val destination: QuickToolDestination,
    val testTag: String,
)

@Composable
fun HomeScreen(
    deviceInfo: DeviceHardwareInfo,
    report: SecurityDiagnosticReport,
    isScanning: Boolean,
    scanStatusText: String,
    cleanableTotalBytes: Long = 0L,
    highRiskAppCount: Int = 0,
    installedAppCount: Int = 0,
    armedGamesCount: Int = 0,
    onOptimizeClick: () -> Unit,
    onQuickToolClick: (QuickToolDestination) -> Unit,
    onPinFpsTurboShortcut: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scoreColor = when {
        report.score >= 80 -> HyperEmerald
        report.score >= 55 -> HyperAmber
        else -> HyperRed
    }
    val scoreStatusLabel = when {
        report.score >= 80 -> "Optimal"
        report.score >= 55 -> "Attention Needed"
        else -> "Action Needed"
    }
    val animatedScore by animateFloatAsState(
        targetValue = if (isScanning) 0f else report.score.toFloat(),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "security_score_ring",
    )

    val cleanerSubtitle = if (cleanableTotalBytes > 0L) {
        "${HardwareTelemetry.formatBytes(cleanableTotalBytes)} found"
    } else {
        "${HardwareTelemetry.formatBytes(report.storage.freeBytes)} free"
    }
    val summaryLine = if (isScanning) {
        scanStatusText
    } else {
        val riskLabel = if (highRiskAppCount == 1) "1 high-risk app" else "$highRiskAppCount high-risk apps"
        "${HardwareTelemetry.formatBytes(cleanableTotalBytes)} Cleanable • $riskLabel"
    }

    val quickTools = listOf(
        QuickToolTileData(
            title = "Storage Cleaner",
            subtitle = cleanerSubtitle,
            subtitleColor = TextSecondary,
            icon = Icons.Rounded.CleaningServices,
            accent = HyperCyan,
            destination = QuickToolDestination.CLEANER,
            testTag = "quick_tool_cleaner",
        ),
        QuickToolTileData(
            title = "Battery Center",
            subtitle = "${report.battery.levelPercent}% • ${"%.1f".format(report.battery.temperatureC)}°C",
            subtitleColor = TextSecondary,
            icon = Icons.Rounded.BatteryChargingFull,
            accent = HyperEmerald,
            destination = QuickToolDestination.BATTERY,
            testTag = "quick_tool_battery",
        ),
        QuickToolTileData(
            title = "Check Updates",
            subtitle = "GitHub Releases",
            subtitleColor = HyperBlue,
            icon = Icons.Rounded.SystemUpdate,
            accent = HyperBlue,
            destination = QuickToolDestination.CHECK_UPDATES,
            testTag = "quick_tool_check_updates",
        ),
        QuickToolTileData(
            title = "Permission Audit",
            subtitle = "$highRiskAppCount high risk",
            subtitleColor = if (highRiskAppCount > 0) HyperAmber else TextSecondary,
            icon = Icons.Rounded.PrivacyTip,
            accent = HyperAmber,
            destination = QuickToolDestination.PERMISSION_AUDIT,
            testTag = "quick_tool_permission_audit",
        ),
        QuickToolTileData(
            title = "App Manager",
            subtitle = if (installedAppCount > 0) "$installedAppCount apps indexed" else "Inspect & uninstall",
            subtitleColor = TextSecondary,
            icon = Icons.Rounded.Apps,
            accent = HyperIndigo,
            destination = QuickToolDestination.APP_MANAGER,
            testTag = "quick_tool_app_manager",
        ),
        QuickToolTileData(
            title = "FPS Turbo",
            subtitle = if (armedGamesCount > 0) {
                "$armedGamesCount game${if (armedGamesCount == 1) "" else "s"} armed"
            } else {
                "${deviceInfo.refreshRateHz}Hz Game HUD"
            },
            subtitleColor = HyperCyan,
            icon = Icons.Rounded.Speed,
            accent = HyperCyan,
            destination = QuickToolDestination.FLOATING_FPS,
            testTag = "quick_tool_floating_fps",
        ),
    )

    val context = LocalContext.current
    val remoteConfig by EclipseRemoteManager.config.collectAsStateWithLifecycle()
    val dismissedBannerKey by EclipseRemoteManager.dismissedBannerKey.collectAsStateWithLifecycle()
    val activeBanner = remoteConfig.banner?.takeIf {
        it.isRenderable && (!it.dismissible || it.dismissalKey != dismissedBannerKey)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (activeBanner != null) {
            item(key = "remote_banner_${activeBanner.dismissalKey}") {
                RemoteBannerCard(
                    banner = activeBanner,
                    onDismiss = {
                        EclipseRemoteManager.dismissBanner(context, activeBanner.dismissalKey)
                    },
                )
            }
        }

        // Hero Security Score Ring Glass Card
        item {
            LiquidGlassCard(
                cornerRadius = 28.dp,
                accentGlowColor = if (isScanning) HyperCyan else scoreColor,
                contentPadding = 20.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SecurityScoreRing(
                        score = animatedScore,
                        accentColor = if (isScanning) HyperCyan else scoreColor,
                        isScanning = isScanning,
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(34.dp),
                                color = HyperCyan,
                                strokeWidth = 3.dp,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Scanning",
                                style = MaterialTheme.typography.titleMedium,
                                color = HyperCyan,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Text(
                                text = animatedScore.roundToInt().toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = TextPrimary,
                            )
                            Text(
                                text = scoreStatusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = scoreColor,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(16.dp))

                HyperGradientButton(
                    onClick = onOptimizeClick,
                    enabled = !isScanning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("optimize_now_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Optimize Now",
                        tint = TextOnAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isScanning) "Scanning Hardware..." else "Optimize Now",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextOnAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Quick Tools Header
        item {
            SectionHeader(
                title = "Quick Tools",
                subtitle = "Instant access to hardware and system controls",
            )
        }

        // 2x3 Quick Tools Liquid Glass Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                quickTools.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { tile ->
                            QuickToolCard(
                                data = tile,
                                onClick = { onQuickToolClick(tile.destination) },
                                onPinShortcut = if (tile.destination == QuickToolDestination.FLOATING_FPS) {
                                    onPinFpsTurboShortcut
                                } else {
                                    null
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Real Hardware Diagnostic Findings
        item {
            SectionHeader(
                title = "Live Diagnostic Breakdown",
                subtitle = "Real-time StatFs, BatteryManager, and ActivityManager readings",
            )
        }

        item {
            LiquidGlassCard(contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    report.findings.forEach { finding ->
                        val (icon, tint) = when (finding.severity) {
                            FindingSeverity.GOOD -> Icons.Rounded.CheckCircle to HyperEmerald
                            FindingSeverity.WARNING -> Icons.Rounded.WarningAmber to HyperAmber
                            FindingSeverity.CRITICAL -> Icons.Rounded.ErrorOutline to HyperRed
                        }
                        ObsidianInnerSurface(
                            contentPaddingHorizontal = 12.dp,
                            contentPaddingVertical = 10.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = finding.title,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = finding.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = finding.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityScoreRing(
    score: Float,
    accentColor: Color,
    isScanning: Boolean,
) {
    Canvas(modifier = Modifier.size(188.dp)) {
        val strokeWidth = 13.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    HyperCyan.copy(alpha = 0.18f),
                    accentColor.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = center,
                radius = size.minDimension * 0.58f,
            ),
            radius = size.minDimension * 0.58f,
            center = center,
        )

        drawArc(
            color = ObsidianBorder,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        val sweep = if (isScanning) 220f else (score.coerceIn(0f, 100f) / 100f) * 360f
        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(HyperCyan, accentColor, HyperBlue, HyperCyan),
                center = center,
            ),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun QuickToolCard(
    data: QuickToolTileData,
    onClick: () -> Unit,
    onPinShortcut: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    LiquidGlassCard(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(data.testTag),
        cornerRadius = 24.dp,
        contentPadding = 16.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    data.accent.copy(alpha = 0.24f),
                                    data.accent.copy(alpha = 0.08f),
                                ),
                            ),
                        )
                        .border(1.dp, data.accent.copy(alpha = 0.42f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = data.icon,
                        contentDescription = data.title,
                        tint = data.accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                if (onPinShortcut != null) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onPinShortcut)
                            .testTag("home_pin_fps_turbo_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = HyperCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.48f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddToHomeScreen,
                                    contentDescription = "Add FPS Turbo to Home Screen",
                                    tint = HyperCyan,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Pin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HyperCyan,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = data.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = data.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = data.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
