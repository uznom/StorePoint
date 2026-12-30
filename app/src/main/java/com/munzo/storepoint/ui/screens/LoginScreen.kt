package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.shakeOnTrigger
import com.munzo.storepoint.util.BiometricAuthHelper
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: StorePointViewModel,
    onAboutNavigate: () -> Unit,
    onPinResetNavigate: () -> Unit,
    onLoginSuccess: (String) -> Unit // returns role: "ADMIN" or "CASHIER"
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val metrics = LocalAdaptiveMetrics.current
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()

    var currentStage by remember { mutableStateOf(LoginStage.USERNAME) }
    var username by remember { mutableStateOf("") }
    var resolvedUsername by remember { mutableStateOf("") }
    var resolvedRole by remember { mutableStateOf("CASHIER") }
    var resolvedBiometricEnrolled by remember { mutableStateOf(false) }

    var password by remember { mutableStateOf("") }
    var isLookingUpAccount by remember { mutableStateOf(false) }
    var isAuthenticating by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var showTryAnotherWaySheet by remember { mutableStateOf(false) }

    // 5-tap emergency kiosk unlock trigger on SP emblem
    var logoTapCount by remember { mutableIntStateOf(0) }
    var showLogoUnlockDialog by remember { mutableStateOf(false) }
    var logoUnlockInput by remember { mutableStateOf("") }
    var logoUnlockError by remember { mutableStateOf("") }

    var usernameError by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf("") }
    var showPinResetBanner by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var successPulseTrigger by remember { mutableIntStateOf(0) }

    val isExpanded = metrics.isExpandedWidth
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()
    val pendingResetUsers by viewModel.usersPendingPinReset.collectAsStateWithLifecycle()

    val fragmentActivity = context as? FragmentActivity
    val biometricAvailability = remember(context) { BiometricAuthHelper.checkAvailability(context) }
    val isBiometricAvailable = biometricAvailability.isAvailable

    val canUseFingerprint = isBiometricEnabled && isBiometricAvailable &&
        fragmentActivity != null && resolvedBiometricEnrolled

    val fingerprintStatusSubtitle = when {
        !isBiometricEnabled -> "Fingerprint sign-in is disabled in Admin Security Settings."
        !isBiometricAvailable -> biometricAvailability.reason.ifBlank {
            "Fingerprint hardware is unavailable or has no enrolled finger on this device."
        }
        !resolvedBiometricEnrolled -> "Sign in once with your 4-digit PIN to automatically enroll fingerprint for $resolvedUsername."
        else -> "Use Android secure biometric sensor to unlock as $resolvedUsername."
    }

    val livePinResetMatch = showPinResetBanner || pendingResetUsers.any {
        it.username.equals(username.trim(), ignoreCase = true)
    }

    fun returnToUsernameStage() {
        currentStage = LoginStage.USERNAME
        password = ""
        loginError = ""
        showTryAnotherWaySheet = false
    }

    BackHandler(enabled = currentStage == LoginStage.PIN && !isAuthenticating) {
        returnToUsernameStage()
    }

    fun handleLogoTap() {
        logoTapCount++
        if (logoTapCount >= 5) {
            logoTapCount = 0
            showLogoUnlockDialog = true
        }
    }

    fun submitStageOneUsername() {
        val candidate = username.trim()
        if (candidate.isEmpty()) {
            usernameError = "Enter your staff username to continue."
            tactile.perform(TactileHapticRole.WarningReject)
            shakeTrigger++
            return
        }
        isLookingUpAccount = true
        usernameError = ""
        showPinResetBanner = false
        viewModel.lookupLoginAccount(candidate) { result ->
            isLookingUpAccount = false
            when (result) {
                is LoginAccountLookupResult.BlankUsername -> {
                    usernameError = "Enter your staff username to continue."
                    tactile.perform(TactileHapticRole.WarningReject)
                    shakeTrigger++
                }
                is LoginAccountLookupResult.NotFound -> {
                    usernameError = "No staff account found for \"${result.enteredUsername}\"."
                    tactile.perform(TactileHapticRole.WarningReject)
                    shakeTrigger++
                }
                is LoginAccountLookupResult.PinResetRequired -> {
                    showPinResetBanner = true
                    usernameError = "This account requires a new 4-digit PIN before signing in."
                    tactile.perform(TactileHapticRole.WarningReject)
                    shakeTrigger++
                }
                is LoginAccountLookupResult.Ready -> {
                    resolvedUsername = result.username
                    resolvedRole = result.role
                    resolvedBiometricEnrolled = result.biometricEnrolled
                    password = ""
                    loginError = ""
                    tactile.perform(TactileHapticRole.Tap)
                    currentStage = LoginStage.PIN
                }
            }
        }
    }

    fun attemptPinLogin(pin: String) {
        val account = resolvedUsername.ifBlank { username.trim() }
        if (account.isBlank()) {
            returnToUsernameStage()
            return
        }
        isAuthenticating = true
        loginError = ""
        viewModel.login(
            username = account,
            pass = pin,
            onSuccess = { user ->
                isAuthenticating = false
                tactile.perform(TactileHapticRole.ConfirmSuccess)
                successPulseTrigger++
                onLoginSuccess(user.role)
            },
            onFailure = { errorMsg ->
                isAuthenticating = false
                loginError = errorMsg
                password = ""
                tactile.perform(TactileHapticRole.WarningReject)
                shakeTrigger++
            }
        )
    }

    fun launchBiometricForResolvedUser() {
        val target = resolvedUsername.ifBlank { username.trim() }
        if (!canUseFingerprint) {
            loginError = fingerprintStatusSubtitle
            tactile.perform(TactileHapticRole.WarningReject)
            shakeTrigger++
            return
        }
        val host = fragmentActivity ?: return
        BiometricAuthHelper.authenticate(
            activity = host,
            title = "Fingerprint Sign-In",
            subtitle = "Verify to open the register as $target",
            onOutcome = { outcome, message ->
                when (outcome) {
                    BiometricAuthHelper.BiometricOutcome.SUCCESS -> Unit
                    BiometricAuthHelper.BiometricOutcome.FALLBACK -> Unit
                    else -> {
                        loginError = message
                        tactile.perform(TactileHapticRole.WarningReject)
                    }
                }
            },
            onSuccess = {
                isAuthenticating = true
                loginError = ""
                viewModel.loginWithBiometric(
                    targetUsername = target,
                    onSuccess = { user ->
                        isAuthenticating = false
                        tactile.perform(TactileHapticRole.ConfirmSuccess)
                        successPulseTrigger++
                        onLoginSuccess(user.role)
                    },
                    onFailure = { err ->
                        isAuthenticating = false
                        loginError = err
                        tactile.perform(TactileHapticRole.WarningReject)
                        shakeTrigger++
                    }
                )
            }
        )
    }

    if (showTryAnotherWaySheet) {
        LoginTryAnotherWaySheet(
            username = resolvedUsername.ifBlank { username.trim() },
            canUseFingerprint = canUseFingerprint,
            fingerprintStatusSubtitle = fingerprintStatusSubtitle,
            onScanBadgeClick = {
                showTryAnotherWaySheet = false
                showScanner = true
            },
            onScanFingerprintClick = {
                showTryAnotherWaySheet = false
                launchBiometricForResolvedUser()
            },
            onDismiss = { showTryAnotherWaySheet = false }
        )
    }

    if (showScanner) {
        BarcodeScannerDialog(
            products = emptyList(),
            onBarcodeScanned = { scannedBarcode ->
                showScanner = false
                isAuthenticating = true
                viewModel.loginWithBarcode(
                    barcodeId = scannedBarcode,
                    onSuccess = { user ->
                        isAuthenticating = false
                        tactile.perform(TactileHapticRole.ConfirmSuccess)
                        successPulseTrigger++
                        Toast.makeText(context, "Logged in via Badge: Welcome ${user.username}!", Toast.LENGTH_SHORT).show()
                        onLoginSuccess(user.role)
                    },
                    onFailure = { errorMsg ->
                        isAuthenticating = false
                        loginError = errorMsg
                        tactile.perform(TactileHapticRole.WarningReject)
                        shakeTrigger++
                        Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                    }
                )
            },
            onDismiss = { showScanner = false }
        )
    }

    if (showLogoUnlockDialog) {
        KioskEmergencyUnlockDialog(
            viewModel = viewModel,
            pinInput = logoUnlockInput,
            errorText = logoUnlockError,
            onPinChange = { logoUnlockInput = it },
            onError = { logoUnlockError = it },
            onDismiss = {
                showLogoUnlockDialog = false
                logoUnlockInput = ""
                logoUnlockError = ""
            }
        )
    }

    LaunchedEffect(logoTapCount) {
        if (logoTapCount > 0) {
            delay(3000L)
            logoTapCount = 0
        }
    }

    val storeName = storeConfig?.storeName ?: "StorePoint POS"

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = Modifier.imePadding()
    ) { innerPadding ->
        val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        val tertiaryGlow = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.07f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryGlow, primaryGlow.copy(alpha = 0f)),
                            center = Offset(size.width * 0.16f, size.height * 0.14f),
                            radius = size.maxDimension * 0.55f
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.14f),
                        radius = size.maxDimension * 0.55f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tertiaryGlow, tertiaryGlow.copy(alpha = 0f)),
                            center = Offset(size.width * 0.88f, size.height * 0.86f),
                            radius = size.maxDimension * 0.5f
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.86f),
                        radius = size.maxDimension * 0.5f
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(metrics.screenPadding),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LoginExpandedBrandPanel(
                        storeName = storeName,
                        currentStage = currentStage,
                        pulseTrigger = successPulseTrigger,
                        onLogoTap = ::handleLogoTap,
                        onAboutNavigate = onAboutNavigate,
                        modifier = Modifier.weight(1f)
                    )

                    HeroCard(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .shakeOnTrigger(trigger = shakeTrigger),
                        shape = RoundedCornerShape(28.dp),
                        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            LoginStageProgressHeader(currentStage = currentStage)

                            AnimatedContent(
                                targetState = currentStage,
                                transitionSpec = {
                                    ExpressiveMotion.stageTransition(
                                        forward = targetState == LoginStage.PIN,
                                        reduceMotion = reduceMotion,
                                        intensity = intensity
                                    )
                                },
                                label = "loginStageExpanded"
                            ) { stage ->
                                when (stage) {
                                    LoginStage.USERNAME -> LoginStageOneUsernamePanel(
                                        username = username,
                                        usernameError = usernameError,
                                        isLookingUp = isLookingUpAccount,
                                        showPinResetBanner = livePinResetMatch,
                                        onUsernameChange = {
                                            username = it
                                            usernameError = ""
                                            showPinResetBanner = false
                                        },
                                        onContinue = ::submitStageOneUsername,
                                        onPinResetNavigate = onPinResetNavigate
                                    )
                                    LoginStage.PIN -> LoginStageTwoPinPanel(
                                        username = resolvedUsername,
                                        role = resolvedRole,
                                        pin = password,
                                        loginError = loginError,
                                        isAuthenticating = isAuthenticating,
                                        onPinChange = {
                                            password = it
                                            if (loginError.isNotEmpty()) loginError = ""
                                        },
                                        onSubmitPin = ::attemptPinLogin,
                                        onChangeUser = ::returnToUsernameStage,
                                        onTryAnotherWay = { showTryAnotherWaySheet = true }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = metrics.maxFormWidth.coerceAtMost(500.dp))
                        .fillMaxWidth()
                        .padding(horizontal = metrics.screenPadding, vertical = metrics.sectionSpacing)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 14.dp else 20.dp)
                ) {
                    val titleInteraction = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = if (metrics.isCompactHeight) 4.dp else 12.dp)
                    ) {
                        Text(
                            text = storeName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = titleInteraction,
                                    indication = null,
                                    onClick = {
                                        tactile.perform(TactileHapticRole.Tap)
                                        handleLogoTap()
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HeroChip(
                            text = "SECURE TERMINAL ACCESS",
                            color = HeroColor.Primary,
                            variant = HeroChipVariant.Flat,
                            icon = Icons.Default.Shield
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Sign in to open the register",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    HeroCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shakeOnTrigger(trigger = shakeTrigger),
                        shape = RoundedCornerShape(28.dp),
                        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(metrics.cardPadding),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LoginStageProgressHeader(currentStage = currentStage)

                            AnimatedContent(
                                targetState = currentStage,
                                transitionSpec = {
                                    ExpressiveMotion.stageTransition(
                                        forward = targetState == LoginStage.PIN,
                                        reduceMotion = reduceMotion,
                                        intensity = intensity
                                    )
                                },
                                label = "loginStageCompact"
                            ) { stage ->
                                when (stage) {
                                    LoginStage.USERNAME -> LoginStageOneUsernamePanel(
                                        username = username,
                                        usernameError = usernameError,
                                        isLookingUp = isLookingUpAccount,
                                        showPinResetBanner = livePinResetMatch,
                                        onUsernameChange = {
                                            username = it
                                            usernameError = ""
                                            showPinResetBanner = false
                                        },
                                        onContinue = ::submitStageOneUsername,
                                        onPinResetNavigate = onPinResetNavigate
                                    )
                                    LoginStage.PIN -> LoginStageTwoPinPanel(
                                        username = resolvedUsername,
                                        role = resolvedRole,
                                        pin = password,
                                        loginError = loginError,
                                        isAuthenticating = isAuthenticating,
                                        onPinChange = {
                                            password = it
                                            if (loginError.isNotEmpty()) loginError = ""
                                        },
                                        onSubmitPin = ::attemptPinLogin,
                                        onChangeUser = ::returnToUsernameStage,
                                        onTryAnotherWay = { showTryAnotherWaySheet = true }
                                    )
                                }
                            }
                        }
                    }

                    HeroButton(
                        onClick = onAboutNavigate,
                        modifier = Modifier.testTag("about_storepoint_button"),
                        color = HeroColor.Default,
                        variant = HeroButtonVariant.Light,
                        size = HeroSize.Md,
                        icon = Icons.Default.Info,
                        text = "About StorePoint"
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginStageProgressHeader(currentStage: LoginStage) {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val stepIndex = if (currentStage == LoginStage.USERNAME) 1 else 2
    val targetProgress = if (currentStage == LoginStage.USERNAME) 0.5f else 1f
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial(intensity),
        label = "loginStageProgress"
    )
    val label = if (currentStage == LoginStage.USERNAME) "Account" else "Verification"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroChip(
                text = "STEP $stepIndex OF 2",
                color = HeroColor.Primary,
                variant = HeroChipVariant.Flat
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ExpressiveSquiggleLinearProgress(
            progress = progress,
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    }
}
