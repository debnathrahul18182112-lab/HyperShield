package com.rahuldebnath.hypershield.ui.screens

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rahuldebnath.hypershield.hardware.CleanableCategory
import com.rahuldebnath.hypershield.hardware.CleanableFileItem
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.StorageTelemetry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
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

private enum class CleanerFilter(val label: String) {
    ALL("All"),
    LARGE_FILES("Large Files (>20 MB)"),
    APKS("Downloaded APKs"),
}

@Composable
fun CleanerScreen(
    storage: StorageTelemetry,
    files: List<CleanableFileItem>,
    isScanning: Boolean,
    statusMessage: String?,
    onRefreshScan: () -> Unit,
    onDeleteLegacy: (List<android.net.Uri>) -> Unit,
    onModernDeleteCompleted: (Int) -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeFilter by remember { mutableStateOf(CleanerFilter.ALL) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var pendingDeleteCount by remember { mutableStateOf(0) }

    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedIds = emptySet()
            onModernDeleteCompleted(pendingDeleteCount)
        } else {
            onModernDeleteCompleted(0)
        }
    }

    val filteredFiles = remember(files, activeFilter) {
        when (activeFilter) {
            CleanerFilter.ALL -> files
            CleanerFilter.LARGE_FILES -> files.filter { it.category == CleanableCategory.LARGE_FILE }
            CleanerFilter.APKS -> files.filter { it.category == CleanableCategory.APK_PACKAGE }
        }
    }

    val selectedItems = remember(files, selectedIds) {
        files.filter { selectedIds.contains(it.id) }
    }
    val selectedTotalBytes = remember(selectedItems) {
        selectedItems.sumOf { it.sizeBytes }
    }

    val barColor = when {
        storage.usedFraction >= 0.88f -> HyperRed
        storage.usedFraction >= 0.72f -> HyperAmber
        else -> HyperCyan
    }

    if (showConfirmDialog && selectedItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = ObsidianCardElevated,
            title = {
                Text(
                    text = "Delete ${selectedItems.size} file(s)?",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = "This will permanently remove ${HardwareTelemetry.formatBytes(selectedTotalBytes)} of selected files from device storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        val uris = selectedItems.map { it.contentUri }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            try {
                                pendingDeleteCount = uris.size
                                val pi = MediaStore.createDeleteRequest(context.contentResolver, uris)
                                deleteRequestLauncher.launch(
                                    IntentSenderRequest.Builder(pi.intentSender).build()
                                )
                            } catch (_: Exception) {
                                selectedIds = emptySet()
                                onDeleteLegacy(uris)
                            }
                        } else {
                            selectedIds = emptySet()
                            onDeleteLegacy(uris)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HyperRed, contentColor = Color.White),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Internal Storage Card
        item {
            ObsidianCard(borderColor = barColor.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = "Internal Storage",
                            tint = barColor,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = "Internal Storage",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Live StatFs volume telemetry",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    StatusPill(
                        text = "${(storage.usedFraction * 100).roundToInt()}% USED",
                        accentColor = barColor,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                LinearProgressIndicator(
                    progress = { storage.usedFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = ObsidianBorder,
                    strokeCap = StrokeCap.Round,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StorageMetricColumn("Used", HardwareTelemetry.formatBytes(storage.usedBytes), barColor)
                    StorageMetricColumn("Free", HardwareTelemetry.formatBytes(storage.freeBytes), HyperEmerald)
                    StorageMetricColumn("Total", HardwareTelemetry.formatBytes(storage.totalBytes), TextPrimary)
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = { SystemSettingsNavigator.openInternalStorageSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_system_storage_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.45f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = "Open System Storage",
                        tint = HyperCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Android System Storage",
                        color = HyperCyan,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Status Feedback Banner
        if (!statusMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HyperEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = HyperEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearMessage) {
                            Text("Dismiss", color = HyperEmerald)
                        }
                    }
                }
            }
        }

        // MediaStore Scanner Header & Filter Chips
        item {
            SectionHeader(
                title = "MediaStore Scanner",
                subtitle = "Large files (>20 MB) & downloaded APK packages",
                trailing = {
                    IconButton(
                        onClick = {
                            selectedIds = emptySet()
                            onRefreshScan()
                        },
                        modifier = Modifier.testTag("refresh_cleaner_scan"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh scan",
                            tint = HyperCyan,
                        )
                    }
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CleanerFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { activeFilter = filter },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HyperCyan.copy(alpha = 0.18f),
                            selectedLabelColor = HyperCyan,
                            containerColor = ObsidianCardElevated,
                            labelColor = TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = HyperCyan.copy(alpha = 0.5f),
                        ),
                    )
                }
            }
        }

        // Multi-Select Delete Action Bar
        if (selectedItems.isNotEmpty()) {
            item {
                ObsidianCard(
                    borderColor = HyperRed.copy(alpha = 0.45f),
                    containerColor = ObsidianCardElevated,
                    contentPadding = 12.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedItems.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${HardwareTelemetry.formatBytes(selectedTotalBytes)} reclaimable",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = HyperAmber,
                            )
                        }
                        TextButton(onClick = { selectedIds = emptySet() }) {
                            Text("Clear", color = TextSecondary)
                        }
                        Button(
                            onClick = { showConfirmDialog = true },
                            modifier = Modifier.testTag("delete_selected_files_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HyperRed,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete selected",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }

        // File List or Empty / Loading State
        if (isScanning) {
            item {
                ObsidianCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = HyperCyan,
                            strokeWidth = 2.5.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Scanning MediaStore for large files & APKs...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else if (filteredFiles.isEmpty()) {
            item {
                ObsidianCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.InsertDriveFile,
                            contentDescription = "No files found",
                            tint = HyperEmerald,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "Storage Looks Clean",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "No matching files (>20 MB or .apk) were found in accessible MediaStore folders. Use System Storage above to inspect app caches.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else {
            items(filteredFiles, key = { it.id }) { item ->
                val isSelected = selectedIds.contains(item.id)
                CleanableFileRow(
                    item = item,
                    selected = isSelected,
                    onToggle = {
                        selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                    },
                )
            }
        }
    }
}

@Composable
private fun StorageMetricColumn(label: String, value: String, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = color,
        )
    }
}

@Composable
private fun CleanableFileRow(
    item: CleanableFileItem,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    val isApk = item.category == CleanableCategory.APK_PACKAGE
    val accent = if (isApk) HyperAmber else HyperCyan

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.1f) else ObsidianCardElevated,
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.55f) else ObsidianBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = accent,
                    uncheckedColor = TextSecondary,
                    checkmarkColor = Color(0xFF001F24),
                ),
            )
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isApk) Icons.Rounded.Android else Icons.AutoMirrored.Rounded.InsertDriveFile,
                    contentDescription = item.category.label,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.relativePath} • ${item.category.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = HardwareTelemetry.formatBytes(item.sizeBytes),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
        }
    }
}
