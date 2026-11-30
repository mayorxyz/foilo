package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.model.StorageOverview
import com.example.ui.theme.AppsAccent
import com.example.ui.theme.DocumentAccent
import com.example.ui.theme.FolderAccent
import com.example.ui.theme.FolderContainerLight
import com.example.ui.theme.FolioSectionLabelStyle
import com.example.ui.theme.FolioTheme
import com.example.ui.theme.ImageAccent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OtherAccent
import com.example.ui.theme.OtherContainerLight
import com.example.ui.theme.VideoAccent
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTestTag: String? = null
) {
    val colors = MaterialTheme.folioColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = FolioSectionLabelStyle,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                color = colors.accentContent,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onActionClick)
                    .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun StorageCard(
    overview: StorageOverview,
    onCategoryClick: (FileCategory) -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)

    val usedBytes = overview.deviceUsedBytes.coerceAtLeast(0L)
    val totalBytes = overview.deviceTotalBytes.coerceAtLeast(1L)
    val usedPct = if (overview.deviceTotalBytes > 0L) {
        ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else 0

    // Real breakdown weights from workspace categories + remainder of device used as System/Other
    val mediaBytes = (overview.categoryBreakdown[FileCategory.IMAGE] ?: 0L).coerceAtLeast(0L)
    val videoBytes = (overview.categoryBreakdown[FileCategory.VIDEO] ?: 0L).coerceAtLeast(0L)
    val appsBytes = (overview.categoryBreakdown[FileCategory.APPS] ?: 0L).coerceAtLeast(0L)
    val docsBytes = ((overview.categoryBreakdown[FileCategory.DOCUMENT] ?: 0L) +
        (overview.categoryBreakdown[FileCategory.CODE] ?: 0L)).coerceAtLeast(0L)
    val trackedSum = mediaBytes + videoBytes + appsBytes + docsBytes
    val otherBytes = (overview.deviceUsedBytes - trackedSum)
        .coerceAtLeast(overview.categoryBreakdown[FileCategory.OTHER] ?: 0L)
        .coerceAtLeast(0L)
    val segmentTotal = (trackedSum + otherBytes).coerceAtLeast(1L).toFloat()

    val animEnabled = rememberAnimationsEnabled()
    val segSpring = spring<Float>(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)

    val mediaFrac by animateFloatAsState(
        targetValue = (mediaBytes / segmentTotal).coerceAtLeast(if (mediaBytes > 0L) 0.04f else 0.02f),
        animationSpec = segSpring,
        label = "media_seg"
    )
    val videoFrac by animateFloatAsState(
        targetValue = (videoBytes / segmentTotal).coerceAtLeast(if (videoBytes > 0L) 0.04f else 0.02f),
        animationSpec = segSpring,
        label = "video_seg"
    )
    val appsFrac by animateFloatAsState(
        targetValue = (appsBytes / segmentTotal).coerceAtLeast(if (appsBytes > 0L) 0.04f else 0.02f),
        animationSpec = segSpring,
        label = "apps_seg"
    )
    val docsFrac by animateFloatAsState(
        targetValue = (docsBytes / segmentTotal).coerceAtLeast(if (docsBytes > 0L) 0.04f else 0.02f),
        animationSpec = segSpring,
        label = "docs_seg"
    )
    val otherFrac by animateFloatAsState(
        targetValue = (otherBytes / segmentTotal).coerceAtLeast(0.06f),
        animationSpec = segSpring,
        label = "other_seg"
    )

    TiltCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_storage_card")
    ) {
        Surface(
            shape = cardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .folioShadow(cardShape, FolioElevation.Medium)
                .clip(cardShape)
                .clickable(onClick = onCardClick)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.total_storage_label).uppercase(),
                            style = FolioSectionLabelStyle.copy(fontSize = 11.sp),
                            color = colors.muted
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = FileFormatters.formatBytes(usedBytes),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "/ ${FileFormatters.formatBytes(overview.deviceTotalBytes)}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.muted,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.successContainer,
                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "$usedPct% Used",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.success,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // 5-segment animated storage bar (12.dp height)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceLow)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val mWeight = if (animEnabled) mediaFrac else (mediaBytes / segmentTotal).coerceAtLeast(0.02f)
                    val vWeight = if (animEnabled) videoFrac else (videoBytes / segmentTotal).coerceAtLeast(0.02f)
                    val aWeight = if (animEnabled) appsFrac else (appsBytes / segmentTotal).coerceAtLeast(0.02f)
                    val dWeight = if (animEnabled) docsFrac else (docsBytes / segmentTotal).coerceAtLeast(0.02f)
                    val oWeight = if (animEnabled) otherFrac else (otherBytes / segmentTotal).coerceAtLeast(0.06f)

                    StorageSegment(
                        weight = mWeight,
                        color = ImageAccent,
                        shape = RoundedCornerShape(topStart = 99.dp, bottomStart = 99.dp),
                        label = "Media",
                        onClick = { onCategoryClick(FileCategory.IMAGE) }
                    )
                    StorageSegment(
                        weight = vWeight,
                        color = VideoAccent,
                        shape = RoundedCornerShape(2.dp),
                        label = "Video",
                        onClick = { onCategoryClick(FileCategory.VIDEO) }
                    )
                    StorageSegment(
                        weight = aWeight,
                        color = AppsAccent,
                        shape = RoundedCornerShape(2.dp),
                        label = "Apps",
                        onClick = { onCategoryClick(FileCategory.APPS) }
                    )
                    StorageSegment(
                        weight = dWeight,
                        color = DocumentAccent,
                        shape = RoundedCornerShape(2.dp),
                        label = "Docs",
                        onClick = { onCategoryClick(FileCategory.DOCUMENT) }
                    )
                    StorageSegment(
                        weight = oWeight,
                        color = OtherAccent,
                        shape = RoundedCornerShape(topEnd = 99.dp, bottomEnd = 99.dp),
                        label = "Other",
                        onClick = { onCategoryClick(FileCategory.OTHER) }
                    )
                }

                // 4-column legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StorageLegendDot("Media", ImageAccent, Modifier.weight(1f)) {
                        onCategoryClick(FileCategory.IMAGE)
                    }
                    StorageLegendDot("Video", VideoAccent, Modifier.weight(1f)) {
                        onCategoryClick(FileCategory.VIDEO)
                    }
                    StorageLegendDot("Apps", AppsAccent, Modifier.weight(1f)) {
                        onCategoryClick(FileCategory.APPS)
                    }
                    StorageLegendDot("Docs", DocumentAccent, Modifier.weight(1f)) {
                        onCategoryClick(FileCategory.DOCUMENT)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.StorageSegment(
    weight: Float,
    color: Color,
    shape: RoundedCornerShape,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(weight.coerceAtLeast(0.01f))
            .fillMaxHeight()
            .clip(shape)
            .background(color)
            .semantics { contentDescription = "Filter $label storage" }
            .clickable(onClick = onClick)
    )
}

@Composable
private fun StorageLegendDot(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun QuickAccessRow(
    onRecentClick: () -> Unit,
    onStarredClick: () -> Unit,
    onCollectionsClick: () -> Unit,
    onVaultClick: () -> Unit,
    onTrashClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickAccessPill(
            label = stringResource(R.string.quick_recent),
            icon = Icons.Outlined.History,
            iconTint = colors.accentContent,
            badgeContainer = colors.accentContainer,
            onClick = onRecentClick,
            testTag = "quick_recent"
        )
        QuickAccessPill(
            label = stringResource(R.string.quick_starred),
            icon = Icons.Rounded.Star,
            iconTint = FolderAccent,
            badgeContainer = if (colors.isDark) FolderAccent.copy(alpha = 0.18f) else FolderContainerLight,
            onClick = onStarredClick,
            testTag = "quick_starred"
        )
        QuickAccessPill(
            label = stringResource(R.string.quick_collections),
            icon = Icons.Outlined.Bookmarks,
            iconTint = colors.violet,
            badgeContainer = colors.violetContainer,
            onClick = onCollectionsClick,
            testTag = "quick_collections"
        )
        QuickAccessPill(
            label = stringResource(R.string.quick_vault),
            icon = Icons.Outlined.Lock,
            iconTint = colors.danger,
            badgeContainer = colors.dangerContainer,
            onClick = onVaultClick,
            testTag = "quick_vault"
        )
        QuickAccessPill(
            label = stringResource(R.string.quick_trash),
            icon = Icons.Outlined.DeleteOutline,
            iconTint = OtherAccent,
            badgeContainer = if (colors.isDark) OtherAccent.copy(alpha = 0.18f) else OtherContainerLight,
            onClick = onTrashClick,
            testTag = "quick_trash"
        )
    }
}

@Composable
private fun QuickAccessPill(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    badgeContainer: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = MaterialTheme.folioColors
    val pillShape = RoundedCornerShape(20.dp)
    Surface(
        shape = pillShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .pressScale(0.95f)
            .folioShadow(pillShape, FolioElevation.Small)
            .clip(pillShape)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CategoryCard(
    title: String,
    subtitle: String,
    metricText: String,
    category: FileCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)

    TiltCard(modifier = modifier) {
        Surface(
            shape = cardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .folioShadow(cardShape, FolioElevation.Small)
                .clip(cardShape)
                .clickable(onClick = onClick)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    LayeredFileTile(category = category, size = 40.dp)
                    Text(
                        text = metricText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                        maxLines = 1
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileRow(
    entry: FileEntry,
    modifier: Modifier = Modifier,
    tileSize: Dp = 40.dp,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    subtitleOverride: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    val colors = MaterialTheme.folioColors
    val rowShape = RoundedCornerShape(20.dp)

    Surface(
        shape = rowShape,
        color = if (isSelected) colors.accentContainer.copy(alpha = 0.55f) else colors.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) colors.accent else colors.border
        ),
        modifier = modifier
            .fillMaxWidth()
            .pressScale(0.98f)
            .folioShadow(rowShape, FolioElevation.Small)
            .clip(rowShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) colors.accentContent else colors.muted,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
            FileThumbnailBadge(entry = entry, size = tileSize)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val meta = subtitleOverride ?: if (entry.isDirectory) {
                    val countText = entry.childCount?.let { "$it item(s) • " } ?: "Folder • "
                    "$countText${FileFormatters.formatShortDate(entry.lastModifiedMillis)}"
                } else {
                    "${FileFormatters.formatBytes(entry.sizeBytes)} • ${FileFormatters.formatShortDate(entry.lastModifiedMillis)}"
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailingContent()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileGridItem(
    entry: FileEntry,
    isSelected: Boolean,
    isStarred: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    val cardShape = RoundedCornerShape(26.dp)

    TiltCard(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = cardShape,
            color = if (isSelected) colors.accentContainer.copy(alpha = 0.55f) else colors.surface,
            border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.accent else colors.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .folioShadow(cardShape, FolioElevation.Small)
                .clip(cardShape)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .testTag("file_grid_${entry.name}")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    FileThumbnailBadge(entry = entry, size = 40.dp)
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = colors.accentContent,
                            modifier = Modifier.size(18.dp)
                        )
                    } else if (isStarred) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Starred",
                            tint = FolderAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (entry.isDirectory) {
                            "${entry.childCount ?: 0} items"
                        } else {
                            FileFormatters.formatBytes(entry.sizeBytes)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F9FA)
@Composable
private fun FolioCardsLightPreview() {
    FolioTheme(darkTheme = false) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StorageCard(
                overview = StorageOverview(
                    deviceTotalBytes = 128L * 1024 * 1024 * 1024,
                    deviceUsedBytes = 84L * 1024 * 1024 * 1024,
                    deviceFreeBytes = 44L * 1024 * 1024 * 1024,
                    categoryBreakdown = mapOf(
                        FileCategory.IMAGE to 26L * 1024 * 1024 * 1024,
                        FileCategory.VIDEO to 18L * 1024 * 1024 * 1024,
                        FileCategory.DOCUMENT to 4L * 1024 * 1024 * 1024
                    )
                ),
                onCategoryClick = {},
                onCardClick = {}
            )
            QuickAccessRow({}, {}, {}, {}, {})
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CategoryCard(
                    title = "All Folders",
                    subtitle = "Internal Storage",
                    metricText = "14 dirs",
                    category = FileCategory.FOLDER,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                CategoryCard(
                    title = "Documents",
                    subtitle = "PDF, DOCX, TXT",
                    metricText = "2.1 GB",
                    category = FileCategory.DOCUMENT,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
            val sampleEntry = FileEntry(
                id = "1",
                name = "ComposeArchitecture.kt",
                pathOrUri = "/workspace/ComposeArchitecture.kt",
                isDirectory = false,
                sizeBytes = 42_000L,
                lastModifiedMillis = System.currentTimeMillis(),
                mimeType = "text/x-kotlin",
                category = FileCategory.CODE,
                extension = "kt"
            )
            FileRow(entry = sampleEntry, tileSize = 36.dp, onClick = {})
            FileGridItem(entry = sampleEntry, isSelected = false, isStarred = true, onClick = {}, onLongClick = {})
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F1015)
@Composable
private fun FolioCardsDarkPreview() {
    FolioTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StorageCard(
                overview = StorageOverview(
                    deviceTotalBytes = 128L * 1024 * 1024 * 1024,
                    deviceUsedBytes = 64L * 1024 * 1024 * 1024,
                    deviceFreeBytes = 64L * 1024 * 1024 * 1024
                ),
                onCategoryClick = {},
                onCardClick = {}
            )
            CategoryCard(
                title = "Images",
                subtitle = "PNG, JPEG, RAW",
                metricText = "26.8 GB",
                category = FileCategory.IMAGE,
                onClick = {}
            )
        }
    }
}
