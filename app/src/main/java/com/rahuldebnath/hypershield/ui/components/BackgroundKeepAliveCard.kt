package com.rahuldebnath.hypershield.ui.components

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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

@Composable
fun BackgroundKeepAliveCard(
    isBatteryUnrestricted: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    ObsidianCard(
        modifier = modifier.testTag("background_keep_alive_card"),
        borderColor = if (isBatteryUnrestricted) HyperEmerald.copy(alpha = 0.45f) else ObsidianBorder,
        contentPadding = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Background Keep-Alive",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Prevent OS battery killers from stopping the floating FPS HUD after reboot or recents swipe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = if (isBatteryUnrestricted) "Unrestricted" else "Restricted",
                accentColor = if (isBatteryUnrestricted) HyperEmerald else HyperAmber,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { SystemSettingsNavigator.openBatteryOptimizationSettings(context) }
                    .testTag("keep_alive_unrestricted_battery_button"),
                shape = RoundedCornerShape(16.dp),
                color = if (isBatteryUnrestricted) {
                    HyperEmerald.copy(alpha = 0.16f)
                } else {
                    HyperCyan.copy(alpha = 0.16f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isBatteryUnrestricted) {
                        HyperEmerald.copy(alpha = 0.48f)
                    } else {
                        HyperCyan.copy(alpha = 0.48f)
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = "Unrestricted Battery",
                        tint = if (isBatteryUnrestricted) HyperEmerald else HyperCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Unrestricted Battery",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isBatteryUnrestricted) HyperEmerald else HyperCyan,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { SystemSettingsNavigator.openXiaomiAutostartSettings(context) }
                    .testTag("keep_alive_oem_autostart_button"),
                shape = RoundedCornerShape(16.dp),
                color = ObsidianInnerRow,
                border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "OEM Autostart Settings",
                        tint = HyperCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "OEM Autostart Settings",
                        style = MaterialTheme.typography.labelMedium,
                        color = HyperCyan,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Tip: Lock HyperShield in Recents so Deep Clean never force-stops it.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
