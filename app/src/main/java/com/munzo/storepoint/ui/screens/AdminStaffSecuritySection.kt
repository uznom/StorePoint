package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixTintedIconChip
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.util.BiometricAuthHelper
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.extra.SuperSwitch

@Composable
fun AdminStaffSecuritySection(viewModel: StorePointViewModel) {
    val context = LocalContext.current
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    var adminResetCurrentPin by remember { mutableStateOf("") }
    var adminResetNewPin by remember { mutableStateOf("") }
    var adminResetConfirmPin by remember { mutableStateOf("") }
    var adminResetError by remember { mutableStateOf<String?>(null) }

    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()
    val isBiometricSupported = remember(context) { BiometricAuthHelper.isBiometricSupported(context) }

    // --- ADMIN SECURITY & PIN RESET MECHANISM ---
    HeroCard(
        modifier = Modifier.fillMaxWidth().testTag("admin_pin_reset_card"),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiuixTintedIconChip(
                    icon = Icons.Default.LockReset,
                    tint = HyperOsTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Admin Security & PIN Reset",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium
                    )
                    Text(
                        text = "Change administrator PIN by verifying your current PIN.",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            adminResetError?.let {
                Text(it, color = HyperOsTheme.colorScheme.error, style = HyperOsTheme.typography.labelSmall)
            }

            HeroInput(
                value = adminResetCurrentPin,
                onValueChange = { adminResetCurrentPin = it.take(6); adminResetError = null },
                label = { Text("Current Admin PIN") },
                placeholder = { Text("Enter current PIN") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().testTag("reset_admin_current_pin_input"),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroInput(
                    value = adminResetNewPin,
                    onValueChange = { adminResetNewPin = it.take(4); adminResetError = null },
                    label = { Text("New 4-Digit PIN") },
                    placeholder = { Text("4 digits") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f).testTag("reset_admin_new_pin_input"),
                    singleLine = true
                )

                HeroInput(
                    value = adminResetConfirmPin,
                    onValueChange = { adminResetConfirmPin = it.take(4); adminResetError = null },
                    label = { Text("Confirm PIN") },
                    placeholder = { Text("4 digits") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f).testTag("reset_admin_confirm_pin_input"),
                    singleLine = true
                )
            }

            HeroButton(
                onClick = {
                    if (adminResetNewPin != adminResetConfirmPin) {
                        adminResetError = "New PIN and Confirm PIN do not match."
                        return@HeroButton
                    }
                    val currentAdmin = activeUser?.username ?: "admin"
                    viewModel.resetAdminPin(
                        adminUsername = currentAdmin,
                        currentPinOrRecoveryKey = adminResetCurrentPin,
                        newPin = adminResetNewPin
                    ) { success, msg ->
                        if (success) {
                            adminResetCurrentPin = ""
                            adminResetNewPin = ""
                            adminResetConfirmPin = ""
                            adminResetError = null
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        } else {
                            adminResetError = msg
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("reset_admin_pin_submit_btn"),
                text = "Reset & Update Admin PIN",
                icon = Icons.Default.Key
            )
        }
    }

    // --- BIOMETRIC SECURITY MANAGEMENT (Miuix SuperSwitch) ---
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = HyperOsSquircleShape(16.dp),
                color = HyperOsTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                SuperSwitch(
                    checked = isBiometricEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !isBiometricSupported) {
                            Toast.makeText(context, "Biometric hardware is not configured or available on this device.", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.setBiometricEnabled(enabled)
                        }
                    },
                    enabled = isBiometricSupported,
                    title = "Biometric Authentication",
                    summary = if (isBiometricSupported) {
                        "Hardware fingerprint / face unlock supported on this terminal"
                    } else {
                        "Biometric sensor unavailable on this device"
                    },
                    leftAction = {
                        MiuixTintedIconChip(
                            icon = Icons.Default.Fingerprint,
                            tint = if (isBiometricEnabled) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.outline,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                )
            }

            Text(
                text = "Allow cashiers and managers to authenticate at login and wake terminal locks instantly using fingerprint biometrics.",
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
