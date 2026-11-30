package com.example.ui.screens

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.model.RecentActivity
import com.example.ui.FolioUiState
import com.example.ui.components.CategoryCard
import com.example.ui.components.FileRow
import com.example.ui.components.FolioElevation
import com.example.ui.components.LayeredFileTile
import com.example.ui.components.QuickAccessRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StorageCard
import com.example.ui.components.folioShadow
import com.example.ui.components.pressScale
import com.example.ui.components.rememberAnimationsEnabled
import com.example.ui.theme.FolderAccent
import com.example.ui.theme.FolioBottomSheetShape
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters
import java.io.File

private enum class HomeQuickSheet {
    RECENT,
    STARRED,
    COLLECTIONS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: FolioUiState,
    onNavigateToBrowse: (FileCategory?) -> Unit,
    onNavigateToClean: (initialTab: Int) -> Unit,
    onNavigateToVault: () -> Unit,
    onNavigateToTools: () -> Unit,
    onOpenPath: (pathOrUri: String, isSaf: Boolean) -> Unit,
    onOpenEntry: (FileEntry) -> Unit,
    onOpenProperties: (FileEntry) -> Unit,
    onOpenCollection: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    val listState = rememberLazyListState()
    val animationsEnabled = rememberAnimationsEnabled()
    var activeQuickSheet by remember { mutableStateOf<HomeQuickSheet?>(null) }

    val overview = state.storageOverview
    val breakdown = overview.categoryBreakdown

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        // Minimal Tactile Header (no greeting)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accent,
                    modifier = Modifier
                        .size(38.dp)
                        .folioShadow(RoundedCornerShape(14.dp), FolioElevation.Small)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.muted
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .size(40.dp)
                        .pressScale(0.92f)
                        .clip(CircleShape)
                        .clickable { onNavigateToBrowse(null) }
                        .minimumInteractiveComponentSize()
                        .testTag("home_search_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search files",
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.accentContainer,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(40.dp)
                        .pressScale(0.92f)
                        .clip(CircleShape)
                        .clickable(onClick = onNavigateToTools)
                        .minimumInteractiveComponentSize()
                        .testTag("home_tools_shortcut_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Tools and settings",
                            tint = colors.accentContent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_lazy_list")
        ) {
            // 3D Tactile Storage Card with subtle scroll parallax (~0.6x)
            item(key = "home_storage_card") {
                StorageCard(
                    overview = overview,
                    onCategoryClick = { cat -> onNavigateToBrowse(cat) },
                    onCardClick = { onNavigateToClean(0) },
                    modifier = Modifier.graphicsLayer {
                        if (animationsEnabled && listState.firstVisibleItemIndex == 0) {
                            translationY = listState.firstVisibleItemScrollOffset * 0.35f
                        }
                    }
                )
            }

            // Horizontal Quick Access Pills
            item(key = "home_quick_access") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = stringResource(R.string.quick_access_label))
                    QuickAccessRow(
                        onRecentClick = { activeQuickSheet = HomeQuickSheet.RECENT },
                        onStarredClick = { activeQuickSheet = HomeQuickSheet.STARRED },
                        onCollectionsClick = { activeQuickSheet = HomeQuickSheet.COLLECTIONS },
                        onVaultClick = onNavigateToVault,
                        onTrashClick = { onNavigateToClean(6) }
                    )
                }
            }

            // 2-Column Tactile Category Grid
            item(key = "home_categories") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.categories_label),
                        actionLabel = "${FileCategory.entries.size - 1} categories",
                        onActionClick = { onNavigateToBrowse(null) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryCard(
                            title = "All Folders",
                            subtitle = state.currentRoot.label,
                            metricText = "${overview.folderCount} dirs",
                            category = FileCategory.FOLDER,
                            onClick = { onNavigateToBrowse(FileCategory.FOLDER) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_cat_folder"
                        )
                        CategoryCard(
                            title = "Documents",
                            subtitle = "PDF, DOCX, TXT",
                            metricText = FileFormatters.formatBytes(breakdown[FileCategory.DOCUMENT] ?: 0L),
                            category = FileCategory.DOCUMENT,
                            onClick = { onNavigateToBrowse(FileCategory.DOCUMENT) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_cat_document"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryCard(
                            title = "Images",
                            subtitle = "PNG, JPEG, WEBP",
                            metricText = FileFormatters.formatBytes(breakdown[FileCategory.IMAGE] ?: 0L),
                            category = FileCategory.IMAGE,
                            onClick = { onNavigateToBrowse(FileCategory.IMAGE) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_cat_image"
                        )
                        CategoryCard(
                            title = "Video",
                            subtitle = "MP4, MKV, MOV",
                            metricText = FileFormatters.formatBytes(breakdown[FileCategory.VIDEO] ?: 0L),
                            category = FileCategory.VIDEO,
                            onClick = { onNavigateToBrowse(FileCategory.VIDEO) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_cat_video"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryCard(
                            title = "Audio",
                            subtitle = "FLAC, MP3, M4A",
                            metricText = FileFormatters.formatBytes(breakdown[FileCategory.AUDIO] ?: 0L),
                            category = FileCategory.AUDIO,
                            onClick = { onNavigateToBrowse(FileCategory.AUDIO) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_cat_audio"
                        )
                        CategoryCard(
                            title = "Code",
                            subtitle = "KT, JSON, XML",
                            metricText = FileFormatters.formatBytes(breakdown[FileCategory.CODE] ?: 0L),
                            category = FileCategory.CODE,
                            onClick = { onNavigateToBrowse(FileCategory.CODE) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_cat_code"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryCard(
                            title = "Archives",
                            subtitle = "ZIP, TAR, 7Z",
                            metricText = FileFormatters.formatBytes(breakdown[FileCategory.ARCHIVE] ?: 0L),
                            category = FileCategory.ARCHIVE,
                            onClick = { onNavigateToBrowse(FileCategory.ARCHIVE) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_cat_archive"
                        )
                        CategoryCard(
                            title = "Apps",
                            subtitle = "APK packages",
                            metricText = FileFormatters.formatBytes(breakdown[FileCategory.APPS] ?: 0L),
                            category = FileCategory.APPS,
                            onClick = { onNavigateToBrowse(FileCategory.APPS) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_cat_apps"
                        )
                    }
                }
            }

            // Recent Activity Section
            item(key = "home_recent_header") {
                SectionHeader(
                    title = stringResource(R.string.recent_activity_label),
                    actionLabel = stringResource(R.string.view_all_label),
                    onActionClick = { onNavigateToBrowse(null) },
                    actionTestTag = "home_recent_view_all"
                )
            }

            if (state.recentActivities.isNotEmpty()) {
                items(
                    items = state.recentActivities.take(5),
                    key = { "home_recent_${it.id}_${it.timestampMillis}" }
                ) { activity ->
                    HomeRecentActivityRow(
                        activity = activity,
                        onClick = { onOpenPath(activity.pathOrUri, activity.isSaf) }
                    )
                }
            } else if (state.entries.isNotEmpty()) {
                items(
                    items = state.entries.take(5),
                    key = { "home_entry_${it.id}" }
                ) { entry ->
                    FileRow(
                        entry = entry,
                        tileSize = 36.dp,
                        onClick = { onOpenEntry(entry) },
                        trailingContent = {
                            IconButton(
                                onClick = { onOpenProperties(entry) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Properties for ${entry.name}",
                                    tint = colors.muted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                }
            } else {
                item(key = "home_empty_recent") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Files you open, create, or import appear here for instant access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }

    // Quick Access Sheets
    activeQuickSheet?.let { sheet ->
        ModalBottomSheet(
            onDismissRequest = { activeQuickSheet = null },
            shape = FolioBottomSheetShape,
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (sheet) {
                    HomeQuickSheet.RECENT -> {
                        Text("Recent Activity", style = MaterialTheme.typography.titleLarge)
                        if (state.recentActivities.isEmpty()) {
                            Text(
                                "No recent file actions yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted
                            )
                        } else {
                            state.recentActivities.take(10).forEach { act ->
                                HomeRecentActivityRow(
                                    activity = act,
                                    onClick = {
                                        activeQuickSheet = null
                                        onOpenPath(act.pathOrUri, act.isSaf)
                                    }
                                )
                            }
                        }
                    }

                    HomeQuickSheet.STARRED -> {
                        Text("Starred Items (${state.starredIds.size})", style = MaterialTheme.typography.titleLarge)
                        if (state.starredIds.isEmpty()) {
                            Text(
                                "Tap the star icon on any file or folder in Browse to bookmark it here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted
                            )
                        } else {
                            state.starredIds.take(12).forEach { id ->
                                val isSaf = id.startsWith("content://")
                                val label = if (isSaf) id.substringAfterLast("%2F").substringAfterLast('/') else File(id).name
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surfaceLow.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            activeQuickSheet = null
                                            onOpenPath(id, isSaf)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = FolderAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                label.ifBlank { id },
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                id,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.muted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeQuickSheet.COLLECTIONS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Collections (${state.collections.size})", style = MaterialTheme.typography.titleLarge)
                            TextButton(
                                onClick = {
                                    activeQuickSheet = null
                                    onNavigateToTools()
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Manage")
                            }
                        }
                        if (state.collections.isEmpty()) {
                            Text(
                                "Group files and folders into named Collections from Browse or Tools.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted
                            )
                        } else {
                            state.collections.forEach { col ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surfaceLow.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            activeQuickSheet = null
                                            onOpenCollection(col.collection.id)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.violetContainer,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Outlined.Bookmarks,
                                                    contentDescription = null,
                                                    tint = colors.violet,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(col.collection.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${col.items.size} item(s)" + if (col.collection.isPinnedToHome) " • Pinned" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.muted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeRecentActivityRow(
    activity: RecentActivity,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    val rowShape = RoundedCornerShape(20.dp)
    Surface(
        shape = rowShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(0.98f)
            .folioShadow(rowShape, FolioElevation.Small)
            .clip(rowShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LayeredFileTile(category = activity.category, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${activity.action} • ${FileFormatters.formatTimestamp(activity.timestampMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
