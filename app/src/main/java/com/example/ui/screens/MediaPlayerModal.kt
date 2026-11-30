package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.ComponentName
import android.net.Uri
import android.os.Build
import android.util.Rational
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.media.FolioPlaybackService
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.ui.components.LayeredFileTile
import com.example.ui.components.pressScale
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun MediaPlayerModal(
    entry: FileEntry,
    onMinimizeForBackground: () -> Unit,
    onCloseAndStop: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.folioColors
    val isVideo = entry.category == FileCategory.VIDEO
    val mediaUri = remember(entry) {
        if (entry.isSaf) Uri.parse(entry.pathOrUri) else Uri.fromFile(File(entry.pathOrUri))
    }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var isInPip by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }

    val stageBarColor = Color.Black.copy(alpha = 0.40f)
    val stageBorder = Color.White.copy(alpha = 0.10f)

    DisposableEffect(mediaUri) {
        val sessionToken = SessionToken(context, ComponentName(context, FolioPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        var listener: Player.Listener? = null

        future.addListener({
            val mc = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = mc
            val item = MediaItem.Builder()
                .setUri(mediaUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(entry.name)
                        .build()
                )
                .build()
            mc.setMediaItem(item)
            mc.prepare()
            mc.play()
            isPlaying = mc.isPlaying
            durationMs = mc.duration.coerceAtLeast(0L)

            val l = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    durationMs = mc.duration.coerceAtLeast(0L)
                }
            }
            listener = l
            mc.addListener(l)
        }, MoreExecutors.directExecutor())

        onDispose {
            listener?.let { controller?.removeListener(it) }
            MediaController.releaseFuture(future)
        }
    }

    LaunchedEffect(controller, isPlaying) {
        while (true) {
            controller?.let { mc ->
                currentPosMs = mc.currentPosition.coerceAtLeast(0L)
                val dur = mc.duration
                if (dur > 0L) durationMs = dur
                isPlaying = mc.isPlaying
            }
            delay(350L)
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isVideo && isPlaying) {
                onMinimizeForBackground()
            } else {
                controller?.stop()
                onCloseAndStop()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = isVideo && !isInPip
                ) {
                    controlsVisible = !controlsVisible
                }
        ) {
            // Main Media Stage
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isVideo) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                            }
                        },
                        update = { playerView ->
                            playerView.player = controller
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .padding(horizontal = 28.dp)
                            .padding(bottom = 140.dp)
                    ) {
                        LayeredFileTile(
                            category = FileCategory.AUDIO,
                            size = 112.dp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${FileFormatters.formatBytes(entry.sizeBytes)} · Audio Session",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
            }

            // Floating Translucent Top Bar
            AnimatedVisibility(
                visible = !isInPip && (controlsVisible || !isVideo),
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
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, stageBorder),
                            onClick = {
                                controller?.stop()
                                onCloseAndStop()
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("close_media_player_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close and stop playback",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (isVideo) "Video · Media3 ExoPlayer" else "Audio · Background Session",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, stageBorder),
                                onClick = { showSpeedMenu = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("media_speed_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Speed,
                                        contentDescription = "Playback speed",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "${playbackSpeed}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showSpeedMenu,
                                onDismissRequest = { showSpeedMenu = false }
                            ) {
                                listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    DropdownMenuItem(
                                        text = { Text("${spd}x") },
                                        onClick = {
                                            playbackSpeed = spd
                                            controller?.setPlaybackSpeed(spd)
                                            showSpeedMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        if (isVideo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, stageBorder),
                                onClick = {
                                    val act = context as? Activity
                                    if (act != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        isInPip = true
                                        val params = PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational(16, 9))
                                            .build()
                                        act.enterPictureInPictureMode(params)
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("enter_pip_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.PictureInPictureAlt,
                                        contentDescription = stringResource(R.string.pip_enter),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else if (!isVideo) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, stageBorder),
                                onClick = onMinimizeForBackground,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("background_audio_button")
                            ) {
                                Text(
                                    "Background",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = stageBorder)
                }
            }

            // Floating Translucent Bottom Transport Controls
            AnimatedVisibility(
                visible = !isInPip && (controlsVisible || !isVideo),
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val maxDur = durationMs.coerceAtLeast(1L).toFloat()
                        Slider(
                            value = currentPosMs.coerceAtMost(durationMs.coerceAtLeast(0L)).toFloat(),
                            onValueChange = { pos ->
                                currentPosMs = pos.toLong()
                                controller?.seekTo(currentPosMs)
                            },
                            valueRange = 0f..maxDur,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("media_seek_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = FileFormatters.formatDuration(currentPosMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = Color.White.copy(alpha = 0.75f)
                            )
                            Text(
                                text = FileFormatters.formatDuration(durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    controller?.let { mc ->
                                        mc.seekTo((mc.currentPosition - 10_000L).coerceAtLeast(0L))
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("media_rewind_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Replay10,
                                    contentDescription = "Rewind 10 seconds",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.width(24.dp))
                            Surface(
                                shape = CircleShape,
                                color = colors.accent,
                                contentColor = Color.White,
                                onClick = {
                                    controller?.let { mc ->
                                        if (mc.isPlaying) mc.pause() else mc.play()
                                    }
                                },
                                modifier = Modifier
                                    .size(62.dp)
                                    .pressScale(0.90f)
                                    .testTag("media_play_pause_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(24.dp))
                            IconButton(
                                onClick = {
                                    controller?.let { mc ->
                                        mc.seekTo(mc.currentPosition + 10_000L)
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("media_forward_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Forward10,
                                    contentDescription = "Forward 10 seconds",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
