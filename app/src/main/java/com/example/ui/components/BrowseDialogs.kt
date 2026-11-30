package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FolioBottomSheetShape
import com.example.ui.theme.FolderAccent
import com.example.ui.theme.FolderContainerLight
import com.example.ui.theme.ImageAccent
import com.example.ui.theme.ImageContainerLight
import com.example.ui.theme.folioColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrImportBottomSheet(
    onDismiss: () -> Unit,
    onNewFolder: () -> Unit,
    onNewFile: () -> Unit,
    onImportMedia: () -> Unit,
    onImportDocuments: () -> Unit,
    onMountFolder: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text(
                text = "Create or Import",
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            SheetActionRow(
                title = "New Folder",
                subtitle = "Create a directory in current location",
                icon = Icons.Outlined.CreateNewFolder,
                tint = FolderAccent,
                container = if (colors.isDark) FolderAccent.copy(alpha = 0.18f) else FolderContainerLight,
                onClick = onNewFolder,
                testTag = "sheet_new_folder"
            )
            SheetActionRow(
                title = "New Text / Code File",
                subtitle = "Markdown, JSON, CSV, Kotlin, or plain text",
                icon = Icons.Outlined.NoteAdd,
                tint = colors.accentContent,
                container = colors.accentContainer,
                onClick = onNewFile,
                testTag = "sheet_new_file"
            )
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 2.dp))
            SheetActionRow(
                title = "Import Photos & Videos",
                subtitle = "Zero-permission Android Photo Picker",
                icon = Icons.Outlined.PhotoLibrary,
                tint = ImageAccent,
                container = if (colors.isDark) ImageAccent.copy(alpha = 0.18f) else ImageContainerLight,
                onClick = onImportMedia,
                testTag = "sheet_import_media"
            )
            SheetActionRow(
                title = "Import Files & Documents",
                subtitle = "Pick PDFs, archives, or docs via system picker",
                icon = Icons.Outlined.UploadFile,
                tint = colors.success,
                container = colors.successContainer,
                onClick = onImportDocuments,
                testTag = "sheet_import_docs"
            )
            SheetActionRow(
                title = "Mount Device Folder",
                subtitle = "Browse & edit Downloads, Documents, or SD card via SAF",
                icon = Icons.Outlined.FolderOpen,
                tint = colors.violet,
                container = colors.violetContainer,
                onClick = onMountFolder,
                testTag = "sheet_mount_folder"
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = MaterialTheme.folioColors
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = colors.surfaceLow.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(0.98f)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = container,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.muted)
            }
        }
    }
}

@Composable
fun NewFolderDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = MaterialTheme.folioColors
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = colors.surface,
        title = { Text("New Folder", style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Folder name") },
                placeholder = { Text("e.g. Invoices") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_folder_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name) },
                enabled = name.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.testTag("confirm_new_folder_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NewFileDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, content: String) -> Unit
) {
    val colors = MaterialTheme.folioColors
    val extensions = listOf(".md", ".txt", ".json", ".csv", ".kt")
    var selectedExt by remember { mutableStateOf(".md") }
    var fileName by remember { mutableStateOf("notes") }
    var content by remember { mutableStateOf("# Notes\n\n") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = colors.surface,
        title = { Text("New File", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    extensions.forEach { ext ->
                        FilterChip(
                            selected = selectedExt == ext,
                            onClick = {
                                selectedExt = ext
                                content = when (ext) {
                                    ".json" -> "{\n  \"key\": \"value\"\n}\n"
                                    ".csv" -> "ColumnA,ColumnB\nvalue1,value2\n"
                                    ".kt" -> "package sample\n\nfun main() {\n    println(\"Hello Folio\")\n}\n"
                                    ".md" -> "# Title\n\n"
                                    else -> ""
                                }
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentContainer,
                                selectedLabelColor = colors.accentContent
                            ),
                            label = { Text(ext) }
                        )
                    }
                }
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("File name") },
                    suffix = { Text(selectedExt) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_file_name_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Initial content") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 180.dp)
                        .testTag("new_file_content_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = fileName.trim()
                    if (trimmed.isNotEmpty()) {
                        val finalName = if (trimmed.contains('.')) trimmed else "$trimmed$selectedExt"
                        onConfirm(finalName, content)
                    }
                },
                enabled = fileName.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.testTag("confirm_new_file_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RenameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = MaterialTheme.folioColors
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = colors.surface,
        title = { Text("Rename", style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("New name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name) },
                enabled = name.isNotBlank() && name != initialName,
                shape = CircleShape,
                modifier = Modifier.testTag("confirm_rename_button")
            ) {
                Text("Rename")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CreateZipDialog(
    itemCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = MaterialTheme.folioColors
    var archiveName by remember { mutableStateOf("archive_${System.currentTimeMillis() / 1000}") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = colors.surface,
        title = { Text("Compress to ZIP", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Compressing $itemCount selected item(s) into a standard DEFLATE .zip archive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
                OutlinedTextField(
                    value = archiveName,
                    onValueChange = { archiveName = it },
                    label = { Text("Archive name") },
                    suffix = { Text(".zip") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zip_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (archiveName.isNotBlank()) onConfirm(archiveName) },
                enabled = archiveName.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.testTag("confirm_zip_button")
            ) {
                Text("Compress")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ConfirmTrashDialog(
    count: Int,
    hasSafItems: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = colors.surface,
        title = {
            Text(
                if (hasSafItems) "Delete Selected?" else "Move to Trash?",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                if (hasSafItems) {
                    "$count item(s) selected. External mounted SAF items are deleted immediately, while Workspace items move to Trash."
                } else {
                    "Move $count selected item(s) to the Trash bin? You can restore or permanently delete them later from Clean."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(if (hasSafItems) "Delete" else "Move to Trash")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
