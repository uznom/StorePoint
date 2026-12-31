package com.munzo.storepoint.ui.screens

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.KioskLockdownCapability
import com.munzo.storepoint.LockdownStrength
import com.munzo.storepoint.StorePointDeviceAdminReceiver
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixTintedIconChip
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.PinPadEntry
import com.munzo.storepoint.util.KioskPinSetupFlow
import com.munzo.storepoint.util.SecurityHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

private enum class KioskPendingAction { RELEASE_LOCKDOWN }

@Composable
fun AdminKioskLockdownSection(viewModel: StorePointViewModel) {
    val context = LocalContext.current
    val dpm = remember { context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager }
    val adminName = remember { ComponentName(context, StorePointDeviceAdminReceiver::class.java) }
    var isAdminActive by remember { mutableStateOf(dpm.isAdminActive(adminName)) }
    var lockdownStrength by remember {
        mutableStateOf(KioskLockdownCapability.current(context))
    }

    fun refreshLockdownStatus() {
        isAdminActive = dpm.isAdminActive(adminName)
        lockdownStrength = KioskLockdownCapability.current(context)
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshLockdownStatus()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshLockdownStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isKioskActive by viewModel.isKioskModeActive.collectAsStateWithLifecycle()
    val savedKioskPin by viewModel.kioskPin.collectAsStateWithLifecycle()

    var showKioskPinSetupDialog by remember { mutableStateOf(false) }
    var showKioskPinVerifyDialog by remember { mutableStateOf(false) }
    var pinSetupInput by remember { mutableStateOf("") }
    var pinSetupConfirmInput by remember { mutableStateOf("") }
    var pinSetupError by remember { mutableStateOf("") }
    var pinSetupStage by remember { mutableStateOf(KioskPinSetupFlow.Stage.ENTER) }

    var pinVerifyInput by remember { mutableStateOf("") }
    var pinVerifyError by remember { mutableStateOf("") }

    var showAdminFallbackAuthDialog by remember { mutableStateOf(false) }
    var pendingKioskAction by remember { mutableStateOf(KioskPendingAction.RELEASE_LOCKDOWN) }
    var adminAuthError by remember { mutableStateOf("") }
    var adminAuthPin by remember { mutableStateOf("") }

    var kioskPinLockoutActive by remember { mutableStateOf(false) }

    // --- LAUNCHER KIOSK LOCKDOWN CONTROL ---
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = if (isKioskActive) {
                HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                HyperOsTheme.colorScheme.surfaceContainerLow
            }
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
                    icon = if (isKioskActive) Icons.Default.Lock else Icons.Default.LockOpen,
                    tint = if (isKioskActive) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.outline
                )
                Column {
                    Text(
                        text = if (isKioskActive) "TERMINAL LOCKDOWN ACTIVE" else "LAUNCHER LOCKDOWN STANDBY",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium,
                        color = if (isKioskActive) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Kiosk mode restricts tablet use purely to StorePointPOS with PIN lockouts.",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "When active, the device enters Kiosk Pin-Screen Lockdown. This disables the home button, recent apps, and pulldown quick settings so cashiers cannot escape the app, launch other applications, or access unauthorized device menus.",
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )

            if (savedKioskPin.orEmpty().isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = HyperOsTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Kiosk security PIN code is set.",
                        style = HyperOsTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.primary
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = HyperOsTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "No Kiosk PIN configured yet. You will be prompted to set one before locking.",
                        style = HyperOsTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.error
                    )
                }
            }

            HeroButton(
                onClick = {
                    if (isKioskActive) {
                        // SECURITY (issue #2): fail closed. Require an ADMIN account PIN via the
                        // rate-limited verifyKioskUnlock() path when no kiosk PIN is configured.
                        if (savedKioskPin.orEmpty().isEmpty()) {
                            adminAuthError = "No Kiosk PIN is configured on this terminal."
                            adminAuthPin = ""
                            pendingKioskAction = KioskPendingAction.RELEASE_LOCKDOWN
                            showAdminFallbackAuthDialog = true
                        } else {
                            pinVerifyInput = ""
                            pinVerifyError = ""
                            showKioskPinVerifyDialog = true
                        }
                    } else {
                        if (savedKioskPin.orEmpty().isEmpty()) {
                            pinSetupInput = ""
                            pinSetupConfirmInput = ""
                            pinSetupError = ""
                            pinSetupStage = KioskPinSetupFlow.Stage.ENTER
                            showKioskPinSetupDialog = true
                        } else {
                            viewModel.toggleKioskMode(true)
                            Toast.makeText(context, "System entered secure Kiosk lockdown.", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("toggle_kiosk_button"),
                color = if (isKioskActive) HeroColor.Danger else HeroColor.Primary,
                text = if (isKioskActive) "Disable Kiosk Mode (Enter PIN to Unlock)" else "Activate Kiosk Mode (Lock Screen)",
                icon = if (isKioskActive) Icons.Default.LockOpen else Icons.Default.Lock
            )
        }
    }

    // --- DEVICE ADMINISTRATOR CARD ---
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = if (isAdminActive) {
                HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
            } else {
                HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
            }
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
                val statusTint = when (lockdownStrength) {
                    LockdownStrength.DeviceOwnerEnforced -> HyperOsTheme.colorScheme.primary
                    LockdownStrength.ScreenPinningOnly -> HyperOsTheme.colorScheme.tertiary
                    LockdownStrength.Unprotected -> HyperOsTheme.colorScheme.error
                }
                MiuixTintedIconChip(
                    icon = when (lockdownStrength) {
                        LockdownStrength.DeviceOwnerEnforced -> Icons.Default.Security
                        LockdownStrength.ScreenPinningOnly -> Icons.Default.Warning
                        LockdownStrength.Unprotected -> Icons.Default.Warning
                    },
                    tint = statusTint
                )
                Column {
                    Text(
                        text = KioskLockdownCapability.label(lockdownStrength),
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium,
                        color = statusTint
                    )
                    Text(
                        text = "Terminal enforcement status",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (lockdownStrength == LockdownStrength.ScreenPinningOnly) {
                Surface(
                    shape = HyperOsSquircleShape(12.dp),
                    color = HyperOsTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Device Administrator is ON but this terminal is NOT provisioned as " +
                            "device owner. Kiosk lockdown is screen pinning only.",
                        style = HyperOsTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HyperOsTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Text(
                text = KioskLockdownCapability.explanation(lockdownStrength),
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )

            if (!isAdminActive) {
                HeroButton(
                    onClick = {
                        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminName)
                            putExtra(
                                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                "Lets StorePoint lock or erase this device if the terminal is lost or stolen."
                            )
                        }
                        deviceAdminLauncher.launch(intent)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activate_device_admin_btn"),
                    icon = Icons.Default.AdminPanelSettings,
                    text = "Enable Device Administrator"
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Protection is active.",
                        style = HyperOsTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.primary
                    )
                    HeroTextButton(
                        onClick = { refreshLockdownStatus() },
                        icon = Icons.Default.Refresh,
                        size = HeroSize.Sm,
                        text = "Refresh Status"
                    )
                }
            }
        }
    }

    // --- SETUP SECURE KIOSK MODE PIN DIALOG (stage 1: enter, stage 2: verify) ---
    if (showKioskPinSetupDialog) {
        val isEnterStage = pinSetupStage == KioskPinSetupFlow.Stage.ENTER
        ExpressiveAlertDialog(
            onDismissRequest = { showKioskPinSetupDialog = false },
            icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = HyperOsTheme.colorScheme.primary) },
            title = {
                Text(
                    text = if (isEnterStage) "Set Secure Kiosk PIN - Step 1 of 2"
                    else "Confirm Kiosk PIN - Step 2 of 2",
                    style = ExpressiveType.headlineSmall
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isEnterStage) {
                        Text("Create a numeric PIN to lock/unlock Kiosk Mode. Cashiers will not be able to disable Kiosk Mode without this code.")
                        PinPadEntry(
                            pin = pinSetupInput,
                            onPinChange = { newPin ->
                                pinSetupInput = newPin.take(SecurityHelper.PIN_LENGTH)
                                pinSetupError = ""
                            },
                            isMasked = false,
                            isError = pinSetupError.isNotEmpty(),
                            errorMessage = pinSetupError.ifEmpty { null },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = SecurityHelper.pinPolicyHint(),
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("Re-enter the same PIN to verify it. Lockdown starts as soon as both entries match.")
                        PinPadEntry(
                            pin = pinSetupConfirmInput,
                            onPinChange = { newPin ->
                                pinSetupConfirmInput = newPin.take(SecurityHelper.PIN_LENGTH)
                                pinSetupError = ""
                            },
                            isMasked = false,
                            isError = pinSetupError.isNotEmpty(),
                            errorMessage = pinSetupError.ifEmpty { null },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val matches = pinSetupConfirmInput == pinSetupInput
                        Text(
                            text = when {
                                matches && KioskPinSetupFlow.isComplete(pinSetupConfirmInput) ->
                                    "PINs match. Tap Confirm to enter lockdown."
                                else -> "${pinSetupConfirmInput.length}/${SecurityHelper.PIN_LENGTH} digits entered"
                            },
                            style = HyperOsTheme.typography.labelSmall,
                            color = if (matches) HyperOsTheme.colorScheme.primary
                            else HyperOsTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                if (isEnterStage) {
                    HeroButton(
                        enabled = KioskPinSetupFlow.isComplete(pinSetupInput),
                        onClick = {
                            val rejection = KioskPinSetupFlow.enterRejection(pinSetupInput)
                            if (rejection != null) {
                                pinSetupError = rejection
                            } else {
                                pinSetupError = ""
                                pinSetupConfirmInput = ""
                                pinSetupStage = KioskPinSetupFlow.Stage.VERIFY
                            }
                        },
                        text = "Continue"
                    )
                } else {
                    HeroButton(
                        enabled = KioskPinSetupFlow.isComplete(pinSetupConfirmInput),
                        onClick = {
                            val rejection = KioskPinSetupFlow.verifyRejection(pinSetupInput, pinSetupConfirmInput)
                            if (rejection != null) {
                                pinSetupError = rejection
                                pinSetupConfirmInput = ""
                            } else {
                                val writeRejection = viewModel.setKioskPin(pinSetupInput)
                                if (writeRejection != null) {
                                    pinSetupError = writeRejection
                                } else {
                                    showKioskPinSetupDialog = false
                                    pinSetupInput = ""
                                    pinSetupConfirmInput = ""
                                    pinSetupStage = KioskPinSetupFlow.Stage.ENTER
                                    viewModel.toggleKioskMode(true)
                                    Toast.makeText(context, "Kiosk PIN configured. Entering lockdown.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        text = "Confirm & Enter Lockdown"
                    )
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isEnterStage) {
                        HeroTextButton(
                            onClick = {
                                pinSetupConfirmInput = ""
                                pinSetupError = ""
                                pinSetupStage = KioskPinSetupFlow.Stage.ENTER
                            },
                            text = "Back"
                        )
                    }
                    HeroTextButton(
                        onClick = { showKioskPinSetupDialog = false },
                        text = "Cancel"
                    )
                }
            }
        )
    }

    // --- VERIFY SECURE KIOSK MODE PIN TO UNLOCK ---
    if (showKioskPinVerifyDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showKioskPinVerifyDialog = false },
            icon = { Icon(Icons.Default.LockOpen, contentDescription = null, tint = HyperOsTheme.colorScheme.primary) },
            title = { Text("Disable Kiosk Mode", style = ExpressiveType.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Enter the Kiosk secure PIN code to release lockdown:")
                    PinPadEntry(
                        pin = pinVerifyInput,
                        onPinChange = { newPin ->
                            pinVerifyInput = newPin.take(SecurityHelper.PIN_LENGTH)
                            pinVerifyError = ""
                        },
                        isMasked = true,
                        isError = pinVerifyError.isNotEmpty(),
                        errorMessage = pinVerifyError.ifEmpty { null },
                        isEnabled = !kioskPinLockoutActive,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinVerifyError.isNotEmpty()) {
                        Text(pinVerifyError, color = HyperOsTheme.colorScheme.error, style = HyperOsTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                HeroButton(
                    enabled = pinVerifyInput.isNotEmpty() && !kioskPinLockoutActive,
                    onClick = {
                        viewModel.verifyKioskPinUnlock(
                            pin = pinVerifyInput,
                            onSuccess = {
                                viewModel.toggleKioskMode(false)
                                showKioskPinVerifyDialog = false
                                pinVerifyInput = ""
                                kioskPinLockoutActive = false
                                Toast.makeText(context, "Kiosk Mode released.", Toast.LENGTH_SHORT).show()
                            },
                            onFailure = { err ->
                                pinVerifyError = err
                                pinVerifyInput = ""
                                kioskPinLockoutActive = err.startsWith("Too many")
                            }
                        )
                    },
                    text = "Unlock"
                )
            },
            dismissButton = {
                HeroTextButton(
                    onClick = {
                        showKioskPinVerifyDialog = false
                        pinVerifyInput = ""
                        pinVerifyError = ""
                        kioskPinLockoutActive = false
                    },
                    text = "Cancel"
                )
            }
        )
    }

    // --- FAIL-CLOSED ADMIN FALLBACK: RELEASE LOCKDOWN WITH NO KIOSK PIN SET ---
    if (showAdminFallbackAuthDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = {
                showAdminFallbackAuthDialog = false
                adminAuthError = ""
            },
            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = HyperOsTheme.colorScheme.error) },
            title = { Text("Admin Authorization Required", style = ExpressiveType.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "No Kiosk security PIN is configured on this terminal, so lockdown " +
                            "cannot be released without an Admin account PIN."
                    )
                    if (adminAuthError.isNotEmpty()) {
                        Text(adminAuthError, color = HyperOsTheme.colorScheme.error, style = HyperOsTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    PinPadEntry(
                        pin = adminAuthPin,
                        onPinChange = {
                            adminAuthPin = it
                            adminAuthError = ""
                        },
                        isMasked = true,
                        isError = adminAuthError.isNotEmpty(),
                        errorMessage = adminAuthError.ifEmpty { null },
                        isEnabled = !adminAuthError.startsWith("Too many"),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                HeroButton(
                    enabled = adminAuthPin.isNotEmpty(),
                    onClick = {
                        viewModel.verifyKioskUnlock(
                            pin = adminAuthPin,
                            onSuccess = {
                                showAdminFallbackAuthDialog = false
                                adminAuthPin = ""
                                adminAuthError = ""
                                if (pendingKioskAction == KioskPendingAction.RELEASE_LOCKDOWN) {
                                    viewModel.toggleKioskMode(false)
                                    Toast.makeText(context, "Kiosk Mode released by Admin.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onFailure = { err ->
                                adminAuthError = err
                                adminAuthPin = ""
                            }
                        )
                    },
                    text = "Authorize & Release"
                )
            },
            dismissButton = {
                HeroTextButton(
                    onClick = {
                        showAdminFallbackAuthDialog = false
                        adminAuthError = ""
                        adminAuthPin = ""
                    },
                    text = "Cancel"
                )
            }
        )
    }
}
