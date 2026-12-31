package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.runtime.Composable
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.munzo.storepoint.StorePointDeviceAdminReceiver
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
import com.munzo.storepoint.ui.theme.ExpressiveShapeKind
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberExpressiveShape
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.DatabaseBackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 5-Stage Material 3 Expressive 1.5.0 Initial Setup Wizard:
 * Stage 1: Store -> Stage 2: Tax -> Stage 3: Services -> Stage 4: Admin -> Stage 5: Security.
 */
@Composable
fun SetupScreen(viewModel: StorePointViewModel) {
    var formData by remember { mutableStateOf(SetupFormData()) }
    var currentStage by remember { mutableStateOf(SetupStage.STORE) }
    var isMovingForward by remember { mutableStateOf(true) }

    val metrics = LocalAdaptiveMetrics.current
    val tactile = rememberTactileFeedback()
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val isExpanded = !metrics.isCompactWidth
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isDeviceAdminActive by remember {
        mutableStateOf(StorePointDeviceAdminReceiver.isDeviceAdminActive(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDeviceAdminActive = StorePointDeviceAdminReceiver.isDeviceAdminActive(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var existingBackupFile by remember { mutableStateOf<File?>(null) }
    var existingBackupMeta by remember { mutableStateOf<DatabaseBackupManager.BackupMetadata?>(null) }
    var showRestoreDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val file = viewModel.getLatestPersistentBackup()
            if (file != null && file.exists() && file.length() > 0) {
                val meta = viewModel.peekBackupMetadata(file)
                if (meta != null && (meta.productsCount > 0 || meta.transactionsCount > 0)) {
                    withContext(Dispatchers.Main) {
                        existingBackupFile = file
                        existingBackupMeta = meta
                    }
                }
            }
        }
    }

    fun navigateTo(target: SetupStage) {
        isMovingForward = target.ordinal >= currentStage.ordinal
        currentStage = target
    }

    val visibleStages = remember(formData.countryCode) { SetupStageValidator.visibleStages(formData) }
    val effectiveStage = if (currentStage == SetupStage.SERVICES && !formData.isPhilippines) SetupStage.TAX else currentStage
    LaunchedEffect(currentStage, formData.countryCode) {
        if (currentStage == SetupStage.SERVICES && !formData.isPhilippines) {
            currentStage = SetupStage.TAX
        }
    }

    BackHandler(enabled = effectiveStage.ordinal > 0) {
        SetupStageValidator.previousVisibleStage(effectiveStage, formData)?.let { prev ->
            tactile.perform(TactileHapticRole.Tap)
            navigateTo(prev)
        }
    }

    val isCurrentStageValid = SetupStageValidator.isStageValid(
        stage = effectiveStage,
        data = formData,
        isDeviceAdminActive = isDeviceAdminActive
    )

    Scaffold(
        containerColor = HyperOsTheme.colorScheme.background,
        topBar = {
            SetupWizardTopBar(
                currentStage = effectiveStage,
                visibleStages = visibleStages,
                formData = formData,
                isDeviceAdminActive = isDeviceAdminActive,
                onSelectStage = { target ->
                    if (SetupStageValidator.canJumpToStage(target, effectiveStage, formData, isDeviceAdminActive)) {
                        tactile.perform(TactileHapticRole.Tap)
                        navigateTo(target)
                    } else {
                        tactile.perform(TactileHapticRole.WarningReject)
                    }
                }
            )
        },
        bottomBar = {
            SetupWizardBottomBar(
                currentStage = effectiveStage,
                visibleStages = visibleStages,
                formData = formData,
                isCurrentStageValid = isCurrentStageValid,
                onBack = {
                    SetupStageValidator.previousVisibleStage(effectiveStage, formData)?.let { prev ->
                        tactile.perform(TactileHapticRole.Tap)
                        navigateTo(prev)
                    }
                },
                onPrimaryAction = {
                    val nextStage = SetupStageValidator.nextVisibleStage(effectiveStage, formData)
                    if (nextStage != null) {
                        if (isCurrentStageValid) {
                            tactile.perform(TactileHapticRole.Tap)
                            navigateTo(nextStage)
                        } else {
                            tactile.perform(TactileHapticRole.WarningReject)
                            SetupStageValidator.stageValidationError(
                                stage = currentStage,
                                data = formData,
                                isDeviceAdminActive = isDeviceAdminActive
                            )?.let { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        if (!isDeviceAdminActive) {
                            tactile.perform(TactileHapticRole.WarningReject)
                            Toast.makeText(
                                context,
                                "Please activate Device Administrator first to secure this POS terminal.",
                                Toast.LENGTH_LONG
                            ).show()
                            launchDeviceAdminActivation(context)
                            return@SetupWizardBottomBar
                        }
                        if (isCurrentStageValid) {
                            tactile.perform(TactileHapticRole.ConfirmSuccess)
                            viewModel.completeInitialSetup(
                                storeName = formData.storeName.trim(),
                                currency = formData.currencySymbol,
                                taxPercent = SetupStageValidator.parseNonNegativeDouble(formData.taxPercentageStr) ?: 0.0,
                                adminUser = formData.adminUsername.trim(),
                                adminPass = formData.adminPassword,
                                adminName = formData.adminName.trim(),
                                adminPhone = formData.adminPhoneNumber.trim(),
                                hasGCash = formData.isPhilippines && formData.hasGCash,
                                hasMaya = formData.isPhilippines && formData.hasMaya,
                                hasLoad = formData.isPhilippines && formData.hasLoad,
                                smartLoadBalance = SetupStageValidator.parseNonNegativeDouble(formData.smartLoadBalStr) ?: 0.0,
                                globeLoadBalance = SetupStageValidator.parseNonNegativeDouble(formData.globeLoadBalStr) ?: 0.0,
                                loadServiceFee = SetupStageValidator.parseNonNegativeDouble(formData.loadFeeStr) ?: 2.0,
                                gcashServiceFee = SetupStageValidator.parseNonNegativeDouble(formData.gcashFeeStr) ?: 10.0,
                                mayaServiceFee = SetupStageValidator.parseNonNegativeDouble(formData.mayaFeeStr) ?: 10.0,
                                mayaBankFee = SetupStageValidator.parseNonNegativeDouble(formData.mayaBankFeeStr) ?: 15.0,
                                countryCode = formData.countryCode,
                                taxLabel = formData.taxLabel,
                                isTaxInclusive = formData.isTaxInclusive
                            )
                        } else {
                            tactile.perform(TactileHapticRole.WarningReject)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .background(HyperOsTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = metrics.maxFormWidth)
                    .fillMaxWidth()
                    .hyperOsOverscrollVertical()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.screenPadding, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedContent(
                    targetState = effectiveStage,
                    transitionSpec = {
                        ExpressiveMotion.stageTransition(
                            forward = isMovingForward,
                            reduceMotion = reduceMotion,
                            intensity = intensity
                        )
                    },
                    label = "SetupStageTransition"
                ) { stage ->
                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = HyperOsTheme.colorScheme.surface,
                        borderColor = HyperOsTheme.colorScheme.outlineVariant,
                        shape = HeroUITheme.radius.xxl
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(if (isExpanded) 24.dp else 18.dp)
                        ) {
                            when (stage) {
                                SetupStage.STORE -> SetupStageStorePanel(
                                    context = context,
                                    viewModel = viewModel,
                                    formData = formData,
                                    onUpdate = { formData = it },
                                    existingBackupFile = existingBackupFile,
                                    existingBackupMeta = existingBackupMeta,
                                    showRestoreDismissed = showRestoreDismissed,
                                    onDismissRestore = { showRestoreDismissed = true }
                                )
                                SetupStage.TAX -> SetupStageTaxPanel(
                                    formData = formData,
                                    onUpdate = { formData = it }
                                )
                                SetupStage.SERVICES -> SetupStageServicesPanel(
                                    formData = formData,
                                    isExpanded = isExpanded,
                                    onUpdate = { formData = it }
                                )
                                SetupStage.ADMIN -> SetupStageAdminPanel(
                                    isExpanded = isExpanded,
                                    formData = formData,
                                    onUpdate = { formData = it }
                                )
                                SetupStage.SECURITY -> SetupStageSecurityPanel(
                                    context = context,
                                    formData = formData,
                                    isDeviceAdminActive = isDeviceAdminActive,
                                    onJumpToStage = { target ->
                                        tactile.perform(TactileHapticRole.Tap)
                                        navigateTo(target)
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SetupWizardTopBar(
    currentStage: SetupStage,
    visibleStages: List<SetupStage>,
    formData: SetupFormData,
    isDeviceAdminActive: Boolean,
    onSelectStage: (SetupStage) -> Unit
) {
    val emblemShape = rememberExpressiveShape(ExpressiveShapeKind.COOKIE)
    val reduceMotion = LocalReduceMotion.current
    val currentDisplayIndex = (visibleStages.indexOf(currentStage).takeIf { it >= 0 } ?: 0) + 1
    val totalSteps = visibleStages.size.coerceAtLeast(1)
    val displayProgress = currentDisplayIndex.toFloat() / totalSteps.toFloat()

    Surface(
        color = HyperOsTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = HyperOsTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = currentStage.title,
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }

                HeroChip(
                    text = stringResource(
                        R.string.setup_stage_counter,
                        currentDisplayIndex,
                        totalSteps
                    ),
                    color = HeroColor.Primary,
                    variant = HeroChipVariant.Flat,
                    modifier = Modifier.testTag("setup_stage_counter_pill")
                )
            }

            ExpressiveSquiggleLinearProgress(
                progress = displayProgress,
                modifier = Modifier.padding(horizontal = 16.dp),
                color = HyperOsTheme.colorScheme.primary,
                trackColor = HyperOsTheme.colorScheme.surfaceContainerHighest
            )

            LazyRow(
                modifier = Modifier.hyperOsOverscrollHorizontal(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleStages) { stage ->
                    val displayStepNumber = visibleStages.indexOf(stage) + 1
                    val isActive = stage == currentStage
                    val isCompleted = stage.ordinal < currentStage.ordinal &&
                        SetupStageValidator.isStageValid(stage, formData, isDeviceAdminActive)
                    val canJump = SetupStageValidator.canJumpToStage(
                        target = stage,
                        current = currentStage,
                        data = formData,
                        isDeviceAdminActive = isDeviceAdminActive
                    )

                    val pillBg by animateColorAsState(
                        targetValue = when {
                            isActive -> HyperOsTheme.colorScheme.primary
                            isCompleted -> HyperOsTheme.colorScheme.primaryContainer
                            else -> HyperOsTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
                        label = "stagePillBg_${stage.name}"
                    )
                    val pillFg by animateColorAsState(
                        targetValue = when {
                            isActive -> HyperOsTheme.colorScheme.onPrimary
                            isCompleted -> HyperOsTheme.colorScheme.onPrimaryContainer
                            else -> HyperOsTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
                        label = "stagePillFg_${stage.name}"
                    )

                    Surface(
                        onClick = { onSelectStage(stage) },
                        enabled = canJump,
                        shape = CircleShape,
                        color = pillBg,
                        border = if (!isActive && !isCompleted) {
                            BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant)
                        } else null,
                        modifier = Modifier
                            .minTouchTarget()
                            .heightIn(min = 48.dp)
                            .testTag("setup_stage_pill_${stage.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActive) {
                                            HyperOsTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                        } else if (isCompleted) {
                                            HyperOsTheme.colorScheme.primary
                                        } else {
                                            HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCompleted) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                } else {
                                    Text(
                                        text = "$displayStepNumber",
                                        style = HyperOsTheme.typography.labelSmall.tabular,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) {
                                            HyperOsTheme.colorScheme.onPrimary
                                        } else {
                                            HyperOsTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Text(
                                text = stage.shortLabel,
                                style = HyperOsTheme.typography.labelMedium,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = pillFg,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupWizardBottomBar(
    currentStage: SetupStage,
    visibleStages: List<SetupStage>,
    formData: SetupFormData,
    isCurrentStageValid: Boolean,
    onBack: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    val nextStage = SetupStageValidator.nextVisibleStage(currentStage, formData)
    val isFirstStage = visibleStages.firstOrNull() == currentStage
    Surface(
        color = HyperOsTheme.colorScheme.surfaceContainer,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFirstStage) {
                    HeroButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(0.42f)
                            .testTag("setup_back_button"),
                        color = HeroColor.Default,
                        variant = HeroButtonVariant.Bordered,
                        size = HeroSize.Lg,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        text = stringResource(R.string.setup_back_action)
                    )
                }

                HeroButton(
                    onClick = onPrimaryAction,
                    modifier = Modifier
                        .weight(if (!isFirstStage) 0.58f else 1f)
                        .testTag("setup_action_button"),
                    color = HeroColor.Primary,
                    variant = HeroButtonVariant.Solid,
                    size = HeroSize.Lg,
                    icon = if (nextStage == null) Icons.Default.Check else null,
                    trailingIcon = if (nextStage != null) Icons.AutoMirrored.Filled.ArrowForward else null,
                    text = if (nextStage != null) {
                        stringResource(R.string.setup_next_stage_action, nextStage.shortLabel)
                    } else {
                        stringResource(R.string.setup_launch_action)
                    },
                    enabled = isCurrentStageValid
                )
            }
        }
    }
}
