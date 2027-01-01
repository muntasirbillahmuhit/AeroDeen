package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = AeroDeenColors.OffWhite,
    onPrimary = AeroDeenColors.PureBlack,
    primaryContainer = AeroDeenColors.ElevatedCharcoal,
    onPrimaryContainer = AeroDeenColors.OffWhite,
    secondary = AeroDeenColors.AccentDark,
    onSecondary = AeroDeenColors.PureBlack,
    secondaryContainer = AeroDeenColors.AccentContainerDark,
    onSecondaryContainer = AeroDeenColors.OffWhite,
    tertiary = AeroDeenColors.ConcreteGray,
    onTertiary = AeroDeenColors.PureBlack,
    background = AeroDeenColors.PureBlack,
    onBackground = AeroDeenColors.OffWhite,
    surface = AeroDeenColors.DeepCharcoal,
    onSurface = AeroDeenColors.OffWhite,
    surfaceVariant = AeroDeenColors.ElevatedCharcoal,
    onSurfaceVariant = AeroDeenColors.ConcreteGray,
    outline = AeroDeenColors.SubtleDarkBorder,
    outlineVariant = AeroDeenColors.StrongDarkBorder,
    error = AeroDeenColors.SignalRed,
    onError = AeroDeenColors.PureWhite
)

private val LightColorScheme = lightColorScheme(
    primary = AeroDeenColors.PureBlack,
    onPrimary = AeroDeenColors.OffWhite,
    primaryContainer = AeroDeenColors.LightSurfaceVariant,
    onPrimaryContainer = AeroDeenColors.PureBlack,
    secondary = AeroDeenColors.AccentLight,
    onSecondary = AeroDeenColors.PureWhite,
    secondaryContainer = AeroDeenColors.AccentContainerLight,
    onSecondaryContainer = AeroDeenColors.PureBlack,
    tertiary = AeroDeenColors.MutedGrayLight,
    onTertiary = AeroDeenColors.PureWhite,
    background = AeroDeenColors.OffWhite,
    onBackground = AeroDeenColors.PureBlack,
    surface = AeroDeenColors.PureWhite,
    onSurface = AeroDeenColors.PureBlack,
    surfaceVariant = AeroDeenColors.LightSurfaceVariant,
    onSurfaceVariant = AeroDeenColors.MutedGrayLight,
    outline = AeroDeenColors.SubtleLightBorder,
    outlineVariant = AeroDeenColors.StrongLightBorder,
    error = AeroDeenColors.SignalRed,
    onError = AeroDeenColors.PureWhite
)

private val DarkExtendedColors = AeroDeenExtendedColors(
    accent = AeroDeenColors.AccentDark,
    onAccent = AeroDeenColors.PureBlack,
    accentContainer = AeroDeenColors.AccentContainerDark,
    signalRed = AeroDeenColors.SignalRed,
    signalRedContainer = AeroDeenColors.SignalRedSoftDark,
    borderSubtle = AeroDeenColors.SubtleDarkBorder,
    borderStrong = AeroDeenColors.StrongDarkBorder,
    dotGrid = AeroDeenColors.ConcreteGray.copy(alpha = 0.24f),
    textMuted = AeroDeenColors.ConcreteGray,
    surfaceElevated = AeroDeenColors.ElevatedCharcoal,
    isDark = true
)

private val LightExtendedColors = AeroDeenExtendedColors(
    accent = AeroDeenColors.AccentLight,
    onAccent = AeroDeenColors.PureWhite,
    accentContainer = AeroDeenColors.AccentContainerLight,
    signalRed = AeroDeenColors.SignalRed,
    signalRedContainer = AeroDeenColors.SignalRedSoftLight,
    borderSubtle = AeroDeenColors.SubtleLightBorder,
    borderStrong = AeroDeenColors.StrongLightBorder,
    dotGrid = AeroDeenColors.MutedGrayLight.copy(alpha = 0.20f),
    textMuted = AeroDeenColors.MutedGrayLight,
    surfaceElevated = AeroDeenColors.LightSurfaceVariant,
    isDark = false
)

val LocalAeroDeenColors = staticCompositionLocalOf { DarkExtendedColors }

val AeroDeenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object AeroDeenThemeTokens {
    val colors: AeroDeenExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAeroDeenColors.current
}

@Composable
fun AeroDeenTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors
    val typography = AeroDeenTypography.materialTypography

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalAeroDeenColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AeroDeenShapes,
            content = content
        )
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
