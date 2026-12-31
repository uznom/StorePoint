package com.munzo.storepoint.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/**
 * HyperOS connected split button built natively on Miuix [Surface] with spring press feedback.
 */
@Composable
fun ExpressiveSplitButton(
    modifier: Modifier = Modifier,
    mainLabel: String,
    onMainClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    mainIcon: (@Composable () -> Unit)? = null,
    containerColor: Color = HyperOsTheme.colorScheme.primary,
    contentColor: Color = HyperOsTheme.colorScheme.onPrimary
) {
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    val mainIntSource = remember { MutableInteractionSource() }
    val secIntSource = remember { MutableInteractionSource() }
    val isMainPressed by mainIntSource.collectIsPressedAsState()
    val isSecPressed by secIntSource.collectIsPressedAsState()

    val arrowRotation by animateFloatAsState(
        targetValue = if (isSecPressed) 180f else 0f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "secArrowRotation"
    )
    val mainInnerCorner by animateDpAsState(
        targetValue = if (isMainPressed) 10.dp else 4.dp,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "splitMainCorner"
    )
    val secInnerCorner by animateDpAsState(
        targetValue = if (isSecPressed) 10.dp else 4.dp,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "splitSecCorner"
    )

    Row(
        modifier = modifier.height(50.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val mainShape = RoundedCornerShape(
            topStart = 18.dp, bottomStart = 18.dp, topEnd = mainInnerCorner, bottomEnd = mainInnerCorner
        )
        Surface(
            onClick = {
                feedback.perform(TactileHapticRole.Tap)
                onMainClick()
            },
            interactionSource = mainIntSource,
            shape = mainShape,
            color = containerColor,
            contentColor = contentColor,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .hyperOsPressScale(mainIntSource)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (mainIcon != null) {
                    mainIcon()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = mainLabel,
                    style = HyperOsTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val secShape = RoundedCornerShape(
            topStart = secInnerCorner, bottomStart = secInnerCorner, topEnd = 18.dp, bottomEnd = 18.dp
        )
        Surface(
            onClick = {
                feedback.perform(TactileHapticRole.Tap)
                onSecondaryClick()
            },
            interactionSource = secIntSource,
            shape = secShape,
            color = containerColor,
            contentColor = contentColor,
            modifier = Modifier
                .width(50.dp)
                .fillMaxHeight()
                .hyperOsPressScale(secIntSource)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Expand Split Options",
                    tint = contentColor,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { rotationZ = arrowRotation }
                )
            }
        }
    }
}

/**
 * HyperOS segmented button bar styled on neutral recessed container + elevated active pill.
 */
@Composable
fun ExpressiveButtonGroup(
    modifier: Modifier = Modifier,
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    val containerShape = HyperOsSquircleShape(14.dp)

    Row(
        modifier = modifier
            .background(HyperOsTheme.colorScheme.surfaceContainerHigh, containerShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, title ->
            val isSelected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) HyperOsTheme.colorScheme.surface else Color.Transparent,
                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                label = "btnGroupBg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) HyperOsTheme.colorScheme.onSurface else HyperOsTheme.colorScheme.onSurfaceVariant,
                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                label = "btnGroupFg"
            )

            Surface(
                onClick = {
                    feedback.perform(TactileHapticRole.Tap)
                    onItemSelected(index)
                },
                interactionSource = interactionSource,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .hyperOsPressScale(interactionSource),
                color = containerColor,
                contentColor = contentColor,
                shadowElevation = if (isSelected) 1.dp else 0.dp,
                shape = HyperOsSquircleShape(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = if (isSelected) ExpressiveType.labelLarge else HyperOsTheme.typography.labelLarge,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * HyperOS segmented tabs with crisp floating active card.
 */
@Composable
fun ExpressiveSegmentedTabs(
    modifier: Modifier = Modifier,
    items: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()

    Surface(
        modifier = modifier.height(52.dp),
        shape = HyperOsSquircleShape(14.dp),
        color = HyperOsTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) HyperOsTheme.colorScheme.surface else Color.Transparent,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "TabBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.onSurfaceVariant,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "TabContentColor"
                )

                Surface(
                    onClick = {
                        feedback.perform(TactileHapticRole.Tap)
                        onTabSelected(index)
                    },
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .hyperOsPressScale(interactionSource),
                    shape = HyperOsSquircleShape(11.dp),
                    color = bgColor,
                    shadowElevation = if (isSelected) 1.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item.second?.let { iconVector ->
                            Icon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = item.first,
                            style = if (isSelected) ExpressiveType.labelMedium else HyperOsTheme.typography.labelMedium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * HyperOS scrollable tab strip with Miuix horizontal overscroll bounce.
 */
@Composable
fun ExpressiveScrollablePillTabs(
    modifier: Modifier = Modifier,
    tabs: List<Triple<String, String, ImageVector>>,
    activeTabId: String,
    onTabSelected: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = HyperOsTheme.colorScheme.surfaceContainer,
        shape = HyperOsSquircleShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .hyperOsOverscrollHorizontal()
                .horizontalScroll(scrollState)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (id, label, icon) ->
                val isSelected = activeTabId == id
                val interactionSource = remember { MutableInteractionSource() }
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.surface,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "ScrollTabBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) HyperOsTheme.colorScheme.onPrimary else HyperOsTheme.colorScheme.onSurface,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "ScrollTabContent"
                )

                Surface(
                    onClick = {
                        feedback.perform(TactileHapticRole.Tap)
                        onTabSelected(id)
                    },
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tab_$id")
                        .hyperOsPressScale(interactionSource),
                    shape = HyperOsSquircleShape(12.dp),
                    color = bgColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = if (isSelected) ExpressiveType.labelMedium else HyperOsTheme.typography.labelMedium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * HyperOS crisp pill badge for stock indicators, UOM tags, and quick flags.
 */
@Composable
fun ExpressivePillBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = HyperOsTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = HyperOsTheme.colorScheme.onSurfaceVariant,
    icon: ImageVector? = null,
    bold: Boolean = true
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = if (bold) ExpressiveType.labelSmall else HyperOsTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * HyperOS section header with clean uppercase label and optional tinted squircle icon chip.
 */
@Composable
fun ExpressiveSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = HyperOsTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ExpressiveSectionIndicator(icon = icon, accentColor = accentColor)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = ExpressiveType.labelMedium,
                color = accentColor,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
private fun ExpressiveSectionIndicator(icon: ImageVector?, accentColor: Color) {
    if (icon != null) {
        Surface(
            shape = HyperOsSquircleShape(9.dp),
            color = accentColor.copy(alpha = 0.14f),
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .size(width = 3.5.dp, height = 18.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
    }
}

/**
 * HyperOS metric KPI card with continuous squircle corners, tabular figures, and tinted icon chip.
 */
@Composable
fun ExpressiveMetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = HyperOsTheme.colorScheme.primary
) {
    val metrics = LocalAdaptiveMetrics.current
    HeroCard(
        modifier = modifier.tactileBounce(),
        shape = ExpressiveCardShape,
        backgroundColor = HyperOsTheme.colorScheme.surface,
        borderColor = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        borderWidth = 0.75.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(metrics.cardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = ExpressiveType.labelMedium,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (icon != null) {
                    Surface(
                        shape = HyperOsSquircleShape(10.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = value,
                style = ExpressiveType.headlineSmall.tabular,
                color = HyperOsTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.elasticValuePop(value)
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
