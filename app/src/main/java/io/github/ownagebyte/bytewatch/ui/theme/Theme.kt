package io.github.ownagebyte.bytewatch.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealOnPrimaryLight,
    primaryContainer = TealPrimaryContainerLight,
    onPrimaryContainer = TealOnPrimaryContainerLight,
    inversePrimary = TealPrimaryDark,
    secondary = TealSecondaryLight,
    onSecondary = TealOnSecondaryLight,
    secondaryContainer = TealSecondaryContainerLight,
    onSecondaryContainer = TealOnSecondaryContainerLight,
    tertiary = TealTertiaryLight,
    onTertiary = TealOnTertiaryLight,
    tertiaryContainer = TealTertiaryContainerLight,
    onTertiaryContainer = TealOnTertiaryContainerLight,
    error = TealErrorLight,
    onError = TealOnErrorLight,
    errorContainer = TealErrorContainerLight,
    onErrorContainer = TealOnErrorContainerLight,
    background = TealBackgroundLight,
    onBackground = TealOnBackgroundLight,
    surface = TealBackgroundLight,
    onSurface = TealOnBackgroundLight,
    surfaceVariant = TealSurfaceVariantLight,
    onSurfaceVariant = TealOnSurfaceVariantLight,
    surfaceTint = TealPrimaryLight,
    inverseSurface = TealInverseSurfaceLight,
    inverseOnSurface = TealInverseOnSurfaceLight,
    outline = TealOutlineLight,
    outlineVariant = TealOutlineVariantLight,
    surfaceBright = TealBackgroundLight,
    surfaceDim = TealSurfaceDimLight,
    surfaceContainerLowest = TealSurfaceContainerLowestLight,
    surfaceContainerLow = TealSurfaceContainerLowLight,
    surfaceContainer = TealSurfaceContainerLight,
    surfaceContainerHigh = TealSurfaceContainerHighLight,
    surfaceContainerHighest = TealSurfaceContainerHighestLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealPrimaryContainerDark,
    onPrimaryContainer = TealOnPrimaryContainerDark,
    inversePrimary = TealPrimaryLight,
    secondary = TealSecondaryDark,
    onSecondary = TealOnSecondaryDark,
    secondaryContainer = TealSecondaryContainerDark,
    onSecondaryContainer = TealOnSecondaryContainerDark,
    tertiary = TealTertiaryDark,
    onTertiary = TealOnTertiaryDark,
    tertiaryContainer = TealTertiaryContainerDark,
    onTertiaryContainer = TealOnTertiaryContainerDark,
    error = TealErrorDark,
    onError = TealOnErrorDark,
    errorContainer = TealErrorContainerDark,
    onErrorContainer = TealOnErrorContainerDark,
    background = TealBackgroundDark,
    onBackground = TealOnBackgroundDark,
    surface = TealBackgroundDark,
    onSurface = TealOnBackgroundDark,
    surfaceVariant = TealSurfaceVariantDark,
    onSurfaceVariant = TealOnSurfaceVariantDark,
    surfaceTint = TealPrimaryDark,
    inverseSurface = TealInverseSurfaceDark,
    inverseOnSurface = TealInverseOnSurfaceDark,
    outline = TealOutlineDark,
    outlineVariant = TealOutlineVariantDark,
    surfaceBright = TealSurfaceBrightDark,
    surfaceDim = TealBackgroundDark,
    surfaceContainerLowest = TealSurfaceContainerLowestDark,
    surfaceContainerLow = TealSurfaceContainerLowDark,
    surfaceContainer = TealSurfaceContainerDark,
    surfaceContainerHigh = TealSurfaceContainerHighDark,
    surfaceContainerHighest = TealSurfaceContainerHighestDark,
)

/**
 * ByteWatch's own teal colors, light or dark to follow the phone.
 * [dynamicColor] switches to the wallpaper colors on Android 12+ instead; it is off so
 * the app looks the same on every phone and matches its icon.
 */
@Composable
fun ByteWatchTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
