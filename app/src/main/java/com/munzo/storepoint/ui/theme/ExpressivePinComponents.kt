package com.munzo.storepoint.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

const val PIN_BOX_COUNT = 4

/**
 * HyperOS OTP-style PIN input built with squircle cells and Xiaomi Blue focus ring.
 */
@Composable
fun ExpressiveOtpPinInput(
    pin: String,
    onPinChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isMasked: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    onPinComplete: ((String) -> Unit)? = null,
    enableSoftKeyboard: Boolean = true
) {
    val pinLength = PIN_BOX_COUNT
    val focusRequester = remember { FocusRequester() }
    val reduceMotion = LocalReduceMotion.current

    Box(
        modifier = if (enableSoftKeyboard) {
            modifier.clickable { focusRequester.requestFocus() }
        } else {
            modifier
        }
    ) {
        BasicTextField(
            value = pin,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() }.take(pinLength)
                onPinChange(filtered)
                if (filtered.length == pinLength) {
                    onPinComplete?.invoke(filtered)
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (enableSoftKeyboard) KeyboardType.NumberPassword else KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            readOnly = !enableSoftKeyboard,
            cursorBrush = if (enableSoftKeyboard) {
                SolidColor(HyperOsTheme.colorScheme.primary)
            } else {
                SolidColor(Color.Transparent)
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("otp_pin_text_field")
                .then(
                    if (enableSoftKeyboard) Modifier.focusRequester(focusRequester)
                    else Modifier
                ),
            decorationBox = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (index in 0 until pinLength) {
                            val isFocused = pin.length == index
                            val char = pin.getOrNull(index)
                            val isFilled = char != null

                            val animatedBorderColor by animateColorAsState(
                                targetValue = when {
                                    isError -> HyperOsTheme.colorScheme.error
                                    isFocused || isFilled -> HyperOsTheme.colorScheme.primary
                                    else -> HyperOsTheme.colorScheme.outlineVariant
                                },
                                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
                                label = "OtpBorderColor"
                            )

                            val animatedBgColor by animateColorAsState(
                                targetValue = when {
                                    isError -> HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                                    isFocused -> HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    isFilled -> HyperOsTheme.colorScheme.surface
                                    else -> HyperOsTheme.colorScheme.surfaceContainerHigh
                                },
                                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
                                label = "OtpBgColor"
                            )

                            val cellShape = HyperOsSquircleShape(14.dp)

                            Box(
                                modifier = Modifier
                                    .size(width = 52.dp, height = 56.dp)
                                    .elasticValuePop(isFilled)
                                    .clip(cellShape)
                                    .background(animatedBgColor)
                                    .border(
                                        width = if (isFocused || isError) 1.75.dp else 1.dp,
                                        color = animatedBorderColor,
                                        shape = cellShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isFilled) {
                                    if (isMasked) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .background(
                                                    if (isError) HyperOsTheme.colorScheme.error
                                                    else HyperOsTheme.colorScheme.primary,
                                                    CircleShape
                                                )
                                        )
                                    } else {
                                        Text(
                                            text = char.toString(),
                                            style = HyperOsTheme.typography.titleLarge.tabular.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = HyperOsTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                } else if (isFocused) {
                                    val cursorAlpha = if (reduceMotion) {
                                        0.85f
                                    } else {
                                        val infiniteTransition = rememberInfiniteTransition(label = "CursorBlink")
                                        val animated by infiniteTransition.animateFloat(
                                            initialValue = 0.2f,
                                            targetValue = 1f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(durationMillis = 550),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "CursorAlpha"
                                        )
                                        animated
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(22.dp)
                                            .background(
                                                HyperOsTheme.colorScheme.primary.copy(alpha = cursorAlpha),
                                                CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank() && isError) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage,
                            style = HyperOsTheme.typography.bodySmall,
                            color = HyperOsTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        )
    }
}

/**
 * HyperOS numeric keypad with soft squircle tiles, spring press feedback, and tactile haptics.
 */
@Composable
fun ExpressivePinPad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true
) {
    val metrics = LocalAdaptiveMetrics.current
    val keyHeight = if (metrics.isCompactHeight) 48.dp else 56.dp
    val keyGap = if (metrics.isCompactHeight) 8.dp else 10.dp
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(keyGap)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                row.forEach { digit ->
                    PinPadKey(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_key_$digit"),
                        height = keyHeight,
                        onClick = { onDigit(digit.first()) },
                        enabled = isEnabled,
                        hapticRole = TactileHapticRole.Tap
                    ) {
                        Text(
                            text = digit,
                            style = HyperOsTheme.typography.headlineSmall.tabular,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            PinPadKey(
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_clear"),
                height = keyHeight,
                onClick = onClear,
                enabled = isEnabled,
                hapticRole = TactileHapticRole.CartAdjust,
                containerColor = HyperOsTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = "Clear",
                    style = HyperOsTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onErrorContainer
                )
            }

            PinPadKey(
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_0"),
                height = keyHeight,
                onClick = { onDigit('0') },
                enabled = isEnabled,
                hapticRole = TactileHapticRole.Tap
            ) {
                Text(
                    text = "0",
                    style = HyperOsTheme.typography.headlineSmall.tabular,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
            }

            PinPadKey(
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_backspace"),
                height = keyHeight,
                onClick = onBackspace,
                enabled = isEnabled,
                hapticRole = TactileHapticRole.CartAdjust,
                containerColor = HyperOsTheme.colorScheme.surfaceContainerHighest
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Delete last digit",
                    tint = HyperOsTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun PinPadKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    enabled: Boolean = true,
    hapticRole: TactileHapticRole = TactileHapticRole.Tap,
    containerColor: Color = HyperOsTheme.colorScheme.surfaceContainerHigh,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val alpha = if (enabled) 1f else 0.38f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val feedback = rememberTactileFeedback()

    val cornerDp by animateDpAsState(
        targetValue = if (isPressed && enabled) 12.dp else 18.dp,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "pinKeyCorner"
    )
    val keyShape = HyperOsSquircleShape(cornerDp)

    Box(
        modifier = modifier
            .height(height.coerceAtLeast(48.dp))
            .hyperOsPressScale(interactionSource = interactionSource, enabled = enabled, pressedScale = 0.94f)
            .clip(keyShape)
            .background(containerColor.copy(alpha = containerColor.alpha * alpha))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    feedback.perform(hapticRole)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.alpha(alpha)) { content() }
    }
}

@Composable
fun PinPadEntry(
    pin: String,
    onPinChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isMasked: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    onPinComplete: ((String) -> Unit)? = null,
    isEnabled: Boolean = true
) {
    val pinLength = PIN_BOX_COUNT
    val metrics = LocalAdaptiveMetrics.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 10.dp else 16.dp)
    ) {
        ExpressiveOtpPinInput(
            pin = pin,
            onPinChange = onPinChange,
            isMasked = isMasked,
            isError = isError,
            errorMessage = errorMessage,
            enableSoftKeyboard = false,
            modifier = Modifier.fillMaxWidth()
        )

        ExpressivePinPad(
            onDigit = { digit ->
                if (pin.length < pinLength) {
                    val next = pin + digit
                    onPinChange(next)
                    if (next.length == pinLength) {
                        onPinComplete?.invoke(next)
                    }
                }
            },
            onBackspace = {
                if (pin.isNotEmpty()) onPinChange(pin.dropLast(1))
            },
            onClear = { onPinChange("") },
            isEnabled = isEnabled,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
