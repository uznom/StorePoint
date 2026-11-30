package com.munzo.storepoint.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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

/**
 * Material 3 Expressive 1.5.0 Split Button.
 * Connected primary + chevron action pills with press-state corner morphing and spring physics.
 */
@Composable
fun ExpressiveSplitButton(
    modifier: Modifier = Modifier,
    mainLabel: String,
    onMainClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    mainIcon: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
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
        targetValue = if (isMainPressed) 12.dp else 4.dp,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "splitMainCorner"
    )
    val secInnerCorner by animateDpAsState(
        targetValue = if (isSecPressed) 12.dp else 4.dp,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "splitSecCorner"
    )

    Row(
        modifier = modifier.height(52.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val mainShape = RoundedCornerShape(
            topStart = 26.dp,
            bottomStart = 26.dp,
            topEnd = mainInnerCorner,
            bottomEnd = mainInnerCorner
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
            shadowElevation = 2.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .springStretchPress(mainIntSource)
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
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val secShape = RoundedCornerShape(
            topStart = secInnerCorner,
            bottomStart = secInnerCorner,
            topEnd = 26.dp,
            bottomEnd = 26.dp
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
            shadowElevation = 2.dp,
            modifier = Modifier
                .width(52.dp)
                .fillMaxHeight()
                .springStretchPress(secIntSource)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Expand Split Options",
                    tint = contentColor,
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer { rotationZ = arrowRotation }
                )
            }
        }
    }
}

/**
 * Material 3 Expressive 1.5.0 Connected Shape-Shifting Button Group.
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

    Row(
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(24.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, title ->
            val isSelected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val cornerDp by animateDpAsState(
                targetValue = when {
                    isSelected -> 20.dp
                    isPressed -> 12.dp
                    else -> 8.dp
                },
                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
                label = "btnGroupCorner"
            )
            val shape = if (isSelected) {
                RoundedCornerShape(cornerDp)
            } else {
                when (index) {
                    0 -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = cornerDp, bottomEnd = cornerDp)
                    items.lastIndex -> RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp, topStart = cornerDp, bottomStart = cornerDp)
                    else -> RoundedCornerShape(cornerDp)
                }
            }

            val containerColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                label = "btnGroupBg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    .springStretchPress(interactionSource),
                color = containerColor,
                contentColor = contentColor,
                shape = shape
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
 * Material 3 Expressive 1.5.0 Segmented Floating Pill Tabs.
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
        modifier = modifier.height(54.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "TabBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        .springStretchPress(interactionSource),
                    shape = CircleShape,
                    color = bgColor,
                    shadowElevation = if (isSelected) 2.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.second != null) {
                            Icon(
                                imageVector = item.second!!,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = item.first,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
 * Material 3 Expressive 1.5.0 Scrollable Pill Tab Bar.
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
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (id, label, icon) ->
                val isSelected = activeTabId == id
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val cornerDp by animateDpAsState(
                    targetValue = if (isPressed) 14.dp else 24.dp,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
                    label = "ScrollTabCorner"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    label = "ScrollTabBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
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
                        .heightIn(min = 44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("tab_$id")
                        .springStretchPress(interactionSource),
                    shape = RoundedCornerShape(cornerDp),
                    color = bgColor,
                    border = if (!isSelected) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    } else {
                        null
                    },
                    shadowElevation = if (isSelected) 2.dp else 0.dp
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
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
 * Material 3 Expressive Pill Badge for stock indicators, UOM tags, and quick flags.
 */
@Composable
fun ExpressivePillBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    icon: ImageVector? = null,
    bold: Boolean = true
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Material 3 Expressive 1.5.0 Section Header.
 */
@Composable
fun ExpressiveSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveSectionIndicator(icon = icon, accentColor = accentColor)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                letterSpacing = 0.9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            shape = CircleShape,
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
                .size(width = 4.dp, height = 22.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
    }
}

/**
 * Material 3 Expressive 1.5.0 Metric Stat Card with tabular figures, elastic value pop, and adaptive padding.
 */
@Composable
fun ExpressiveMetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val metrics = LocalAdaptiveMetrics.current
    HeroCard(
        modifier = modifier
            .tactileBounce()
            .expressiveGlassCard(
                cornerRadius = 24.dp,
                accentGlow = accentColor.copy(alpha = 0.16f),
                elevation = 2.dp
            ),
        shape = RoundedCornerShape(24.dp),
        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(metrics.cardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (icon != null) {
                    Surface(
                        shape = CircleShape,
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
                }
            }

            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.tabular,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.elasticValuePop(value)
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
