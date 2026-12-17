package com.rahuldebnath.hypershield.ui.screens.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rahuldebnath.hypershield.gameturbo.ShizukuFpsProvider
import com.rahuldebnath.hypershield.gameturbo.ShizukuStatus
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.ObsidianInnerSurface
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCard as ObsidianCardColor
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

@Composable
fun FpsEngineModeCard(
    shizukuProMode: Boolean,
    onToggleShizukuProMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var shizukuStatus by remember { mutableStateOf(ShizukuFpsProvider.getStatus(context)) }

    DisposableEffect(context, lifecycleOwner) {
        val unregisterShizuku = ShizukuFpsProvider.registerStatusListeners {
            shizukuStatus = ShizukuFpsProvider.getStatus(context)
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                shizukuStatus = ShizukuFpsProvider.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            unregisterShizuku()
        }
    }

    val isShizukuActive = shizukuProMode && shizukuStatus == ShizukuStatus.CONNECTED
    val badgeText = when {
        isShizukuActive -> "Shizuku Pro (True GPU FPS)"
        shizukuProMode -> "Shizuku Pro (Standby)"
        else -> "Standard (Zero-Root)"
    }
    val badgeAccent = when {
        isShizukuActive -> HyperCyan
        shizukuProMode -> HyperAmber
        else -> HyperEmerald
    }

    val statusColor = when (shizukuStatus) {
        ShizukuStatus.CONNECTED -> HyperEmerald
        ShizukuStatus.PERMISSION_NEEDED -> HyperAmber
        ShizukuStatus.SERVICE_NOT_RUNNING -> HyperAmber
        ShizukuStatus.NOT_INSTALLED -> TextSecondary
    }
    val statusDetail = when (shizukuStatus) {
        ShizukuStatus.CONNECTED ->
            "Authorized — reads live SurfaceFlinger / gfxinfo GPU FPS when a selected game is open"
        ShizukuStatus.PERMISSION_NEEDED ->
            "Shizuku service is running — tap Grant Shizuku to authorize per-game GPU FPS"
        ShizukuStatus.SERVICE_NOT_RUNNING ->
            "Shizuku app found, but service is stopped — falls back smoothly to Standard Mode"
        ShizukuStatus.NOT_INSTALLED ->
            "Shizuku not installed — zero-root high-precision Display FPS & 1% Low runs automatically"
    }

    ObsidianCard(
        modifier = modifier.testTag("fps_engine_mode_card"),
        borderColor = if (isShizukuActive) HyperCyan.copy(alpha = 0.4f) else ObsidianBorder,
        contentPadding = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FPS Engine Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "High-precision nanosecond frame-time + 1% Low engine",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = badgeText,
                accentColor = badgeAccent,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main Toggle: Shizuku Pro Mode (True Game GPU FPS)
        ObsidianInnerSurface(
            borderColor = if (shizukuProMode) HyperCyan.copy(alpha = 0.35f) else ObsidianBorder,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shizuku Pro Mode (True Game GPU FPS)",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (shizukuProMode) HyperCyan else TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Optional: Reads exact per-game GPU FPS via Shizuku. Leave OFF for zero-setup Standard Mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = shizukuProMode,
                    onCheckedChange = { enabled ->
                        onToggleShizukuProMode(enabled)
                        val refreshed = ShizukuFpsProvider.getStatus(context)
                        shizukuStatus = refreshed
                        if (enabled && refreshed == ShizukuStatus.PERMISSION_NEEDED) {
                            ShizukuFpsProvider.requestPermission()
                        }
                    },
                    modifier = Modifier.testTag("fps_shizuku_pro_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = HyperCyan,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = ObsidianCardColor,
                        uncheckedBorderColor = ObsidianBorder,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Shizuku Status Row + 1-Tap Grant Button
        ObsidianInnerSurface(
            borderColor = statusColor.copy(alpha = if (shizukuStatus == ShizukuStatus.NOT_INSTALLED) 0.25f else 0.4f),
            contentPaddingHorizontal = 12.dp,
            contentPaddingVertical = 10.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (isShizukuActive) Icons.Rounded.Memory else Icons.Rounded.Terminal,
                    contentDescription = "Shizuku status",
                    tint = statusColor,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shizuku: ${shizukuStatus.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (shizukuStatus == ShizukuStatus.PERMISSION_NEEDED) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                ShizukuFpsProvider.requestPermission()
                                shizukuStatus = ShizukuFpsProvider.getStatus(context)
                            }
                            .testTag("fps_grant_shizuku_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = HyperCyan,
                        border = BorderStroke(1.dp, HyperCyan),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Grant Shizuku",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF041620),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                } else {
                    StatusPill(
                        text = when (shizukuStatus) {
                            ShizukuStatus.CONNECTED -> "READY"
                            ShizukuStatus.SERVICE_NOT_RUNNING -> "OFFLINE"
                            ShizukuStatus.NOT_INSTALLED -> "OPTIONAL"
                            ShizukuStatus.PERMISSION_NEEDED -> "GRANT"
                        },
                        accentColor = statusColor,
                    )
                }
            }
        }
    }
}
