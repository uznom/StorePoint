package com.munzo.storepoint.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Primary theme for StorePoint POS powered natively by **Miuix** (`top.yukonga.miuix.kmp`).
 * Provides authentic Xiaomi HyperOS neutral light/dark surfaces with Xiaomi Blue accents,
 * continuous squircle geometry, bundled geometric typography, overscroll physics, and
 * semantic tactile haptics.
 */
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

    val miuixColors = remember(darkTheme) {
        if (darkTheme) hyperOsDarkColorScheme() else hyperOsLightColorScheme()
    }
    val miuixTextStyles = remember { hyperOsTextStyles() }
    val roles = if (darkTheme) ExpressiveRolesDark else ExpressiveRolesLight
    val adaptiveMetrics = com.munzo.storepoint.ui.layout.rememberAdaptiveMetrics()

    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalMotionIntensity provides motionIntensity,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalExpressiveColors provides roles,
        com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics provides adaptiveMetrics
    ) {
        MiuixTheme(
            colors = miuixColors,
            textStyles = miuixTextStyles
        ) {
            HeroUIThemeProvider(
                darkTheme = darkTheme,
                miuixColors = miuixColors,
                roles = roles,
                content = content
            )
        }
    }
}

/** Backward-compatible alias for [StorePointTheme]. */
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
