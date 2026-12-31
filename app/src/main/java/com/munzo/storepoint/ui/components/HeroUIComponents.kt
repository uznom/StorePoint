package com.munzo.storepoint.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

enum class HeroColor { Primary, Success, Warning, Danger, Default }
enum class HeroButtonVariant { Solid, Flat, Bordered, Light }
enum class HeroSize { Sm, Md, Lg }
enum class HeroChipVariant { Solid, Flat, Bordered, Dot }

/**
 * StorePoint action button backed directly by native Miuix [Button] with authentic
 * HyperOS continuous corners and native press sink physics.
 */
@Composable
fun HeroButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: HeroColor = HeroColor.Primary,
    variant: HeroButtonVariant = HeroButtonVariant.Solid,
    size: HeroSize = HeroSize.Md,
    enabled: Boolean = true,
    shape: Shape = HeroUITheme.radius.full,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    text: String? = null,
    contentPadding: PaddingValues? = null,
    content: (@Composable RowScope.() -> Unit)? = null
) {
    val feedback = rememberTactileFeedback()
    val c = HeroUITheme.colors
    val roles = expressiveColors()

    val (bg, fg, border) = when (color) {
        HeroColor.Primary -> when (variant) {
            HeroButtonVariant.Solid -> Triple(c.accent, c.accentForeground, null)
            HeroButtonVariant.Flat -> Triple(HyperOsTheme.colorScheme.primaryContainer, HyperOsTheme.colorScheme.onPrimaryContainer, null)
            HeroButtonVariant.Bordered -> Triple(Color.Transparent, c.accent, BorderStroke(1.25.dp, c.accent.copy(alpha = 0.65f)))
            HeroButtonVariant.Light -> Triple(Color.Transparent, c.accent, null)
        }
        HeroColor.Success -> when (variant) {
            HeroButtonVariant.Solid -> Triple(c.success, c.successForeground, null)
            HeroButtonVariant.Flat -> Triple(roles.successContainer, roles.onSuccessContainer, null)
            HeroButtonVariant.Bordered -> Triple(Color.Transparent, c.success, BorderStroke(1.25.dp, c.success.copy(alpha = 0.65f)))
            HeroButtonVariant.Light -> Triple(Color.Transparent, c.success, null)
        }
        HeroColor.Warning -> when (variant) {
            HeroButtonVariant.Solid -> Triple(c.warning, c.warningForeground, null)
            HeroButtonVariant.Flat -> Triple(roles.warningContainer, roles.onWarningContainer, null)
            HeroButtonVariant.Bordered -> Triple(Color.Transparent, c.warning, BorderStroke(1.25.dp, c.warning.copy(alpha = 0.65f)))
            HeroButtonVariant.Light -> Triple(Color.Transparent, c.warning, null)
        }
        HeroColor.Danger -> when (variant) {
            HeroButtonVariant.Solid -> Triple(c.danger, c.dangerForeground, null)
            HeroButtonVariant.Flat -> Triple(HyperOsTheme.colorScheme.errorContainer, HyperOsTheme.colorScheme.onErrorContainer, null)
            HeroButtonVariant.Bordered -> Triple(Color.Transparent, c.danger, BorderStroke(1.25.dp, c.danger.copy(alpha = 0.65f)))
            HeroButtonVariant.Light -> Triple(Color.Transparent, c.danger, null)
        }
        HeroColor.Default -> when (variant) {
            HeroButtonVariant.Solid -> Triple(HyperOsTheme.colorScheme.surfaceContainerHigh, c.foreground, null)
            HeroButtonVariant.Flat -> Triple(HyperOsTheme.colorScheme.surfaceContainerHigh, c.surfaceForeground, null)
            HeroButtonVariant.Bordered -> Triple(Color.Transparent, c.foreground, BorderStroke(1.dp, c.border))
            HeroButtonVariant.Light -> Triple(Color.Transparent, c.foreground, null)
        }
    }

    val (height, hPadding, iconSize) = when (size) {
        HeroSize.Sm -> Triple(40.dp, 14.dp, 16.dp)
        HeroSize.Md -> Triple(48.dp, 18.dp, 18.dp)
        HeroSize.Lg -> Triple(52.dp, 22.dp, 20.dp)
    }
    val cornerRadius = when (size) {
        HeroSize.Sm -> 12.dp
        HeroSize.Md -> 14.dp
        HeroSize.Lg -> 16.dp
    }
    val textStyle = when (size) {
        HeroSize.Sm -> ExpressiveType.labelMedium
        HeroSize.Md -> ExpressiveType.labelLarge
        HeroSize.Lg -> ExpressiveType.titleSmall
    }

    val finalFg = if (enabled) fg else fg.copy(alpha = 0.45f)
    val resolvedPadding = contentPadding ?: PaddingValues(horizontal = hPadding, vertical = 8.dp)
    val borderMod = if (border != null) {
        val appliedBorder = if (enabled) border else border.copy(brush = SolidColor(c.border.copy(alpha = 0.35f)))
        Modifier.border(appliedBorder, if (shape == HeroUITheme.radius.full) HyperOsSquircleShape(cornerRadius) else shape)
    } else Modifier

    Button(
        onClick = {
            feedback.perform(TactileHapticRole.Tap)
            onClick()
        },
        modifier = modifier
            .minTouchTarget()
            .heightIn(min = height)
            .then(borderMod),
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = 48.dp,
        minHeight = height,
        colors = ButtonDefaults.buttonColors(
            color = bg,
            disabledColor = bg.copy(alpha = if (variant == HeroButtonVariant.Light || variant == HeroButtonVariant.Bordered) 0f else 0.38f)
        ),
        insideMargin = resolvedPadding
    ) {
        if (content != null) {
            content()
        } else {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = finalFg,
                    modifier = Modifier.size(iconSize)
                )
                if (!text.isNullOrBlank()) Spacer(modifier = Modifier.width(8.dp))
            }
            if (!text.isNullOrBlank()) {
                Text(
                    text = text,
                    color = finalFg,
                    style = textStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingIcon != null) {
                if (!text.isNullOrBlank()) Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = finalFg,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

@Composable
fun HeroOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: HeroColor = HeroColor.Primary,
    size: HeroSize = HeroSize.Md,
    enabled: Boolean = true,
    shape: Shape = HeroUITheme.radius.full,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    text: String? = null,
    contentPadding: PaddingValues? = null,
    content: (@Composable RowScope.() -> Unit)? = null
) = HeroButton(onClick, modifier, color, HeroButtonVariant.Bordered, size, enabled, shape, icon, trailingIcon, text, contentPadding, content)

@Composable
fun HeroTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: HeroColor = HeroColor.Primary,
    size: HeroSize = HeroSize.Md,
    enabled: Boolean = true,
    shape: Shape = HeroUITheme.radius.full,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    text: String? = null,
    contentPadding: PaddingValues? = null,
    content: (@Composable RowScope.() -> Unit)? = null
) = HeroButton(onClick, modifier, color, HeroButtonVariant.Light, size, enabled, shape, icon, trailingIcon, text, contentPadding, content)

@Composable
fun HeroFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: HeroColor = HeroColor.Primary,
    size: HeroSize = HeroSize.Md,
    enabled: Boolean = true,
    shape: Shape = HeroUITheme.radius.full,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    text: String? = null,
    contentPadding: PaddingValues? = null,
    content: (@Composable RowScope.() -> Unit)? = null
) = HeroButton(onClick, modifier, color, HeroButtonVariant.Flat, size, enabled, shape, icon, trailingIcon, text, contentPadding, content)
