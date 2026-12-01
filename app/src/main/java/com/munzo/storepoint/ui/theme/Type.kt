@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.munzo.storepoint.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Bundled brand display & heading typeface (Plus Jakarta Sans variable font).
 */
val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.plus_jakarta_sans, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
)

/**
 * Bundled high-legibility UI & POS numeral typeface (Inter variable font).
 */
val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.inter, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.inter, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.inter, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.inter, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.inter, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900)))
)

/** Applies proportional-free tabular figures (`tnum`) for aligned POS prices, totals, and PIN counters. */
val TextStyle.tabular: TextStyle
    get() = copy(fontFeatureSettings = "tnum")

private val noFontPadding = PlatformTextStyle(includeFontPadding = false)

/**
 * Material 3 Expressive 1.5.0 Typography Scale (15 baseline + 15 emphasized roles).
 * - Display / Headline / Title use bundled Plus Jakarta Sans for editorial hierarchy.
 * - Body / Label use bundled Inter with clean tracking and tabular-ready numeric rendering.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val Typography = Typography(
    // --- Baseline 15 ---
    displayLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp,
        platformStyle = noFontPadding
    ),
    displayMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = noFontPadding
    ),
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
        platformStyle = noFontPadding
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = noFontPadding
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = noFontPadding
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
        platformStyle = noFontPadding
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
        platformStyle = noFontPadding
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
        platformStyle = noFontPadding
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = noFontPadding
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.25.sp,
        platformStyle = noFontPadding
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
        platformStyle = noFontPadding
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
        platformStyle = noFontPadding
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = noFontPadding
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        platformStyle = noFontPadding
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        platformStyle = noFontPadding
    ),

    // --- Emphasized 15 (Material 3 Expressive 1.5.0) ---
    displayLargeEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
        platformStyle = noFontPadding
    ),
    displayMediumEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
        platformStyle = noFontPadding
    ),
    displaySmallEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
        platformStyle = noFontPadding
    ),
    headlineLargeEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.3).sp,
        platformStyle = noFontPadding
    ),
    headlineMediumEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = noFontPadding
    ),
    headlineSmallEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = noFontPadding
    ),
    titleLargeEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = noFontPadding
    ),
    titleMediumEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
        platformStyle = noFontPadding
    ),
    titleSmallEmphasized = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = noFontPadding
    ),
    bodyLargeEmphasized = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.2.sp,
        platformStyle = noFontPadding
    ),
    bodyMediumEmphasized = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
        platformStyle = noFontPadding
    ),
    bodySmallEmphasized = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
        platformStyle = noFontPadding
    ),
    labelLargeEmphasized = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
        platformStyle = noFontPadding
    ),
    labelMediumEmphasized = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.45.sp,
        platformStyle = noFontPadding
    ),
    labelSmallEmphasized = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
        platformStyle = noFontPadding
    )
)

/**
 * Convenience accessors for Material 3 1.5.0 Expressive emphasized typography roles so screens
 * can adopt emphasized headings, KPI figures, and CTA labels cleanly without repetitive opt-ins.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object ExpressiveType {
    val displaySmall: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.displaySmallEmphasized

    val headlineLarge: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.headlineLargeEmphasized

    val headlineMedium: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.headlineMediumEmphasized

    val headlineSmall: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.headlineSmallEmphasized

    val titleLarge: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.titleLargeEmphasized

    val titleMedium: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.titleMediumEmphasized

    val titleSmall: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.titleSmallEmphasized

    val bodyLarge: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.bodyLargeEmphasized

    val bodyMedium: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.bodyMediumEmphasized

    val labelLarge: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.labelLargeEmphasized

    val labelMedium: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.labelMediumEmphasized

    val labelSmall: TextStyle
        @androidx.compose.runtime.Composable
        get() = androidx.compose.material3.MaterialTheme.typography.labelSmallEmphasized
}
