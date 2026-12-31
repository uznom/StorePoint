package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.MiuixInsetDivider
import com.munzo.storepoint.ui.components.MiuixTintedIconChip
import com.munzo.storepoint.ui.theme.AppThemeMode
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.MotionIntensity
import com.munzo.storepoint.ui.theme.StoreAlertPreferences
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.celebratePulse
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.extra.SuperSwitch

/**
 * In-App Appearance (System / Light / Dark Theme) & Configurable Inventory Alert Thresholds
 * rendered inside Admin Settings using HyperOS Miuix preference controls.
 */
@Composable
fun AdminAppearanceSettingsSection(viewModel: StorePointViewModel) {
    val tactile = rememberTactileFeedback()
    val themeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
    val motionIntensity by viewModel.motionIntensity.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()
    val expiryWarningDays by viewModel.expiryWarningDays.collectAsStateWithLifecycle()
    var motionPreviewPulse by remember { mutableIntStateOf(0) }

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_appearance_settings_card"),
        backgroundColor = HyperOsTheme.colorScheme.surfaceContainerLow,
        borderColor = HyperOsTheme.colorScheme.outlineVariant,
        shape = HeroUITheme.radius.xxl
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiuixTintedIconChip(
                    icon = Icons.Default.Devices,
                    tint = HyperOsTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = stringResource(R.string.settings_appearance_alerts_title),
                        style = HyperOsTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_appearance_alerts_subtitle),
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Theme Mode Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme_mode_label),
                    style = HyperOsTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        HeroFilterChip(
                            selected = themeMode == mode,
                            onClick = {
                                tactile.perform(TactileHapticRole.CartAdjust)
                                viewModel.setAppThemeMode(mode)
                            },
                            label = { Text(mode.label, fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            HorizontalDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // 1b. Motion Energy Selector (Subtle / Expressive / Playful)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        MiuixTintedIconChip(
                            icon = Icons.Default.Speed,
                            tint = HyperOsTheme.colorScheme.primary,
                            size = 32.dp,
                            iconSize = 17.dp,
                            cornerRadius = 10.dp
                        )
                        Column {
                            Text(
                                text = "Motion Energy",
                                style = HyperOsTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                            Text(
                                text = motionIntensity.description,
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.primaryContainer,
                        modifier = Modifier.celebratePulse(motionPreviewPulse)
                    ) {
                        Text(
                            text = motionIntensity.label,
                            style = HyperOsTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MotionIntensity.entries.forEach { level ->
                        HeroFilterChip(
                            selected = motionIntensity == level,
                            onClick = {
                                tactile.perform(TactileHapticRole.CartAdjust)
                                viewModel.setMotionIntensity(level)
                                motionPreviewPulse++
                            },
                            label = { Text(level.label, fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("motion_intensity_${level.name.lowercase()}")
                        )
                    }
                }
            }

            MiuixInsetDivider(startIndent = 42.dp)

            // 1c. Haptic Feedback Toggle (Miuix SuperSwitch)
            Surface(
                shape = HyperOsSquircleShape(16.dp),
                color = HyperOsTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                SuperSwitch(
                    checked = hapticsEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setHapticsEnabled(enabled)
                        if (enabled) tactile.perform(TactileHapticRole.ConfirmSuccess)
                    },
                    title = "Haptic Feedback",
                    summary = "Subtle tactile cues on scans, cart taps, and alerts",
                    leftAction = {
                        MiuixTintedIconChip(
                            icon = Icons.Default.Bolt,
                            tint = HyperOsTheme.colorScheme.secondary,
                            size = 32.dp,
                            iconSize = 17.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("haptics_enabled_switch")
                )
            }

            HorizontalDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // 2. Low-Stock Alert Threshold Control
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        MiuixTintedIconChip(
                            icon = Icons.Default.Inventory2,
                            tint = HyperOsTheme.colorScheme.primary,
                            size = 32.dp,
                            iconSize = 17.dp,
                            cornerRadius = 10.dp
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.settings_low_stock_threshold_label),
                                style = HyperOsTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Flag tracked items at or below this count",
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val canDec = lowStockThreshold > StoreAlertPreferences.MIN_LOW_STOCK_THRESHOLD
                        Surface(
                            onClick = {
                                if (canDec) {
                                    tactile.perform(TactileHapticRole.CartAdjust)
                                    viewModel.setLowStockThreshold(lowStockThreshold - 1)
                                }
                            },
                            enabled = canDec,
                            shape = CircleShape,
                            color = if (canDec) HyperOsTheme.colorScheme.secondaryContainer else HyperOsTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("low_stock_threshold_dec")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Remove,
                                    contentDescription = "Decrease low stock threshold",
                                    tint = if (canDec) HyperOsTheme.colorScheme.onSecondaryContainer else HyperOsTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = HyperOsSquircleShape(14.dp),
                            color = HyperOsTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, HyperOsTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "$lowStockThreshold",
                                style = HyperOsTheme.typography.titleMedium.tabular,
                                fontWeight = FontWeight.ExtraBold,
                                color = HyperOsTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("low_stock_threshold_value")
                            )
                        }
                        val canInc = lowStockThreshold < StoreAlertPreferences.MAX_LOW_STOCK_THRESHOLD
                        Surface(
                            onClick = {
                                if (canInc) {
                                    tactile.perform(TactileHapticRole.CartAdjust)
                                    viewModel.setLowStockThreshold(lowStockThreshold + 1)
                                }
                            },
                            enabled = canInc,
                            shape = CircleShape,
                            color = if (canInc) HyperOsTheme.colorScheme.secondaryContainer else HyperOsTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("low_stock_threshold_inc")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Increase low stock threshold",
                                    tint = if (canInc) HyperOsTheme.colorScheme.onSecondaryContainer else HyperOsTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hyperOsOverscrollHorizontal()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StoreAlertPreferences.lowStockPresets.forEach { preset ->
                        HeroFilterChip(
                            selected = lowStockThreshold == preset,
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                viewModel.setLowStockThreshold(preset)
                            },
                            label = { Text("≤ $preset units", fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("low_stock_preset_$preset")
                        )
                    }
                }
            }

            HorizontalDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // 3. Expiry Warning Window Control
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        MiuixTintedIconChip(
                            icon = Icons.Default.Schedule,
                            tint = HyperOsTheme.colorScheme.tertiary,
                            size = 32.dp,
                            iconSize = 17.dp,
                            cornerRadius = 10.dp
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.settings_expiry_window_label),
                                style = HyperOsTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Highlight perishable products expiring soon",
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HeroChip(
                        text = "$expiryWarningDays days",
                        color = HeroColor.Primary,
                        variant = HeroChipVariant.Flat
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hyperOsOverscrollHorizontal()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StoreAlertPreferences.expiryWindowPresets.forEach { days ->
                        HeroFilterChip(
                            selected = expiryWarningDays == days,
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                viewModel.setExpiryWarningDays(days)
                            },
                            label = { Text("$days days", fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("expiry_window_preset_$days")
                        )
                    }
                }
            }
        }
    }
}
