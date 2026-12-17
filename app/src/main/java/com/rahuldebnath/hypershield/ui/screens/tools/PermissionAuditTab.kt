package com.rahuldebnath.hypershield.ui.screens.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rahuldebnath.hypershield.hardware.AuditedAppEntry
import com.rahuldebnath.hypershield.hardware.RiskLevel
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.components.AppIconThumbnail
import com.rahuldebnath.hypershield.ui.components.GlassCircleIconButton
import com.rahuldebnath.hypershield.ui.components.HyperFilterPill
import com.rahuldebnath.hypershield.ui.components.LiquidGlassCard
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCard as ObsidianCardColor
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

private enum class RiskFilter(val label: String) {
    ALL("All"),
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PermissionAuditTab(
    auditedApps: List<AuditedAppEntry>,
    isAuditing: Boolean,
    onRefreshAudit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeFilter by remember { mutableStateOf(RiskFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(auditedApps, activeFilter, searchQuery) {
        auditedApps.filter { app ->
            val matchesRisk = when (activeFilter) {
                RiskFilter.ALL -> true
                RiskFilter.HIGH -> app.riskLevel == RiskLevel.HIGH
                RiskFilter.MEDIUM -> app.riskLevel == RiskLevel.MEDIUM
                RiskFilter.LOW -> app.riskLevel == RiskLevel.LOW
            }
            val matchesSearch = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesRisk && matchesSearch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RiskFilter.entries.forEach { filter ->
                            HyperFilterPill(
                                label = filter.label,
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                modifier = Modifier.testTag("perm_filter_${filter.name.lowercase()}"),
                            )
                        }
                    }
                    GlassCircleIconButton(
                        onClick = onRefreshAudit,
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Rescan permissions",
                        iconTint = HyperCyan,
                        modifier = Modifier.testTag("refresh_perm_audit_button"),
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search audited apps...", color = TextSecondary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = TextSecondary,
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HyperCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = ObsidianCardColor,
                        unfocusedContainerColor = ObsidianCardColor,
                    ),
                )
            }
        }

        if (isAuditing) {
            item {
                LiquidGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = HyperCyan,
                            strokeWidth = 2.5.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Auditing granted app permissions...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                LiquidGlassCard {
                    Text(
                        text = "No user apps match this permission filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { app ->
                val (riskLabel, riskAccent) = when (app.riskLevel) {
                    RiskLevel.HIGH -> "HIGH RISK" to HyperRed
                    RiskLevel.MEDIUM -> "MEDIUM RISK" to HyperAmber
                    RiskLevel.LOW -> "LOW RISK" to HyperEmerald
                }
                LiquidGlassCard(
                    accentGlowColor = if (app.riskLevel == RiskLevel.HIGH) HyperRed else null,
                    contentPadding = 16.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppIconThumbnail(
                            drawable = app.icon,
                            contentDescription = app.appName,
                            size = 38.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        StatusPill(text = riskLabel, accentColor = riskAccent)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (app.sensitivePermissions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            app.sensitivePermissions.forEach { perm ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ObsidianInnerRow,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                ) {
                                    Text(
                                        text = perm.uppercase().replace(' ', '_'),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                        ),
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No sensitive permissions granted",
                            style = MaterialTheme.typography.bodySmall,
                            color = HyperEmerald,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { SystemSettingsNavigator.openAppInfo(context, app.packageName) },
                        shape = RoundedCornerShape(14.dp),
                        color = HyperCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.36f)),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Open App Info & Revoke",
                                style = MaterialTheme.typography.labelLarge,
                                color = HyperCyan,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
