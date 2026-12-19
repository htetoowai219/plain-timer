package com.plainsuite.plaintimer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.plainsuite.plaintimer.data.ThemeMode

object PlainTheme {
    val colors: PlainColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPlainColors.current

    val typography: PlainTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalPlainTypography.current
}

@Composable
fun PlainTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    PlainTheme(darkTheme = darkTheme, content = content)
}

@Composable
fun PlainTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) MineralGrayColors else MilkMatchaColors
    val typography = PlainTypography()

    val materialColorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            secondary = colors.secondary,
            onSecondary = colors.onSecondary,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.navSurface,
            onSurfaceVariant = colors.mutedText,
            outline = colors.border,
            error = colors.warning,
            onError = colors.onWarning,
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            secondary = colors.secondary,
            onSecondary = colors.onSecondary,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.navSurface,
            onSurfaceVariant = colors.mutedText,
            outline = colors.border,
            error = colors.warning,
            onError = colors.onWarning,
        )
    }

    val materialTypography = Typography(
        displayLarge = typography.displayTimer,
        headlineMedium = typography.headlineMd,
        titleSmall = typography.titleSm,
        bodyMedium = typography.bodyMd,
        labelMedium = typography.labelMd,
        labelSmall = typography.labelSm,
    )

    val materialShapes = Shapes(
        small = PlainRadius.sm,
        medium = PlainRadius.md,
        large = PlainRadius.lg,
    )

    CompositionLocalProvider(
        LocalPlainColors provides colors,
        LocalPlainTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = materialTypography,
            shapes = materialShapes,
            content = content,
        )
    }
}
