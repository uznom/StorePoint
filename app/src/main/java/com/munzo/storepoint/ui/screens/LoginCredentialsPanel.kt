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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.login_stage1_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showPinResetBanner) {
            HeroCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_reset_banner"),
                shape = RoundedCornerShape(20.dp),
                backgroundColor = HeroUITheme.colors.warning.copy(alpha = 0.14f),
                borderColor = HeroUITheme.colors.warning.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "This account still uses an older PIN format and needs a quick 4-digit PIN upgrade before signing in.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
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
                        icon = Icons.Default.LockReset,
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
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            isError = usernameError.isNotEmpty(),
            supportingText = if (usernameError.isNotEmpty()) {
                {
                    Text(
                        text = usernameError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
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
            shape = RoundedCornerShape(16.dp),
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
            trailingIcon = if (isLookingUp) null else Icons.AutoMirrored.Filled.ArrowForward,
            enabled = !isLookingUp && username.isNotBlank()
        ) {
            if (isLookingUp) {
                ExpressiveInlineLoadingIndicator(
                    size = 22.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Checking account…",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text = stringResource(R.string.login_continue_action),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary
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
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = username,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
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
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isAuthenticating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExpressiveInlineLoadingIndicator(
                            size = 18.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Verifying…",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Text(
                        text = "${pin.length}/${SecurityHelper.PIN_LENGTH}",
                        style = MaterialTheme.typography.labelMedium.tabular,
                        fontWeight = FontWeight.Bold,
                        color = if (pin.length == SecurityHelper.PIN_LENGTH) {
                            HeroUITheme.colors.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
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
            icon = Icons.Default.Login,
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
            icon = Icons.Default.Key,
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
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Choose another verification method to open the register as $username.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            AlternativeAuthMethodCard(
                title = stringResource(R.string.login_method_scan_badge_title),
                subtitle = stringResource(R.string.login_method_scan_badge_subtitle),
                icon = Icons.Default.QrCodeScanner,
                badgeText = "CAMERA",
                enabled = true,
                testTag = "scan_badge_login_button",
                onClick = onScanBadgeClick
            )

            AlternativeAuthMethodCard(
                title = stringResource(R.string.login_method_fingerprint_title),
                subtitle = fingerprintStatusSubtitle,
                icon = Icons.Default.Fingerprint,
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
    val shape = RoundedCornerShape(20.dp)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (isPrimaryAccent) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .springStretchPress(interactionSource = interactionSource, enabled = enabled)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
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
                shape = RoundedCornerShape(16.dp),
                color = if (isPrimaryAccent) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isPrimaryAccent) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HeroChip(
                        text = badgeText,
                        color = if (isPrimaryAccent) HeroColor.Primary else HeroColor.Default,
                        variant = HeroChipVariant.Flat
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
