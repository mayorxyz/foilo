package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val FolioDarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color.White,
    primaryContainer = DarkAccentContainer,
    onPrimaryContainer = DarkAccentText,
    secondary = FolderAccent,
    onSecondary = Color.White,
    secondaryContainer = FolderAccent.copy(alpha = 0.18f),
    onSecondaryContainer = Color(0xFFFCD34D),
    tertiary = SuccessEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SuccessEmerald.copy(alpha = 0.18f),
    onTertiaryContainer = Color(0xFF6EE7B7),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceLow,
    onSurfaceVariant = DarkMuted,
    surfaceContainer = DarkSurfaceLow,
    surfaceContainerLow = DarkSurfaceLow,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DangerRose,
    onError = Color.White,
    errorContainer = DangerRose.copy(alpha = 0.18f),
    onErrorContainer = Color(0xFFFDA4AF)
)

private val FolioLightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = LightAccentContainer,
    onPrimaryContainer = LightAccent,
    secondary = FolderAccent,
    onSecondary = Color.White,
    secondaryContainer = FolderContainerLight,
    onSecondaryContainer = Color(0xFF92400E),
    tertiary = SuccessEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SuccessEmeraldLightContainer,
    onTertiaryContainer = SuccessEmerald,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceLow,
    onSurfaceVariant = LightMuted,
    surfaceContainer = LightSurfaceLow,
    surfaceContainerLow = LightSurfaceLow,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = DangerRose,
    onError = Color.White,
    errorContainer = DangerRoseLightContainer,
    onErrorContainer = DangerRose
)

@Immutable
data class FolioExtendedColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceLow: Color,
    val border: Color,
    val navSurface: Color,
    val tilePlate: Color,
    val accent: Color,
    val accentContent: Color,
    val accentContainer: Color,
    val onSurface: Color,
    val muted: Color,
    val success: Color,
    val successContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val violet: Color,
    val violetContainer: Color
)

private val LightFolioExtended = FolioExtendedColors(
    isDark = false,
    bg = LightBackground,
    surface = LightSurface,
    surfaceLow = LightSurfaceLow,
    border = LightBorder,
    navSurface = LightNavSurface,
    tilePlate = LightTilePlate,
    accent = LightAccent,
    accentContent = LightAccent,
    accentContainer = LightAccentContainer,
    onSurface = LightOnSurface,
    muted = LightMuted,
    success = SuccessEmerald,
    successContainer = SuccessEmeraldLightContainer,
    danger = DangerRose,
    dangerContainer = DangerRoseLightContainer,
    violet = VioletAccent,
    violetContainer = VioletLightContainer
)

private val DarkFolioExtended = FolioExtendedColors(
    isDark = true,
    bg = DarkBackground,
    surface = DarkSurface,
    surfaceLow = DarkSurfaceLow,
    border = DarkBorder,
    navSurface = DarkNavSurface,
    tilePlate = DarkTilePlate,
    accent = DarkAccent,
    accentContent = DarkAccentText,
    accentContainer = DarkAccentContainer,
    onSurface = DarkOnSurface,
    muted = DarkMuted,
    success = SuccessEmerald,
    successContainer = SuccessEmerald.copy(alpha = 0.18f),
    danger = DangerRose,
    dangerContainer = DangerRose.copy(alpha = 0.18f),
    violet = Color(0xFFA78BFA),
    violetContainer = VioletAccent.copy(alpha = 0.18f)
)

val LocalFolioColors = staticCompositionLocalOf { LightFolioExtended }

val MaterialTheme.folioColors: FolioExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalFolioColors.current

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val FolioBottomSheetShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)

@Composable
fun FolioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FolioDarkColorScheme
        else -> FolioLightColorScheme
    }
    val extendedColors = if (darkTheme) DarkFolioExtended else LightFolioExtended

    CompositionLocalProvider(LocalFolioColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FolioTypography,
            shapes = FolioShapes,
            content = content
        )
    }
}
