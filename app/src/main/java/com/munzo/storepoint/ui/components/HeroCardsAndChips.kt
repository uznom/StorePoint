package com.munzo.storepoint.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardElevation
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.munzo.storepoint.ui.theme.ExpressiveShapeKind
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberExpressiveShape
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.springStretchPress

// =========================================================================
// 2. HeroCard Compound Component (M3E 1.5.0 surfaceContainer hierarchy)
// =========================================================================

@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = HeroUITheme.radius.xl,
    backgroundColor: Color = HeroUITheme.colors.surface,
    borderColor: Color = HeroUITheme.colors.border,
    borderWidth: Dp = 0.dp,
    elevation: Dp = 0.dp,
    colors: CardColors? = null,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val feedback = rememberTactileFeedback()
    val cardModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        modifier
            .springStretchPress(
                interactionSource = interactionSource,
                pressScaleX = 1.015f,
                pressScaleY = 0.97f
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple()
            ) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            }
    } else {
        modifier
    }

    val finalBg = colors?.containerColor ?: backgroundColor
    val finalBorder = border ?: if (borderWidth > 0.dp) BorderStroke(borderWidth, borderColor) else null

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = finalBg,
        tonalElevation = elevation,
        border = finalBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = HeroUITheme.radius.xl,
    backgroundColor: Color = HeroUITheme.colors.surface,
    borderColor: Color = HeroUITheme.colors.border,
    borderWidth: Dp = 0.dp,
    elevation: CardElevation,
    colors: CardColors? = null,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    HeroCard(
        modifier = modifier,
        shape = shape,
        backgroundColor = backgroundColor,
        borderColor = borderColor,
        borderWidth = borderWidth,
        elevation = 0.dp,
        colors = colors,
        border = border,
        onClick = onClick,
        content = content
    )
}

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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            if (icon != null) {
                val badgeShape = rememberExpressiveShape(ExpressiveShapeKind.SQUIRCLE)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(badgeShape)
                        .background(iconColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
                        style = MaterialTheme.typography.bodySmall,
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
    padding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(padding)
    ) {
        content()
    }
}

@Composable
fun HeroCardFooter(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        content()
    }
}

// =========================================================================
// 3. HeroChip (M3E 1.5.0 Pill Tags with Press Morphing)
// =========================================================================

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
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    val (bg, fg, border) = when (color) {
        HeroColor.Primary -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.accent, c.accentForeground, null)
            HeroChipVariant.Flat -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.accent, BorderStroke(1.dp, c.accent))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
        HeroColor.Success -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.success, c.successForeground, null)
            HeroChipVariant.Flat -> Triple(roles.successContainer, roles.onSuccessContainer, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.success, BorderStroke(1.dp, c.success))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
        HeroColor.Warning -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.warning, c.warningForeground, null)
            HeroChipVariant.Flat -> Triple(roles.warningContainer, roles.onWarningContainer, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.warning, BorderStroke(1.dp, c.warning))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
        HeroColor.Danger -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.danger, c.dangerForeground, null)
            HeroChipVariant.Flat -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.danger, BorderStroke(1.dp, c.danger))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
        HeroColor.Default -> when (variant) {
            HeroChipVariant.Solid -> Triple(c.defaultBtn, c.defaultForeground, null)
            HeroChipVariant.Flat -> Triple(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant, null)
            HeroChipVariant.Bordered -> Triple(Color.Transparent, c.muted, BorderStroke(1.dp, c.border))
            HeroChipVariant.Dot -> Triple(c.surfaceSecondary, c.foreground, null)
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerDp by animateDpAsState(
        targetValue = if (onClick != null && isPressed) 8.dp else 20.dp,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "heroChipCorner"
    )
    val chipShape = RoundedCornerShape(cornerDp)

    val chipModifier = if (onClick != null) {
        modifier
            .minimumInteractiveComponentSize()
            .springStretchPress(interactionSource = interactionSource)
            .clip(chipShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple()
            ) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            }
    } else {
        modifier
    }

    Surface(
        modifier = chipModifier,
        shape = chipShape,
        color = bg,
        border = border
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.labelSmall,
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
) {
    HeroChip(
        text = label,
        modifier = modifier,
        color = if (selected) color else HeroColor.Default,
        variant = if (selected) HeroChipVariant.Solid else HeroChipVariant.Flat,
        icon = icon,
        onClick = if (enabled) onClick else null
    )
}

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
    val (targetBg, targetFg, border) = if (selected) {
        when (color) {
            HeroColor.Primary -> Triple(c.accent, c.accentForeground, null)
            HeroColor.Success -> Triple(c.success, c.successForeground, null)
            HeroColor.Warning -> Triple(c.warning, c.warningForeground, null)
            HeroColor.Danger -> Triple(c.danger, c.dangerForeground, null)
            HeroColor.Default -> Triple(c.defaultBtn, c.defaultForeground, null)
        }
    } else {
        Triple(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant, null)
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
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerDp by animateDpAsState(
        targetValue = if (selected || isPressed) 20.dp else 10.dp,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "filterChipCorner"
    )
    val chipShape = RoundedCornerShape(cornerDp)

    val chipModifier = if (enabled) {
        modifier
            .minimumInteractiveComponentSize()
            .springStretchPress(interactionSource = interactionSource)
            .clip(chipShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple()
            ) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            }
    } else {
        modifier
    }

    Surface(
        modifier = chipModifier,
        shape = chipShape,
        color = bg,
        border = border
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            CompositionLocalProvider(LocalContentColor provides fg) {
                label()
            }
        }
    }
}

// =========================================================================
// 4. HeroSegmentedTabs (M3E 1.5.0 Sliding Pills)
// =========================================================================

@Composable
fun <T> HeroSegmentedTabs(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    iconProvider: ((T) -> ImageVector)? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    Surface(
        modifier = modifier,
        shape = HeroUITheme.radius.full,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .padding(4.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = item == selectedItem
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val cornerDp by animateDpAsState(
                    targetValue = when {
                        isSelected -> 24.dp
                        isPressed -> 12.dp
                        else -> 8.dp
                    },
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
                    label = "heroSegCorner"
                )
                val segShape = if (isSelected) {
                    RoundedCornerShape(cornerDp)
                } else {
                    when (index) {
                        0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = cornerDp, bottomEnd = cornerDp)
                        items.lastIndex -> RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp, topStart = cornerDp, bottomStart = cornerDp)
                        else -> RoundedCornerShape(cornerDp)
                    }
                }
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "tab_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "tab_fg"
                )

                Surface(
                    onClick = {
                        feedback.perform(TactileHapticRole.Tap)
                        onItemSelected(item)
                    },
                    interactionSource = interactionSource,
                    shape = segShape,
                    color = bg,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .springStretchPress(interactionSource = interactionSource)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (iconProvider != null) {
                            Icon(
                                imageVector = iconProvider(item),
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = labelProvider(item),
                            color = fg,
                            style = if (isSelected) ExpressiveType.labelMedium else MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. Responsive Screen Layout Classes (Backed by LocalAdaptiveMetrics)
// =========================================================================

enum class HeroWindowSize {
    Compact,
    Medium,
    Expanded
}

@Composable
fun rememberHeroWindowSize(): HeroWindowSize {
    return when (LocalAdaptiveMetrics.current.windowLayout) {
        WindowLayout.Compact -> HeroWindowSize.Compact
        WindowLayout.Medium -> HeroWindowSize.Medium
        WindowLayout.Expanded -> HeroWindowSize.Expanded
    }
}
