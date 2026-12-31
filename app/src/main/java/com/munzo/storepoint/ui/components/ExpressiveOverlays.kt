package com.munzo.storepoint.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveType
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
import top.yukonga.miuix.kmp.theme.LocalContentColor

@Composable
fun ExpressiveDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = HyperOsTheme.colorScheme.primary,
    iconContainerColor: Color = HyperOsTheme.colorScheme.primaryContainer,
    scrollable: Boolean = true,
    adaptiveSheetOnCompact: Boolean = false,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    content: @Composable ColumnScope.() -> Unit,
    confirmButton: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val metrics = LocalAdaptiveMetrics.current
    if (adaptiveSheetOnCompact && metrics.isCompactWidth) {
        ExpressiveModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            title = title,
            subtitle = subtitle,
            icon = icon,
            iconTint = iconTint,
            iconContainerColor = iconContainerColor,
            scrollable = scrollable,
            footer = if (confirmButton != null || dismissButton != null) {
                { ExpressiveDialogActionBar(confirmButton = confirmButton, dismissButton = dismissButton) }
            } else null,
            content = content
        )
        return
    }

    val reduceMotion = LocalReduceMotion.current
    var open by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { open = true }
    val dialogScale by animateFloatAsState(
        targetValue = if (open) 1f else 0.92f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial(),
        label = "dialogScale"
    )
    val resolvedProperties = DialogProperties(
        dismissOnBackPress = properties.dismissOnBackPress,
        dismissOnClickOutside = properties.dismissOnClickOutside,
        securePolicy = properties.securePolicy,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = properties.decorFitsSystemWindows
    )

    Dialog(onDismissRequest = onDismissRequest, properties = resolvedProperties) {
        Surface(
            modifier = modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = metrics.dialogMaxWidth)
                .heightIn(max = metrics.heightDp * metrics.dialogMaxHeightFraction)
                .imePadding()
                .fillMaxWidth()
                .scale(dialogScale),
            shape = HyperOsSquircleShape(28.dp),
            color = HyperOsTheme.colorScheme.surface,
            contentColor = HyperOsTheme.colorScheme.onSurface,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(if (metrics.isCompactWidth) 20.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ExpressiveOverlayHeader(title, subtitle, icon, iconTint, iconContainerColor)
                val bodyMod = Modifier.fillMaxWidth().weight(1f, fill = false)
                Column(
                    modifier = if (scrollable) bodyMod.verticalScroll(rememberScrollState()) else bodyMod,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
                if (confirmButton != null || dismissButton != null) {
                    ExpressiveDialogActionBar(confirmButton, dismissButton)
                }
            }
        }
    }
}

@Composable
fun ExpressiveAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = HyperOsSquircleShape(28.dp),
    containerColor: Color = HyperOsTheme.colorScheme.surface,
    scrollable: Boolean = true,
    adaptiveSheetOnCompact: Boolean = false,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
) {
    val metrics = LocalAdaptiveMetrics.current
    if (adaptiveSheetOnCompact && metrics.isCompactWidth) {
        ExpressiveModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            scrollable = scrollable,
            footer = { ExpressiveDialogActionBar(confirmButton, dismissButton) }
        ) {
            AlertHeaderRow(icon, title)
            if (text != null) {
                CompositionLocalProvider(LocalContentColor provides HyperOsTheme.colorScheme.onSurfaceVariant) {
                    text()
                }
            }
        }
        return
    }

    val reduceMotion = LocalReduceMotion.current
    var open by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { open = true }
    val dialogScale by animateFloatAsState(
        targetValue = if (open) 1f else 0.92f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial(),
        label = "alertDialogScale"
    )
    val resolvedProperties = DialogProperties(
        dismissOnBackPress = properties.dismissOnBackPress,
        dismissOnClickOutside = properties.dismissOnClickOutside,
        securePolicy = properties.securePolicy,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = properties.decorFitsSystemWindows
    )

    Dialog(onDismissRequest = onDismissRequest, properties = resolvedProperties) {
        Surface(
            modifier = modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = metrics.dialogMaxWidth)
                .heightIn(max = metrics.heightDp * metrics.dialogMaxHeightFraction)
                .imePadding()
                .fillMaxWidth()
                .scale(dialogScale),
            shape = shape,
            color = containerColor,
            contentColor = HyperOsTheme.colorScheme.onSurface,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(if (metrics.isCompactWidth) 22.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AlertHeaderRow(icon, title)
                if (text != null) {
                    val bodyMod = Modifier.fillMaxWidth().weight(1f, fill = false)
                    Column(modifier = if (scrollable) bodyMod.verticalScroll(rememberScrollState()) else bodyMod) {
                        CompositionLocalProvider(LocalContentColor provides HyperOsTheme.colorScheme.onSurfaceVariant) {
                            text()
                        }
                    }
                }
                ExpressiveDialogActionBar(confirmButton, dismissButton)
            }
        }
    }
}

@Composable
private fun AlertHeaderRow(
    icon: (@Composable () -> Unit)?,
    title: (@Composable () -> Unit)?
) {
    if (icon == null && title == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(HyperOsSquircleShape(13.dp))
                    .background(HyperOsTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides HyperOsTheme.colorScheme.primary) {
                    icon()
                }
            }
        }
        if (title != null) {
            Box(modifier = Modifier.weight(1f)) { title() }
        }
    }
}

@Composable
private fun ExpressiveOverlayHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = HyperOsTheme.colorScheme.primary,
    iconContainerColor: Color = HyperOsTheme.colorScheme.primaryContainer
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(HyperOsSquircleShape(13.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = ExpressiveType.titleLarge, color = HyperOsTheme.colorScheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ExpressiveDialogActionBar(
    confirmButton: (@Composable () -> Unit)?,
    dismissButton: (@Composable () -> Unit)?
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 320.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                confirmButton?.invoke()
                dismissButton?.invoke()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dismissButton?.invoke()
                confirmButton?.invoke()
            }
        }
    }
}

/**
 * HyperOS modal bottom sheet built with Compose [Dialog] (bottom-aligned, smooth spring slide/scale,
 * zero Material 3 ModalBottomSheet dependency).
 */
@Composable
fun ExpressiveModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = HyperOsTheme.colorScheme.primary,
    iconContainerColor: Color = HyperOsTheme.colorScheme.primaryContainer,
    scrollable: Boolean = false,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { visible = true }
    val slideOffset by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial(),
        label = "sheetSlide"
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .graphicsLayer { translationY = slideOffset * size.height.coerceAtLeast(320f) }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .imePadding(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = HyperOsTheme.colorScheme.surface,
                contentColor = HyperOsTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 4.dp, bottom = 4.dp)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(HyperOsTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    )
                    if (!title.isNullOrBlank()) {
                        ExpressiveOverlayHeader(title, subtitle, icon, iconTint, iconContainerColor)
                    }
                    if (scrollable) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            content = content
                        )
                    } else {
                        content()
                    }
                    if (footer != null) footer()
                }
            }
        }
    }
}

@Composable
fun ExpressiveEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accentColor: Color = HyperOsTheme.colorScheme.primary,
    containerColor: Color = HyperOsTheme.colorScheme.primaryContainer,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(HyperOsSquircleShape(18.dp))
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(30.dp))
        }
        Text(
            text = title,
            style = ExpressiveType.titleLarge,
            color = HyperOsTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = HyperOsTheme.typography.bodyMedium,
            color = HyperOsTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (action != null) action()
    }
}

@Composable
fun ExpressiveFloatingToolbar(
    modifier: Modifier = Modifier,
    containerColor: Color = HyperOsTheme.colorScheme.surface,
    contentColor: Color = HyperOsTheme.colorScheme.onSurface,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun ExpressiveSnackbarShape(): Shape = HyperOsSquircleShape(16.dp)

@Composable
fun ExpressiveLargeAppBarTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier = modifier,
        style = ExpressiveType.headlineLarge,
        color = HyperOsTheme.colorScheme.onSurface
    )
}

@Composable
fun ExpressiveGridTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = HyperOsTheme.colorScheme.surface,
    elevation: Dp = 0.dp,
    staggerIndex: Int = 0,
    labelStyle: TextStyle = HyperOsTheme.typography.titleSmall,
    labelColor: Color = HyperOsTheme.colorScheme.onSurface,
    iconTint: Color = HyperOsTheme.colorScheme.primary,
    iconSize: Dp = 44.dp,
) {
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    val interactionSource = remember { MutableInteractionSource() }
    var appeared by remember { mutableStateOf(reduceMotion || staggerIndex == 0) }
    LaunchedEffect(staggerIndex) {
        if (!reduceMotion && staggerIndex > 0) {
            delay(staggerIndex * 40L)
            appeared = true
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.88f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "gridTileScale"
    )
    val tileShape = HyperOsSquircleShape(18.dp)
    HeroCard(
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale)
            .hyperOsPressScale(interactionSource)
            .clip(tileShape)
            .clickable(interactionSource = interactionSource, indication = null) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            },
        shape = tileShape,
        backgroundColor = containerColor,
        elevation = elevation
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = title, modifier = Modifier.size(iconSize), tint = iconTint)
            }
            Text(text = title, style = labelStyle, modifier = Modifier.align(Alignment.Start), color = labelColor)
        }
    }
}
