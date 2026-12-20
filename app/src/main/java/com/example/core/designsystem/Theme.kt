package com.example.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.example.core.model.ThemePreference

@Composable
fun DesiAataTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) DesiDarkColorScheme else DesiLightColorScheme
    val extendedColors = if (useDarkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalDesiExtendedColors provides extendedColors,
        LocalDesiExtendedTypography provides DesiExtendedTypography(),
        LocalDesiSpacing provides DesiSpacing(),
        LocalDesiElevation provides DesiElevation(),
        LocalDesiTouchTargets provides DesiTouchTargets(),
        LocalDesiMotion provides DesiMotionTokens()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DesiAataTypography,
            shapes = DesiAataShapes,
            content = content
        )
    }
}

object DesiAataThemeTokens {
    val colors: DesiExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDesiExtendedColors.current

    val typography: DesiExtendedTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalDesiExtendedTypography.current

    val spacing: DesiSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalDesiSpacing.current

    val elevation: DesiElevation
        @Composable
        @ReadOnlyComposable
        get() = LocalDesiElevation.current

    val touchTargets: DesiTouchTargets
        @Composable
        @ReadOnlyComposable
        get() = LocalDesiTouchTargets.current

    val motion: DesiMotionTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalDesiMotion.current
}
