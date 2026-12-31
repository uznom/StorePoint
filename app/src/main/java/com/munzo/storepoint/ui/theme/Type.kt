package com.munzo.storepoint.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Bundled Mi Sans-inspired geometric display & heading typeface (DM Sans, SIL OFL).
 * Chosen for its low-contrast geometric structure, clean round dots, open apertures,
 * and crisp digital-screen legibility matching Xiaomi's Mi Sans.
 */
val DmSansFontFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal)
)

/**
 * Bundled Mi Sans-inspired neutral UI & POS body typeface (Onest, SIL OFL).
 * Engineered for modern mobile UI with tall x-height, balanced counters, and sharp numerals.
 */
val OnestFontFamily = FontFamily(
    Font(R.font.onest, FontWeight.Normal)
)

/** Compatibility aliases pointing to the active HyperOS Mi Sans-inspired font pairing. */
val PlusJakartaSansFontFamily = DmSansFontFamily
val InterFontFamily = OnestFontFamily

/** Applies proportional-free tabular figures (`tnum`) for aligned POS prices, totals, and PIN counters. */
val TextStyle.tabular: TextStyle
    get() = copy(fontFeatureSettings = "tnum")

private val noFontPadding = PlatformTextStyle(includeFontPadding = false)

/**
 * Pure Compose typography scale modeled for Xiaomi HyperOS Mi Sans optical rhythm.
 *  - Display / Headline / Title use bundled DM Sans.
 *  - Body / Label use bundled Onest with tabular-ready numerals for POS registers.
 */
@Immutable
data class StorePointTypography(
    val displayLarge: TextStyle,
    val displayMedium: TextStyle,
    val displaySmall: TextStyle,
    val headlineLarge: TextStyle,
    val headlineMedium: TextStyle,
    val headlineSmall: TextStyle,
    val titleLarge: TextStyle,
    val titleMedium: TextStyle,
    val titleSmall: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodySmall: TextStyle,
    val labelLarge: TextStyle,
    val labelMedium: TextStyle,
    val labelSmall: TextStyle,
    val displayLargeEmphasized: TextStyle,
    val displayMediumEmphasized: TextStyle,
    val displaySmallEmphasized: TextStyle,
    val headlineLargeEmphasized: TextStyle,
    val headlineMediumEmphasized: TextStyle,
    val headlineSmallEmphasized: TextStyle,
    val titleLargeEmphasized: TextStyle,
    val titleMediumEmphasized: TextStyle,
    val titleSmallEmphasized: TextStyle,
    val bodyLargeEmphasized: TextStyle,
    val bodyMediumEmphasized: TextStyle,
    val bodySmallEmphasized: TextStyle,
    val labelLargeEmphasized: TextStyle,
    val labelMediumEmphasized: TextStyle,
    val labelSmallEmphasized: TextStyle
)

val Typography = StorePointTypography(
    displayLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.25).sp, platformStyle = noFontPadding
    ),
    displayMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = (-0.2).sp, platformStyle = noFontPadding
    ),
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = 0.sp, platformStyle = noFontPadding
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.3).sp, platformStyle = noFontPadding
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.2).sp, platformStyle = noFontPadding
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.1).sp, platformStyle = noFontPadding
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = 0.sp, platformStyle = noFontPadding
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp, platformStyle = noFontPadding
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, platformStyle = noFontPadding
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp, platformStyle = noFontPadding
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp, platformStyle = noFontPadding
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.15.sp, platformStyle = noFontPadding
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp, platformStyle = noFontPadding
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.25.sp, platformStyle = noFontPadding
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp, platformStyle = noFontPadding
    ),
    displayLargeEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum", platformStyle = noFontPadding
    ),
    displayMediumEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum", platformStyle = noFontPadding
    ),
    displaySmallEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum", platformStyle = noFontPadding
    ),
    headlineLargeEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.35).sp, platformStyle = noFontPadding
    ),
    headlineMediumEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.25).sp, platformStyle = noFontPadding
    ),
    headlineSmallEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.15).sp, platformStyle = noFontPadding
    ),
    titleLargeEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp, platformStyle = noFontPadding
    ),
    titleMediumEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp, platformStyle = noFontPadding
    ),
    titleSmallEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, platformStyle = noFontPadding
    ),
    bodyLargeEmphasized = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Medium,
        fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp, platformStyle = noFontPadding
    ),
    bodyMediumEmphasized = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Medium,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp, platformStyle = noFontPadding
    ),
    bodySmallEmphasized = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.15.sp, platformStyle = noFontPadding
    ),
    labelLargeEmphasized = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp, platformStyle = noFontPadding
    ),
    labelMediumEmphasized = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp, platformStyle = noFontPadding
    ),
    labelSmallEmphasized = TextStyle(
        fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.35.sp, platformStyle = noFontPadding
    )
)

/** Convenience accessors for emphasized HyperOS typography roles. */
object ExpressiveType {
    val displaySmall: TextStyle get() = Typography.displaySmallEmphasized
    val headlineLarge: TextStyle get() = Typography.headlineLargeEmphasized
    val headlineMedium: TextStyle get() = Typography.headlineMediumEmphasized
    val headlineSmall: TextStyle get() = Typography.headlineSmallEmphasized
    val titleLarge: TextStyle get() = Typography.titleLargeEmphasized
    val titleMedium: TextStyle get() = Typography.titleMediumEmphasized
    val titleSmall: TextStyle get() = Typography.titleSmallEmphasized
    val bodyLarge: TextStyle get() = Typography.bodyLargeEmphasized
    val bodyMedium: TextStyle get() = Typography.bodyMediumEmphasized
    val labelLarge: TextStyle get() = Typography.labelLargeEmphasized
    val labelMedium: TextStyle get() = Typography.labelMediumEmphasized
    val labelSmall: TextStyle get() = Typography.labelSmallEmphasized
}
