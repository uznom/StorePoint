package com.munzo.storepoint.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Semantic design tokens bridged directly to StorePoint's WCAG-AA Material 3 Expressive 1.5.0
 * ColorScheme and ExpressiveColorRoles. Eliminates color drift between HeroUI wrappers and
 * native M3E components across all screens.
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
    foreground = Color(0xFF1A1C1E),
    surface = SurfaceContainerLowestLight,
    surfaceForeground = Color(0xFF1A1C1E),
    surfaceSecondary = SurfaceContainerLight,
    surfaceTertiary = SurfaceContainerHighestLight,
    overlay = SurfaceContainerLowLight,
    border = OutlineVariantLight,
    separator = OutlineVariantLight,
    fieldBackground = SurfaceContainerLowLight,
    fieldBorder = OutlineLight,
    muted = Color(0xFF43474E),
    accent = BluePrimary,
    accentForeground = Color.White,
    success = SuccessLight,
    successForeground = OnSuccessLight,
    warning = WarningLight,
    warningForeground = OnWarningLight,
    danger = ErrorLight,
    dangerForeground = OnErrorLight,
    defaultBtn = SurfaceContainerHighLight,
    defaultForeground = OnPrimaryContainerLight,
    isDark = false
)

val HeroUIDarkColors = HeroUIColors(
    background = BackgroundDark,
    foreground = Color(0xFFE3E2E6),
    surface = SurfaceContainerLowDark,
    surfaceForeground = Color(0xFFE3E2E6),
    surfaceSecondary = SurfaceContainerDark,
    surfaceTertiary = SurfaceContainerHighestDark,
    overlay = SurfaceContainerHighDark,
    border = OutlineVariantDark,
    separator = OutlineVariantDark,
    fieldBackground = SurfaceContainerDark,
    fieldBorder = OutlineDark,
    muted = Color(0xFFC4C6CF),
    accent = BluePrimaryDark,
    accentForeground = Color(0xFF0A1633),
    success = SuccessDark,
    successForeground = OnSuccessDark,
    warning = WarningDark,
    warningForeground = OnWarningDark,
    danger = ErrorDark,
    dangerForeground = OnErrorDark,
    defaultBtn = SurfaceContainerHighDark,
    defaultForeground = OnPrimaryContainerDark,
    isDark = true
)

/** Derives [HeroUIColors] directly from the active M3E [ColorScheme] and [ExpressiveColorRoles]. */
fun heroUIColorsFrom(
    colorScheme: ColorScheme,
    roles: ExpressiveColorRoles,
    isDark: Boolean
): HeroUIColors = HeroUIColors(
    background = colorScheme.background,
    foreground = colorScheme.onSurface,
    surface = if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceContainerLowest,
    surfaceForeground = colorScheme.onSurface,
    surfaceSecondary = colorScheme.surfaceContainer,
    surfaceTertiary = colorScheme.surfaceContainerHighest,
    overlay = colorScheme.surfaceContainerHigh,
    border = colorScheme.outlineVariant,
    separator = colorScheme.outlineVariant,
    fieldBackground = if (isDark) colorScheme.surfaceContainer else colorScheme.surfaceContainerLow,
    fieldBorder = colorScheme.outline,
    muted = colorScheme.onSurfaceVariant,
    accent = colorScheme.primary,
    accentForeground = colorScheme.onPrimary,
    success = roles.success,
    successForeground = roles.onSuccess,
    warning = roles.warning,
    warningForeground = roles.onWarning,
    danger = colorScheme.error,
    dangerForeground = colorScheme.onError,
    defaultBtn = colorScheme.surfaceContainerHigh,
    defaultForeground = colorScheme.onSurface,
    isDark = isDark
)

/** Corner radius tokens aligned with Material 3 Expressive 1.5.0 shape scale. */
object HeroUIRadius {
    val sm = RoundedCornerShape(8.dp)
    val md = RoundedCornerShape(12.dp)
    val lg = RoundedCornerShape(16.dp)
    val xl = RoundedCornerShape(20.dp)
    val xxl = RoundedCornerShape(28.dp)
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
    colorScheme: ColorScheme? = null,
    roles: ExpressiveColorRoles? = null,
    content: @Composable () -> Unit
) {
    val resolvedColors = if (colorScheme != null && roles != null) {
        heroUIColorsFrom(colorScheme, roles, darkTheme)
    } else {
        if (darkTheme) HeroUIDarkColors else HeroUILightColors
    }
    CompositionLocalProvider(LocalHeroUIColors provides resolvedColors) {
        content()
    }
}
