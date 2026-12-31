package com.munzo.storepoint.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.theme.ExpressiveInlineLoadingIndicator
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberHyperOsSinkFeedback
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

data class ExpressiveNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector? = null,
)

@Composable
fun ExpressiveNavigationBar(
    items: List<ExpressiveNavItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = rememberTactileFeedback()
    val miuixItems = remember(items, selectedIndex) {
        items.mapIndexed { idx, item ->
            NavigationItem(
                label = item.label,
                icon = if (idx == selectedIndex) item.selectedIcon else (item.unselectedIcon ?: item.selectedIcon)
            )
        }
    }
    NavigationBar(
        items = miuixItems,
        selected = selectedIndex,
        onClick = { index ->
            feedback.perform(TactileHapticRole.Tap)
            onSelected(index)
        },
        modifier = modifier,
        color = HyperOsTheme.colorScheme.surface,
        showDivider = true,
        defaultWindowInsetsPadding = true
    )
}

@Composable
fun ExpressiveChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val feedback = rememberTactileFeedback()
    val sinkFeedback = rememberHyperOsSinkFeedback()
    val pressed = remember { MutableInteractionSource() }
    val shape = HyperOsSquircleShape(12.dp)
    Surface(
        shape = shape,
        modifier = modifier
            .minTouchTarget()
            .height(40.dp)
            .clip(shape)
            .clickable(interactionSource = pressed, indication = sinkFeedback) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            },
        color = if (selected) HyperOsTheme.colorScheme.primaryContainer else HyperOsTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) HyperOsTheme.colorScheme.onPrimaryContainer else HyperOsTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            leadingIcon?.let {
                Icon(
                    it,
                    contentDescription = null,
                    tint = if (selected) HyperOsTheme.colorScheme.onPrimaryContainer else HyperOsTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                label,
                style = HyperOsTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) HyperOsTheme.colorScheme.onPrimaryContainer else HyperOsTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ExpressiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
) {
    Box(modifier = modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.sliderColors(
                foregroundColor = HyperOsTheme.colorScheme.primary,
                backgroundColor = HyperOsTheme.colorScheme.surfaceContainerHighest,
                thumbColor = HyperOsTheme.colorScheme.surface
            )
        )
    }
}

@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) = HeroSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)

@Composable
fun ExpressiveCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) = HeroCheckbox(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)

@Composable
fun ExpressiveLoadingIndicator(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        ExpressiveInlineLoadingIndicator(size = size, color = HyperOsTheme.colorScheme.primary)
    }
}

@Composable
fun Modifier.staggeredEnter(index: Int, visible: Boolean = true): Modifier {
    val reduceMotion = LocalReduceMotion.current
    var shown by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(visible) {
        if (!shown && visible) {
            if (!reduceMotion) delay((index.coerceAtMost(8)) * 36L)
            shown = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "staggerAlpha"
    )
    val rise by animateFloatAsState(
        targetValue = if (shown) 0f else 22f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial(),
        label = "staggerRise"
    )
    return this.graphicsLayer {
        this.alpha = alpha
        this.translationY = rise
    }
}
