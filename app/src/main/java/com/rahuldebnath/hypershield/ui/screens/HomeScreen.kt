package com.rahuldebnath.hypershield.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.FindingSeverity
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.SecurityDiagnosticReport
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.SectionHeader
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCardElevated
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
    onOptimizeClick: () -> Unit,
    onQuickToolClick: (QuickToolDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scoreColor = when {
        report.score >= 80 -> HyperEmerald
        report.score >= 55 -> HyperAmber
        else -> HyperRed
    }
    val animatedScore by animateFloatAsState(
        targetValue = if (isScanning) 0f else report.score.toFloat(),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "security_score_ring",
    )

    val quickTools = listOf(
        QuickToolTileData(
            title = "Cleaner",
            subtitle = "${HardwareTelemetry.formatBytes(report.storage.freeBytes)} free",
            icon = Icons.Rounded.CleaningServices,
            accent = HyperCyan,
            destination = QuickToolDestination.CLEANER,
            testTag = "quick_tool_cleaner",
        ),
        QuickToolTileData(
            title = "Battery",
            subtitle = "${report.battery.levelPercent}% • ${"%.1f".format(report.battery.temperatureC)}°C",
            icon = Icons.Rounded.BatteryChargingFull,
            accent = HyperEmerald,
            destination = QuickToolDestination.BATTERY,
            testTag = "quick_tool_battery",
        ),
        QuickToolTileData(
            title = "Permission Audit",
            subtitle = "Privacy risk scan",
            icon = Icons.Rounded.PrivacyTip,
            accent = HyperRed,
            destination = QuickToolDestination.PERMISSION_AUDIT,
            testTag = "quick_tool_permission_audit",
        ),
        QuickToolTileData(
            title = "App Manager",
            subtitle = "Inspect & uninstall",
            icon = Icons.Rounded.Apps,
            accent = HyperCyan,
            destination = QuickToolDestination.APP_MANAGER,
            testTag = "quick_tool_app_manager",
        ),
        QuickToolTileData(
            title = "Floating FPS HUD",
            subtitle = "${deviceInfo.refreshRateHz}Hz real-time",
            icon = Icons.Rounded.Speed,
            accent = HyperEmerald,
            destination = QuickToolDestination.FLOATING_FPS,
            testTag = "quick_tool_floating_fps",
        ),
        QuickToolTileData(
            title = "Check Updates",
            subtitle = "GitHub release sync",
            icon = Icons.Rounded.SystemUpdate,
            accent = HyperAmber,
            destination = QuickToolDestination.CHECK_UPDATES,
            testTag = "quick_tool_check_updates",
        ),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Security Score Ring Card
        item {
            ObsidianCard(
                borderColor = scoreColor.copy(alpha = 0.35f),
                contentPadding = 20.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deviceInfo.deviceName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${deviceInfo.androidVersion} • ${deviceInfo.refreshRateHz}Hz",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    StatusPill(
                        text = when {
                            isScanning -> "SCANNING"
                            report.score >= 80 -> "PROTECTED"
                            report.score >= 55 -> "FAIR"
                            else -> "AT RISK"
                        },
                        accentColor = if (isScanning) HyperCyan else scoreColor,
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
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
                                text = "SECURITY SCORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                Text(
                    text = scanStatusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onOptimizeClick,
                    enabled = !isScanning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("optimize_now_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HyperCyan,
                        contentColor = Color(0xFF001F24),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = "Optimize Now",
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isScanning) "Scanning Hardware..." else "Optimize Now",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Compact Live Telemetry Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiniTelemetryBadge(
                        icon = Icons.Rounded.Storage,
                        label = "Storage",
                        value = "${(report.storage.usedFraction * 100).roundToInt()}%",
                        modifier = Modifier.weight(1f),
                    )
                    MiniTelemetryBadge(
                        icon = Icons.Rounded.Memory,
                        label = "RAM Used",
                        value = "${(report.ram.usedFraction * 100).roundToInt()}%",
                        modifier = Modifier.weight(1f),
                    )
                    MiniTelemetryBadge(
                        icon = Icons.Rounded.BatteryChargingFull,
                        label = "Battery",
                        value = "${"%.1f".format(report.battery.temperatureC)}°C",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2x3 Quick Tools Grid
        item {
            SectionHeader(
                title = "Quick Tools",
                subtitle = "Direct access to HyperShield security & performance modules",
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quickTools.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { tile ->
                            QuickToolCard(
                                data = tile,
                                onClick = { onQuickToolClick(tile.destination) },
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
            ObsidianCard(contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    report.findings.forEach { finding ->
                        val (icon, tint) = when (finding.severity) {
                            FindingSeverity.GOOD -> Icons.Rounded.CheckCircle to HyperEmerald
                            FindingSeverity.WARNING -> Icons.Rounded.WarningAmber to HyperAmber
                            FindingSeverity.CRITICAL -> Icons.Rounded.ErrorOutline to HyperRed
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = finding.title,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = finding.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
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

@Composable
private fun SecurityScoreRing(
    score: Float,
    accentColor: Color,
    isScanning: Boolean,
) {
    Canvas(modifier = Modifier.size(194.dp)) {
        val strokeWidth = 14.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        // Subtle ambient glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                center = center,
                radius = size.minDimension * 0.56f,
            ),
            radius = size.minDimension * 0.56f,
            center = center,
        )

        // Background track
        drawArc(
            color = ObsidianBorder,
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Progress arc
        val sweep = if (isScanning) 180f else (score.coerceIn(0f, 100f) / 100f) * 270f
        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(accentColor.copy(alpha = 0.7f), accentColor, HyperCyan),
                center = center,
            ),
            startAngle = 135f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun MiniTelemetryBadge(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianCardElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = HyperCyan,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickToolCard(
    data: QuickToolTileData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(data.testTag),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCardElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(data.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = data.title,
                    tint = data.accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = data.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = data.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
