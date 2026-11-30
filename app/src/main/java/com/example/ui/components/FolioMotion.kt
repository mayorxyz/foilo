package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ShadowSlate
import com.example.ui.theme.folioColors
import kotlinx.coroutines.launch

enum class FolioElevation {
    None,
    Small,
    Medium,
    Fab
}

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
}

@Composable
fun Modifier.folioShadow(
    shape: Shape,
    elevation: FolioElevation,
    accentColor: Color = MaterialTheme.folioColors.accent
): Modifier {
    val isDark = MaterialTheme.folioColors.isDark
    if (isDark || elevation == FolioElevation.None) return this
    return when (elevation) {
        FolioElevation.Small -> this.shadow(
            elevation = 6.dp,
            shape = shape,
            clip = false,
            ambientColor = ShadowSlate.copy(alpha = 0.05f),
            spotColor = ShadowSlate.copy(alpha = 0.07f)
        )
        FolioElevation.Medium -> this.shadow(
            elevation = 14.dp,
            shape = shape,
            clip = false,
            ambientColor = ShadowSlate.copy(alpha = 0.07f),
            spotColor = ShadowSlate.copy(alpha = 0.10f)
        )
        FolioElevation.Fab -> this.shadow(
            elevation = 18.dp,
            shape = shape,
            clip = false,
            ambientColor = ShadowSlate.copy(alpha = 0.10f),
            spotColor = accentColor.copy(alpha = 0.35f)
        )
        FolioElevation.None -> this
    }
}

fun Modifier.backdropBlurCompat(radiusPx: Float = 24f): Modifier {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusPx > 0f) {
        return this.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
    }
    return this
}

@Composable
fun TiltCard(
    modifier: Modifier = Modifier,
    maxTiltDegrees: Float = 7f,
    pressScale: Float = 0.97f,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val animationsEnabled = rememberAnimationsEnabled() && enabled
    val scope = rememberCoroutineScope()
    val rotX = remember { Animatable(0f) }
    val rotY = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }

    val springSpec = remember {
        spring<Float>(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    val motionModifier = if (animationsEnabled) {
        Modifier
            .onSizeChanged { cardSize = it }
            .pointerInput(maxTiltDegrees, pressScale) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = cardSize.width.coerceAtLeast(1).toFloat()
                    val h = cardSize.height.coerceAtLeast(1).toFloat()

                    fun computeTilt(x: Float, y: Float): Pair<Float, Float> {
                        val nx = ((x / w) - 0.5f) * 2f
                        val ny = ((y / h) - 0.5f) * 2f
                        val targetX = if (kotlin.math.abs(ny) < 0.12f && kotlin.math.abs(nx) < 0.12f) {
                            4f
                        } else {
                            (-ny * maxTiltDegrees).coerceIn(-8f, 8f)
                        }
                        val targetY = if (kotlin.math.abs(ny) < 0.12f && kotlin.math.abs(nx) < 0.12f) {
                            -3f
                        } else {
                            (nx * maxTiltDegrees).coerceIn(-8f, 8f)
                        }
                        return targetX to targetY
                    }

                    val (initX, initY) = computeTilt(down.position.x, down.position.y)
                    scope.launch { scale.animateTo(pressScale, springSpec) }
                    scope.launch { rotX.animateTo(initX, springSpec) }
                    scope.launch { rotY.animateTo(initY, springSpec) }

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val active = event.changes.firstOrNull { it.id == down.id }
                        if (active == null || !active.pressed) {
                            scope.launch { scale.animateTo(1f, springSpec) }
                            scope.launch { rotX.animateTo(0f, springSpec) }
                            scope.launch { rotY.animateTo(0f, springSpec) }
                            break
                        } else {
                            val (tx, ty) = computeTilt(active.position.x, active.position.y)
                            scope.launch { rotX.snapTo(tx) }
                            scope.launch { rotY.snapTo(ty) }
                        }
                    }
                }
            }
            .graphicsLayer {
                rotationX = rotX.value
                rotationY = rotY.value
                scaleX = scale.value
                scaleY = scale.value
                cameraDistance = 14f * density
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier.then(motionModifier),
        content = content
    )
}

@Composable
fun Modifier.pressScale(
    targetScale: Float = 0.95f,
    enabled: Boolean = true
): Modifier {
    val animationsEnabled = rememberAnimationsEnabled() && enabled
    if (!animationsEnabled) return this
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val springSpec = remember {
        spring<Float>(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    return this
        .pointerInput(targetScale) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                scope.launch { scale.animateTo(targetScale, springSpec) }
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val active = event.changes.firstOrNull { it.id == down.id }
                    if (active == null || !active.pressed) {
                        scope.launch { scale.animateTo(1f, springSpec) }
                        break
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
}
