package com.munzo.storepoint.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsPressScale
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

enum class ExpressiveButtonSize(val height: Dp, val hPadding: Dp, val iconSize: Dp) {
    XS(34.dp, 12.dp, 16.dp),
    S(40.dp, 16.dp, 18.dp),
    M(48.dp, 20.dp, 20.dp),
    L(54.dp, 24.dp, 22.dp),
    XL(64.dp, 28.dp, 26.dp);
}

@Composable
fun expressiveButtonTextStyle(size: ExpressiveButtonSize): TextStyle = when (size) {
    ExpressiveButtonSize.XS -> HyperOsTheme.typography.labelMedium
    ExpressiveButtonSize.S -> HyperOsTheme.typography.labelLarge
    ExpressiveButtonSize.M -> HyperOsTheme.typography.labelLarge
    ExpressiveButtonSize.L -> HyperOsTheme.typography.titleMedium
    ExpressiveButtonSize.XL -> HyperOsTheme.typography.titleLarge
}

enum class ExpressiveButtonVariant { FILLED, TONAL, OUTLINED, ELEVATED, TEXT }

@Composable
fun ExpressiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: ImageVector? = null,
    variant: ExpressiveButtonVariant = ExpressiveButtonVariant.FILLED,
    size: ExpressiveButtonSize = ExpressiveButtonSize.M,
    enabled: Boolean = true,
    testTag: String? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberTactileFeedback()
    val c = HyperOsTheme.colorScheme
    val shape = HyperOsSquircleShape(14.dp)

    val (defaultBg, defaultFg) = when (variant) {
        ExpressiveButtonVariant.FILLED -> c.primary to c.onPrimary
        ExpressiveButtonVariant.TONAL -> c.surfaceContainerHigh to c.onSurface
        ExpressiveButtonVariant.OUTLINED -> Color.Transparent to c.primary
        ExpressiveButtonVariant.ELEVATED -> c.surface to c.onSurface
        ExpressiveButtonVariant.TEXT -> Color.Transparent to c.primary
    }
    val bg = (containerColor ?: defaultBg).let { if (enabled) it else it.copy(alpha = 0.4f) }
    val fg = (contentColor ?: defaultFg).let { if (enabled) it else it.copy(alpha = 0.45f) }
    val border = if (variant == ExpressiveButtonVariant.OUTLINED) {
        BorderStroke(1.dp, (contentColor ?: containerColor ?: c.outline).copy(alpha = if (enabled) 1f else 0.4f))
    } else null

    Surface(
        onClick = {
            feedback.perform(TactileHapticRole.Tap)
            onClick()
        },
        modifier = modifier
            .minTouchTarget()
            .height(size.height.coerceAtLeast(48.dp))
            .hyperOsPressScale(interactionSource = interaction, enabled = enabled)
            .let { if (testTag != null) it.testTag(testTag) else it },
        enabled = enabled,
        shape = shape,
        color = bg,
        contentColor = fg,
        border = border,
        shadowElevation = if (variant == ExpressiveButtonVariant.ELEVATED) 1.dp else 0.dp,
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier.padding(horizontal = size.hPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(size.iconSize))
                if (label != null) Spacer(Modifier.width(8.dp))
            }
            if (label != null) {
                Text(
                    text = label,
                    style = expressiveButtonTextStyle(size),
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ExpressiveButtonGroup(
    options: List<Pair<ImageVector?, String>>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    connected: Boolean = true,
) {
    val feedback = rememberTactileFeedback()
    if (connected) {
        Surface(
            modifier = modifier,
            shape = HyperOsSquircleShape(14.dp),
            color = HyperOsTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                options.forEachIndexed { index, (icon, label) ->
                    val selected = selectedIndex == index
                    Surface(
                        onClick = {
                            feedback.perform(TactileHapticRole.Tap)
                            onSelected(index)
                        },
                        shape = HyperOsSquircleShape(11.dp),
                        color = if (selected) HyperOsTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier.weight(1f).minTouchTarget()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (icon != null) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (selected) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = label,
                                style = HyperOsTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) HyperOsTheme.colorScheme.onSurface else HyperOsTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, (icon, label) ->
                ExpressiveButton(
                    onClick = { onSelected(index) },
                    label = label,
                    icon = icon,
                    variant = if (selectedIndex == index) ExpressiveButtonVariant.FILLED else ExpressiveButtonVariant.TONAL,
                    size = ExpressiveButtonSize.S
                )
            }
        }
    }
}

data class ExpressiveFabMenuItem(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun ExpressiveFabMenu(
    items: List<ExpressiveFabMenuItem>,
    modifier: Modifier = Modifier,
    mainIcon: ImageVector = Icons.Filled.Add,
    mainLabel: String = "Actions",
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    val interaction = remember { MutableInteractionSource() }

    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        items.forEachIndexed { index, item ->
            val enterDelay = if (reduceMotion) 0 else (items.size - 1 - index) * 30
            var appeared by remember { mutableStateOf(!expanded) }
            LaunchedEffect(expanded) {
                appeared = !expanded
                if (expanded) delay(enterDelay.toLong())
                appeared = true
            }
            val itemScale by animateFloatAsState(
                targetValue = if (appeared && expanded) 1f else 0.4f,
                animationSpec = if (reduceMotion) snap() else spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "fabItemScale"
            )
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                exit = shrinkVertically()
            ) {
                Surface(
                    shape = HyperOsSquircleShape(14.dp),
                    color = HyperOsTheme.colorScheme.surface,
                    contentColor = HyperOsTheme.colorScheme.onSurface,
                    shadowElevation = 2.dp,
                    border = BorderStroke(0.75.dp, HyperOsTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .padding(vertical = 5.dp)
                        .scale(itemScale)
                        .minTouchTarget()
                        .clickable {
                            feedback.perform(TactileHapticRole.Tap)
                            item.onClick()
                            onExpandedChange(false)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(item.icon, contentDescription = null, tint = HyperOsTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        Text(item.label, style = HyperOsTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        val fabWidth by animateDpAsState(
            targetValue = if (expanded) 132.dp else 56.dp,
            animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 380f),
            label = "fabWidth"
        )
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .width(fabWidth)
                .height(56.dp)
                .hyperOsPressScale(interactionSource = interaction)
                .clip(if (expanded) HyperOsSquircleShape(18.dp) else CircleShape)
                .background(HyperOsTheme.colorScheme.primary)
                .clickable(interactionSource = interaction, indication = null) {
                    feedback.perform(TactileHapticRole.Tap)
                    onExpandedChange(!expanded)
                },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(mainLabel, style = HyperOsTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(6.dp))
                    Icon(mainIcon, contentDescription = null, tint = HyperOsTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
            androidx.compose.animation.AnimatedVisibility(visible = !expanded, enter = fadeIn(), exit = fadeOut()) {
                Icon(mainIcon, contentDescription = mainLabel, tint = HyperOsTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
            }
        }
    }
}
