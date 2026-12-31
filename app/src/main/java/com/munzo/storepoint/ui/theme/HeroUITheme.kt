package com.munzo.storepoint.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.Colors

/**
 * Semantic design tokens bridged directly to Miuix HyperOS [Colors] and [ExpressiveColorRoles].
 */
data class HeroUIColors(
    val background: Color,
    val foreground: Color,
    val surface: Color,
    val surfaceForeground: Color,
    val surfaceSecondary: Color,
    val surfaceTertiary: Color,
    val overlay: Color,
    val border: Color,
    val separator: Color,
    val fieldBackground: Color,
    val fieldBorder: Color,
    val muted: Color,
    val accent: Color,
    val accentForeground: Color,
    val success: Color,
    val successForeground: Color,
    val warning: Color,
    val warningForeground: Color,
    val danger: Color,
    val dangerForeground: Color,
    val defaultBtn: Color,
    val defaultForeground: Color,
    val isDark: Boolean
)

val HeroUILightColors = HeroUIColors(
    background = BackgroundLight,
    foreground = OnBackgroundLight,
    surface = SurfaceContainerLowestLight,
    surfaceForeground = OnBackgroundLight,
    surfaceSecondary = SurfaceContainerLight,
    surfaceTertiary = SurfaceContainerHighestLight,
    overlay = SurfaceContainerLowLight,
    border = OutlineVariantLight,
    separator = OutlineVariantLight,
    fieldBackground = SurfaceContainerLowLight,
    fieldBorder = OutlineLight,
    muted = OnSurfaceVariantLight,
    accent = BluePrimary,
    accentForeground = Color.White,
    success = SuccessLight,
    successForeground = OnSuccessLight,
    warning = WarningLight,
    warningForeground = OnWarningLight,
    danger = ErrorLight,
    dangerForeground = OnErrorLight,
    defaultBtn = SurfaceContainerHighLight,
    defaultForeground = OnBackgroundLight,
    isDark = false
)

val HeroUIDarkColors = HeroUIColors(
    background = BackgroundDark,
    foreground = OnBackgroundDark,
    surface = SurfaceDark,
    surfaceForeground = OnBackgroundDark,
    surfaceSecondary = SurfaceContainerDark,
    surfaceTertiary = SurfaceContainerHighestDark,
    overlay = SurfaceContainerHighDark,
    border = OutlineVariantDark,
    separator = OutlineVariantDark,
    fieldBackground = SurfaceContainerDark,
    fieldBorder = OutlineDark,
    muted = OnSurfaceVariantDark,
    accent = BluePrimaryDark,
    accentForeground = Color(0xFF06204A),
    success = SuccessDark,
    successForeground = OnSuccessDark,
    warning = WarningDark,
    warningForeground = OnWarningDark,
    danger = ErrorDark,
    dangerForeground = OnErrorDark,
    defaultBtn = SurfaceContainerHighDark,
    defaultForeground = OnBackgroundDark,
    isDark = true
)

/** Derives [HeroUIColors] directly from Miuix [Colors] and [ExpressiveColorRoles]. */
fun heroUIColorsFrom(
    miuixColors: Colors,
    roles: ExpressiveColorRoles,
    isDark: Boolean
): HeroUIColors = HeroUIColors(
    background = miuixColors.background,
    foreground = miuixColors.onSurface,
    surface = miuixColors.surface,
    surfaceForeground = miuixColors.onSurface,
    surfaceSecondary = miuixColors.surfaceContainer,
    surfaceTertiary = miuixColors.surfaceContainerHighest,
    overlay = miuixColors.surfaceContainerHigh,
    border = miuixColors.dividerLine,
    separator = miuixColors.dividerLine,
    fieldBackground = miuixColors.surfaceContainer,
    fieldBorder = miuixColors.outline,
    muted = miuixColors.onSurfaceSecondary,
    accent = miuixColors.primary,
    accentForeground = miuixColors.onPrimary,
    success = roles.success,
    successForeground = roles.onSuccess,
    warning = roles.warning,
    warningForeground = roles.onWarning,
    danger = miuixColors.error,
    dangerForeground = miuixColors.onError,
    defaultBtn = miuixColors.surfaceContainerHigh,
    defaultForeground = miuixColors.onSurface,
    isDark = isDark
)

/** Corner radius tokens aligned with Xiaomi HyperOS continuous squircles. */
object HeroUIRadius {
    val sm = HyperOsSquircleShape(8.dp)
    val md = HyperOsSquircleShape(12.dp)
    val lg = HyperOsSquircleShape(16.dp)
    val xl = HyperOsSquircleShape(18.dp)
    val xxl = HyperOsSquircleShape(24.dp)
    val full = RoundedCornerShape(9999.dp)
}

val LocalHeroUIColors = staticCompositionLocalOf { HeroUILightColors }

object HeroUITheme {
    val colors: HeroUIColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHeroUIColors.current

    val radius = HeroUIRadius
}

@Composable
fun HeroUIThemeProvider(
    darkTheme: Boolean = isSystemInDarkTheme(),
    miuixColors: Colors? = null,
    roles: ExpressiveColorRoles? = null,
    content: @Composable () -> Unit
) {
    val resolvedColors = if (miuixColors != null && roles != null) {
        heroUIColorsFrom(miuixColors, roles, darkTheme)
    } else {
        if (darkTheme) HeroUIDarkColors else HeroUILightColors
    }
    CompositionLocalProvider(LocalHeroUIColors provides resolvedColors) {
        content()
    }
}
