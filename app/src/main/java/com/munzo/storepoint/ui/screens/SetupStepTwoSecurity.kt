package com.munzo.storepoint.ui.screens

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.StorePointDeviceAdminReceiver
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCardHeader
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.ExpressiveOtpPinInput
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.SecurityHelper

/**
 * Stage 4 of StorePoint Initial Setup: Master Administrator Account & 4-Digit PIN.
 */
@Composable
fun SetupStageAdminPanel(
    isExpanded: Boolean,
    formData: SetupFormData,
    onUpdate: (SetupFormData) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        HeroCardHeader(
            title = stringResource(R.string.setup_stage4_title),
            subtitle = stringResource(R.string.setup_stage4_subtitle),
            icon = Icons.Default.AdminPanelSettings,
            iconColor = MaterialTheme.colorScheme.primary
        )

        if (isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HeroInput(
                    value = formData.adminName,
                    onValueChange = { onUpdate(formData.copy(adminName = it)) },
                    label = { Text("Owner / Admin Full Name") },
                    placeholder = { Text("Juan Dela Cruz") },
                    leadingIcon = { Icon(Icons.Default.Badge, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_name_input"),
                    singleLine = true,
                    shape = HeroUITheme.radius.md
                )
                HeroInput(
                    value = formData.adminPhoneNumber,
                    onValueChange = { input ->
                        if (input.length <= 15 && input.all { it.isDigit() || it == '+' || it == ' ' || it == '-' }) {
                            onUpdate(formData.copy(adminPhoneNumber = input))
                        }
                    },
                    label = { Text("Admin Phone Number") },
                    placeholder = { Text("09171234567") },
                    leadingIcon = { Icon(Icons.Default.Phone, null, tint = MaterialTheme.colorScheme.primary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_phone_input"),
                    singleLine = true,
                    shape = HeroUITheme.radius.md
                )
            }
        } else {
            HeroInput(
                value = formData.adminName,
                onValueChange = { onUpdate(formData.copy(adminName = it)) },
                label = { Text("Owner / Admin Full Name") },
                placeholder = { Text("Juan Dela Cruz") },
                leadingIcon = { Icon(Icons.Default.Badge, null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_name_input"),
                singleLine = true,
                shape = HeroUITheme.radius.md
            )
            HeroInput(
                value = formData.adminPhoneNumber,
                onValueChange = { input ->
                    if (input.length <= 15 && input.all { it.isDigit() || it == '+' || it == ' ' || it == '-' }) {
                        onUpdate(formData.copy(adminPhoneNumber = input))
                    }
                },
                label = { Text("Admin Phone Number") },
                placeholder = { Text("09171234567") },
                supportingText = { Text("Dialed automatically when cashiers trigger 'Call Admin'") },
                leadingIcon = { Icon(Icons.Default.Phone, null, tint = MaterialTheme.colorScheme.primary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_phone_input"),
                singleLine = true,
                shape = HeroUITheme.radius.md
            )
        }

        HeroInput(
            value = formData.adminUsername,
            onValueChange = { onUpdate(formData.copy(adminUsername = it)) },
            label = { Text("Admin Username") },
            placeholder = { Text("admin") },
            supportingText = { Text("Used on Stage 1 of the staff login screen") },
            leadingIcon = { Icon(Icons.Default.AccountCircle, null, tint = MaterialTheme.colorScheme.primary) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_user_input"),
            singleLine = true,
            shape = HeroUITheme.radius.md
        )

        val adminPinWeak = formData.adminPassword.isNotEmpty() && SecurityHelper.isWeakPin(formData.adminPassword)
        val pinComplete = formData.adminPassword.length == SecurityHelper.PIN_LENGTH && !adminPinWeak

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Master ${SecurityHelper.PIN_LENGTH}-Digit PIN",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (adminPinWeak) {
                    HeroChip(text = "Too Weak", color = HeroColor.Danger, variant = HeroChipVariant.Flat)
                } else if (pinComplete) {
                    HeroChip(text = "PIN Ready", color = HeroColor.Success, variant = HeroChipVariant.Flat)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveOtpPinInput(
                pin = formData.adminPassword,
                onPinChange = { onUpdate(formData.copy(adminPassword = it)) },
                isMasked = true,
                isError = adminPinWeak,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_password_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    adminPinWeak -> "Too easy to guess — ${SecurityHelper.pinPolicyHint()}"
                    pinComplete -> "Master PIN verified and ready for encryption"
                    else -> "${formData.adminPassword.length}/${SecurityHelper.PIN_LENGTH} digits (numeric only)"
                },
                style = MaterialTheme.typography.labelSmall.tabular,
                color = when {
                    adminPinWeak -> HeroUITheme.colors.danger
                    pinComplete -> HeroUITheme.colors.success
                    else -> HeroUITheme.colors.muted
                }
            )
        }
    }
}

/**
 * Stage 5 of StorePoint Initial Setup: Device Administrator Lockdown & Configuration Review.
 */
@Composable
fun SetupStageSecurityPanel(
    context: Context,
    formData: SetupFormData,
    isDeviceAdminActive: Boolean,
    onJumpToStage: (SetupStage) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        HeroCardHeader(
            title = stringResource(R.string.setup_stage5_title),
            subtitle = stringResource(R.string.setup_stage5_subtitle),
            icon = Icons.Default.Shield,
            iconColor = MaterialTheme.colorScheme.primary
        )

        // Device Administrator Security Card
        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveLargeIncreasedShape,
            backgroundColor = if (isDeviceAdminActive) {
                HeroUITheme.colors.success.copy(alpha = 0.10f)
            } else {
                HeroUITheme.colors.danger.copy(alpha = 0.10f)
            },
            borderColor = if (isDeviceAdminActive) {
                HeroUITheme.colors.success.copy(alpha = 0.45f)
            } else {
                HeroUITheme.colors.danger.copy(alpha = 0.45f)
            }
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isDeviceAdminActive) Icons.Default.Shield else Icons.Default.GppMaybe,
                            contentDescription = null,
                            tint = if (isDeviceAdminActive) HeroUITheme.colors.success else HeroUITheme.colors.danger,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Device Administrator",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    HeroChip(
                        text = if (isDeviceAdminActive) "ACTIVE" else "REQUIRED",
                        color = if (isDeviceAdminActive) HeroColor.Success else HeroColor.Danger,
                        variant = HeroChipVariant.Solid
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isDeviceAdminActive) {
                        "Device Administrator is active. Anti-uninstall defense and Kiosk unpin lock are enforced."
                    } else {
                        "Device Administrator privilege is required to lock kiosk mode and prevent unauthorized app uninstallation or clearing data."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isDeviceAdminActive) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HeroButton(
                        onClick = { launchDeviceAdminActivation(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_activate_device_admin_button"),
                        color = HeroColor.Danger,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Md,
                        icon = Icons.Default.AdminPanelSettings,
                        text = "Activate Device Administrator"
                    )
                }
            }
        }

        // Concise Review Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveLargeIncreasedShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FactCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.setup_review_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ReviewRow(
                    label = "Store",
                    value = formData.storeName.trim().ifEmpty { "Not set" },
                    onEdit = { onJumpToStage(SetupStage.STORE) }
                )
                val taxSummary = if (com.munzo.storepoint.data.RegionCatalog.isTaxNone(formData.taxLabel)) {
                    "No Tax"
                } else {
                    val mode = if (formData.isTaxInclusive) "inclusive" else "exclusive"
                    "${formData.taxPercentageStr.trim().ifEmpty { "0" }}% ${formData.taxLabel} ($mode)"
                }
                ReviewRow(
                    label = "Region & Tax",
                    value = "${formData.countryCode} · ${formData.currencySymbol.trim()} · $taxSummary",
                    onEdit = { onJumpToStage(SetupStage.TAX) }
                )
                if (formData.isPhilippines) {
                    val enabledServices = buildList {
                        if (formData.hasGCash) add("GCash")
                        if (formData.hasMaya) add("Maya")
                        if (formData.hasLoad) add("Load")
                    }.ifEmpty { listOf("Retail POS only") }.joinToString(" · ")
                    ReviewRow(
                        label = "Digital Services",
                        value = enabledServices,
                        onEdit = { onJumpToStage(SetupStage.SERVICES) }
                    )
                }
                ReviewRow(
                    label = "Admin Account",
                    value = "@${formData.adminUsername.trim()} (${SecurityHelper.PIN_LENGTH}-digit PIN set)",
                    onEdit = { onJumpToStage(SetupStage.ADMIN) }
                )
            }
        }
    }
}

@Composable
private fun ReviewRow(
    label: String,
    value: String,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.tabular,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        TextButton(onClick = onEdit) {
            Text(
                text = "Edit",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

internal fun launchDeviceAdminActivation(context: Context) {
    try {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                StorePointDeviceAdminReceiver.getComponentName(context)
            )
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "StorePoint requires Device Administrator privileges to lock kiosk mode and prevent unauthorized app uninstallation or clearing data."
            )
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Could not open Device Admin screen: ${e.message}",
            Toast.LENGTH_SHORT
        ).show()
    }
}
