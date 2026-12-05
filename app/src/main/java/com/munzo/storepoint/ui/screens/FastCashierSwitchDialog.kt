package com.munzo.storepoint.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.munzo.storepoint.data.User
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveModalBottomSheet
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.PinPadEntry
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.shakeOnTrigger
import com.munzo.storepoint.util.BiometricAuthHelper
import com.munzo.storepoint.util.SecurityHelper

private fun Context.findActivity(): android.app.Activity? {
    var context = this
    while (context is android.content.ContextWrapper) {
        if (context is android.app.Activity) return context
        context = context.baseContext
    }
    return null
}

/**
 * 2-Stage Fast Cashier Switch Dialog aligned with StorePoint's primary 2-Stage Login flow:
 *  - Stage 1: Manual username entry validated via [LoginStageResolver].
 *  - Stage 2: 4-digit PIN pad + "Try another way" (Tap to Scan Badge / Scan Fingerprint).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FastCashierSwitchDialog(
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val metrics = LocalAdaptiveMetrics.current
    val reduceMotion = LocalReduceMotion.current

    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()

    var currentStage by remember { mutableStateOf(LoginStage.USERNAME) }
    var usernameInput by remember { mutableStateOf("") }
    var usernameError by remember { mutableStateOf("") }
    var resolvedTargetUser by remember { mutableStateOf<User?>(null) }

    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var isVerifying by remember { mutableStateOf(false) }

    var showTryAnotherWaySheet by remember { mutableStateOf(false) }
    var showBadgeScanner by remember { mutableStateOf(false) }

    val fragmentActivity = remember(context) { context.findActivity() as? FragmentActivity }
    val biometricAvailability = remember(context) { BiometricAuthHelper.checkAvailability(context) }

    fun completeSwitch(target: User, methodLabel: String) {
        viewModel.switchCashierWithUser(target)
        tactile.perform(TactileHapticRole.ConfirmSuccess)
        Toast.makeText(
            context,
            "Switched active cashier to @${target.username} ($methodLabel)",
            Toast.LENGTH_SHORT
        ).show()
        onDismiss()
    }

    fun advanceFromUsername() {
        when (val result = LoginStageResolver.resolve(usernameInput, allUsers)) {
            LoginAccountLookupResult.BlankUsername -> {
                usernameError = "Enter a staff username to continue."
                tactile.perform(TactileHapticRole.WarningReject)
                shakeTrigger++
            }
            is LoginAccountLookupResult.NotFound -> {
                usernameError = "No staff account found for \"${result.enteredUsername}\"."
                tactile.perform(TactileHapticRole.WarningReject)
                shakeTrigger++
            }
            is LoginAccountLookupResult.PinResetRequired -> {
                usernameError = "@${result.user.username} must reset their PIN on the Sign-In screen first."
                tactile.perform(TactileHapticRole.WarningReject)
                shakeTrigger++
            }
            is LoginAccountLookupResult.Ready -> {
                val match = allUsers.firstOrNull {
                    it.username.equals(result.username, ignoreCase = true)
                }
                if (match != null) {
                    resolvedTargetUser = match
                    usernameError = ""
                    pinInput = ""
                    pinError = ""
                    tactile.perform(TactileHapticRole.Tap)
                    currentStage = LoginStage.PIN
                }
            }
        }
    }

    fun verifyPinAndSwitch(pin: String) {
        val target = resolvedTargetUser ?: return
        isVerifying = true
        val verification = SecurityHelper.verifyPin(pin, target.pinHash)
        if (verification.isMatch) {
            completeSwitch(target, "PIN")
        } else {
            pinError = "Incorrect ${SecurityHelper.PIN_LENGTH}-digit PIN for @${target.username}."
            tactile.perform(TactileHapticRole.WarningReject)
            shakeTrigger++
            pinInput = ""
            isVerifying = false
        }
    }

    fun triggerFingerprintSwitch() {
        val target = resolvedTargetUser ?: return
        val activity = fragmentActivity ?: return
        showTryAnotherWaySheet = false
        BiometricAuthHelper.authenticate(
            activity = activity,
            title = "Switch Staff to @${target.username}",
            subtitle = "Scan your enrolled fingerprint to confirm cashier handoff",
            onOutcome = { outcome, msg ->
                if (outcome != BiometricAuthHelper.BiometricOutcome.SUCCESS) {
                    pinError = msg
                    tactile.perform(TactileHapticRole.WarningReject)
                }
            },
            onSuccess = {
                completeSwitch(target, "Fingerprint")
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = currentStage == LoginStage.PIN) {
            currentStage = LoginStage.USERNAME
            pinInput = ""
            pinError = ""
        }

        HeroCard(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 440.dp)
                .heightIn(max = metrics.heightDp * 0.90f)
                .testTag("fast_cashier_switch_dialog"),
            backgroundColor = HeroUITheme.colors.surface,
            borderColor = HeroUITheme.colors.border,
            shape = HeroUITheme.radius.xxl
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(HeroUITheme.radius.md)
                                .background(HeroUITheme.colors.accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = HeroUITheme.colors.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.fast_switch_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HeroUITheme.colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Current: @${activeUser?.username ?: "None"} (${activeUser?.role ?: "STAFF"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = HeroUITheme.colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fast_switch_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close cashier switch",
                            tint = HeroUITheme.colors.muted
                        )
                    }
                }

                HeroDivider(color = HeroUITheme.colors.separator)

                AnimatedContent(
                    targetState = currentStage,
                    transitionSpec = {
                        ExpressiveMotion.stageTransition(
                            forward = targetState == LoginStage.PIN,
                            reduceMotion = reduceMotion
                        )
                    },
                    label = "fastSwitchStageTransition",
                    modifier = Modifier.fillMaxWidth()
                ) { stage ->
                    when (stage) {
                        LoginStage.USERNAME -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shakeOnTrigger(shakeTrigger),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.fast_switch_stage1_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HeroUITheme.colors.muted
                                )

                                HeroInput(
                                    value = usernameInput,
                                    onValueChange = {
                                        usernameInput = it
                                        usernameError = ""
                                    },
                                    label = { Text(stringResource(R.string.login_username_label)) },
                                    placeholder = { Text(stringResource(R.string.login_username_placeholder)) },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                    isError = usernameError.isNotEmpty(),
                                    supportingText = if (usernameError.isNotEmpty()) {
                                        { Text(usernameError, color = MaterialTheme.colorScheme.error) }
                                    } else {
                                        null
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { advanceFromUsername() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fast_switch_username_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.weight(1f),
                                        color = HeroColor.Default,
                                        variant = HeroButtonVariant.Light,
                                        size = HeroSize.Md,
                                        text = "Cancel"
                                    )
                                    HeroButton(
                                        onClick = { advanceFromUsername() },
                                        enabled = usernameInput.isNotBlank(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fast_switch_continue_btn"),
                                        color = HeroColor.Primary,
                                        variant = HeroButtonVariant.Solid,
                                        size = HeroSize.Md,
                                        text = stringResource(R.string.login_continue_action)
                                    )
                                }
                            }
                        }

                        LoginStage.PIN -> {
                            val target = resolvedTargetUser
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shakeOnTrigger(shakeTrigger),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Resolved Staff Identity Chip + Change Action
                                Surface(
                                    shape = ExpressiveLargeIncreasedShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = when (target?.role) {
                                                            "ADMIN" -> Icons.Default.AdminPanelSettings
                                                            "INVENTORY" -> Icons.Default.Inventory2
                                                            else -> Icons.Default.Person
                                                        },
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "@${target?.username.orEmpty()}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                HeroChip(
                                                    text = target?.role ?: "CASHIER",
                                                    color = if (target?.role == "ADMIN") HeroColor.Warning else HeroColor.Primary,
                                                    variant = HeroChipVariant.Flat
                                                )
                                            }
                                        }

                                        TextButton(
                                            onClick = {
                                                tactile.perform(TactileHapticRole.Tap)
                                                currentStage = LoginStage.USERNAME
                                                pinInput = ""
                                                pinError = ""
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("fast_switch_change_user_btn")
                                        ) {
                                            Text(stringResource(R.string.login_change_user), fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.login_stage2_pin_title, SecurityHelper.PIN_LENGTH),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = HeroUITheme.colors.muted
                                )

                                PinPadEntry(
                                    pin = pinInput,
                                    onPinChange = {
                                        pinInput = it
                                        pinError = ""
                                    },
                                    onPinComplete = { completedPin ->
                                        verifyPinAndSwitch(completedPin)
                                    },
                                    isMasked = true,
                                    isError = pinError.isNotEmpty(),
                                    errorMessage = pinError.ifEmpty { null },
                                    isEnabled = !isVerifying,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fast_switch_pin_pad")
                                )

                                TextButton(
                                    onClick = {
                                        tactile.perform(TactileHapticRole.Tap)
                                        showTryAnotherWaySheet = true
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("fast_switch_try_another_way_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Key,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        text = stringResource(R.string.login_try_another_way),
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.weight(1f),
                                        color = HeroColor.Default,
                                        variant = HeroButtonVariant.Light,
                                        size = HeroSize.Md,
                                        text = "Cancel"
                                    )

                                    HeroButton(
                                        onClick = { verifyPinAndSwitch(pinInput) },
                                        enabled = pinInput.length == SecurityHelper.PIN_LENGTH && !isVerifying,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("confirm_fast_switch_btn"),
                                        color = HeroColor.Primary,
                                        variant = HeroButtonVariant.Solid,
                                        size = HeroSize.Md,
                                        text = "Switch Staff"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // "Try Another Way" M3E Sheet: Tap to Scan Badge & Scan Fingerprint
    if (showTryAnotherWaySheet) {
        val target = resolvedTargetUser
        val canUseFingerprint = isBiometricEnabled &&
            biometricAvailability.isAvailable &&
            fragmentActivity != null &&
            target?.biometricEnrolled == true

        val fingerprintSubtitle = when {
            !isBiometricEnabled -> "Fingerprint sign-in is disabled in Admin Settings."
            !biometricAvailability.isAvailable -> biometricAvailability.reason.ifBlank {
                "Fingerprint hardware is unavailable or has no enrolled finger."
            }
            target?.biometricEnrolled != true -> "Sign in once with PIN to enroll fingerprint for @${target?.username.orEmpty()}."
            else -> "Verify identity for @${target.username} using device fingerprint"
        }

        ExpressiveModalBottomSheet(
            onDismissRequest = { showTryAnotherWaySheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.login_try_another_way),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose an alternate verification method for @${target?.username.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                // Option 1: Tap to Scan Badge
                Surface(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        showTryAnotherWaySheet = false
                        showBadgeScanner = true
                    },
                    shape = ExpressiveLargeIncreasedShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .testTag("fast_switch_scan_badge_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = stringResource(R.string.login_method_scan_badge_title),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.login_method_scan_badge_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.login_method_scan_badge_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Option 2: Scan Fingerprint
                Surface(
                    onClick = {
                        if (canUseFingerprint) {
                            tactile.perform(TactileHapticRole.Tap)
                            triggerFingerprintSwitch()
                        } else {
                            tactile.perform(TactileHapticRole.WarningReject)
                            Toast.makeText(context, fingerprintSubtitle, Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = ExpressiveLargeIncreasedShape,
                    color = if (canUseFingerprint) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (canUseFingerprint) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .testTag("fast_switch_fingerprint_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = stringResource(R.string.login_method_fingerprint_title),
                            tint = if (canUseFingerprint) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.login_method_fingerprint_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (canUseFingerprint) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = fingerprintSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Staff ID Badge Scanner
    if (showBadgeScanner) {
        BarcodeScannerDialog(
            products = emptyList(),
            title = "Scan Staff ID Badge",
            instruction = "Point camera at the staff QR or barcode badge to switch cashier.",
            continuous = false,
            onBarcodeScanned = { scannedCode ->
                showBadgeScanner = false
                viewModel.loginWithBarcode(
                    barcodeId = scannedCode.trim(),
                    onSuccess = { matchedUser ->
                        completeSwitch(matchedUser, "Badge Scan")
                    },
                    onFailure = { err ->
                        pinError = err
                        tactile.perform(TactileHapticRole.WarningReject)
                        shakeTrigger++
                    }
                )
            },
            onDismiss = { showBadgeScanner = false }
        )
    }
}
