package com.munzo.storepoint.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsGlassSurface
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.theme.LocalContentColor

/** Enforces minimum 48.dp × 48.dp interactive touch target without Material 3. */
fun Modifier.minTouchTarget(): Modifier = this.sizeIn(minWidth = 48.dp, minHeight = 48.dp)

@Immutable
data class HyperOsCardColors(
    val containerColor: Color,
    val contentColor: Color = Color.Unspecified
)

@Immutable
data class HyperOsCardElevation(
    val defaultElevation: Dp = 0.dp
)

object HyperOsCardDefaults {
    @Composable
    fun cardColors(
        containerColor: Color = HyperOsTheme.colorScheme.surface,
        contentColor: Color = HyperOsTheme.colorScheme.onSurface
    ): HyperOsCardColors = HyperOsCardColors(containerColor, contentColor)

    fun cardElevation(defaultElevation: Dp = 0.dp): HyperOsCardElevation =
        HyperOsCardElevation(defaultElevation)
}

/**
 * Authentic Xiaomi HyperOS 2.0 grouped settings section built on native Miuix [SmallTitle]
 * and borderless native Miuix [Card] (#FFFFFF on #F7F7F7 / #19191B on #000000).
 */
@Composable
fun MiuixSettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SmallTitle(
            text = title,
            insideMargin = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp)
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            cornerRadius = 18.dp,
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(
                color = HyperOsTheme.colorScheme.surface,
                contentColor = HyperOsTheme.colorScheme.onSurface
            ),
            content = content
        )
    }
}

/**
 * Native Miuix [SuperArrow] settings/portal row with HyperOS press feedback and haptic cue.
 */
@Composable
fun MiuixSettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = HyperOsTheme.colorScheme.primary,
    rightActions: @Composable RowScope.() -> Unit = {},
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val feedback = rememberTactileFeedback()
    SuperArrow(
        title = title,
        summary = summary,
        leftAction = leadingIcon?.let { icon ->
            {
                MiuixTintedIconChip(
                    icon = icon,
                    tint = leadingTint,
                    size = 34.dp,
                    iconSize = 18.dp,
                    cornerRadius = 10.dp
                )
            }
        },
        rightActions = rightActions,
        modifier = modifier.heightIn(min = 52.dp),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        onClick = onClick?.let { cb ->
            {
                feedback.perform(TactileHapticRole.Tap)
                cb()
            }
        },
        enabled = enabled
    )
}

/**
 * HyperOS rounded tinted icon chip matching the sidebar and Settings aesthetic.
 */
@Composable
fun MiuixTintedIconChip(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 11.dp,
    containerAlpha: Float = 0.14f,
    contentDescription: String? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(HyperOsSquircleShape(cornerRadius))
            .background(tint.copy(alpha = containerAlpha)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * HyperOS popup menu built on Compose [Popup] + API-guarded frosted squircle card (zero M3).
 */
@Composable
fun MiuixDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return
    Popup(
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = modifier
                .sizeIn(minWidth = 176.dp, maxWidth = 280.dp)
                .hyperOsGlassSurface(
                    cornerRadius = 16.dp,
                    tintColor = HyperOsTheme.colorScheme.surface
                )
                .padding(vertical = 6.dp)
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun MiuixDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    tint: Color = HyperOsTheme.colorScheme.onSurface,
    enabled: Boolean = true
) {
    val feedback = rememberTactileFeedback()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled) {
                feedback.perform(TactileHapticRole.Tap)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = text,
            style = HyperOsTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (enabled) tint else tint.copy(alpha = 0.4f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = HyperOsTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Authentic HyperOS recessed pill text field wrapping native Miuix [TextField].
 * Borderless at rest (relying on clean tonal surface contrast) with an error/focus ring only when needed.
 */
@Composable
fun MiuixLabeledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    containerColor: Color = HyperOsTheme.colorScheme.surfaceContainer,
    shape: Shape = HyperOsSquircleShape(14.dp)
) {
    val c = HyperOsTheme.colorScheme

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (label != null) {
            CompositionLocalProvider(LocalContentColor provides if (isError) c.error else c.onSurfaceVariant) {
                Box(modifier = Modifier.padding(start = 4.dp)) { label() }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .then(
                    if (isError) Modifier.border(1.5.dp, c.error, shape) else Modifier
                )
        ) {
            val wrappedLeading: (@Composable () -> Unit)? = if (leadingIcon != null || prefix != null) {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                    ) {
                        leadingIcon?.invoke()
                        prefix?.invoke()
                    }
                }
            } else null
            val wrappedTrailing: (@Composable () -> Unit)? = if (trailingIcon != null || suffix != null) {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(start = 4.dp, end = 8.dp)
                    ) {
                        suffix?.invoke()
                        trailingIcon?.invoke()
                    }
                }
            } else null

            TextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                insideMargin = DpSize(14.dp, 13.dp),
                backgroundColor = if (enabled) containerColor else containerColor.copy(alpha = 0.5f),
                cornerRadius = 14.dp,
                label = "",
                labelColor = if (isError) c.error else c.onSurfaceVariant,
                borderColor = if (isError) c.error else c.primary,
                useLabelAsPlaceholder = false,
                enabled = enabled,
                readOnly = readOnly,
                textStyle = HyperOsTheme.typography.bodyMedium.copy(color = if (enabled) c.onSurface else c.onSurfaceVariant),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                leadingIcon = wrappedLeading,
                trailingIcon = wrappedTrailing,
                singleLine = singleLine,
                maxLines = maxLines,
                visualTransformation = visualTransformation
            )
            if (value.isEmpty() && placeholder != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(
                            start = if (wrappedLeading != null) 48.dp else 14.dp,
                            end = if (wrappedTrailing != null) 48.dp else 14.dp,
                            top = if (singleLine) 0.dp else 13.dp,
                            bottom = if (singleLine) 0.dp else 13.dp
                        )
                        .graphicsLayer { alpha = 0.56f },
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                ) {
                    CompositionLocalProvider(LocalContentColor provides c.onSurfaceVariant) {
                        placeholder()
                    }
                }
            }
        }
        if (supportingText != null) {
            CompositionLocalProvider(LocalContentColor provides if (isError) c.error else c.onSurfaceVariant) {
                Box(modifier = Modifier.padding(start = 4.dp)) { supportingText() }
            }
        }
    }
}

/** Simple uppercase HyperOS list section label. */
@Composable
fun MiuixSectionCaption(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = HyperOsTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        ),
        color = HyperOsTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** Subtle inset hairline divider matching Xiaomi HyperOS grouped cards. */
@Composable
fun MiuixInsetDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 56.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent),
        thickness = 0.5.dp,
        color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    )
}
