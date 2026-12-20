package com.example.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_light, FontWeight.Light),
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold)
)

val NotoSansTeluguFontFamily = FontFamily(
    Font(R.font.noto_sans_telugu_regular, FontWeight.Normal),
    Font(R.font.noto_sans_telugu_regular, FontWeight.Medium),
    Font(R.font.noto_sans_telugu_bold, FontWeight.SemiBold),
    Font(R.font.noto_sans_telugu_bold, FontWeight.Bold)
)

val NotoSansDevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari_regular, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari_regular, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari_bold, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari_bold, FontWeight.Bold)
)

private val SafePlatformStyle = PlatformTextStyle(includeFontPadding = true)
private val BalancedLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

val DesiAataTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp,
        platformStyle = SafePlatformStyle,
        lineHeightStyle = BalancedLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.25).sp,
        platformStyle = SafePlatformStyle,
        lineHeightStyle = BalancedLineHeightStyle
    ),
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.15).sp,
        platformStyle = SafePlatformStyle,
        lineHeightStyle = BalancedLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = SafePlatformStyle,
        lineHeightStyle = BalancedLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.05).sp,
        platformStyle = SafePlatformStyle,
        lineHeightStyle = BalancedLineHeightStyle
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        platformStyle = SafePlatformStyle,
        lineHeightStyle = BalancedLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        platformStyle = SafePlatformStyle
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.05.sp,
        platformStyle = SafePlatformStyle
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = SafePlatformStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
        platformStyle = SafePlatformStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = SafePlatformStyle
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp,
        platformStyle = SafePlatformStyle
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = SafePlatformStyle
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
        platformStyle = SafePlatformStyle
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.35.sp,
        platformStyle = SafePlatformStyle
    )
)

@Immutable
data class DesiExtendedTypography(
    val counterLarge: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
        platformStyle = SafePlatformStyle
    ),
    val counterMedium: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
        platformStyle = SafePlatformStyle
    ),
    val counterSmall: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum",
        platformStyle = SafePlatformStyle
    ),
    val turnIndicator: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.05.sp,
        platformStyle = SafePlatformStyle
    ),
    val moveLogEntry: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum",
        platformStyle = SafePlatformStyle
    ),
    val subtleSubtitleLight: TextStyle = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
        platformStyle = SafePlatformStyle
    )
)

val LocalDesiExtendedTypography = staticCompositionLocalOf { DesiExtendedTypography() }

object DesiTypographyResolver {

    fun containsTelugu(text: String): Boolean =
        text.any { it.code in 0x0C00..0x0C7F }

    fun containsDevanagari(text: String): Boolean =
        text.any { it.code in 0x0900..0x097F }

    fun containsOtherIndicScript(text: String): Boolean =
        text.any { code ->
            val c = code.code
            (c in 0x0980..0x0BFF) || (c in 0x0C80..0x0D7F)
        }

    fun resolveFontFamilyForText(text: String): FontFamily = when {
        containsTelugu(text) -> NotoSansTeluguFontFamily
        containsDevanagari(text) -> NotoSansDevanagariFontFamily
        containsOtherIndicScript(text) -> FontFamily.SansSerif
        else -> PlusJakartaSansFontFamily
    }
}

fun TextStyle.withScriptFallback(text: String): TextStyle {
    val resolved = DesiTypographyResolver.resolveFontFamilyForText(text)
    return if (resolved == fontFamily) this else copy(fontFamily = resolved)
}
