package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ClipboardAction
import com.example.model.DateRangeFilter
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.model.MountedRoot
import com.example.model.SizeRangeFilter
import com.example.model.SortOption
import com.example.model.ViewMode
import com.example.ui.FolioUiState
import com.example.ui.components.ConfirmTrashDialog
import com.example.ui.components.CreateOrImportBottomSheet
import com.example.ui.components.CreateZipDialog
import com.example.ui.components.FileGridItem
import com.example.ui.components.FileRow
import com.example.ui.components.FolioElevation
import com.example.ui.components.NewFileDialog
import com.example.ui.components.NewFolderDialog
import com.example.ui.components.RenameDialog
import com.example.ui.components.folioShadow
import com.example.ui.components.pressScale
import com.example.ui.theme.FolderAccent
import com.example.ui.theme.folioColors

@Composable
fun BrowseScreen(
    state: FolioUiState,
    onBackToHome: () -> Unit = {},
    onSelectRoot: (MountedRoot) -> Unit,
    onOpenDownloadsShortcut: () -> Unit,
    onMountFolderRequest: () -> Unit,
    onImportMediaRequest: () -> Unit,
    onImportDocumentsRequest: () -> Unit,
    onOpenEntry: (FileEntry) -> Unit,
    onNavigateBreadcrumb: (Int) -> Unit,
    onNavigateUp: () -> Boolean,
    onSearchChange: (String) -> Unit,
    onFilterCategory: (FileCategory?) -> Unit,
    onDateFilter: (DateRangeFilter) -> Unit,
    onSizeFilter: (SizeRangeFilter) -> Unit,
    onSortOption: (SortOption) -> Unit,
    onToggleViewMode: () -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (String, String) -> Unit,
    onRenameEntry: (FileEntry, String) -> Unit,
    onDuplicateEntry: (FileEntry) -> Unit,
    onToggleStar: (FileEntry) -> Unit,
    onStageClipboard: (ClipboardAction, List<FileEntry>) -> Unit,
    onPasteClipboard: () -> Unit,
    onClearClipboard: () -> Unit,
    onCreateZip: (List<FileEntry>, String) -> Unit,
    onExtractZip: (FileEntry) -> Unit,
    onOpenProperties: (FileEntry) -> Unit,
    onOpenBatchRename: (List<FileEntry>) -> Unit,
    onLockInVault: (List<FileEntry>) -> Unit,
    onShareEntries: (List<FileEntry>) -> Unit,
    onMoveToTrash: (List<FileEntry>) -> Unit,
    onOpenCollection: (Long) -> Unit,
    onAddToCollection: (List<FileEntry>) -> Unit,
    onGenerateStarterKit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    var showCreateSheet by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var zipTargets by remember { mutableStateOf<List<FileEntry>?>(null) }
    var trashTargets by remember { mutableStateOf<List<FileEntry>?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showBatchOverflow by remember { mutableStateOf(false) }

    val selectedEntries = remember(state.entries, state.selectedIds) {
        state.entries.filter { state.selectedIds.contains(it.id) }
    }

    BackHandler(enabled = state.selectedIds.isNotEmpty() || state.breadcrumbs.size > 1) {
        if (state.selectedIds.isNotEmpty()) {
            onClearSelection()
        } else {
            onNavigateUp()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header Bar (90% bg + hairline bottom)
            Surface(
                color = colors.bg.copy(alpha = 0.92f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    if (state.breadcrumbs.size > 1) {
                                        onNavigateUp()
                                    } else {
                                        onBackToHome()
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("browse_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = if (state.breadcrumbs.size > 1) "Navigate up" else "Back to Home",
                                    tint = colors.onSurface
                                )
                            }
                            Column {
                                Text(
                                    text = state.breadcrumbs.lastOrNull()?.label ?: state.currentRoot.label,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${state.entries.size} item(s) • ${state.currentRoot.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { showSortMenu = true }
                                        .minimumInteractiveComponentSize()
                                        .testTag("sort_menu_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = "Sort options",
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    SortOption.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    option.label,
                                                    fontWeight = if (state.sortOption == option) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                onSortOption(option)
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Pill List / Grid Toggle
                            Surface(
                                shape = CircleShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.testTag("view_mode_toggle_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isList = state.viewMode == ViewMode.LIST
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (isList) colors.accentContainer else Color.Transparent)
                                            .clickable { if (!isList) onToggleViewMode() }
                                            .testTag("view_mode_list_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ViewList,
                                            contentDescription = "List view",
                                            tint = if (isList) colors.accentContent else colors.muted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (!isList) colors.accentContainer else Color.Transparent)
                                            .clickable { if (isList) onToggleViewMode() }
                                            .testTag("view_mode_grid_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GridView,
                                            contentDescription = "Grid view",
                                            tint = if (!isList) colors.accentContent else colors.muted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pill Breadcrumb Trail with "/" separators
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.breadcrumbs.forEachIndexed { idx, crumb ->
                            if (idx > 0) {
                                Text(
                                    text = "/",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted
                                )
                            }
                            val isLast = idx == state.breadcrumbs.lastIndex
                            Surface(
                                shape = CircleShape,
                                color = if (isLast) colors.accentContainer else colors.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isLast) colors.accent.copy(alpha = 0.30f) else colors.border
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !isLast) { onNavigateBreadcrumb(idx) }
                            ) {
                                Text(
                                    text = crumb.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isLast) colors.accentContent else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = colors.border)
                }
            }

            // Multi-select Action Banner (springs in when items checked)
            AnimatedVisibility(
                visible = state.selectedIds.isNotEmpty(),
                enter = slideInVertically(
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { -it / 2 }
                ) + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.accent,
                    contentColor = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .folioShadow(RoundedCornerShape(20.dp), FolioElevation.Medium, colors.accent)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${state.selectedIds.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Spacer(Modifier.width(6.dp))
                            IconButton(
                                onClick = onSelectAll,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("select_all_button")
                            ) {
                                Icon(
                                    Icons.Rounded.SelectAll,
                                    contentDescription = "Select all",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            TextButton(
                                onClick = { onShareEntries(selectedEntries) },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            ) {
                                Text("Share", style = MaterialTheme.typography.labelLarge)
                            }
                            TextButton(
                                onClick = { trashTargets = selectedEntries },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFECDD3))
                            ) {
                                Text("Trash", style = MaterialTheme.typography.labelLarge)
                            }
                            Box {
                                IconButton(
                                    onClick = { showBatchOverflow = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "More batch actions",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showBatchOverflow,
                                    onDismissRequest = { showBatchOverflow = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Copy") },
                                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            showBatchOverflow = false
                                            onStageClipboard(ClipboardAction.COPY, selectedEntries)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Move") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
                                        onClick = {
                                            showBatchOverflow = false
                                            onStageClipboard(ClipboardAction.MOVE, selectedEntries)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Compress to ZIP") },
                                        leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null) },
                                        onClick = {
                                            showBatchOverflow = false
                                            zipTargets = selectedEntries
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Batch Rename") },
                                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                                        onClick = {
                                            showBatchOverflow = false
                                            onOpenBatchRename(selectedEntries)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Add to Collection") },
                                        leadingIcon = { Icon(Icons.Rounded.Bookmarks, contentDescription = null) },
                                        onClick = {
                                            showBatchOverflow = false
                                            onAddToCollection(selectedEntries)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Lock in Safe Vault") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        onClick = {
                                            showBatchOverflow = false
                                            onLockInVault(selectedEntries)
                                        }
                                    )
                                }
                            }
                            IconButton(
                                onClick = onClearSelection,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("clear_selection_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear selection",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Storage Roots Selector (Workspace + Mounted SAF + Downloads + Mount)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.mountedRoots.forEach { root ->
                    val active = root.id == state.currentRoot.id
                    FilterChip(
                        selected = active,
                        onClick = { onSelectRoot(root) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.surface,
                            selectedContainerColor = colors.accentContainer,
                            selectedLabelColor = colors.accentContent,
                            selectedLeadingIconColor = colors.accentContent
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = colors.border,
                            selectedBorderColor = colors.accent.copy(alpha = 0.30f)
                        ),
                        label = { Text(root.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (root.isSaf) Icons.Rounded.FolderOpen else Icons.Rounded.Storage,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("root_chip_${root.label.lowercase().replace(" ", "_")}")
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = onOpenDownloadsShortcut,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(containerColor = colors.surface),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = colors.border
                    ),
                    label = { Text(stringResource(R.string.downloads_shortcut)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("downloads_shortcut_chip")
                )
                FilterChip(
                    selected = false,
                    onClick = onMountFolderRequest,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(containerColor = colors.surface),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = colors.border
                    ),
                    label = { Text("Mount Folder") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("mount_folder_chip")
                )
            }

            // Pinned Collections Quick Bar
            val pinnedCollections = remember(state.collections) {
                state.collections.filter { it.collection.isPinnedToHome }
            }
            if (pinnedCollections.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pinnedCollections.forEach { col ->
                        FilterChip(
                            selected = false,
                            onClick = { onOpenCollection(col.collection.id) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(containerColor = colors.surface),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = false,
                                borderColor = colors.border
                            ),
                            label = { Text("${col.collection.name} (${col.items.size})") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = "Pinned collection",
                                    modifier = Modifier.size(15.dp),
                                    tint = colors.accentContent
                                )
                            },
                            modifier = Modifier.testTag("pinned_collection_${col.collection.name}")
                        )
                    }
                }
            }

            // Search Field + Date/Size Filter Toggle
            val hasExtraFilters = state.dateFilter != DateRangeFilter.ANY || state.sizeFilter != SizeRangeFilter.ANY
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search in ${state.breadcrumbs.lastOrNull()?.label ?: "folder"}...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.muted) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = colors.surface,
                        focusedContainerColor = colors.surface,
                        unfocusedBorderColor = colors.border,
                        focusedBorderColor = colors.accent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("browse_search_input")
                )
                Surface(
                    shape = CircleShape,
                    color = if (showAdvancedFilters || hasExtraFilters) colors.accentContainer else colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { showAdvancedFilters = !showAdvancedFilters }
                        .testTag("toggle_search_filters_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Toggle date and size filters",
                            tint = if (showAdvancedFilters || hasExtraFilters) colors.accentContent else colors.muted
                        )
                    }
                }
            }

            // Date & Size Search Filters
            AnimatedVisibility(visible = showAdvancedFilters || hasExtraFilters) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DateRangeFilter.entries.filter { it != DateRangeFilter.ANY }.forEach { df ->
                        FilterChip(
                            selected = state.dateFilter == df,
                            onClick = { onDateFilter(df) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surface,
                                selectedContainerColor = colors.accentContainer,
                                selectedLabelColor = colors.accentContent
                            ),
                            label = { Text(df.label) },
                            modifier = Modifier.testTag("date_filter_${df.name.lowercase()}")
                        )
                    }
                    SizeRangeFilter.entries.filter { it != SizeRangeFilter.ANY }.forEach { sf ->
                        FilterChip(
                            selected = state.sizeFilter == sf,
                            onClick = { onSizeFilter(sf) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surface,
                                selectedContainerColor = colors.accentContainer,
                                selectedLabelColor = colors.accentContent
                            ),
                            label = { Text(sf.label) },
                            modifier = Modifier.testTag("size_filter_${sf.name.lowercase()}")
                        )
                    }
                }
            }

            // Type Filter Chips (Full pill)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.categoryFilter == null,
                    onClick = { onFilterCategory(null) },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colors.surface,
                        selectedContainerColor = colors.accentContainer,
                        selectedLabelColor = colors.accentContent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = state.categoryFilter == null,
                        borderColor = colors.border,
                        selectedBorderColor = colors.accent.copy(alpha = 0.30f)
                    ),
                    label = { Text("All") },
                    modifier = Modifier.testTag("filter_all")
                )
                FileCategory.entries.forEach { cat ->
                    val selected = state.categoryFilter == cat
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterCategory(cat) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.surface,
                            selectedContainerColor = colors.accentContainer,
                            selectedLabelColor = colors.accentContent
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = colors.border,
                            selectedBorderColor = colors.accent.copy(alpha = 0.30f)
                        ),
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("filter_${cat.name.lowercase()}")
                    )
                }
            }

            // Clipboard Paste Banner
            AnimatedVisibility(visible = state.clipboard != null) {
                state.clipboard?.let { clip ->
                    Surface(
                        color = colors.accentContainer,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${clip.items.size} item(s) to ${if (clip.action == ClipboardAction.COPY) "copy" else "move"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentContent,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearClipboard) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = onPasteClipboard,
                                shape = CircleShape,
                                modifier = Modifier.testTag("paste_clipboard_button")
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Paste")
                            }
                        }
                    }
                }
            }

            // File List / Grid Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    state.isLoading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.accent)
                        }
                    }
                    state.entries.isEmpty() -> {
                        EmptyFolderCard(
                            isFiltered = state.searchQuery.isNotBlank() ||
                                state.categoryFilter != null ||
                                state.dateFilter != DateRangeFilter.ANY ||
                                state.sizeFilter != SizeRangeFilter.ANY,
                            isWorkspaceRoot = !state.currentRoot.isSaf && state.breadcrumbs.size == 1,
                            onClearFilters = {
                                onSearchChange("")
                                onFilterCategory(null)
                                onDateFilter(DateRangeFilter.ANY)
                                onSizeFilter(SizeRangeFilter.ANY)
                            },
                            onCreateFolder = { showNewFolderDialog = true },
                            onMountFolder = onMountFolderRequest,
                            onImportMedia = onImportMediaRequest,
                            onGenerateStarterKit = onGenerateStarterKit
                        )
                    }
                    state.viewMode == ViewMode.LIST -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.entries, key = { it.id }) { entry ->
                                BrowseFileListRow(
                                    entry = entry,
                                    isSelected = state.selectedIds.contains(entry.id),
                                    isSelectionMode = state.selectedIds.isNotEmpty(),
                                    isStarred = state.starredIds.contains(entry.id),
                                    onClick = { onOpenEntry(entry) },
                                    onLongClick = { onToggleSelection(entry.id) },
                                    onToggleStar = { onToggleStar(entry) },
                                    onProperties = { onOpenProperties(entry) },
                                    onRename = { renameTarget = entry },
                                    onDuplicate = { onDuplicateEntry(entry) },
                                    onCopy = { onStageClipboard(ClipboardAction.COPY, listOf(entry)) },
                                    onMove = { onStageClipboard(ClipboardAction.MOVE, listOf(entry)) },
                                    onZip = { zipTargets = listOf(entry) },
                                    onExtract = { onExtractZip(entry) },
                                    onAddToCollection = { onAddToCollection(listOf(entry)) },
                                    onLockVault = { onLockInVault(listOf(entry)) },
                                    onShare = { onShareEntries(listOf(entry)) },
                                    onDelete = { trashTargets = listOf(entry) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                    else -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val columns = when {
                                maxWidth >= 840.dp -> 4
                                maxWidth >= 560.dp -> 3
                                else -> 2
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.testTag("browse_grid_list")
                            ) {
                                gridItems(state.entries, key = { it.id }) { entry ->
                                    FileGridItem(
                                        entry = entry,
                                        isSelected = state.selectedIds.contains(entry.id),
                                        isStarred = state.starredIds.contains(entry.id),
                                        onClick = { onOpenEntry(entry) },
                                        onLongClick = { onToggleSelection(entry.id) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // FAB omitted on multi-select? Keep FAB accessible when not selecting
        if (state.selectedIds.isEmpty()) {
            // Note: Main persistent FAB is also rendered by FolioApp scaffold or here.
            // Keeping Browse's FAB testTag here if rendered locally; let's render Browse FAB at bottomEnd cleanly.
            // Wait: if FolioApp renders the shared FolioFab on Home & Browse, we avoid duplicate FABs!
            // Let's keep BrowseScreen self-contained or expose onOpenCreateSheet?
            // Keeping CreateSheet inside BrowseScreen or wiring FolioFab via FolioApp:
            // Let's keep FolioFab in BrowseScreen when standalone AND pass a trigger if needed, OR simply render FolioFab right here on BrowseScreen (and on HomeScreen in FolioApp).
            com.example.ui.components.FolioFab(
                onClick = { showCreateSheet = true },
                testTag = "browse_create_fab",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 16.dp)
            )
        }
    }

    if (showCreateSheet) {
        CreateOrImportBottomSheet(
            onDismiss = { showCreateSheet = false },
            onNewFolder = {
                showCreateSheet = false
                showNewFolderDialog = true
            },
            onNewFile = {
                showCreateSheet = false
                showNewFileDialog = true
            },
            onImportMedia = {
                showCreateSheet = false
                onImportMediaRequest()
            },
            onImportDocuments = {
                showCreateSheet = false
                onImportDocumentsRequest()
            },
            onMountFolder = {
                showCreateSheet = false
                onMountFolderRequest()
            }
        )
    }

    if (showNewFolderDialog) {
        NewFolderDialog(
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                showNewFolderDialog = false
                onCreateFolder(name)
            }
        )
    }

    if (showNewFileDialog) {
        NewFileDialog(
            onDismiss = { showNewFileDialog = false },
            onConfirm = { name, content ->
                showNewFileDialog = false
                onCreateFile(name, content)
            }
        )
    }

    renameTarget?.let { target ->
        RenameDialog(
            initialName = target.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                renameTarget = null
                onRenameEntry(target, newName)
            }
        )
    }

    zipTargets?.let { targets ->
        CreateZipDialog(
            itemCount = targets.size,
            onDismiss = { zipTargets = null },
            onConfirm = { name ->
                zipTargets = null
                onCreateZip(targets, name)
            }
        )
    }

    trashTargets?.let { targets ->
        ConfirmTrashDialog(
            count = targets.size,
            hasSafItems = targets.any { it.isSaf },
            onDismiss = { trashTargets = null },
            onConfirm = {
                trashTargets = null
                onMoveToTrash(targets)
            }
        )
    }
}

@Composable
private fun BrowseFileListRow(
    entry: FileEntry,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isStarred: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleStar: () -> Unit,
    onProperties: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onZip: () -> Unit,
    onExtract: () -> Unit,
    onAddToCollection: () -> Unit,
    onLockVault: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    var menuExpanded by remember { mutableStateOf(false) }

    FileRow(
        entry = entry,
        tileSize = 40.dp,
        isSelected = isSelected,
        isSelectionMode = isSelectionMode,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.testTag("file_row_${entry.name}"),
        trailingContent = {
            IconButton(
                onClick = onToggleStar,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (isStarred) "Unstar" else "Star",
                    tint = if (isStarred) FolderAccent else colors.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("more_menu_${entry.name}")
                ) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "More actions for ${entry.name}",
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Inspect & Checksums") },
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onProperties()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    if (!entry.isSaf) {
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Rounded.FileCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Copy") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCopy()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Move") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onMove()
                        }
                    )
                    if (entry.extension.equals("zip", ignoreCase = true)) {
                        DropdownMenuItem(
                            text = { Text("Extract Here") },
                            leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onExtract()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Compress to ZIP") },
                            leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onZip()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Add to Collection") },
                        leadingIcon = { Icon(Icons.Rounded.Bookmarks, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddToCollection()
                        }
                    )
                    if (!entry.isDirectory) {
                        DropdownMenuItem(
                            text = { Text("Lock in Safe Vault") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onLockVault()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (entry.isSaf) "Delete" else "Move to Trash",
                                color = colors.danger
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = colors.danger
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun EmptyFolderCard(
    isFiltered: Boolean,
    isWorkspaceRoot: Boolean,
    onClearFilters: () -> Unit,
    onCreateFolder: () -> Unit,
    onMountFolder: () -> Unit,
    onImportMedia: () -> Unit,
    onGenerateStarterKit: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = cardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .folioShadow(cardShape, FolioElevation.Medium)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.accentContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = colors.accentContent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Text(
                    text = if (isFiltered) "No matching files" else "This folder is empty",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Text(
                    text = if (isFiltered) {
                        "Try clearing your search query or category filter."
                    } else {
                        "Create files and folders here, import photos or documents, or mount any device folder via Storage Access Framework."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )

                if (isFiltered) {
                    Button(onClick = onClearFilters, shape = CircleShape) {
                        Text("Clear Filters")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onCreateFolder,
                            shape = CircleShape,
                            modifier = Modifier.testTag("empty_new_folder_button")
                        ) {
                            Text("New Folder")
                        }
                        OutlinedButton(
                            onClick = onImportMedia,
                            shape = CircleShape,
                            modifier = Modifier.testTag("empty_import_media_button")
                        ) {
                            Text("Import Media")
                        }
                    }
                    OutlinedButton(
                        onClick = onMountFolder,
                        shape = CircleShape,
                        modifier = Modifier.testTag("empty_mount_folder_button")
                    ) {
                        Text("Mount Folder")
                    }
                    if (isWorkspaceRoot) {
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 4.dp))
                        Button(
                            onClick = onGenerateStarterKit,
                            shape = CircleShape,
                            modifier = Modifier.testTag("generate_starter_kit_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Populate Explorer Starter Kit")
                        }
                    }
                }
            }
        }
    }
}
