package com.munzo.storepoint.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.layout.WindowLayout
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberHyperOsSinkFeedback
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * Primary StorePoint card built directly on native Miuix [Card] with HyperOS continuous
 * corners, borderless tonal separation by default, and native [PressFeedbackType.Sink] physics
 * when interactive.
 */
@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = HeroUITheme.radius.xl,
    backgroundColor: Color = HeroUITheme.colors.surface,
    borderColor: Color = HeroUITheme.colors.border,
    borderWidth: Dp = 0.dp,
    elevation: Dp = 0.dp,
    colors: HyperOsCardColors? = null,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val feedback = rememberTactileFeedback()
    val finalBg = colors?.containerColor ?: backgroundColor
    val finalContent = if (colors != null && colors.contentColor != Color.Unspecified) {
        colors.contentColor
    } else {
        HyperOsTheme.colorScheme.onSurface
    }
    val finalBorder = border ?: if (borderWidth > 0.dp) BorderStroke(borderWidth, borderColor) else null
    val cornerRadius = when (shape) {
        is HyperOsSquircleShape -> shape.radius
        else -> 18.dp
    }
    val cardMod = if (finalBorder != null) {
        modifier.border(finalBorder, HyperOsSquircleShape(cornerRadius))
    } else {
        modifier
    }

    if (onClick != null) {
        Card(
            modifier = cardMod,
            cornerRadius = cornerRadius,
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(color = finalBg, contentColor = finalContent),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            },
            content = content
        )
    } else {
        Card(
            modifier = cardMod,
            cornerRadius = cornerRadius,
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(color = finalBg, contentColor = finalContent),
            content = content
        )
    }
}

@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = HeroUITheme.radius.xl,
    backgroundColor: Color = HeroUITheme.colors.surface,
    borderColor: Color = HeroUITheme.colors.border,
    borderWidth: Dp = 0.dp,
    elevation: HyperOsCardElevation,
    colors: HyperOsCardColors? = null,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) = HeroCard(
    modifier = modifier,
    shape = shape,
    backgroundColor = backgroundColor,
    borderColor = borderColor,
    borderWidth = borderWidth,
    elevation = elevation.defaultElevation,
    colors = colors,
    border = border,
    onClick = onClick,
    content = content
)

@Composable
fun HeroCardHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = HeroUITheme.colors.accent,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            if (icon != null) {
                MiuixTintedIconChip(icon = icon, tint = iconColor, size = 38.dp, iconSize = 19.dp)
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = title,
                    style = ExpressiveType.titleMedium,
                    color = HeroUITheme.colors.foreground
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = HyperOsTheme.typography.bodySmall,
                        color = HeroUITheme.colors.muted
                    )
                }
            }
        }
        if (action != null) {
            Spacer(modifier = Modifier.width(12.dp))
            action()
        }
    }
}

@Composable
fun HeroCardBody(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth().padding(padding)) { content() }
}

@Composable
fun HeroCardFooter(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) { content() }
}

@Composable
fun HeroChip(
    text: String,
    modifier: Modifier = Modifier,
    color: HeroColor = HeroColor.Primary,
    variant: HeroChipVariant = HeroChipVariant.Flat,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val c = HeroUITheme.colors
    val roles = expressiveColors()
    val feedback = rememberTactileFeedback()
    val sinkFeedback = rememberHyperOsSinkFeedback()
    val (bg, fg, border) = when (color) {
        HeroColor.Primary -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.accent, c.accentForeground, null)
            HeroChipVariant.Flat -> Triple(HyperOsTheme.colorScheme.primaryContainer, HyperOsTheme.colorScheme.onPrimaryContainer, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.accent, BorderStroke(1.dp, c.accent.copy(alpha = 0.55f)))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
        HeroColor.Success -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.success, c.successForeground, null)
            HeroChipVariant.Flat -> Triple(roles.successContainer, roles.onSuccessContainer, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.success, BorderStroke(1.dp, c.success.copy(alpha = 0.55f)))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
        HeroColor.Warning -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.warning, c.warningForeground, null)
            HeroChipVariant.Flat -> Triple(roles.warningContainer, roles.onWarningContainer, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.warning, BorderStroke(1.dp, c.warning.copy(alpha = 0.55f)))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
        HeroColor.Danger -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.danger, c.dangerForeground, null)
            HeroChipVariant.Flat -> Triple(HyperOsTheme.colorScheme.errorContainer, HyperOsTheme.colorScheme.onErrorContainer, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.danger, BorderStroke(1.dp, c.danger.copy(alpha = 0.55f)))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
        HeroColor.Default -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.defaultBtn, c.defaultForeground, null)
            HeroChipVariant.Flat -> Triple(HyperOsTheme.colorScheme.surfaceContainerHigh, HyperOsTheme.colorScheme.onSurfaceVariant, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.muted, BorderStroke(1.dp, c.border))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
    }

    val chipShape = HeroUITheme.radius.full
    val chipModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        modifier
            .minTouchTarget()
            .clip(chipShape)
            .clickable(interactionSource = interactionSource, indication = sinkFeedback) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            }
    } else modifier

    Surface(modifier = chipModifier, shape = chipShape, color = bg, border = border) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (variant == HeroChipVariant.Dot) {
                val dotColor = when (color) {
                    HeroColor.Primary -> c.accent
                    HeroColor.Success -> c.success
                    HeroColor.Warning -> c.warning
                    HeroColor.Danger -> c.danger
                    HeroColor.Default -> c.muted
                }
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                Spacer(modifier = Modifier.width(6.dp))
            } else if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                color = fg,
                style = HyperOsTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun HeroFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    color: HeroColor = HeroColor.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true
) = HeroChip(
    text = label,
    modifier = modifier,
    color = if (selected) color else HeroColor.Default,
    variant = if (selected) HeroChipVariant.Solid else HeroChipVariant.Flat,
    icon = icon,
    onClick = if (enabled) onClick else null
)

@Composable
fun HeroFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: HeroColor = HeroColor.Primary,
    leadingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    label: @Composable () -> Unit
) {
    val c = HeroUITheme.colors
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    val sinkFeedback = rememberHyperOsSinkFeedback()
    val (targetBg, targetFg) = if (selected) {
        when (color) {
            HeroColor.Primary -> c.accent to c.accentForeground
            HeroColor.Success -> c.success to c.successForeground
            HeroColor.Warning -> c.warning to c.warningForeground
            HeroColor.Danger -> c.danger to c.dangerForeground
            HeroColor.Default -> c.defaultBtn to c.defaultForeground
        }
    } else {
        HyperOsTheme.colorScheme.surfaceContainerHigh to HyperOsTheme.colorScheme.onSurfaceVariant
    }

    val bg by animateColorAsState(
        targetValue = if (enabled) targetBg else targetBg.copy(alpha = 0.45f),
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
        label = "filterChipBg"
    )
    val fg by animateColorAsState(
        targetValue = targetFg,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
        label = "filterChipFg"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val chipShape = HyperOsSquircleShape(12.dp)
    val chipModifier = if (enabled) {
        modifier
            .minTouchTarget()
            .clip(chipShape)
            .clickable(interactionSource = interactionSource, indication = sinkFeedback) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            }
    } else modifier

    Surface(modifier = chipModifier, shape = chipShape, color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            CompositionLocalProvider(LocalContentColor provides fg) { label() }
        }
    }
}

/**
 * Native Miuix [TabRow] wrapper using gaze-capsule continuous rounded rectangles for HyperOS tabs.
 */
@Composable
fun HyperOsTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    val feedback = rememberTactileFeedback()
    TabRow(
        tabs = tabs,
        selectedTabIndex = selectedTabIndex,
        modifier = modifier,
        colors = TabRowDefaults.tabRowColors(
            backgroundColor = HyperOsTheme.colorScheme.surfaceContainerHigh,
            contentColor = HyperOsTheme.colorScheme.onSurfaceVariant,
            selectedBackgroundColor = HyperOsTheme.colorScheme.surface,
            selectedContentColor = HyperOsTheme.colorScheme.primary
        ),
        height = height,
        cornerRadius = 12.dp,
        onTabSelected = { idx ->
            feedback.perform(TactileHapticRole.Tap)
            onTabSelected(idx)
        }
    )
}

@Composable
fun <T> HeroSegmentedTabs(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    iconProvider: ((T) -> ImageVector)? = null
) {
    // Delegate iconless segmented controls straight to native Miuix TabRow for pure HyperOS feel
    if (iconProvider == null) {
        val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)
        HyperOsTabRow(
            tabs = items.map(labelProvider),
            selectedTabIndex = selectedIndex,
            onTabSelected = { index ->
                items.getOrNull(index)?.let(onItemSelected)
            },
            modifier = modifier.heightIn(min = 48.dp)
        )
        return
    }

    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    val sinkFeedback = rememberHyperOsSinkFeedback()
    Surface(
        modifier = modifier,
        shape = HyperOsSquircleShape(14.dp),
        color = HyperOsTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(3.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items.forEach { item ->
                val isSelected = item == selectedItem
                val interactionSource = remember { MutableInteractionSource() }
                val bg by animateColorAsState(
                    targetValue = if (isSelected) HyperOsTheme.colorScheme.surface else Color.Transparent,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "tab_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.onSurfaceVariant,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "tab_fg"
                )

                Surface(
                    shape = HyperOsSquircleShape(11.dp),
                    color = bg,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(HyperOsSquircleShape(11.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = sinkFeedback
                        ) {
                            feedback.perform(TactileHapticRole.Tap)
                            onItemSelected(item)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = iconProvider(item),
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = labelProvider(item),
                            color = fg,
                            style = if (isSelected) ExpressiveType.labelMedium else HyperOsTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

enum class HeroWindowSize { Compact, Medium, Expanded }

@Composable
fun rememberHeroWindowSize(): HeroWindowSize = when (LocalAdaptiveMetrics.current.windowLayout) {
    WindowLayout.Compact -> HeroWindowSize.Compact
    WindowLayout.Medium -> HeroWindowSize.Medium
    WindowLayout.Expanded -> HeroWindowSize.Expanded
}
