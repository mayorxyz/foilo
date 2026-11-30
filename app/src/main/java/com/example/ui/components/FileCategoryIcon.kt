package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.ui.theme.AppsAccent
import com.example.ui.theme.AppsContainerLight
import com.example.ui.theme.ArchiveAccent
import com.example.ui.theme.ArchiveContainerLight
import com.example.ui.theme.AudioAccent
import com.example.ui.theme.AudioContainerLight
import com.example.ui.theme.CodeAccent
import com.example.ui.theme.CodeContainerLight
import com.example.ui.theme.DocumentAccent
import com.example.ui.theme.DocumentContainerLight
import com.example.ui.theme.FolderAccent
import com.example.ui.theme.FolderContainerLight
import com.example.ui.theme.FolioTheme
import com.example.ui.theme.ImageAccent
import com.example.ui.theme.ImageContainerLight
import com.example.ui.theme.OtherAccent
import com.example.ui.theme.OtherContainerLight
import com.example.ui.theme.VideoAccent
import com.example.ui.theme.VideoContainerLight
import com.example.ui.theme.folioColors
import java.io.File

fun FileCategory.accentColor(): Color = when (this) {
    FileCategory.FOLDER -> FolderAccent
    FileCategory.DOCUMENT -> DocumentAccent
    FileCategory.IMAGE -> ImageAccent
    FileCategory.VIDEO -> VideoAccent
    FileCategory.AUDIO -> AudioAccent
    FileCategory.ARCHIVE -> ArchiveAccent
    FileCategory.CODE -> CodeAccent
    FileCategory.APPS -> AppsAccent
    FileCategory.OTHER -> OtherAccent
}

fun FileCategory.containerColor(isDark: Boolean): Color {
    if (isDark) return accentColor().copy(alpha = 0.18f)
    return when (this) {
        FileCategory.FOLDER -> FolderContainerLight
        FileCategory.DOCUMENT -> DocumentContainerLight
        FileCategory.IMAGE -> ImageContainerLight
        FileCategory.VIDEO -> VideoContainerLight
        FileCategory.AUDIO -> AudioContainerLight
        FileCategory.ARCHIVE -> ArchiveContainerLight
        FileCategory.CODE -> CodeContainerLight
        FileCategory.APPS -> AppsContainerLight
        FileCategory.OTHER -> OtherContainerLight
    }
}

fun FileCategory.iconVector(): ImageVector = when (this) {
    FileCategory.FOLDER -> Icons.Rounded.Folder
    FileCategory.DOCUMENT -> Icons.Outlined.Description
    FileCategory.IMAGE -> Icons.Outlined.Image
    FileCategory.VIDEO -> Icons.Outlined.Videocam
    FileCategory.AUDIO -> Icons.Outlined.AudioFile
    FileCategory.ARCHIVE -> Icons.Outlined.FolderZip
    FileCategory.CODE -> Icons.Outlined.Code
    FileCategory.APPS -> Icons.Outlined.Android
    FileCategory.OTHER -> Icons.Outlined.InsertDriveFile
}

@Composable
fun LayeredFileTile(
    category: FileCategory,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    thumbnailEntry: FileEntry? = null,
    contentDescription: String? = null
) {
    val accent = category.accentColor()
    val colors = MaterialTheme.folioColors
    val tileShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .size(size)
    ) {
        // Offset backplate (+3dp right, +3dp down, 18% category alpha)
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(tileShape)
                .background(accent.copy(alpha = 0.18f))
        )

        // Front plate (white / tilePlate in dark, 1dp category-tinted border, subtle shadow)
        Surface(
            shape = tileShape,
            color = colors.tilePlate,
            border = BorderStroke(
                width = 1.dp,
                color = accent.copy(alpha = if (colors.isDark) 0.28f else 0.22f)
            ),
            shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
            modifier = Modifier.matchParentSize()
        ) {
            if (thumbnailEntry != null &&
                thumbnailEntry.category == FileCategory.IMAGE &&
                !thumbnailEntry.isDirectory
            ) {
                val model: Any = if (thumbnailEntry.isSaf) {
                    Uri.parse(thumbnailEntry.pathOrUri)
                } else {
                    File(thumbnailEntry.pathOrUri)
                }
                AsyncImage(
                    model = model,
                    contentDescription = contentDescription ?: "${thumbnailEntry.name} thumbnail",
                    modifier = Modifier
                        .matchParentSize()
                        .clip(tileShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = category.iconVector(),
                        contentDescription = contentDescription ?: category.label,
                        tint = accent,
                        modifier = Modifier.size(size * 0.50f)
                    )
                }
            }
        }
    }
}

@Composable
fun FileThumbnailBadge(
    entry: FileEntry,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    LayeredFileTile(
        category = entry.category,
        modifier = modifier,
        size = size,
        thumbnailEntry = entry,
        contentDescription = "${entry.name} (${entry.category.label})"
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F9FA)
@Composable
private fun LayeredFileTileLightPreview() {
    FolioTheme(darkTheme = false) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LayeredFileTile(category = FileCategory.FOLDER)
            LayeredFileTile(category = FileCategory.DOCUMENT)
            LayeredFileTile(category = FileCategory.IMAGE)
            LayeredFileTile(category = FileCategory.VIDEO)
            LayeredFileTile(category = FileCategory.AUDIO)
            LayeredFileTile(category = FileCategory.CODE, size = 36.dp)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F1015)
@Composable
private fun LayeredFileTileDarkPreview() {
    FolioTheme(darkTheme = true) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LayeredFileTile(category = FileCategory.FOLDER)
            LayeredFileTile(category = FileCategory.DOCUMENT)
            LayeredFileTile(category = FileCategory.IMAGE)
            LayeredFileTile(category = FileCategory.VIDEO)
            LayeredFileTile(category = FileCategory.ARCHIVE)
            LayeredFileTile(category = FileCategory.CODE, size = 36.dp)
        }
    }
}
