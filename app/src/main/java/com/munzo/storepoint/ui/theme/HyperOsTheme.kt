package com.munzo.storepoint.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

private val hyperOsNoFontPadding = PlatformTextStyle(includeFontPadding = false)

/**
 * Builds the canonical Xiaomi HyperOS light color scheme for [MiuixTheme].
 */
fun hyperOsLightColorScheme(): Colors = miuixLightColorScheme(
    primary = BluePrimary,
    onPrimary = Color.White,
    primaryVariant = XiaomiBlueAccent,
    onPrimaryVariant = Color.White,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = BlueSecondary,
    onSecondary = Color.White,
    secondaryVariant = Color(0xFF4C8DFF),
    onSecondaryVariant = Color.White,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    onBackgroundVariant = OnSurfaceVariantLight,
    surface = SurfaceLight,
    onSurface = OnBackgroundLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceSecondary = OnSurfaceVariantLight,
    onSurfaceVariantSummary = Color(0xFF6E717A),
    onSurfaceVariantActions = OnSurfaceVariantLight,
    surfaceContainer = SurfaceContainerLight,
    onSurfaceContainer = OnBackgroundLight,
    onSurfaceContainerVariant = OnSurfaceVariantLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    onSurfaceContainerHigh = OnBackgroundLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    onSurfaceContainerHighest = OnBackgroundLight,
    outline = OutlineLight,
    dividerLine = OutlineVariantLight
)

/**
 * Builds the canonical Xiaomi HyperOS dark (AMOLED-first) color scheme for [MiuixTheme].
 */
fun hyperOsDarkColorScheme(): Colors = miuixDarkColorScheme(
    primary = BluePrimaryDark,
    onPrimary = Color(0xFF06204A),
    primaryVariant = XiaomiBlueAccentDark,
    onPrimaryVariant = Color(0xFF06204A),
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = BlueSecondaryDark,
    onSecondary = Color(0xFF06204A),
    secondaryVariant = Color(0xFF6FA9FF),
    onSecondaryVariant = Color(0xFF06204A),
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    onBackgroundVariant = OnSurfaceVariantDark,
    surface = SurfaceDark,
    onSurface = OnBackgroundDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceSecondary = OnSurfaceVariantDark,
    onSurfaceVariantSummary = Color(0xFF8C8E96),
    onSurfaceVariantActions = OnSurfaceVariantDark,
    surfaceContainer = SurfaceContainerDark,
    onSurfaceContainer = OnBackgroundDark,
    onSurfaceContainerVariant = OnSurfaceVariantDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    onSurfaceContainerHigh = OnBackgroundDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    onSurfaceContainerHighest = OnBackgroundDark,
    outline = OutlineDark,
    dividerLine = OutlineVariantDark
)

/**
 * Builds Miuix [TextStyles] paired to StorePoint's Mi Sans-inspired open source fonts (DM Sans + Onest).
 */
fun hyperOsTextStyles(): TextStyles = TextStyles(
    main = TextStyle(
        fontFamily = OnestFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    paragraph = TextStyle(
        fontFamily = OnestFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    body1 = TextStyle(
        fontFamily = OnestFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    body2 = TextStyle(
        fontFamily = OnestFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    button = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 20.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    footnote1 = TextStyle(
        fontFamily = OnestFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    footnote2 = TextStyle(
        fontFamily = OnestFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    headline1 = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = hyperOsNoFontPadding
    ),
    headline2 = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    subtitle = TextStyle(
        fontFamily = OnestFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        platformStyle = hyperOsNoFontPadding
    ),
    title1 = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.45).sp,
        platformStyle = hyperOsNoFontPadding
    ),
    title2 = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp,
        platformStyle = hyperOsNoFontPadding
    ),
    title3 = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.15).sp,
        platformStyle = hyperOsNoFontPadding
    ),
    title4 = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        platformStyle = hyperOsNoFontPadding
    )
)

/**
 * Semantic color surface contract backed live by Miuix [MiuixTheme.colorScheme] + [ExpressiveColorRoles].
 * Eliminates every direct Material 3 `ColorScheme` reference across StorePoint.
 */
@Immutable
data class HyperOsColorScheme(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color
)

/**
 * Unified HyperOS theme facade reading strictly from [MiuixTheme] and StorePoint's local type/shape tokens.
 */
object HyperOsTheme {
    val colorScheme: HyperOsColorScheme
        @Composable
        @ReadOnlyComposable
        get() {
            val m = MiuixTheme.colorScheme
            val roles = LocalExpressiveColors.current
            return HyperOsColorScheme(
                primary = m.primary,
                onPrimary = m.onPrimary,
                primaryContainer = m.primaryContainer,
                onPrimaryContainer = m.onPrimaryContainer,
                secondary = m.secondary,
                onSecondary = m.onSecondary,
                secondaryContainer = m.secondaryContainer,
                onSecondaryContainer = m.onSecondaryContainer,
                tertiary = roles.tertiaryFixedDim,
                onTertiary = Color.White,
                tertiaryContainer = m.tertiaryContainer,
                onTertiaryContainer = m.onTertiaryContainer,
                background = m.background,
                onBackground = m.onBackground,
                surface = m.surface,
                onSurface = m.onSurface,
                surfaceVariant = m.surfaceVariant,
                onSurfaceVariant = m.onSurfaceSecondary,
                surfaceContainerLowest = m.surface,
                surfaceContainerLow = m.surfaceContainer,
                surfaceContainer = m.surfaceContainer,
                surfaceContainerHigh = m.surfaceContainerHigh,
                surfaceContainerHighest = m.surfaceContainerHighest,
                outline = m.outline,
                outlineVariant = m.dividerLine,
                error = m.error,
                onError = m.onError,
                errorContainer = m.errorContainer,
                onErrorContainer = m.onErrorContainer,
                inverseSurface = roles.inverseSurface,
                inverseOnSurface = roles.inverseOnSurface
            )
        }

    val typography: StorePointTypography
        get() = Typography

    val shapes: StorePointShapes
        get() = ExpressiveShapes
}
