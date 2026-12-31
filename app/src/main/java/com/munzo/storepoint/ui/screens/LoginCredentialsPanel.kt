package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.HyperOsBadgeTone
import com.munzo.storepoint.ui.theme.HyperOsIconBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.StorePointIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.ui.components.ExpressiveModalBottomSheet
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.ExpressiveInlineLoadingIndicator
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.PinPadEntry
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.springStretchPress
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.SecurityHelper

/**
 * Stage 1 of the 2-Stage Login: manual username input only.
 */
@Composable
internal fun LoginStageOneUsernamePanel(
    username: String,
    usernameError: String,
    isLookingUp: Boolean,
    showPinResetBanner: Boolean,
    onUsernameChange: (String) -> Unit,
    onContinue: () -> Unit,
    onPinResetNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.login_stage1_title),
                style = HyperOsTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = HyperOsTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.login_stage1_subtitle),
                style = HyperOsTheme.typography.bodyMedium,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showPinResetBanner) {
            HeroCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_reset_banner"),
                shape = HyperOsSquircleShape(20.dp),
                backgroundColor = HeroUITheme.colors.warning.copy(alpha = 0.14f),
                borderColor = HeroUITheme.colors.warning.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "This account still uses an older PIN format and needs a quick 4-digit PIN upgrade before signing in.",
                        style = HyperOsTheme.typography.bodyMedium,
                        color = HyperOsTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                    HeroButton(
                        onClick = onPinResetNavigate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_reset_start_button"),
                        color = HeroColor.Warning,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Md,
                        icon = StorePointIcons.KeyRound,
                        text = "Set up new 4-digit PIN"
                    )
                }
            }
        }

        HeroInput(
            value = username,
            onValueChange = onUsernameChange,
            label = { Text(stringResource(R.string.login_username_label)) },
            placeholder = { Text(stringResource(R.string.login_username_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = StorePointIcons.UserRound,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            isError = usernameError.isNotEmpty(),
            supportingText = if (usernameError.isNotEmpty()) {
                {
                    Text(
                        text = usernameError,
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { if (!isLookingUp) onContinue() },
                onDone = { if (!isLookingUp) onContinue() }
            ),
            singleLine = true,
            enabled = !isLookingUp,
            variant = com.munzo.storepoint.ui.components.HeroInputVariant.Flat,
            shape = HyperOsSquircleShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("username_input")
        )

        HeroButton(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_continue_button"),
            color = HeroColor.Primary,
            variant = HeroButtonVariant.Solid,
            size = HeroSize.Lg,
            trailingIcon = if (isLookingUp) null else StorePointIcons.ArrowRight,
            enabled = !isLookingUp && username.isNotBlank()
        ) {
            if (isLookingUp) {
                ExpressiveInlineLoadingIndicator(
                    size = 22.dp,
                    color = HyperOsTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Checking account…",
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text = stringResource(R.string.login_continue_action),
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = StorePointIcons.ArrowRight,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Stage 2 of the 2-Stage Login: 4-digit PIN pad + "Try another way" (badge / fingerprint sheet).
 */
@Composable
internal fun LoginStageTwoPinPanel(
    username: String,
    role: String,
    pin: String,
    loginError: String,
    isAuthenticating: Boolean,
    onPinChange: (String) -> Unit,
    onSubmitPin: (String) -> Unit,
    onChangeUser: () -> Unit,
    onTryAnotherWay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active user identity banner with quick "Change" action
        Surface(
            shape = HyperOsSquircleShape(18.dp),
            color = HyperOsTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HyperOsIconBadge(
                    icon = StorePointIcons.UserRound,
                    tone = if (role.equals("ADMIN", ignoreCase = true)) HyperOsBadgeTone.Blue else HyperOsBadgeTone.Emerald,
                    size = 42.dp,
                    iconSize = 20.dp,
                    cornerRadius = 21.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = username,
                        style = HyperOsTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HeroChip(
                        text = role.uppercase(),
                        color = if (role.equals("ADMIN", ignoreCase = true)) HeroColor.Primary else HeroColor.Success,
                        variant = HeroChipVariant.Flat
                    )
                }
                HeroTextButton(
                    onClick = onChangeUser,
                    text = stringResource(R.string.login_change_user),
                    size = HeroSize.Sm,
                    enabled = !isAuthenticating,
                    modifier = Modifier.testTag("login_change_user_button")
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.login_stage2_pin_title, SecurityHelper.PIN_LENGTH),
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
                if (isAuthenticating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExpressiveInlineLoadingIndicator(
                            size = 18.dp,
                            color = HyperOsTheme.colorScheme.primary
                        )
                        Text(
                            text = "Verifying…",
                            style = HyperOsTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.primary
                        )
                    }
                } else {
                    Text(
                        text = "${pin.length}/${SecurityHelper.PIN_LENGTH}",
                        style = HyperOsTheme.typography.labelMedium.tabular,
                        fontWeight = FontWeight.Bold,
                        color = if (pin.length == SecurityHelper.PIN_LENGTH) {
                            HeroUITheme.colors.success
                        } else {
                            HyperOsTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.elasticValuePop(pin.length)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PinPadEntry(
                pin = pin,
                onPinChange = onPinChange,
                onPinComplete = { completed -> onSubmitPin(completed) },
                isMasked = true,
                isError = loginError.isNotEmpty(),
                errorMessage = loginError.ifEmpty { null },
                isEnabled = !isAuthenticating,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("password_input")
            )
        }

        HeroButton(
            onClick = { onSubmitPin(pin) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("submit_login_button"),
            color = HeroColor.Primary,
            variant = HeroButtonVariant.Solid,
            size = HeroSize.Lg,
            icon = StorePointIcons.LogIn,
            text = if (isAuthenticating) "Authorizing…" else stringResource(R.string.login_sign_in_action),
            enabled = !isAuthenticating && pin.length == SecurityHelper.PIN_LENGTH
        )

        HeroButton(
            onClick = onTryAnotherWay,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_try_another_way_button"),
            color = HeroColor.Primary,
            variant = HeroButtonVariant.Flat,
            size = HeroSize.Md,
            icon = StorePointIcons.KeyRound,
            text = stringResource(R.string.login_try_another_way),
            enabled = !isAuthenticating
        )
    }
}

/**
 * Material 3 Expressive 1.5.0 Modal Bottom Sheet for Stage 2 "Try another way":
 * offers "Tap to scan badge" and "Scan fingerprint".
 */
@Composable
internal fun LoginTryAnotherWaySheet(
    username: String,
    canUseFingerprint: Boolean,
    fingerprintStatusSubtitle: String,
    onScanBadgeClick: () -> Unit,
    onScanFingerprintClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ExpressiveModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("login_alt_methods_sheet")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.login_try_another_way),
                    style = HyperOsTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
                Text(
                    text = "Choose another verification method to open the register as $username.",
                    style = HyperOsTheme.typography.bodyMedium,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            AlternativeAuthMethodCard(
                title = stringResource(R.string.login_method_scan_badge_title),
                subtitle = stringResource(R.string.login_method_scan_badge_subtitle),
                icon = StorePointIcons.ScanBarcode,
                badgeText = "CAMERA",
                enabled = true,
                testTag = "scan_badge_login_button",
                onClick = onScanBadgeClick
            )

            AlternativeAuthMethodCard(
                title = stringResource(R.string.login_method_fingerprint_title),
                subtitle = fingerprintStatusSubtitle,
                icon = StorePointIcons.Fingerprint,
                badgeText = if (canUseFingerprint) "READY" else "SETUP",
                enabled = true,
                isPrimaryAccent = canUseFingerprint,
                testTag = "biometric_login_button",
                onClick = onScanFingerprintClick
            )

            Spacer(modifier = Modifier.height(6.dp))

            HeroTextButton(
                onClick = onDismiss,
                text = "Back to PIN entry",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AlternativeAuthMethodCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String,
    enabled: Boolean,
    isPrimaryAccent: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val interactionSource = remember { MutableInteractionSource() }
    val shape = HyperOsSquircleShape(20.dp)

    Surface(
        shape = shape,
        color = HyperOsTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .minTouchTarget()
            .springStretchPress(interactionSource = interactionSource, enabled = enabled)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) {
                tactile.perform(TactileHapticRole.Tap)
                onClick()
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = HyperOsSquircleShape(16.dp),
                color = if (isPrimaryAccent) {
                    HyperOsTheme.colorScheme.primaryContainer
                } else {
                    HyperOsTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isPrimaryAccent) {
                            HyperOsTheme.colorScheme.onPrimaryContainer
                        } else {
                            HyperOsTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = HyperOsTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    HeroChip(
                        text = badgeText,
                        color = if (isPrimaryAccent) HeroColor.Primary else HeroColor.Default,
                        variant = HeroChipVariant.Flat
                    )
                }
                Text(
                    text = subtitle,
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = StorePointIcons.ChevronRight,
                contentDescription = null,
                tint = HyperOsTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
