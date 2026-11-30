package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DuplicateGroup
import com.example.model.FileEntry
import com.example.model.TrashItem
import com.example.ui.FolioUiState
import com.example.ui.components.ConfirmTrashDialog
import com.example.ui.components.FileRow
import com.example.ui.components.FileThumbnailBadge
import com.example.ui.components.FolioElevation
import com.example.ui.components.SectionHeader
import com.example.ui.components.TiltCard
import com.example.ui.components.accentColor
import com.example.ui.components.folioShadow
import com.example.ui.components.pressScale
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters

@Composable
fun CleanScreen(
    state: FolioUiState,
    initialTab: Int = 0,
    onRefreshAnalysis: () -> Unit,
    onCleanDuplicateGroup: (DuplicateGroup) -> Unit,
    onCleanAllEmpty: () -> Unit,
    onSetLargeFileThreshold: (Long) -> Unit,
    onScanJunk: () -> Unit,
    onScanMediaCleanup: () -> Unit,
    onScanBlurry: () -> Unit,
    onSetBlurSensitivity: (Float) -> Unit,
    onRefreshUnusedApps: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenFile: (FileEntry) -> Unit,
    onTrashFiles: (List<FileEntry>) -> Unit,
    onRestoreTrash: (TrashItem) -> Unit,
    onDeleteTrashPermanently: (TrashItem) -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var pendingTrashTargets by remember { mutableStateOf<List<FileEntry>?>(null) }
    val overview = state.storageOverview
    val junkCount = remember(state.junkGroups) { state.junkGroups.sumOf { it.items.size } }

    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 4) {
            onRefreshUnusedApps()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Clean & Storage",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface
                )
                Text(
                    text = "${overview.fileCount} files • ${overview.folderCount} folders in Workspace",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.accentContainer,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
                modifier = Modifier
                    .size(42.dp)
                    .pressScale(0.92f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onRefreshAnalysis)
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_storage_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "Rescan storage",
                        tint = colors.accentContent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Tactile Pill Tab Row
        val tabs = listOf(
            0 to ("Analyzer" to "clean_tab_analyzer"),
            1 to ("Junk ($junkCount)" to "clean_tab_junk"),
            2 to ("Media & Old" to "clean_tab_media"),
            3 to ("Blurry" to "clean_tab_blurry"),
            4 to ("Apps" to "clean_tab_apps"),
            5 to ("Duplicates (${state.duplicateGroups.size})" to "clean_tab_duplicates"),
            6 to ("Trash (${state.trashItems.size})" to "clean_tab_trash")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { (idx, meta) ->
                val (label, tag) = meta
                val selected = selectedTab == idx
                Surface(
                    shape = CircleShape,
                    color = if (selected) colors.accent else colors.surface,
                    border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                    modifier = Modifier
                        .pressScale(0.95f)
                        .clip(CircleShape)
                        .clickable { selectedTab = idx }
                        .minimumInteractiveComponentSize()
                        .testTag(tag)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = if (selected) Color.White else colors.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        when (selectedTab) {
            0 -> AnalyzerTab(
                state = state,
                onCleanAllEmpty = onCleanAllEmpty,
                onSetLargeFileThreshold = onSetLargeFileThreshold,
                onOpenFile = onOpenFile,
                onRequestTrash = { pendingTrashTargets = it }
            )
            1 -> JunkCleanupTab(
                groups = state.junkGroups,
                isScanning = state.isScanningJunk,
                progressText = state.junkProgressText,
                onScan = onScanJunk,
                onCancelScan = onCancelScan,
                onRequestTrash = { pendingTrashTargets = it }
            )
            2 -> MediaCleanupTab(
                groups = state.mediaCleanupGroups,
                isScanning = state.isScanningMediaCleanup,
                onScan = onScanMediaCleanup,
                onCancelScan = onCancelScan,
                onRequestTrash = { pendingTrashTargets = it }
            )
            3 -> BlurryPhotosTab(
                candidates = state.blurryCandidates,
                sensitivityThreshold = state.blurSensitivityThreshold,
                isScanning = state.isScanningBlur,
                progress = state.blurScanProgress,
                onScan = onScanBlurry,
                onCancelScan = onCancelScan,
                onSensitivityChange = onSetBlurSensitivity,
                onOpenFile = onOpenFile,
                onRequestTrash = { pendingTrashTargets = it }
            )
            4 -> UnusedAppsTab(
                hasUsageAccess = state.hasUsageAccess,
                unusedApps = state.unusedApps,
                isScanning = state.isScanningApps,
                onRefresh = onRefreshUnusedApps
            )
            5 -> DuplicatesTab(
                groups = state.duplicateGroups,
                onCleanGroup = onCleanDuplicateGroup,
                onOpenFile = onOpenFile
            )
            else -> TrashTab(
                items = state.trashItems,
                trashBytes = overview.trashTotalBytes,
                onRestore = onRestoreTrash,
                onDeletePermanently = onDeleteTrashPermanently,
                onEmptyTrash = onEmptyTrash
            )
        }
    }

    pendingTrashTargets?.let { targets ->
        ConfirmTrashDialog(
            count = targets.size,
            hasSafItems = targets.any { it.isSaf },
            onDismiss = { pendingTrashTargets = null },
            onConfirm = {
                pendingTrashTargets = null
                onTrashFiles(targets)
            }
        )
    }
}

@Composable
private fun AnalyzerTab(
    state: FolioUiState,
    onCleanAllEmpty: () -> Unit,
    onSetLargeFileThreshold: (Long) -> Unit,
    onOpenFile: (FileEntry) -> Unit,
    onRequestTrash: (List<FileEntry>) -> Unit
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    val overview = state.storageOverview
    val usedFraction = if (overview.deviceTotalBytes > 0L) {
        (overview.deviceUsedBytes.toFloat() / overview.deviceTotalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val thresholdBytes = state.largeFileThresholdMb * 1024L * 1024L
    val largeMatches = remember(state.largeFiles, thresholdBytes) {
        state.largeFiles.filter { it.sizeBytes >= thresholdBytes }
    }
    var selectedLargeIds by remember(largeMatches) { mutableStateOf<Set<String>>(emptySet()) }
    val selectedLargeEntries = remember(largeMatches, selectedLargeIds) {
        largeMatches.filter { selectedLargeIds.contains(it.id) }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TiltCard {
                Surface(
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .folioShadow(cardShape, FolioElevation.Small)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.accentContainer,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Storage,
                                            contentDescription = null,
                                            tint = colors.accentContent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text("Device Internal Storage", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "${(usedFraction * 100).toInt()}% used",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.accentContent
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceLow)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(usedFraction)
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Used", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                                Text(FileFormatters.formatBytes(overview.deviceUsedBytes), style = MaterialTheme.typography.titleSmall)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Free", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                                Text(FileFormatters.formatBytes(overview.deviceFreeBytes), style = MaterialTheme.typography.titleSmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                                Text(FileFormatters.formatBytes(overview.deviceTotalBytes), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }

        // External / SD Card Volumes
        if (overview.externalVolumes.isNotEmpty()) {
            item {
                Surface(
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .folioShadow(cardShape, FolioElevation.Small)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.SdStorage, contentDescription = "External storage volumes", tint = colors.accentContent)
                            Spacer(Modifier.width(8.dp))
                            Text("Storage Volumes & SD Cards", style = MaterialTheme.typography.titleMedium)
                        }
                        overview.externalVolumes.forEach { vol ->
                            val frac = if (vol.totalBytes > 0L) {
                                (vol.usedBytes.toFloat() / vol.totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = buildString {
                                            append(vol.description)
                                            if (vol.isRemovable) append(" (Removable)")
                                        },
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${FileFormatters.formatBytes(vol.freeBytes)} free / ${FileFormatters.formatBytes(vol.totalBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceLow)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(colors.success)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Workspace Category Breakdown
        item {
            Surface(
                shape = cardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioShadow(cardShape, FolioElevation.Small)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Workspace Breakdown", style = MaterialTheme.typography.titleMedium)
                        Text(
                            FileFormatters.formatBytes(overview.workspaceTotalBytes),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentContent
                        )
                    }
                    val entries = overview.categoryBreakdown.entries
                        .filter { it.value > 0L }
                        .sortedByDescending { it.value }
                    if (entries.isEmpty()) {
                        Text(
                            "No non-empty files in Workspace yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    } else {
                        val totalWs = overview.workspaceTotalBytes.coerceAtLeast(1L)
                        entries.forEach { (cat, bytes) ->
                            val pct = (bytes.toFloat() / totalWs.toFloat()).coerceIn(0.02f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(cat.accentColor())
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(cat.label, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        FileFormatters.formatBytes(bytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceLow)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(pct)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(cat.accentColor())
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = colors.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Trash Bin: ${FileFormatters.formatBytes(overview.trashTotalBytes)}", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                        Text("Safe Vault: ${FileFormatters.formatBytes(overview.vaultTotalBytes)}", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                    }
                }
            }
        }

        // Empty Folders & 0-Byte Temp Files (Emerald Safe Clean card)
        if (state.emptyItems.isNotEmpty()) {
            item {
                Surface(
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .folioShadow(cardShape, FolioElevation.Small)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${state.emptyItems.size} Empty Item(s) Found",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface
                                )
                                Text(
                                    "0-byte temporary files or empty folders ready for cleanup.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                            }
                            Text(
                                text = "${state.emptyItems.size} items",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.success
                            )
                        }
                        Button(
                            onClick = onCleanAllEmpty,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.success,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(0.97f)
                                .testTag("clean_empty_items_button")
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clean Empty Items", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Large Files Suggestion Card
        item {
            Surface(
                shape = cardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioShadow(cardShape, FolioElevation.Small)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Large Files Suggestion", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${largeMatches.size} file(s) >= ${state.largeFileThresholdMb} MB",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        Text(
                            text = FileFormatters.formatBytes(largeMatches.sumOf { it.sizeBytes }),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentContent
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10L, 50L, 100L, 250L).forEach { mb ->
                            val selected = state.largeFileThresholdMb == mb
                            FilterChip(
                                selected = selected,
                                onClick = { onSetLargeFileThreshold(mb) },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.surfaceLow,
                                    selectedContainerColor = colors.accentContainer,
                                    selectedLabelColor = colors.accentContent
                                ),
                                label = { Text(">= $mb MB") },
                                modifier = Modifier.testTag("large_threshold_${mb}mb")
                            )
                        }
                    }

                    if (largeMatches.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    selectedLargeIds = if (selectedLargeIds.size == largeMatches.size) {
                                        emptySet()
                                    } else {
                                        largeMatches.map { it.id }.toSet()
                                    }
                                }
                            ) {
                                Text(if (selectedLargeIds.size == largeMatches.size) "Deselect All" else "Select All")
                            }
                        }
                    }

                    if (largeMatches.isEmpty()) {
                        Text(
                            "No files exceed ${state.largeFileThresholdMb} MB right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    } else {
                        largeMatches.take(10).forEach { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenFile(file) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selectedLargeIds.contains(file.id),
                                    onCheckedChange = {
                                        selectedLargeIds = if (selectedLargeIds.contains(file.id)) {
                                            selectedLargeIds - file.id
                                        } else {
                                            selectedLargeIds + file.id
                                        }
                                    }
                                )
                                FileThumbnailBadge(entry = file, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        FileFormatters.formatBytes(file.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentContent
                                    )
                                }
                            }
                        }
                        if (selectedLargeEntries.isNotEmpty()) {
                            Button(
                                onClick = { onRequestTrash(selectedLargeEntries) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.danger,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("trash_selected_large_files_button")
                            ) {
                                Text("Trash ${selectedLargeEntries.size} Selected (${FileFormatters.formatBytes(selectedLargeEntries.sumOf { it.sizeBytes })})")
                            }
                        }
                    }
                }
            }
        }

        // Largest Files
        item {
            SectionHeader(title = "Largest Files Ranking")
        }
        if (state.largeFiles.isEmpty()) {
            item {
                Text(
                    "No files in Workspace to rank.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            }
        } else {
            items(state.largeFiles.take(10), key = { it.id }) { file ->
                FileRow(
                    entry = file,
                    tileSize = 40.dp,
                    subtitleOverride = FileFormatters.formatBytes(file.sizeBytes),
                    onClick = { onOpenFile(file) },
                    trailingContent = {
                        IconButton(onClick = { onRequestTrash(listOf(file)) }) {
                            Icon(
                                Icons.Rounded.AutoDelete,
                                contentDescription = "Move to trash",
                                tint = colors.danger
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DuplicatesTab(
    groups: List<DuplicateGroup>,
    onCleanGroup: (DuplicateGroup) -> Unit,
    onOpenFile: (FileEntry) -> Unit
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    if (groups.isEmpty()) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.FileCopy, contentDescription = null, modifier = Modifier.size(44.dp), tint = colors.success)
                Text("No Duplicate Files", style = MaterialTheme.typography.titleLarge)
                Text(
                    "SHA-256 content scanning found no identical duplicate files in your Workspace.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(groups, key = { it.sha256 }) { group ->
            Surface(
                shape = cardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioShadow(cardShape, FolioElevation.Small)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${group.files.size} identical files",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onSurface
                            )
                            Text(
                                "SHA-256: ${group.sha256.take(16)}...",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                        Text(
                            text = FileFormatters.formatBytes(group.wastedBytes),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentContent
                        )
                    }
                    HorizontalDivider(color = colors.border)
                    group.files.forEachIndexed { idx, file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenFile(file) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (idx == 0) "KEEP" else "DUP",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (idx == 0) colors.success else colors.danger,
                                modifier = Modifier.width(42.dp)
                            )
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = FileFormatters.formatBytes(file.sizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.accentContainer,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(0.97f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onCleanGroup(group) }
                            .testTag("dedupe_group_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text(
                                "Keep 1 & Clean Duplicates",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentContent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashTab(
    items: List<TrashItem>,
    trashBytes: Long,
    onRestore: (TrashItem) -> Unit,
    onDeletePermanently: (TrashItem) -> Unit,
    onEmptyTrash: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    if (items.isEmpty()) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(44.dp), tint = colors.muted)
                Text("Trash is Empty", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Deleted Workspace files stay here until you restore or permanently remove them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioShadow(RoundedCornerShape(26.dp), FolioElevation.Small)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Reclaimable Space", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        Text(
                            FileFormatters.formatBytes(trashBytes),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = colors.danger
                        )
                    }
                    Button(
                        onClick = onEmptyTrash,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.danger,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("empty_trash_button")
                    ) {
                        Text("Empty Trash")
                    }
                }
            }
        }
        items(items, key = { it.id }) { item ->
            val rowShape = RoundedCornerShape(20.dp)
            Surface(
                color = colors.surface,
                shape = rowShape,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioShadow(rowShape, FolioElevation.Small)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.originalName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${FileFormatters.formatBytes(item.sizeBytes)} • Deleted ${FileFormatters.formatTimestamp(item.deletedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                    }
                    IconButton(
                        onClick = { onRestore(item) },
                        modifier = Modifier.testTag("restore_trash_${item.originalName}")
                    ) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore ${item.originalName}", tint = colors.accentContent)
                    }
                    IconButton(
                        onClick = { onDeletePermanently(item) },
                        modifier = Modifier.testTag("shred_trash_${item.originalName}")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete permanently", tint = colors.danger)
                    }
                }
            }
        }
    }
}
