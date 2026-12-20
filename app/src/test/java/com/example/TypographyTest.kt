package com.example

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.font.FontFamily
import androidx.test.core.app.ApplicationProvider
import com.example.core.designsystem.DesiAataTheme
import com.example.core.designsystem.DesiAataTypography
import com.example.core.designsystem.DesiExtendedTypography
import com.example.core.designsystem.DesiTypographyResolver
import com.example.core.designsystem.NotoSansDevanagariFontFamily
import com.example.core.designsystem.NotoSansTeluguFontFamily
import com.example.core.designsystem.PlusJakartaSansFontFamily
import com.example.core.designsystem.withScriptFallback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TypographyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `all 15 Material 3 typography slots use PlusJakartaSansFontFamily`() {
        val slots = listOf(
            DesiAataTypography.displayLarge,
            DesiAataTypography.displayMedium,
            DesiAataTypography.displaySmall,
            DesiAataTypography.headlineLarge,
            DesiAataTypography.headlineMedium,
            DesiAataTypography.headlineSmall,
            DesiAataTypography.titleLarge,
            DesiAataTypography.titleMedium,
            DesiAataTypography.titleSmall,
            DesiAataTypography.bodyLarge,
            DesiAataTypography.bodyMedium,
            DesiAataTypography.bodySmall,
            DesiAataTypography.labelLarge,
            DesiAataTypography.labelMedium,
            DesiAataTypography.labelSmall
        )
        slots.forEach { style ->
            assertEquals(PlusJakartaSansFontFamily, style.fontFamily)
        }
    }

    @Test
    fun `extended counter and move log typography use tabular numerals`() {
        val extended = DesiExtendedTypography()
        assertEquals("tnum", extended.counterLarge.fontFeatureSettings)
        assertEquals("tnum", extended.counterMedium.fontFeatureSettings)
        assertEquals("tnum", extended.counterSmall.fontFeatureSettings)
        assertEquals("tnum", extended.moveLogEntry.fontFeatureSettings)
        assertEquals(PlusJakartaSansFontFamily, extended.counterLarge.fontFamily)
        assertEquals(PlusJakartaSansFontFamily, extended.turnIndicator.fontFamily)
    }

    @Test
    fun `all bundled Plus Jakarta Sans weights and Indic fallback fonts load offline`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val fontResIds = listOf(
            R.font.plus_jakarta_sans_light,
            R.font.plus_jakarta_sans_regular,
            R.font.plus_jakarta_sans_medium,
            R.font.plus_jakarta_sans_semibold,
            R.font.plus_jakarta_sans_bold,
            R.font.plus_jakarta_sans_extrabold,
            R.font.noto_sans_telugu_regular,
            R.font.noto_sans_telugu_bold,
            R.font.noto_sans_devanagari_regular,
            R.font.noto_sans_devanagari_bold
        )
        fontResIds.forEach { resId ->
            context.resources.openRawResource(resId).use { stream ->
                val bytes = stream.readBytes()
                assertTrue("Font resource $resId should not be empty", bytes.size > 10_000)
            }
        }
    }

    @Test
    fun `script fallback resolves Plus Jakarta Sans for English and dedicated scripts for Indic text`() {
        assertEquals(PlusJakartaSansFontFamily, DesiTypographyResolver.resolveFontFamilyForText("Chanakya 123"))
        assertEquals(NotoSansTeluguFontFamily, DesiTypographyResolver.resolveFontFamilyForText("పులి మేక"))
        assertEquals(NotoSansDevanagariFontFamily, DesiTypographyResolver.resolveFontFamilyForText("बाघ बकरी"))
        assertEquals(FontFamily.SansSerif, DesiTypographyResolver.resolveFontFamilyForText("ஆடு புலி"))

        val resolvedTelugu = DesiAataTypography.titleMedium.withScriptFallback("పులి మేక")
        assertEquals(NotoSansTeluguFontFamily, resolvedTelugu.fontFamily)
    }

    @Test
    fun `theme renders English Telugu and Hindi strings cleanly without glyph crashes`() {
        composeTestRule.setContent {
            DesiAataTheme {
                Text(
                    text = "DesiAata • పులి మేక • बाघ बकरी",
                    style = DesiAataTypography.titleMedium.withScriptFallback("పులి మేక")
                )
            }
        }
        composeTestRule.onNodeWithText("DesiAata • పులి మేక • बाघ बकरी").assertIsDisplayed()
    }
}
