package com.example.core.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core DesiAata Brand Palette
val DesiNavyDeep = Color(0xFF101827)
val DesiNavySurface = Color(0xFF1B2638)
val DesiNavyElevated = Color(0xFF263348)
val DesiNavyBorder = Color(0xFF33435C)

val DesiGold = Color(0xFFD6A84B)
val DesiGoldBright = Color(0xFFE7C271)
val DesiGoldDeep = Color(0xFF9E7422)
val DesiGoldContainerDark = Color(0xFF3B2E14)

val DesiIvoryText = Color(0xFFF6F0E4)
val DesiSlateText = Color(0xFFB8C0CC)

val DesiTerracotta = Color(0xFFC47C42)
val DesiTerracottaContainerDark = Color(0xFF3E2616)

val DesiSuccess = Color(0xFF4CAF84)
val DesiSuccessContainerDark = Color(0xFF153628)

val DesiErrorDark = Color(0xFFEF6C6C)
val DesiErrorContainerDark = Color(0xFF471A1D)

// Warm Ivory Light Palette (High contrast, teakwood & antique brass)
val DesiIvoryBackground = Color(0xFFF7F1E4)
val DesiIvorySurface = Color(0xFFFFFCF5)
val DesiIvoryElevated = Color(0xFFEDE2CC)
val DesiIvoryBorder = Color(0xFFD6C7AA)
val DesiGoldContainerLight = Color(0xFFF4E4BE)
val DesiTerracottaLight = Color(0xFF9A5622)
val DesiTerracottaContainerLight = Color(0xFFF5DFCE)
val DesiSuccessLight = Color(0xFF247A54)
val DesiSuccessContainerLight = Color(0xFFD5EFE2)
val DesiInkPrimary = Color(0xFF161F30)
val DesiInkSecondary = Color(0xFF4B566B)
val DesiErrorLight = Color(0xFFBA2D2D)
val DesiErrorContainerLight = Color(0xFFFADADA)

val DesiDarkColorScheme = darkColorScheme(
    primary = DesiGold,
    onPrimary = DesiNavyDeep,
    primaryContainer = DesiGoldContainerDark,
    onPrimaryContainer = DesiGoldBright,
    secondary = DesiTerracotta,
    onSecondary = DesiIvoryText,
    secondaryContainer = DesiTerracottaContainerDark,
    onSecondaryContainer = Color(0xFFF6C69C),
    tertiary = DesiSuccess,
    onTertiary = DesiNavyDeep,
    tertiaryContainer = DesiSuccessContainerDark,
    onTertiaryContainer = Color(0xFFA7E8C9),
    background = DesiNavyDeep,
    onBackground = DesiIvoryText,
    surface = DesiNavySurface,
    onSurface = DesiIvoryText,
    surfaceVariant = DesiNavyElevated,
    onSurfaceVariant = DesiSlateText,
    surfaceContainerLowest = Color(0xFF0B111C),
    surfaceContainerLow = DesiNavySurface,
    surfaceContainer = DesiNavyElevated,
    surfaceContainerHigh = Color(0xFF2D3C54),
    surfaceContainerHighest = Color(0xFF354762),
    outline = DesiNavyBorder,
    outlineVariant = Color(0xFF28364C),
    error = DesiErrorDark,
    onError = DesiNavyDeep,
    errorContainer = DesiErrorContainerDark,
    onErrorContainer = Color(0xFFFFC9C9)
)

val DesiLightColorScheme = lightColorScheme(
    primary = DesiGoldDeep,
    onPrimary = Color(0xFFFFFCF5),
    primaryContainer = DesiGoldContainerLight,
    onPrimaryContainer = Color(0xFF3E2A06),
    secondary = DesiTerracottaLight,
    onSecondary = Color(0xFFFFFCF5),
    secondaryContainer = DesiTerracottaContainerLight,
    onSecondaryContainer = Color(0xFF3E1D07),
    tertiary = DesiSuccessLight,
    onTertiary = Color(0xFFFFFCF5),
    tertiaryContainer = DesiSuccessContainerLight,
    onTertiaryContainer = Color(0xFF0B3824),
    background = DesiIvoryBackground,
    onBackground = DesiInkPrimary,
    surface = DesiIvorySurface,
    onSurface = DesiInkPrimary,
    surfaceVariant = DesiIvoryElevated,
    onSurfaceVariant = DesiInkSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = DesiIvorySurface,
    surfaceContainer = DesiIvoryElevated,
    surfaceContainerHigh = Color(0xFFE6D9BF),
    surfaceContainerHighest = Color(0xFFDECDB0),
    outline = DesiIvoryBorder,
    outlineVariant = Color(0xFFE3D7BE),
    error = DesiErrorLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = DesiErrorContainerLight,
    onErrorContainer = Color(0xFF5A0E0E)
)

@Immutable
data class DesiExtendedColors(
    val goldAccent: Color,
    val terracottaAccent: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val boardWoodDark: Color,
    val boardWoodLight: Color,
    val boardInlayLine: Color,
    val subtlePatternTint: Color
)

val DarkExtendedColors = DesiExtendedColors(
    goldAccent = DesiGold,
    terracottaAccent = DesiTerracotta,
    success = DesiSuccess,
    successContainer = DesiSuccessContainerDark,
    onSuccessContainer = Color(0xFFA7E8C9),
    boardWoodDark = Color(0xFF2B1C13),
    boardWoodLight = Color(0xFF3D2719),
    boardInlayLine = DesiGold,
    subtlePatternTint = DesiGold.copy(alpha = 0.08f)
)

val LightExtendedColors = DesiExtendedColors(
    goldAccent = DesiGoldDeep,
    terracottaAccent = DesiTerracottaLight,
    success = DesiSuccessLight,
    successContainer = DesiSuccessContainerLight,
    onSuccessContainer = Color(0xFF0B3824),
    boardWoodDark = Color(0xFF4A2E1B),
    boardWoodLight = Color(0xFF6B4429),
    boardInlayLine = Color(0xFFE5BE6B),
    subtlePatternTint = DesiGoldDeep.copy(alpha = 0.08f)
)

val LocalDesiExtendedColors = staticCompositionLocalOf { DarkExtendedColors }
