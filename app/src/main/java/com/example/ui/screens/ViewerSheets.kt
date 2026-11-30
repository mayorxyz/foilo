package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BatchRenamePreview
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.ui.PropertiesState
import com.example.ui.TextViewerState
import com.example.ui.ZipViewerState
import com.example.ui.components.LayeredFileTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.pressScale
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.FolioBottomSheetShape
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File

@Composable
fun TextViewerModal(
    state: TextViewerState,
    onToggleEdit: () -> Unit,
    onUpdateContent: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    var controlsVisible by remember { mutableStateOf(true) }
    val lines = remember(state.content) { state.content.lines() }
    val words = remember(state.content) {
        state.content.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }
    val stageBarColor = Color.Black.copy(alpha = 0.40f)
    val stageBorder = Color.White.copy(alpha = 0.10f)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !state.isEditing
                ) {
                    controlsVisible = !controlsVisible
                }
        ) {
            // Code / Editor Container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(
                        top = if (controlsVisible || state.isEditing) 76.dp else 16.dp,
                        bottom = if (controlsVisible || state.isEditing) 64.dp else 16.dp,
                        start = 12.dp,
                        end = 12.dp
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.60f))
            ) {
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (state.isEditing) {
                        BasicTextField(
                            value = state.content,
                            onValueChange = onUpdateContent,
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = Color(0xFFE5E7EB)
                            ),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                                .verticalScroll(rememberScrollState())
                                .testTag("text_editor_field")
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(lines.size) { index ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 1.5.dp)
                                ) {
                                    Text(
                                        text = (index + 1).toString().padStart(3, ' '),
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier.width(34.dp)
                                    )
                                    Text(
                                        text = lines[index],
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.5.sp,
                                            lineHeight = 18.sp,
                                            color = Color(0xFFE5E7EB)
                                        ),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Translucent Top Bar
            AnimatedVisibility(
                visible = controlsVisible || state.isEditing,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(stageBarColor)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, stageBorder),
                            onClick = onClose,
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("close_text_viewer_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close viewer",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.entry.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${state.entry.mimeType} · ${FileFormatters.formatBytes(state.content.toByteArray().size.toLong())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (state.isEditing) {
                            Button(
                                onClick = onSave,
                                enabled = !state.isSaving,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("save_text_file_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save", fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, stageBorder),
                                onClick = onToggleEdit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_text_file_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit file",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Edit",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = stageBorder)
                }
            }

            // Floating Translucent Bottom Bar
            AnimatedVisibility(
                visible = controlsVisible || state.isEditing,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(stageBarColor)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(thickness = 1.dp, color = stageBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (state.isEditing) colors.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, stageBorder)
                        ) {
                            Text(
                                text = if (state.isEditing) "EDIT MODE" else "READ ONLY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (state.isEditing) Color(0xFFA5B4FC) else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "${lines.size} lines · $words words · ${state.content.length} chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImageViewerModal(
    entry: FileEntry,
    onMessage: (String) -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var isExtractingOcr by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    val model: Any = if (entry.isSaf) Uri.parse(entry.pathOrUri) else File(entry.pathOrUri)
    val stageBarColor = Color.Black.copy(alpha = 0.40f)
    val stageBorder = Color.White.copy(alpha = 0.10f)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    controlsVisible = !controlsVisible
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale == 1f) Offset.Zero else offset + pan
                    }
                }
        ) {
            AsyncImage(
                model = model,
                contentDescription = entry.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )

            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(stageBarColor)
                        .statusBarsPadding()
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
                                text = entry.name,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${FileFormatters.formatBytes(entry.sizeBytes)} · Pinch to zoom · Tap to hide controls",
                                color = Color.White.copy(alpha = 0.70f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, stageBorder),
                            onClick = onClose,
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("close_image_viewer_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close image",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = stageBorder)
                }
            }

            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    shape = CircleShape,
                    color = stageBarColor,
                    border = BorderStroke(1.dp, stageBorder),
                    onClick = {
                        if (isExtractingOcr) return@Surface
                        isExtractingOcr = true
                        val uri = if (entry.isSaf) Uri.parse(entry.pathOrUri) else Uri.fromFile(File(entry.pathOrUri))
                        runCatching {
                            val image = InputImage.fromFilePath(context, uri)
                            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                            recognizer.process(image)
                                .addOnSuccessListener { result ->
                                    isExtractingOcr = false
                                    val text = result.text.trim()
                                    if (text.isBlank()) {
                                        onMessage(context.getString(R.string.ocr_no_text))
                                    } else {
                                        clipboard.setText(AnnotatedString(text))
                                        onMessage(context.getString(R.string.ocr_copied, text.length))
                                    }
                                }
                                .addOnFailureListener { err ->
                                    isExtractingOcr = false
                                    onMessage("OCR failed: ${err.message}")
                                }
                        }.onFailure { err ->
                            isExtractingOcr = false
                            onMessage("Cannot read image for OCR: ${err.message}")
                        }
                    },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                        .pressScale(0.95f)
                        .minimumInteractiveComponentSize()
                        .testTag("ocr_copy_text_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isExtractingOcr) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                Icons.Rounded.TextFields,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.ocr_copy_text),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ZipViewerModal(
    state: ZipViewerState,
    onExtract: (FileEntry) -> Unit,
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
                Surface(color = colors.surface) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("close_zip_viewer_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close archive inspector")
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    state.entry.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "ZIP Archive · ${state.items.size} entries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted
                                )
                            }
                            Button(
                                onClick = { onExtract(state.entry) },
                                shape = CircleShape,
                                modifier = Modifier.testTag("extract_zip_button")
                            ) {
                                Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Extract")
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = colors.border)
                    }
                }
            }
        ) { padding ->
            if (state.isLoading) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val totalUncompressed = state.items.sumOf { it.uncompressedSize }
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "COMPRESSED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted
                                    )
                                    Text(
                                        FileFormatters.formatBytes(state.entry.sizeBytes),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = colors.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "UNCOMPRESSED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted
                                    )
                                    Text(
                                        FileFormatters.formatBytes(totalUncompressed),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = colors.accentContent
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        SectionHeader(title = "Archive Entries")
                    }
                    items(state.items) { ze ->
                        val cat = FileFormatters.categorizeFile(ze.name, "", ze.isDirectory)
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LayeredFileTile(category = cat, size = 36.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ze.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!ze.isDirectory) {
                                        Text(
                                            text = FileFormatters.formatBytes(ze.uncompressedSize),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropertiesBottomSheet(
    state: PropertiesState,
    onDismiss: () -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    val colors = MaterialTheme.folioColors
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                LayeredFileTile(
                    category = state.entry.category,
                    size = 48.dp,
                    thumbnailEntry = state.entry
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        state.entry.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        state.entry.mimeType,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                }
            }

            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 2.dp))

            PropertyRow("Size", if (state.entry.isDirectory) "${state.entry.childCount ?: 0} items" else "${FileFormatters.formatBytes(state.entry.sizeBytes)} (${state.entry.sizeBytes} bytes)")
            PropertyRow("Modified", FileFormatters.formatTimestamp(state.entry.lastModifiedMillis))
            PropertyRow("Source", if (state.entry.isSaf) "External SAF Tree" else "App Local Workspace")
            PropertyRow("Location", state.entry.pathOrUri, copyable = true) {
                clipboard.setText(AnnotatedString(state.entry.pathOrUri))
                onCopiedMessage("Copied path to clipboard")
            }

            if (!state.entry.isDirectory) {
                HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 2.dp))
                SectionHeader(title = "Integrity & Analytics")
                if (state.isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.accent
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Computing MD5 & SHA-256 digests...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                } else if (state.checksums != null) {
                    state.checksums.lineCount?.let { lines ->
                        PropertyRow("Text Stats", "$lines lines · ${state.checksums.wordCount ?: 0} words")
                    }
                    PropertyRow("MD5", state.checksums.md5, copyable = true) {
                        clipboard.setText(AnnotatedString(state.checksums.md5))
                        onCopiedMessage("Copied MD5 hash")
                    }
                    PropertyRow("SHA-256", state.checksums.sha256, copyable = true) {
                        clipboard.setText(AnnotatedString(state.checksums.sha256))
                        onCopiedMessage("Copied SHA-256 hash")
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyRow(
    label: String,
    value: String,
    copyable: Boolean = false,
    onCopy: () -> Unit = {}
) {
    val colors = MaterialTheme.folioColors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceLow.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.muted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp),
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (copyable) {
                IconButton(onClick = onCopy) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Copy $label",
                        tint = colors.accentContent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BatchRenameDialog(
    targets: List<FileEntry>,
    onPreview: (
        entries: List<FileEntry>,
        prefix: String,
        suffix: String,
        find: String,
        replace: String,
        numbering: Boolean,
        startNum: Int
    ) -> List<BatchRenamePreview>,
    onApply: (List<BatchRenamePreview>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.folioColors
    var prefix by remember { mutableStateOf("") }
    var suffix by remember { mutableStateOf("") }
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var useNumbering by remember { mutableStateOf(true) }

    val previews = remember(targets, prefix, suffix, findText, replaceText, useNumbering) {
        onPreview(targets, prefix, suffix, findText, replaceText, useNumbering, 1)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = colors.bg,
            topBar = {
                Surface(color = colors.surface) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close batch rename")
                            }
                            Text(
                                "Batch Rename (${targets.size})",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onApply(previews) },
                                shape = CircleShape,
                                modifier = Modifier.testTag("apply_batch_rename_button")
                            ) {
                                Text("Apply")
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = colors.border)
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = prefix,
                                    onValueChange = { prefix = it },
                                    label = { Text("Prefix") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.accent,
                                        unfocusedBorderColor = colors.border
                                    ),
                                    modifier = Modifier.weight(1f).testTag("batch_prefix_input")
                                )
                                OutlinedTextField(
                                    value = suffix,
                                    onValueChange = { suffix = it },
                                    label = { Text("Suffix") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.accent,
                                        unfocusedBorderColor = colors.border
                                    ),
                                    modifier = Modifier.weight(1f).testTag("batch_suffix_input")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = findText,
                                    onValueChange = { findText = it },
                                    label = { Text("Find") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.accent,
                                        unfocusedBorderColor = colors.border
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = replaceText,
                                    onValueChange = { replaceText = it },
                                    label = { Text("Replace") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.accent,
                                        unfocusedBorderColor = colors.border
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = useNumbering,
                                    onCheckedChange = { useNumbering = it }
                                )
                                Text(
                                    "Append sequential index (_001, _002, ...)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }
                }
                item {
                    SectionHeader(title = "Live Preview")
                }
                items(previews) { item ->
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = item.entry.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = colors.accentContent
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = item.newName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = JetBrainsMonoFamily
                                    ),
                                    color = colors.accentContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
