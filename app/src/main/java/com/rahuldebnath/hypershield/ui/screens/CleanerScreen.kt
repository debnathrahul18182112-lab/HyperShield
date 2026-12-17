package com.rahuldebnath.hypershield.ui.screens

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahuldebnath.hypershield.hardware.CleanableCategory
import com.rahuldebnath.hypershield.hardware.CleanableFileItem
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.StorageTelemetry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.components.GlassCircleIconButton
import com.rahuldebnath.hypershield.ui.components.HyperFilterPill
import com.rahuldebnath.hypershield.ui.components.HyperGradientButton
import com.rahuldebnath.hypershield.ui.components.HyperGradientProgressBar
import com.rahuldebnath.hypershield.ui.components.LiquidGlassCard
import com.rahuldebnath.hypershield.ui.components.ObsidianInnerSurface
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCard as ObsidianCardColor
import com.rahuldebnath.hypershield.ui.theme.ObsidianCardElevated
import com.rahuldebnath.hypershield.ui.theme.TextOnAccent
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import kotlin.math.roundToInt

private enum class CleanerFilter(val label: String) {
    ALL("All Files"),
    LARGE_FILES("Large >20MB"),
    APKS("APK"),
    TEMP("TEMP"),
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
            CleanerFilter.TEMP -> files.filter { it.category == CleanableCategory.TEMP_FILE }
        }
    }

    val selectedItems = remember(files, selectedIds) {
        files.filter { selectedIds.contains(it.id) }
    }
    val selectedTotalBytes = remember(selectedItems) {
        selectedItems.sumOf { it.sizeBytes }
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
                    fontWeight = FontWeight.Bold,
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
                                    IntentSenderRequest.Builder(pi.intentSender).build(),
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
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HyperRed, contentColor = Color.White),
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Internal Storage (StatFs) Header Glass Card
        item {
            LiquidGlassCard(
                accentGlowColor = HyperCyan,
                contentPadding = 18.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Internal Storage (StatFs)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = HardwareTelemetry.formatBytes(storage.usedBytes),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                ),
                                color = TextPrimary,
                            )
                            Text(
                                text = " / ${HardwareTelemetry.formatBytes(storage.totalBytes)}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                ),
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 3.dp),
                            )
                        }
                    }
                    StatusPill(
                        text = "${(storage.usedFraction * 100).roundToInt()}%",
                        accentColor = HyperCyan,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                HyperGradientProgressBar(
                    progress = storage.usedFraction,
                    height = 8.dp,
                )

                Spacer(modifier = Modifier.height(14.dp))

                ObsidianInnerSurface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { SystemSettingsNavigator.openInternalStorageSettings(context) }
                        .testTag("open_system_storage_button"),
                    contentPaddingHorizontal = 14.dp,
                    contentPaddingVertical = 12.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "System App Cache Manager",
                            tint = HyperCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "System App Cache Manager",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Status Feedback Banner
        if (!statusMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = HyperEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = HyperEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onClearMessage,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Dismiss", color = HyperEmerald)
                        }
                    }
                }
            }
        }

        // Filter Pills Row + Refresh
        item {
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
                    CleanerFilter.entries.forEach { filter ->
                        HyperFilterPill(
                            label = filter.label,
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            modifier = Modifier.testTag("cleaner_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
                GlassCircleIconButton(
                    onClick = {
                        selectedIds = emptySet()
                        onRefreshScan()
                    },
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Refresh scan",
                    iconTint = HyperCyan,
                    modifier = Modifier.testTag("refresh_cleaner_scan"),
                )
            }
        }

        // File List or Empty / Loading State
        if (isScanning) {
            item {
                LiquidGlassCard {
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
                            text = "Scanning MediaStore for cleanable files...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else if (filteredFiles.isEmpty()) {
            item {
                LiquidGlassCard {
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
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "No matching files found in MediaStore. Use System App Cache Manager above to inspect app caches.",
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

        // Gradient "Clean Selected" CTA Button
        if (filteredFiles.isNotEmpty() || selectedItems.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                HyperGradientButton(
                    onClick = { showConfirmDialog = true },
                    enabled = selectedItems.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_selected_files_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clean Selected",
                        tint = TextOnAccent,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedItems.isNotEmpty()) {
                            "Clean Selected (${HardwareTelemetry.formatBytes(selectedTotalBytes)})"
                        } else {
                            "Select Files to Clean"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = TextOnAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanableFileRow(
    item: CleanableFileItem,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) HyperCyan.copy(alpha = 0.12f) else ObsidianCardColor,
        border = BorderStroke(1.dp, if (selected) HyperCyan.copy(alpha = 0.55f) else ObsidianBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = HyperCyan,
                    uncheckedColor = TextSecondary,
                    checkmarkColor = TextOnAccent,
                ),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.category.label} • MEDIASTORE",
                    style = MaterialTheme.typography.labelSmall,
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
                color = HyperCyan,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
    }
}
