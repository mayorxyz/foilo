package com.example.ui.components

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.collections.CollectionItemEntity
import com.example.data.collections.CollectionWithItems
import com.example.data.collections.toFileEntry
import com.example.model.FileEntry
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters

@Composable
fun AddToCollectionDialog(
    targets: List<FileEntry>,
    collections: List<CollectionWithItems>,
    onSelectCollection: (Long) -> Unit,
    onCreateAndAdd: (name: String, pinToHome: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    var showCreate by remember { mutableStateOf(collections.isEmpty()) }
    var newName by remember { mutableStateOf("") }
    var pinToHome by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = colors.surface,
        title = {
            Text(
                "Add ${targets.size} item(s) to Collection",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (collections.isNotEmpty() && !showCreate) {
                    LazyColumn(
                        modifier = Modifier.height(180.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(collections, key = { it.collection.id }) { c ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceLow.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectCollection(c.collection.id) }
                                    .testTag("pick_collection_${c.collection.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.violetContainer,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Bookmarks,
                                                contentDescription = null,
                                                tint = colors.violet,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.collection.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${c.items.size} items", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = colors.border)
                    TextButton(onClick = { showCreate = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create new collection")
                    }
                } else {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Collection name") },
                        placeholder = { Text("e.g. Tax Docs 2026") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_collection_name_input")
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinToHome, onCheckedChange = { pinToHome = it })
                        Text("Pin to Browse home", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            if (showCreate) {
                Button(
                    onClick = { if (newName.isNotBlank()) onCreateAndAdd(newName, pinToHome) },
                    enabled = newName.isNotBlank(),
                    shape = CircleShape,
                    modifier = Modifier.testTag("confirm_create_collection_button")
                ) {
                    Text("Create & Add")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CollectionEditorDialog(
    title: String,
    initialName: String = "",
    showPinOption: Boolean = true,
    onConfirm: (name: String, pinToHome: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    var name by remember(initialName) { mutableStateOf(initialName) }
    var pinToHome by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = colors.surface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Collection name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collection_editor_input")
                )
                if (showPinOption) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinToHome, onCheckedChange = { pinToHome = it })
                        Text("Pin to Browse home", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, pinToHome) },
                enabled = name.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.testTag("collection_editor_confirm")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionViewerDialog(
    collection: CollectionWithItems,
    onOpenItem: (CollectionItemEntity) -> Unit,
    onRemoveItem: (String) -> Unit,
    onTogglePin: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = colors.bg,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.bg),
                    title = {
                        Column {
                            Text(
                                collection.collection.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                "${collection.items.size} item(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close collection")
                        }
                    },
                    actions = {
                        IconButton(onClick = { onTogglePin(!collection.collection.isPinnedToHome) }) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = if (collection.collection.isPinnedToHome) "Unpin from home" else "Pin to home",
                                tint = if (collection.collection.isPinnedToHome) colors.accentContent else colors.muted
                            )
                        }
                    }
                )
            }
        ) { padding ->
            if (collection.items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Bookmarks, contentDescription = null, tint = colors.violet, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No files in this collection yet", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    items(collection.items, key = { it.entryId }) { item ->
                        val entry = remember(item) { item.toFileEntry() }
                        FileRow(
                            entry = entry,
                            tileSize = 40.dp,
                            subtitleOverride = if (item.isDirectory) "Folder" else FileFormatters.formatBytes(item.sizeBytes),
                            onClick = { onOpenItem(item) },
                            trailingContent = {
                                IconButton(onClick = { onRemoveItem(item.entryId) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove from collection",
                                        tint = colors.muted
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
