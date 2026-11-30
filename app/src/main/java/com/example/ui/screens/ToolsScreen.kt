package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.collections.CollectionWithItems
import com.example.model.MountedRoot
import com.example.model.ThemeMode
import com.example.ui.FolioUiState
import com.example.ui.components.CollectionEditorDialog
import com.example.ui.components.FolioElevation
import com.example.ui.components.LayeredFileTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.folioShadow
import com.example.ui.components.pressScale
import com.example.ui.theme.FolderAccent
import com.example.ui.theme.FolderContainerLight
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters
import java.io.File

@Composable
fun ToolsScreen(
    state: FolioUiState,
    onOpenPath: (pathOrUri: String, isSaf: Boolean) -> Unit,
    onMountFolderRequest: () -> Unit,
    onUnmountSafRoot: (MountedRoot) -> Unit,
    onOpenBatchRenameWorkspace: () -> Unit,
    onGenerateStarterKit: () -> Unit,
    onClearRecent: () -> Unit,
    onToggleShowHidden: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleCleanupNotifications: (Boolean) -> Unit,
    onCreateCollection: (name: String, pinToHome: Boolean) -> Unit,
    onRenameCollection: (Long, String) -> Unit,
    onToggleCollectionPin: (Long, Boolean) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onOpenCollection: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    val rowShape = RoundedCornerShape(20.dp)
    val context = LocalContext.current
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    var renamingCollection by remember { mutableStateOf<CollectionWithItems?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleCleanupNotifications(true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Tools & Activity", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                Text(
                    "Power utilities, collections, bookmarks, mounts & preferences",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
        }

        // Power Utilities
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
                    Text("Power Utilities", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenBatchRenameWorkspace,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .pressScale(0.97f)
                                .testTag("tools_batch_rename_button")
                        ) {
                            Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Batch Rename")
                        }
                        Button(
                            onClick = onGenerateStarterKit,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .pressScale(0.97f)
                                .testTag("tools_starter_kit_button")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Starter Kit")
                        }
                    }
                }
            }
        }

        // Collections (Room)
        item {
            SectionHeader(
                title = "${stringResource(R.string.collections_title)} (${state.collections.size})",
                actionLabel = "+ New",
                onActionClick = { showCreateCollectionDialog = true },
                actionTestTag = "new_collection_button"
            )
        }
        if (state.collections.isEmpty()) {
            item {
                Surface(
                    shape = rowShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Group related files & folders into named collections and pin favorites to Browse.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(state.collections, key = { "col_${it.collection.id}" }) { col ->
                Surface(
                    color = colors.surface,
                    shape = rowShape,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(0.98f)
                        .folioShadow(rowShape, FolioElevation.Small)
                        .clip(rowShape)
                        .clickable { onOpenCollection(col.collection.id) }
                        .testTag("collection_row_${col.collection.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.violetContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Bookmarks, contentDescription = null, tint = colors.violet, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(col.collection.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${col.items.size} item(s)" + if (col.collection.isPinnedToHome) " • Pinned" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                        IconButton(onClick = { onToggleCollectionPin(col.collection.id, !col.collection.isPinnedToHome) }) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = if (col.collection.isPinnedToHome) "Unpin" else "Pin to home",
                                tint = if (col.collection.isPinnedToHome) colors.accentContent else colors.muted
                            )
                        }
                        IconButton(onClick = { renamingCollection = col }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Rename ${col.collection.name}", tint = colors.muted)
                        }
                        IconButton(onClick = { onDeleteCollection(col.collection.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${col.collection.name}", tint = colors.danger)
                        }
                    }
                }
            }
        }

        // Starred / Bookmarks
        item {
            SectionHeader(title = "Starred (${state.starredIds.size})")
        }
        if (state.starredIds.isEmpty()) {
            item {
                Surface(
                    shape = rowShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Tap the star icon on any file or folder in Browse to pin it here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(state.starredIds.toList(), key = { it }) { id ->
                val isSaf = id.startsWith("content://")
                val label = if (isSaf) id.substringAfterLast("%2F").substringAfterLast('/') else File(id).name
                Surface(
                    color = colors.surface,
                    shape = rowShape,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(0.98f)
                        .folioShadow(rowShape, FolioElevation.Small)
                        .clip(rowShape)
                        .clickable { onOpenPath(id, isSaf) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (colors.isDark) FolderAccent.copy(alpha = 0.18f) else FolderContainerLight,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = FolderAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label.ifBlank { id }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(id, style = MaterialTheme.typography.labelSmall, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Mounted External SAF Folders
        item {
            SectionHeader(
                title = "Mounted External Folders",
                actionLabel = "+ Mount",
                onActionClick = onMountFolderRequest
            )
        }
        val safRoots = state.mountedRoots.filter { it.isSaf }
        if (safRoots.isEmpty()) {
            item {
                Surface(
                    shape = rowShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No external device folders mounted yet. Use Mount to grant persistent SAF access to Downloads or Documents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(safRoots, key = { it.id }) { root ->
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
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = colors.accentContent, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(root.label, style = MaterialTheme.typography.titleSmall)
                            Text("SAF Persistable Grant", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                        }
                        IconButton(onClick = { onUnmountSafRoot(root) }) {
                            Icon(Icons.Outlined.LinkOff, contentDescription = "Unmount ${root.label}", tint = colors.muted)
                        }
                    }
                }
            }
        }

        // Preferences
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
                    Text("Preferences", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Visibility, contentDescription = null, tint = colors.accentContent)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Show Hidden Files", style = MaterialTheme.typography.titleSmall)
                                Text("Display dot-prefixed config files", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                        }
                        Switch(
                            checked = state.showHidden,
                            onCheckedChange = onToggleShowHidden,
                            modifier = Modifier.testTag("show_hidden_switch")
                        )
                    }
                    HorizontalDivider(color = colors.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = colors.accentContent)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Weekly Cleanup Alerts", style = MaterialTheme.typography.titleSmall)
                                Text("Notify when reclaimable junk & files exceed 50 MB", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                        }
                        Switch(
                            checked = state.cleanupNotificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onToggleCleanupNotifications(true)
                                    } else {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    onToggleCleanupNotifications(enable)
                                }
                            },
                            modifier = Modifier.testTag("cleanup_notifications_switch")
                        )
                    }
                    HorizontalDivider(color = colors.border)
                    Text("Appearance", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = state.themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSetThemeMode(mode) },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.surfaceLow,
                                    selectedContainerColor = colors.accentContainer,
                                    selectedLabelColor = colors.accentContent
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.border,
                                    selectedBorderColor = colors.accent.copy(alpha = 0.30f)
                                ),
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Recent Activity Log
        item {
            SectionHeader(
                title = "Recent Activity",
                actionLabel = if (state.recentActivities.isNotEmpty()) "Clear" else null,
                onActionClick = if (state.recentActivities.isNotEmpty()) onClearRecent else null
            )
        }
        if (state.recentActivities.isEmpty()) {
            item {
                Surface(
                    shape = rowShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Your recently opened, created, and compressed files will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(state.recentActivities.take(15), key = { "${it.id}_${it.timestampMillis}" }) { log ->
                Surface(
                    color = colors.surface,
                    shape = rowShape,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(0.98f)
                        .folioShadow(rowShape, FolioElevation.Small)
                        .clip(rowShape)
                        .clickable { onOpenPath(log.pathOrUri, log.isSaf) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LayeredFileTile(category = log.category, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${log.action} • ${FileFormatters.formatTimestamp(log.timestampMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateCollectionDialog) {
        CollectionEditorDialog(
            title = "New Collection",
            onConfirm = { name, pin ->
                showCreateCollectionDialog = false
                onCreateCollection(name, pin)
            },
            onDismiss = { showCreateCollectionDialog = false }
        )
    }

    renamingCollection?.let { target ->
        CollectionEditorDialog(
            title = "Rename Collection",
            initialName = target.collection.name,
            showPinOption = false,
            onConfirm = { newName, _ ->
                renamingCollection = null
                onRenameCollection(target.collection.id, newName)
            },
            onDismiss = { renamingCollection = null }
        )
    }
}
