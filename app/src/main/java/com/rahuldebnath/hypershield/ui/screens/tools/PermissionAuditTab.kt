package com.rahuldebnath.hypershield.ui.screens.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rahuldebnath.hypershield.hardware.AuditedAppEntry
import com.rahuldebnath.hypershield.hardware.RiskLevel
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.components.AppIconThumbnail
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.SectionHeader
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCardElevated
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

private enum class RiskFilter(val label: String) {
    ALL("All"),
    HIGH("3+ Perms"),
    MEDIUM("1–2 Perms"),
    LOW("0 Perms"),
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

    val highCount = remember(auditedApps) { auditedApps.count { it.riskLevel == RiskLevel.HIGH } }
    val mediumCount = remember(auditedApps) { auditedApps.count { it.riskLevel == RiskLevel.MEDIUM } }
    val lowCount = remember(auditedApps) { auditedApps.count { it.riskLevel == RiskLevel.LOW } }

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
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ObsidianCard {
                SectionHeader(
                    title = "Permission Exposure",
                    subtitle = "Granted Camera, Mic, Location, Contacts, Overlay & Install permissions",
                    trailing = {
                        IconButton(
                            onClick = onRefreshAudit,
                            modifier = Modifier.testTag("refresh_perm_audit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Rescan permissions",
                                tint = HyperCyan,
                            )
                        }
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RiskCounterBox("3+ PERMS", highCount, HyperAmber, Modifier.weight(1f))
                    RiskCounterBox("1–2 PERMS", mediumCount, HyperCyan, Modifier.weight(1f))
                    RiskCounterBox("0 PERMS", lowCount, HyperEmerald, Modifier.weight(1f))
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter audited apps...", color = TextSecondary) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = TextSecondary,
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HyperCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = ObsidianCardElevated,
                    unfocusedContainerColor = ObsidianCardElevated,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RiskFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    val chipColor = when (filter) {
                        RiskFilter.ALL -> HyperCyan
                        RiskFilter.HIGH -> HyperAmber
                        RiskFilter.MEDIUM -> HyperCyan
                        RiskFilter.LOW -> HyperEmerald
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { activeFilter = filter },
                        modifier = Modifier.testTag("perm_filter_${filter.name.lowercase()}"),
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipColor.copy(alpha = 0.18f),
                            selectedLabelColor = chipColor,
                            containerColor = ObsidianCardElevated,
                            labelColor = TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = chipColor.copy(alpha = 0.55f),
                        ),
                    )
                }
            }
        }

        if (isAuditing) {
            item {
                ObsidianCard {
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
                ObsidianCard {
                    Text(
                        text = "No user apps match this permission exposure filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { app ->
                val exposureAccent = when (app.riskLevel) {
                    RiskLevel.HIGH -> HyperAmber
                    RiskLevel.MEDIUM -> HyperCyan
                    RiskLevel.LOW -> HyperEmerald
                }
                val permCount = app.sensitivePermissions.size
                val exposureBadgeText = when (permCount) {
                    0 -> "0 Perms"
                    1 -> "1 Perm"
                    else -> "$permCount Perms"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, exposureAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AppIconThumbnail(
                                drawable = app.icon,
                                contentDescription = app.appName,
                                size = 40.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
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
                            StatusPill(text = exposureBadgeText, accentColor = exposureAccent)
                        }

                        if (app.sensitivePermissions.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                app.sensitivePermissions.forEach { perm ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ObsidianBg,
                                        border = BorderStroke(1.dp, ObsidianBorder),
                                    ) {
                                        Text(
                                            text = perm,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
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

                        OutlinedButton(
                            onClick = { SystemSettingsNavigator.openAppInfo(context, app.packageName) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open App Info",
                                tint = HyperCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open App Info", color = HyperCyan, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskCounterBox(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
            )
        }
    }
}
