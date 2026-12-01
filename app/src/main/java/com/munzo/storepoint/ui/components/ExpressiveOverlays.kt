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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.springStretchPress
import kotlinx.coroutines.delay

/**
 * Expressive dialog: extra-large squircle corners, springy scale-in on open,
 * optional geometric MaterialShapes icon header, adaptive max width/height via [LocalAdaptiveMetrics],
 * keyboard-safe [imePadding], and scrollable body so short landscape viewports never clip dialog actions.
 * When [adaptiveSheetOnCompact] is true on narrow phones, automatically upgrades to an
 * [ExpressiveModalBottomSheet] for ergonomic thumb-first reachability.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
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
                {
                    ExpressiveDialogActionBar(
                        confirmButton = confirmButton,
                        dismissButton = dismissButton
                    )
                }
            } else null,
            content = content
        )
        return
    }

    val reduceMotion = LocalReduceMotion.current
    var open by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { open = true }
    val dialogScale by animateFloatAsState(
        targetValue = if (open) 1f else 0.9f,
        animationSpec = if (reduceMotion) snap() else com.munzo.storepoint.ui.theme.ExpressiveMotion.defaultSpatial(),
        label = "dialogScale"
    )

    val resolvedProperties = DialogProperties(
        dismissOnBackPress = properties.dismissOnBackPress,
        dismissOnClickOutside = properties.dismissOnClickOutside,
        securePolicy = properties.securePolicy,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = properties.decorFitsSystemWindows
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = resolvedProperties
    ) {
        HeroCard(
            modifier = modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = metrics.dialogMaxWidth)
                .heightIn(max = metrics.heightDp * metrics.dialogMaxHeightFraction)
                .imePadding()
                .fillMaxWidth()
                .scale(dialogScale),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Column(
                modifier = Modifier.padding(if (metrics.isCompactWidth) 18.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ExpressiveOverlayHeader(
                    title = title,
                    subtitle = subtitle,
                    icon = icon,
                    iconTint = iconTint,
                    iconContainerColor = iconContainerColor
                )

                val bodyModifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                Column(
                    modifier = if (scrollable) {
                        bodyModifier.verticalScroll(rememberScrollState())
                    } else {
                        bodyModifier
                    },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    content()
                }

                if (confirmButton != null || dismissButton != null) {
                    ExpressiveDialogActionBar(
                        confirmButton = confirmButton,
                        dismissButton = dismissButton
                    )
                }
            }
        }
    }
}

/**
 * Drop-in Material 3 1.5.0 Expressive replacement for stock [androidx.compose.material3.AlertDialog].
 * Preserves slot signatures (`title`, `text`, `icon`, `confirmButton`, `dismissButton`, `properties`)
 * while upgrading presentation to adaptive M3 1.5.0 sheets/dialogs with spring entrance physics,
 * tonal surface containers, and geometric icon framing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(28.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
            footer = {
                ExpressiveDialogActionBar(
                    confirmButton = confirmButton,
                    dismissButton = dismissButton
                )
            }
        ) {
            if (icon != null || title != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (icon != null) {
                        val badgeShape = com.munzo.storepoint.ui.theme.rememberExpressiveShape(
                            com.munzo.storepoint.ui.theme.ExpressiveShapeKind.COOKIE
                        )
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(badgeShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.runtime.CompositionLocalProvider(
                                androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                icon()
                            }
                        }
                    }
                    if (title != null) {
                        Box(modifier = Modifier.weight(1f)) {
                            androidx.compose.material3.ProvideTextStyle(
                                com.munzo.storepoint.ui.theme.ExpressiveType.headlineSmall
                            ) {
                                title()
                            }
                        }
                    }
                }
            }
            if (text != null) {
                androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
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
        animationSpec = if (reduceMotion) snap() else com.munzo.storepoint.ui.theme.ExpressiveMotion.defaultSpatial(),
        label = "alertDialogScale"
    )
    val resolvedProperties = DialogProperties(
        dismissOnBackPress = properties.dismissOnBackPress,
        dismissOnClickOutside = properties.dismissOnClickOutside,
        securePolicy = properties.securePolicy,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = properties.decorFitsSystemWindows
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = resolvedProperties
    ) {
        androidx.compose.material3.Surface(
            modifier = modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = metrics.dialogMaxWidth)
                .heightIn(max = metrics.heightDp * metrics.dialogMaxHeightFraction)
                .imePadding()
                .fillMaxWidth()
                .scale(dialogScale),
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(if (metrics.isCompactWidth) 20.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (icon != null || title != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (icon != null) {
                            val badgeShape = com.munzo.storepoint.ui.theme.rememberExpressiveShape(
                                com.munzo.storepoint.ui.theme.ExpressiveShapeKind.COOKIE
                            )
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(badgeShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.runtime.CompositionLocalProvider(
                                    androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    icon()
                                }
                            }
                        }
                        if (title != null) {
                            Box(modifier = Modifier.weight(1f)) {
                                androidx.compose.material3.ProvideTextStyle(
                                    com.munzo.storepoint.ui.theme.ExpressiveType.headlineSmall
                                ) {
                                    title()
                                }
                            }
                        }
                    }
                }

                if (text != null) {
                    val bodyMod = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                    Column(
                        modifier = if (scrollable) bodyMod.verticalScroll(rememberScrollState()) else bodyMod
                    ) {
                        androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                            text()
                        }
                    }
                }

                ExpressiveDialogActionBar(
                    confirmButton = confirmButton,
                    dismissButton = dismissButton
                )
            }
        }
    }
}

@Composable
private fun ExpressiveOverlayHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) {
            val badgeShape = com.munzo.storepoint.ui.theme.rememberExpressiveShape(
                com.munzo.storepoint.ui.theme.ExpressiveShapeKind.COOKIE
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = com.munzo.storepoint.ui.theme.ExpressiveType.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
        val stackActions = maxWidth < 320.dp
        if (stackActions) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                confirmButton?.invoke()
                dismissButton?.invoke()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dismissButton?.invoke()
                confirmButton?.invoke()
            }
        }
    }
}

/**
 * Expressive modal bottom sheet with keyboard-safe and navigation-bar-safe insets,
 * optional geometric header, scrollable body, and sticky footer action bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    scrollable: Boolean = false,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!title.isNullOrBlank()) {
                ExpressiveOverlayHeader(
                    title = title,
                    subtitle = subtitle,
                    icon = icon,
                    iconTint = iconTint,
                    iconContainerColor = iconContainerColor
                )
            }
            if (scrollable) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    content()
                }
            } else {
                content()
            }
            if (footer != null) {
                footer()
            }
        }
    }
}

/**
 * Shared Material 3 1.5.0 Expressive Empty State with geometric MaterialShapes backdrop,
 * emphasized headline, supportive subtitle, and optional CTA.
 */
@Composable
fun ExpressiveEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    action: (@Composable () -> Unit)? = null
) {
    val badgeShape = com.munzo.storepoint.ui.theme.rememberExpressiveShape(
        com.munzo.storepoint.ui.theme.ExpressiveShapeKind.COOKIE
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(badgeShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(34.dp)
            )
        }
        Text(
            text = title,
            style = com.munzo.storepoint.ui.theme.ExpressiveType.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (action != null) {
            action()
        }
    }
}

/**
 * Material 3 1.5.0 Floating Pill Toolbar for contextual bulk actions (cart selection, admin bulk ops).
 */
@Composable
fun ExpressiveFloatingToolbar(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = androidx.compose.foundation.shape.CircleShape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 6.dp,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

/** Expressive snackbar shape. */
@Composable
fun ExpressiveSnackbarShape(): Shape = RoundedCornerShape(16.dp)

/** Large flexible top app bar title with expressive typography. */
@Composable
fun ExpressiveLargeAppBarTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier = modifier,
        style = com.munzo.storepoint.ui.theme.ExpressiveType.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/**
 * Expressive Grid Tile with asymmetric corners, staggered entrance, and tactile spring-stretch.
 */
@Composable
fun ExpressiveGridTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    elevation: Dp = 4.dp,
    staggerIndex: Int = 0,
    labelStyle: TextStyle = MaterialTheme.typography.titleSmall,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconSize: Dp = 48.dp,
) {
    val reduceMotion = LocalReduceMotion.current
    val feedback = rememberTactileFeedback()
    val interactionSource = remember { MutableInteractionSource() }
    val showDelay = staggerIndex * 40L
    var appeared by remember { mutableStateOf(reduceMotion || staggerIndex == 0) }
    LaunchedEffect(staggerIndex) {
        if (!reduceMotion && staggerIndex > 0) {
            delay(showDelay)
            appeared = true
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.85f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "gridTileScale"
    )

    val tileShape = AsymmetricCornerShape(topStart = 16.dp, bottomEnd = 16.dp)
    HeroCard(
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale)
            .springStretchPress(interactionSource = interactionSource)
            .clip(tileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple()
            ) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            },
        shape = tileShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    modifier = Modifier.size(iconSize),
                    tint = iconTint,
                )
            }
            Text(
                text = title,
                style = labelStyle,
                modifier = Modifier.align(Alignment.Start),
                color = labelColor,
            )
        }
    }
}

private data class AsymmetricCornerShape(
    val topStart: Dp,
    val bottomEnd: Dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path().apply {
            val w = size.width
            val h = size.height
            val ts = with(density) { topStart.toPx() }
            val be = with(density) { bottomEnd.toPx() }
            moveTo(ts, 0f)
            lineTo(w, 0f)
            lineTo(w, h - be)
            quadraticTo(w, h, w - be, h)
            lineTo(ts, h)
            quadraticTo(0f, h, 0f, h - ts)
            close()
        }
        return Outline.Generic(path)
    }
}
