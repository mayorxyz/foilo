package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BiometricVaultHelper
import com.example.model.VaultAuthMode
import com.example.model.VaultItem
import com.example.ui.FolioUiState
import com.example.ui.components.FolioElevation
import com.example.ui.components.folioShadow
import com.example.ui.components.pressScale
import com.example.ui.components.rememberAnimationsEnabled
import com.example.ui.theme.FolioBottomSheetShape
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.folioColors
import com.example.util.FileFormatters
import kotlin.math.hypot

@Composable
fun VaultScreen(
    state: FolioUiState,
    onSetupPin: (String) -> Unit,
    onUnlockPin: (String) -> Unit,
    onSetAuthMode: (VaultAuthMode) -> Unit,
    onSetupPattern: (String) -> Unit,
    onUnlockPattern: (String) -> Unit,
    onToggleBiometrics: (Boolean) -> Unit,
    onRequestBiometricUnlock: () -> Unit,
    onLockVault: () -> Unit,
    onPreviewVaultItem: (VaultItem) -> Unit,
    onUnlockVaultItem: (VaultItem) -> Unit,
    onShredVaultItem: (VaultItem) -> Unit,
    onCancelLockGate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    val context = LocalContext.current
    val biometricsSupported = remember(context) { BiometricVaultHelper.canUseStrongBiometrics(context) }

    if (!state.isVaultUnlocked) {
        VaultLockGate(
            isPinConfigured = state.isPinConfigured,
            isPatternConfigured = state.isPatternConfigured,
            authMode = state.vaultAuthMode,
            biometricEnabled = state.biometricVaultEnabled && biometricsSupported &&
                (state.isPinConfigured || state.isPatternConfigured),
            error = state.vaultError,
            onSelectAuthMode = onSetAuthMode,
            onSubmitPin = { pin ->
                if (state.isPinConfigured) onUnlockPin(pin) else onSetupPin(pin)
            },
            onSubmitPattern = { pattern ->
                if (state.isPatternConfigured) onUnlockPattern(pattern) else onSetupPattern(pattern)
            },
            onRequestBiometricUnlock = onRequestBiometricUnlock,
            onCancel = onCancelLockGate,
            modifier = modifier
        )
    } else {
        val cardShape = RoundedCornerShape(26.dp)
        val rowShape = RoundedCornerShape(20.dp)
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Safe Vault", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                    Text(
                        "AES-256-GCM encrypted storage • ${state.vaultItems.size} file(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.success
                    )
                }
                OutlinedButton(
                    onClick = onLockVault,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.testTag("lock_vault_button")
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lock")
                }
            }

            // Vault Unlock Options Card
            Surface(
                shape = cardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .folioShadow(cardShape, FolioElevation.Small)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.accentContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Fingerprint,
                                    contentDescription = "Biometric unlock",
                                    tint = colors.accentContent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Biometric Unlock", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (biometricsSupported) {
                                    "Require strong biometric Keystore auth"
                                } else {
                                    "Enroll device biometrics in Android Settings to enable"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                    }
                    Switch(
                        checked = state.biometricVaultEnabled,
                        enabled = biometricsSupported,
                        onCheckedChange = onToggleBiometrics,
                        modifier = Modifier.testTag("vault_biometric_switch")
                    )
                }
            }

            if (state.vaultItems.isEmpty()) {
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
                            .folioShadow(cardShape, FolioElevation.Small)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.successContainer,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.EnhancedEncryption,
                                        contentDescription = null,
                                        tint = colors.success,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Text("Vault is Ready", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Long-press any file in Browse or open its menu and choose \"Lock in Safe Vault\" to encrypt it with AES-256-GCM.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.vaultItems, key = { it.id }) { item ->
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
                                    color = colors.dangerContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.EnhancedEncryption,
                                            contentDescription = null,
                                            tint = colors.danger,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.originalName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${FileFormatters.formatBytes(item.sizeBytes)} • Locked ${FileFormatters.formatShortDate(item.lockedAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted
                                    )
                                }
                                IconButton(
                                    onClick = { onPreviewVaultItem(item) },
                                    modifier = Modifier.testTag("preview_vault_${item.originalName}")
                                ) {
                                    Icon(Icons.Outlined.Visibility, contentDescription = "Decrypt & preview", tint = colors.onSurface)
                                }
                                IconButton(
                                    onClick = { onUnlockVaultItem(item) },
                                    modifier = Modifier.testTag("unlock_vault_${item.originalName}")
                                ) {
                                    Icon(Icons.Outlined.LockOpen, contentDescription = "Restore to workspace", tint = colors.accentContent)
                                }
                                IconButton(
                                    onClick = { onShredVaultItem(item) },
                                    modifier = Modifier.testTag("shred_vault_${item.originalName}")
                                ) {
                                    Icon(Icons.Outlined.DeleteForever, contentDescription = "Shred permanently", tint = colors.danger)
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
private fun VaultLockGate(
    isPinConfigured: Boolean,
    isPatternConfigured: Boolean,
    authMode: VaultAuthMode,
    biometricEnabled: Boolean,
    error: String?,
    onSelectAuthMode: (VaultAuthMode) -> Unit,
    onSubmitPin: (String) -> Unit,
    onSubmitPattern: (String) -> Unit,
    onRequestBiometricUnlock: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    val animEnabled = rememberAnimationsEnabled()
    var pin by remember { mutableStateOf("") }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(error) {
        if (!error.isNullOrBlank()) {
            pin = ""
            if (animEnabled) {
                shakeOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = 380
                        (-18f) at 60
                        18f at 130
                        (-14f) at 200
                        14f at 270
                        (-6f) at 330
                        0f at 380
                    }
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = FolioBottomSheetShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.muted.copy(alpha = 0.35f))
                )

                // 48dp 16dp-radius Rose Lock Tile
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.dangerContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                val isConfigured = if (authMode == VaultAuthMode.PIN) isPinConfigured else isPatternConfigured
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isConfigured) "Secure Hardware Vault" else "Create Vault ${authMode.label}",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (!error.isNullOrBlank()) {
                            error
                        } else if (authMode == VaultAuthMode.PIN) {
                            if (isPinConfigured) "AES-256 GCM encrypted. Enter 4–6 digit PIN to unlock."
                            else "Choose a 4–6 digit PIN to protect encrypted files."
                        } else {
                            if (isPatternConfigured) "Draw your 4+ dot pattern to unlock."
                            else "Connect at least 4 dots to set a pattern lock."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = if (!error.isNullOrBlank()) colors.danger else colors.muted
                    )
                }

                // Auth Mode Pills (PIN / Pattern)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = authMode == VaultAuthMode.PIN,
                        onClick = { onSelectAuthMode(VaultAuthMode.PIN) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.surfaceLow,
                            selectedContainerColor = colors.accentContainer,
                            selectedLabelColor = colors.accentContent
                        ),
                        label = { Text("PIN") },
                        leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("vault_mode_pin")
                    )
                    FilterChip(
                        selected = authMode == VaultAuthMode.PATTERN,
                        onClick = { onSelectAuthMode(VaultAuthMode.PATTERN) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.surfaceLow,
                            selectedContainerColor = colors.accentContainer,
                            selectedLabelColor = colors.accentContent
                        ),
                        label = { Text("Pattern") },
                        leadingIcon = { Icon(Icons.Outlined.Gesture, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("vault_mode_pattern")
                    )
                }

                if (authMode == VaultAuthMode.PIN) {
                    // PIN Dots with horizontal shake on wrong PIN
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .graphicsLayer { translationX = shakeOffset.value }
                    ) {
                        val dotCount = maxOf(4, pin.length)
                        for (i in 0 until dotCount) {
                            val filled = i < pin.length
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) colors.accent else Color.Transparent)
                                    .border(
                                        width = 2.dp,
                                        color = if (filled) colors.accent else colors.muted.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    )
                            )
                        }
                        if (pin.isNotEmpty()) {
                            IconButton(
                                onClick = { pin = pin.dropLast(1) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("pin_key_backspace")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Delete digit",
                                    tint = colors.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // 3x4 Keypad (44dp high, 16dp radius surfaceLow keys, 0.90 pressScale)
                    Column(
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("CANCEL", "0", "CLEAR")
                        )
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { key ->
                                    when (key) {
                                        "CANCEL" -> {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable(onClick = onCancel)
                                                    .testTag("pin_key_cancel")
                                            ) {
                                                Text(
                                                    text = "Cancel",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colors.muted
                                                )
                                            }
                                        }
                                        "CLEAR" -> {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable { pin = "" }
                                                    .testTag("pin_key_clear")
                                            ) {
                                                Text(
                                                    text = "Clear",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colors.danger
                                                )
                                            }
                                        }
                                        else -> {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = colors.surfaceLow,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .pressScale(0.90f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable { if (pin.length < 6) pin += key }
                                                    .testTag("pin_key_$key")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = key,
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontFamily = JetBrainsMonoFamily,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = colors.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (pin.length >= 4) {
                            Button(
                                onClick = { onSubmitPin(pin) },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressScale(0.97f)
                                    .testTag("vault_unlock_button")
                            ) {
                                Text(if (isPinConfigured) "Unlock Vault" else "Set PIN & Unlock")
                            }
                        }
                    }
                } else {
                    VaultPatternPad(
                        onPatternComplete = { pattern -> onSubmitPattern(pattern) },
                        modifier = Modifier
                            .size(240.dp)
                            .testTag("vault_pattern_pad")
                    )
                }

                if (biometricEnabled) {
                    OutlinedButton(
                        onClick = onRequestBiometricUnlock,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .fillMaxWidth()
                            .testTag("vault_biometric_unlock_button")
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Unlock with Biometrics")
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultPatternPad(
    onPatternComplete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    val activeNodes = remember { mutableStateListOf<Int>() }
    var currentPointer by remember { mutableStateOf<Offset?>(null) }

    val primaryColor = colors.accent
    val containerColor = colors.accentContainer
    val outlineColor = colors.muted.copy(alpha = 0.5f)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceLow,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    fun hitNode(pos: Offset): Int? {
                        val stepX = size.width / 3f
                        val stepY = size.height / 3f
                        val hitRadius = minOf(stepX, stepY) * 0.34f
                        for (index in 0..8) {
                            val col = index % 3
                            val row = index / 3
                            val cx = stepX * (col + 0.5f)
                            val cy = stepY * (row + 0.5f)
                            if (hypot(pos.x - cx, pos.y - cy) <= hitRadius) {
                                return index
                            }
                        }
                        return null
                    }

                    detectDragGestures(
                        onDragStart = { start ->
                            activeNodes.clear()
                            currentPointer = start
                            hitNode(start)?.let { activeNodes.add(it) }
                        },
                        onDrag = { change, _ ->
                            currentPointer = change.position
                            hitNode(change.position)?.let { node ->
                                if (!activeNodes.contains(node)) {
                                    activeNodes.add(node)
                                }
                            }
                        },
                        onDragEnd = {
                            currentPointer = null
                            if (activeNodes.isNotEmpty()) {
                                val pattern = activeNodes.joinToString("-")
                                activeNodes.clear()
                                onPatternComplete(pattern)
                            }
                        },
                        onDragCancel = {
                            currentPointer = null
                            activeNodes.clear()
                        }
                    )
                }
        ) {
            val stepX = size.width / 3f
            val stepY = size.height / 3f
            fun centerFor(idx: Int): Offset {
                val col = idx % 3
                val row = idx / 3
                return Offset(stepX * (col + 0.5f), stepY * (row + 0.5f))
            }

            if (activeNodes.size >= 2) {
                for (i in 0 until activeNodes.lastIndex) {
                    drawLine(
                        color = primaryColor,
                        start = centerFor(activeNodes[i]),
                        end = centerFor(activeNodes[i + 1]),
                        strokeWidth = 8f,
                        cap = StrokeCap.Round
                    )
                }
            }
            val pointer = currentPointer
            if (activeNodes.isNotEmpty() && pointer != null) {
                drawLine(
                    color = primaryColor.copy(alpha = 0.5f),
                    start = centerFor(activeNodes.last()),
                    end = pointer,
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }

            for (i in 0..8) {
                val center = centerFor(i)
                val selected = activeNodes.contains(i)
                if (selected) {
                    drawCircle(
                        color = containerColor,
                        radius = 28f,
                        center = center
                    )
                }
                drawCircle(
                    color = if (selected) primaryColor else outlineColor,
                    radius = if (selected) 12f else 9f,
                    center = center
                )
            }
        }
    }
}
