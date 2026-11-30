package com.munzo.storepoint.ui.screens

import android.app.Activity
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.ExpressiveShapeKind
import com.munzo.storepoint.ui.theme.PinPadEntry
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.celebratePulse
import com.munzo.storepoint.ui.theme.rememberExpressiveShape
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.springStretchPress

@Composable
internal fun LoginBrandEmblem(
    size: Dp,
    pulseTrigger: Int,
    onLogoTap: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val interactionSource = remember { MutableInteractionSource() }
    val cookieShape = rememberExpressiveShape(ExpressiveShapeKind.COOKIE)

    Surface(
        modifier = Modifier
            .size(size)
            .celebratePulse(trigger = pulseTrigger)
            .springStretchPress(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onLogoTap()
                }
            ),
        shape = cookieShape,
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "SP",
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            )
        }
    }
}

@Composable
internal fun LoginExpandedBrandPanel(
    storeName: String,
    currentStage: LoginStage,
    pulseTrigger: Int,
    onLogoTap: () -> Unit,
    onAboutNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    HeroCard(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = MaterialTheme.colorScheme.outlineVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                LoginBrandEmblem(
                    size = 96.dp,
                    pulseTrigger = pulseTrigger,
                    onLogoTap = onLogoTap
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                HeroChip(
                    text = "SECURE COMMERCIAL POS TERMINAL",
                    color = HeroColor.Primary,
                    variant = HeroChipVariant.Flat,
                    icon = Icons.Default.Shield
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LoginFeatureHighlightRow(
                    icon = Icons.Default.Security,
                    title = if (currentStage == LoginStage.USERNAME) {
                        "Stage 1 · Identify Staff Account"
                    } else {
                        "Stage 2 · Verify Staff Identity"
                    },
                    subtitle = if (currentStage == LoginStage.USERNAME) {
                        "Enter your assigned username to continue to PIN, badge, or fingerprint verification."
                    } else {
                        "Enter your 4-digit PIN or select Try another way to scan your badge or fingerprint."
                    }
                )
                LoginFeatureHighlightRow(
                    icon = Icons.Default.Storage,
                    title = "Offline-First Local Register",
                    subtitle = "Salted PBKDF2 PIN storage and hardware-backed biometric checks stay strictly on this device."
                )
            }

            HeroButton(
                onClick = onAboutNavigate,
                color = HeroColor.Default,
                variant = HeroButtonVariant.Light,
                size = HeroSize.Md,
                icon = Icons.Default.Info,
                text = "About StorePoint & Compliance",
                modifier = Modifier.testTag("about_storepoint_button")
            )
        }
    }
}

@Composable
private fun LoginFeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
internal fun KioskEmergencyUnlockDialog(
    viewModel: StorePointViewModel,
    pinInput: String,
    errorText: String,
    onPinChange: (String) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Kiosk Emergency Unlock",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Enter the Admin 4-Digit PIN to immediately stop Lock Task Mode and return to normal operation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                PinPadEntry(
                    pin = pinInput,
                    onPinChange = onPinChange,
                    isMasked = true,
                    isError = errorText.isNotEmpty(),
                    errorMessage = errorText.ifEmpty { null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kiosk_unlock_pin_input")
                )
            }
        },
        confirmButton = {
            HeroButton(
                onClick = {
                    viewModel.verifyKioskUnlock(
                        pin = pinInput,
                        onSuccess = {
                            tactile.perform(TactileHapticRole.ConfirmSuccess)
                            viewModel.toggleKioskMode(false)
                            onDismiss()

                            var actContext = context
                            var activity: Activity? = null
                            while (actContext is ContextWrapper) {
                                if (actContext is Activity) {
                                    activity = actContext
                                    break
                                }
                                actContext = actContext.baseContext
                            }

                            if (activity != null) {
                                try {
                                    activity.stopLockTask()
                                    Toast.makeText(
                                        context,
                                        "Kiosk Lockdown Mode successfully disabled by Admin.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Kiosk Mode disabled (stopLockTask failed: ${e.localizedMessage})",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            } else {
                                Toast.makeText(context, "Kiosk Mode disabled in ViewModel.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onFailure = { err ->
                            tactile.perform(TactileHapticRole.WarningReject)
                            onError(err)
                        }
                    )
                },
                text = "Unlock"
            )
        },
        dismissButton = {
            HeroTextButton(
                onClick = onDismiss,
                text = "Cancel"
            )
        }
    )
}
