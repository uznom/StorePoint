package com.munzo.storepoint.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
    darkColorScheme(
        primary = BluePrimaryDark,
        onPrimary = Color(0xFF0A1633),
        secondary = BlueSecondaryDark,
        onSecondary = Color(0xFF0F1B3D),
        tertiary = BlueTertiaryDark,
        onTertiary = Color(0xFF280647),
        primaryContainer = PrimaryContainerDark,
        onPrimaryContainer = OnPrimaryContainerDark,
        secondaryContainer = SecondaryContainerDark,
        onSecondaryContainer = OnSecondaryContainerDark,
        tertiaryContainer = TertiaryContainerDark,
        onTertiaryContainer = OnTertiaryContainerDark,
        background = BackgroundDark,
        onBackground = Color(0xFFE3E2E6),
        surface = SurfaceDark,
        onSurface = Color(0xFFE3E2E6),
        surfaceVariant = SurfaceVariantDark,
        onSurfaceVariant = Color(0xFFC4C6CF),
        surfaceContainerLowest = SurfaceContainerLowestDark,
        surfaceContainerLow = SurfaceContainerLowDark,
        surfaceContainer = SurfaceContainerDark,
        surfaceContainerHigh = SurfaceContainerHighDark,
        surfaceContainerHighest = SurfaceContainerHighestDark,
        outline = OutlineDark,
        outlineVariant = OutlineVariantDark,
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )

private val LightColorScheme =
    lightColorScheme(
        primary = BluePrimary,
        onPrimary = Color.White,
        secondary = BlueSecondary,
        onSecondary = Color.White,
        tertiary = BlueTertiary,
        onTertiary = Color.White,
        primaryContainer = PrimaryContainerLight,
        onPrimaryContainer = OnPrimaryContainerLight,
        secondaryContainer = SecondaryContainerLight,
        onSecondaryContainer = OnSecondaryContainerLight,
        tertiaryContainer = TertiaryContainerLight,
        onTertiaryContainer = OnTertiaryContainerLight,
        background = BackgroundLight,
        onBackground = Color(0xFF1A1C1E),
        surface = SurfaceLight,
        onSurface = Color(0xFF1A1C1E),
        surfaceVariant = SurfaceVariantLight,
        onSurfaceVariant = Color(0xFF43474E),
        surfaceContainerLowest = SurfaceContainerLowestLight,
        surfaceContainerLow = SurfaceContainerLowLight,
        surfaceContainer = SurfaceContainerLight,
        surfaceContainerHigh = SurfaceContainerHighLight,
        surfaceContainerHighest = SurfaceContainerHighestLight,
        outline = OutlineLight,
        outlineVariant = OutlineVariantLight,
        error = ErrorLight,
        onError = OnErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )

/**
 * Primary theme for StorePoint POS.
 * Powered by Material 3 Expressive 1.5.0 ([MaterialExpressiveTheme]):
 *  - Physics-based [ExpressiveMotion.motionScheme] (expressive springs, snapping to standard when
 *    system "Remove animations" is enabled).
 *  - Bundled Plus Jakarta Sans + Inter variable typography with 30-style baseline & emphasized scale.
 *  - WCAG-AA audited color roles (`dynamicColor = false` by default to guarantee contrast across
 *    commercial POS terminals; see `ThemeContrastTest`).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StorePointTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    motionIntensity: MotionIntensity = MotionIntensity.EXPRESSIVE,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reduceMotion = remember { readSystemReduceMotion(context) }

    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    val roles = if (darkTheme) ExpressiveRolesDark else ExpressiveRolesLight
    val motionScheme = remember(reduceMotion, motionIntensity) {
        ExpressiveMotion.motionScheme(reduceMotion, motionIntensity)
    }
    val adaptiveMetrics = com.munzo.storepoint.ui.layout.rememberAdaptiveMetrics()

    HeroUIThemeProvider(
        darkTheme = darkTheme,
        colorScheme = colorScheme,
        roles = roles
    ) {
        CompositionLocalProvider(
            LocalReduceMotion provides reduceMotion,
            LocalMotionIntensity provides motionIntensity,
            LocalHapticsEnabled provides hapticsEnabled,
            LocalExpressiveColors provides roles,
            com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics provides adaptiveMetrics
        ) {
            MaterialExpressiveTheme(
                colorScheme = colorScheme,
                motionScheme = motionScheme,
                shapes = ExpressiveShapes,
                typography = Typography,
                content = content
            )
        }
    }
}

/**
 * Backward-compatible alias for StorePointTheme.
 */
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    motionIntensity: MotionIntensity = MotionIntensity.EXPRESSIVE,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    StorePointTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        motionIntensity = motionIntensity,
        hapticsEnabled = hapticsEnabled,
        content = content
    )
}
