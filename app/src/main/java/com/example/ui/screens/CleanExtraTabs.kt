package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BlurryPhotoCandidate
import com.example.model.FileEntry
import com.example.model.JunkGroup
import com.example.model.MediaCleanupGroup
import com.example.model.UnusedAppInfo
import com.example.ui.components.FileThumbnailBadge
import com.example.ui.components.FolioElevation
import com.example.ui.components.folioShadow
import com.example.ui.components.pressScale
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters
import java.io.File
import kotlin.math.roundToInt

@Composable
fun JunkCleanupTab(
    groups: List<JunkGroup>,
    isScanning: Boolean,
    progressText: String,
    onScan: () -> Unit,
    onCancelScan: () -> Unit,
    onRequestTrash: (List<FileEntry>) -> Unit
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    var selectedIds by remember(groups) {
        mutableStateOf(groups.flatMap { it.items }.map { it.id }.toSet())
    }
    val allItems = remember(groups) { groups.flatMap { it.items } }
    val selectedEntries = remember(allItems, selectedIds) {
        allItems.filter { selectedIds.contains(it.id) }
    }
    val selectedBytes = remember(selectedEntries) { selectedEntries.sumOf { it.sizeBytes } }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = cardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioShadow(cardShape, FolioElevation.Small)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("App Cache & Temp Files", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                            Text(
                                "Scans .tmp, .temp, .cache, .log, .bak & thumbnail caches",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        if (allItems.isNotEmpty()) {
                            Text(
                                text = FileFormatters.formatBytes(allItems.sumOf { it.sizeBytes }),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.success
                            )
                        }
                    }

                    if (isScanning) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        if (progressText.isNotBlank()) {
                            Text(progressText, style = MaterialTheme.typography.labelSmall, color = colors.muted)
                        }
                        OutlinedButton(
                            onClick = onCancelScan,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cancel_junk_scan_button")
                        ) {
                            Text("Cancel")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.accentContainer,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(0.97f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onScan)
                                .testTag("scan_junk_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.accentContent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Junk & Temp", style = MaterialTheme.typography.labelLarge, color = colors.accentContent)
                            }
                        }
                    }
                }
            }
        }

        if (groups.isEmpty() && !isScanning) {
            item {
                CleanEmptyCard(
                    icon = Icons.Outlined.CleaningServices,
                    title = "No Junk Files Listed",
                    body = "Tap Scan to inspect Workspace, preview cache, and mounted folders for temporary/cache files."
                )
            }
        } else {
            if (selectedEntries.isNotEmpty()) {
                item {
                    Button(
                        onClick = { onRequestTrash(selectedEntries) },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.success,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(0.97f)
                            .testTag("clean_selected_junk_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clean ${FileFormatters.formatBytes(selectedBytes)} (${selectedEntries.size})")
                    }
                }
            }

            items(groups, key = { it.category.name }) { group ->
                val allInGroupSelected = group.items.all { selectedIds.contains(it.id) }
                Surface(
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .folioShadow(cardShape, FolioElevation.Small)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = allInGroupSelected,
                                onCheckedChange = { checked ->
                                    val ids = group.items.map { it.id }.toSet()
                                    selectedIds = if (checked) selectedIds + ids else selectedIds - ids
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(group.category.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${group.items.size} file(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted
                                )
                            }
                            Text(
                                text = FileFormatters.formatBytes(group.totalBytes),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.success
                            )
                        }
                        HorizontalDivider(color = colors.border)
                        group.items.take(25).forEach { entry ->
                            SelectableCleanupFileRow(
                                entry = entry,
                                checked = selectedIds.contains(entry.id),
                                onToggle = {
                                    selectedIds = if (selectedIds.contains(entry.id)) {
                                        selectedIds - entry.id
                                    } else {
                                        selectedIds + entry.id
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaCleanupTab(
    groups: List<MediaCleanupGroup>,
    isScanning: Boolean,
    onScan: () -> Unit,
    onCancelScan: () -> Unit,
    onRequestTrash: (List<FileEntry>) -> Unit
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    var selectedIds by remember(groups) { mutableStateOf<Set<String>>(emptySet()) }
    val allItems = remember(groups) { groups.flatMap { it.items } }
    val selectedEntries = remember(allItems, selectedIds) {
        allItems.filter { selectedIds.contains(it.id) }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = cardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioShadow(cardShape, FolioElevation.Small)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        Text("Screenshots, Messaging & Old Downloads", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Reviews screenshots, messaging app media in mounted folders, and Downloads > 30 days old",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    if (isScanning) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        OutlinedButton(
                            onClick = onCancelScan,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Cancel") }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.accentContainer,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(0.97f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onScan)
                                .testTag("scan_media_cleanup_button")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text("Review Media & Old Downloads", style = MaterialTheme.typography.labelLarge, color = colors.accentContent)
                            }
                        }
                    }
                }
            }
        }

        if (groups.isEmpty() && !isScanning) {
            item {
                CleanEmptyCard(
                    icon = Icons.Outlined.ImageSearch,
                    title = "Ready to Scan Media & Downloads",
                    body = "Tap Scan to categorize screenshots, messaging media from mounted folders, and Downloads older than 30 days."
                )
            }
        } else {
            if (selectedEntries.isNotEmpty()) {
                item {
                    Button(
                        onClick = { onRequestTrash(selectedEntries) },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.danger,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trash_selected_media_cleanup_button")
                    ) {
                        Text("Move ${selectedEntries.size} Selected to Trash (${FileFormatters.formatBytes(selectedEntries.sumOf { it.sizeBytes })})")
                    }
                }
            }

            items(groups, key = { it.category.name }) { group ->
                val allSelected = group.items.all { selectedIds.contains(it.id) }
                Surface(
                    shape = cardShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .folioShadow(cardShape, FolioElevation.Small)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = allSelected,
                                onCheckedChange = { checked ->
                                    val ids = group.items.map { it.id }.toSet()
                                    selectedIds = if (checked) selectedIds + ids else selectedIds - ids
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(group.category.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${group.items.size} item(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted
                                )
                            }
                            Text(
                                text = FileFormatters.formatBytes(group.totalBytes),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.accentContent
                            )
                        }
                        HorizontalDivider(color = colors.border)
                        group.items.take(30).forEach { entry ->
                            SelectableCleanupFileRow(
                                entry = entry,
                                checked = selectedIds.contains(entry.id),
                                onToggle = {
                                    selectedIds = if (selectedIds.contains(entry.id)) {
                                        selectedIds - entry.id
                                    } else {
                                        selectedIds + entry.id
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlurryPhotosTab(
    candidates: List<BlurryPhotoCandidate>,
    sensitivityThreshold: Float,
    isScanning: Boolean,
    progress: Pair<Int, Int>,
    onScan: () -> Unit,
    onCancelScan: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onOpenFile: (FileEntry) -> Unit,
    onRequestTrash: (List<FileEntry>) -> Unit
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    val filtered = remember(candidates, sensitivityThreshold) {
        candidates.filter { it.laplacianVariance <= sensitivityThreshold.toDouble() }
    }
    var selectedIds by remember(filtered) { mutableStateOf<Set<String>>(emptySet()) }
    val selectedEntries = remember(filtered, selectedIds) {
        filtered.map { it.entry }.filter { selectedIds.contains(it.id) }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = cardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioShadow(cardShape, FolioElevation.Small)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Blurry Photo Detector", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Laplacian-variance sharpness analysis (cached locally)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        if (isScanning) {
                            OutlinedButton(onClick = onCancelScan, shape = CircleShape) { Text("Cancel") }
                        } else {
                            Button(
                                onClick = onScan,
                                shape = CircleShape,
                                modifier = Modifier.testTag("scan_blurry_button")
                            ) {
                                Text("Analyze")
                            }
                        }
                    }
                    if (isScanning) {
                        val (done, total) = progress
                        if (total > 0) {
                            LinearProgressIndicator(
                                progress = { (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Scored $done of $total images...", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    HorizontalDivider(color = colors.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Blur Sensitivity Cutoff", style = MaterialTheme.typography.labelMedium)
                        Text(
                            "<= ${sensitivityThreshold.roundToInt()} variance",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentContent
                        )
                    }
                    Slider(
                        value = sensitivityThreshold,
                        onValueChange = onSensitivityChange,
                        valueRange = 20f..300f,
                        modifier = Modifier.testTag("blur_sensitivity_slider")
                    )
                    Text(
                        "${filtered.size} candidate(s) below cutoff out of ${candidates.size} scored photos",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                }
            }
        }

        if (filtered.isEmpty() && !isScanning) {
            item {
                CleanEmptyCard(
                    icon = Icons.Outlined.BlurOn,
                    title = if (candidates.isEmpty()) "No Photos Analyzed Yet" else "No Blurry Candidates",
                    body = if (candidates.isEmpty()) {
                        "Tap Analyze to score photos in Workspace and mounted folders."
                    } else {
                        "All analyzed photos look sharp at this cutoff. Raise the slider to inspect borderline shots."
                    }
                )
            }
        } else {
            if (selectedEntries.isNotEmpty()) {
                item {
                    Button(
                        onClick = { onRequestTrash(selectedEntries) },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.danger,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trash_selected_blurry_button")
                    ) {
                        Text("Move ${selectedEntries.size} Blurry Photo(s) to Trash")
                    }
                }
            }

            items(filtered, key = { it.entry.id }) { candidate ->
                val entry = candidate.entry
                val model: Any = if (entry.isSaf) Uri.parse(entry.pathOrUri) else File(entry.pathOrUri)
                val rowShape = RoundedCornerShape(20.dp)
                Surface(
                    color = colors.surface,
                    shape = rowShape,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .folioShadow(rowShape, FolioElevation.Small)
                        .clip(rowShape)
                        .clickable { onOpenFile(entry) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedIds.contains(entry.id),
                            onCheckedChange = {
                                selectedIds = if (selectedIds.contains(entry.id)) {
                                    selectedIds - entry.id
                                } else {
                                    selectedIds + entry.id
                                }
                            }
                        )
                        AsyncImage(
                            model = model,
                            contentDescription = entry.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "Blur score: ${candidate.laplacianVariance.roundToInt()} • ${FileFormatters.formatBytes(entry.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.danger
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UnusedAppsTab(
    hasUsageAccess: Boolean,
    unusedApps: List<UnusedAppInfo>,
    isScanning: Boolean,
    onRefresh: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!hasUsageAccess) {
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
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.accentContainer,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.PrivacyTip,
                                    contentDescription = null,
                                    tint = colors.accentContent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Text(stringResource(R.string.usage_access_title), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.usage_access_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_usage_access_settings_button")
                        ) {
                            Text(stringResource(R.string.usage_access_button))
                        }
                        OutlinedButton(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recheck_usage_access_button")
                        ) {
                            Text("I've Granted Access — Scan Now")
                        }
                    }
                }
            }
        } else if (isScanning) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        } else if (unusedApps.isEmpty()) {
            item {
                CleanEmptyCard(
                    icon = Icons.Outlined.AutoFixHigh,
                    title = "No Unused Apps Found",
                    body = "All installed launcher apps have been opened within the last 30 days."
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${unusedApps.size} App(s) Unused 30+ Days", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onRefresh) { Text("Refresh") }
                }
            }
            items(unusedApps, key = { it.packageName }) { app ->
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
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.accentContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Android,
                                    contentDescription = null,
                                    tint = colors.accentContent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val ageLabel = if (app.lastUsedMillis <= 0L) "Not opened recently" else "${app.daysSinceUsed}d ago"
                            val sizeLabel = if (app.appSizeBytes > 0L) " • ${FileFormatters.formatBytes(app.appSizeBytes)}" else ""
                            Text(
                                "$ageLabel$sizeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                                    data = Uri.parse("package:${app.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(uninstallIntent) }
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("uninstall_app_${app.packageName}")
                        ) {
                            Text("Uninstall")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableCleanupFileRow(
    entry: FileEntry,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        FileThumbnailBadge(entry = entry, size = 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${FileFormatters.formatBytes(entry.sizeBytes)} • ${FileFormatters.formatShortDate(entry.lastModifiedMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )
        }
    }
}

@Composable
private fun CleanEmptyCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    Surface(
        shape = cardShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .folioShadow(cardShape, FolioElevation.Small)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.accentContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = colors.accentContent)
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(body, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        }
    }
}
