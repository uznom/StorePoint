package com.munzo.storepoint.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.layout.WindowLayout
import com.munzo.storepoint.ui.layout.rememberWindowLayout
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveShapeKind
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberExpressiveShape
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.APP_VERSION

/**
 * Pure-Kotlin gate helper for the Scroll-to-Accept Terms & Conditions slide.
 */
object OnboardingTermsGate {
    const val TOTAL_PAGES = 5
    const val TERMS_PAGE_INDEX = 4
    const val BOTTOM_THRESHOLD_PX = 24

    /**
     * Once the reader reaches the bottom of the terms container (or when the content
     * fits without scrolling on tall screens), the agreement checkbox stays unlocked.
     */
    fun hasReachedBottom(
        scrollValue: Int,
        maxValue: Int,
        previouslyReached: Boolean
    ): Boolean {
        if (previouslyReached) return true
        if (maxValue <= 0) return true
        return scrollValue >= (maxValue - BOTTOM_THRESHOLD_PX).coerceAtLeast(0)
    }

    fun readingProgress(
        scrollValue: Int,
        maxValue: Int,
        reachedBottom: Boolean
    ): Float {
        if (reachedBottom || maxValue <= 0) return 1f
        return (scrollValue.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
    }

    fun canProceed(hasReachedBottom: Boolean, termsAccepted: Boolean): Boolean =
        hasReachedBottom && termsAccepted
}

private data class WalkthroughPageModel(
    @param:DrawableRes val illustrationRes: Int,
    val contentDescription: String,
    val shapeKind: ExpressiveShapeKind,
    val badge: String,
    val title: String,
    val description: String
)

private val walkthroughPages = listOf(
    WalkthroughPageModel(
        illustrationRes = R.drawable.img_onboarding_pos_dashboard,
        contentDescription = "StorePoint offline POS terminal and live sales dashboard illustration",
        shapeKind = ExpressiveShapeKind.SQUIRCLE,
        badge = "OFFLINE-FIRST POS",
        title = "Live Sales & Offline POS",
        description = "Track daily sales totals, low-stock product alerts, and every register session right on your device — with zero internet dependency and no monthly fees."
    ),
    WalkthroughPageModel(
        illustrationRes = R.drawable.img_onboarding_barcode_checkout,
        contentDescription = "Fast barcode scanning and wholesale or retail checkout illustration",
        shapeKind = ExpressiveShapeKind.COOKIE,
        badge = "FAST CHECKOUT",
        title = "Instant Barcode & UOM Checkout",
        description = "Scan barcodes to ring up items in a flash. Effortlessly sell by piece, pack, box, or ream while stock counts and thermal receipts update automatically."
    ),
    WalkthroughPageModel(
        illustrationRes = R.drawable.img_onboarding_digital_profits,
        contentDescription = "GCash, Maya, prepaid load ledgers, and profit analytics illustration",
        shapeKind = ExpressiveShapeKind.CLOVER,
        badge = "DIGITAL SERVICES & INSIGHTS",
        title = "Digital Services & Profit Insights",
        description = "Manage GCash, Maya, and prepaid mobile load balances alongside supplier costs so you see true net profit and export clear PDF sales reports anytime."
    ),
    WalkthroughPageModel(
        illustrationRes = R.drawable.img_onboarding_terminal_security,
        contentDescription = "Two-stage login with PIN, staff badge scanning, and fingerprint verification illustration",
        shapeKind = ExpressiveShapeKind.ARCH,
        badge = "TERMINAL SECURITY",
        title = "2-Stage PIN, Badge & Fingerprint Security",
        description = "Protect your register with two-stage staff sign-in, scannable cashier badges, hardware fingerprint authentication, and Device Administrator kiosk lockdown."
    )
)

@Composable
fun OnboardingScreen(viewModel: StorePointViewModel) {
    var activePage by remember { mutableIntStateOf(0) }
    var isMovingForward by remember { mutableStateOf(true) }
    var hasReachedTermsBottom by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(false) }

    val windowLayout = rememberWindowLayout()
    val isCompact = windowLayout == WindowLayout.Compact
    val reduceMotion = LocalReduceMotion.current
    val tactile = rememberTactileFeedback()

    fun goToPage(target: Int) {
        val clamped = target.coerceIn(0, OnboardingTermsGate.TERMS_PAGE_INDEX)
        isMovingForward = clamped >= activePage
        activePage = clamped
    }

    BackHandler(enabled = activePage > 0) {
        tactile.perform(TactileHapticRole.Tap)
        goToPage(activePage - 1)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            OnboardingBottomBar(
                activePage = activePage,
                canFinish = OnboardingTermsGate.canProceed(hasReachedTermsBottom, termsAccepted),
                onBack = {
                    tactile.perform(TactileHapticRole.Tap)
                    goToPage(activePage - 1)
                },
                onNext = {
                    tactile.perform(TactileHapticRole.Tap)
                    goToPage(activePage + 1)
                },
                onFinish = {
                    if (OnboardingTermsGate.canProceed(hasReachedTermsBottom, termsAccepted)) {
                        tactile.perform(TactileHapticRole.ConfirmSuccess)
                        viewModel.setOnboardingCompleted(true)
                    } else {
                        tactile.perform(TactileHapticRole.WarningReject)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .padding(horizontal = if (isCompact) 18.dp else 28.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Brand Header Row with optional Skip-to-Terms action on walkthrough slides
                val emblemShape = rememberExpressiveShape(ExpressiveShapeKind.COOKIE)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = emblemShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "SP",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.5).sp
                                    )
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.onboarding_brand_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (activePage < OnboardingTermsGate.TERMS_PAGE_INDEX) {
                        TextButton(
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                goToPage(OnboardingTermsGate.TERMS_PAGE_INDEX)
                            },
                            modifier = Modifier.testTag("onboarding_skip_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip_to_terms),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        HeroChip(
                            text = "v$APP_VERSION",
                            color = HeroColor.Primary,
                            variant = HeroChipVariant.Flat
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Main animated slide area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = activePage,
                        transitionSpec = {
                            ExpressiveMotion.stageTransition(
                                forward = isMovingForward,
                                reduceMotion = reduceMotion
                            )
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "OnboardingPageTransition"
                    ) { page ->
                        if (page < walkthroughPages.size) {
                            VisualWalkthroughSlide(
                                model = walkthroughPages[page],
                                isCompact = isCompact
                            )
                        } else {
                            TermsAndConditionsSlide(
                                hasReachedBottom = hasReachedTermsBottom,
                                onReachedBottom = { hasReachedTermsBottom = true },
                                accepted = termsAccepted,
                                onAcceptChanged = { checked ->
                                    if (hasReachedTermsBottom) {
                                        tactile.perform(TactileHapticRole.CartAdjust)
                                        termsAccepted = checked
                                    } else {
                                        tactile.perform(TactileHapticRole.WarningReject)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    activePage: Int,
    canFinish: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Morphing M3E Page Indicator Dots
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(OnboardingTermsGate.TOTAL_PAGES) { idx ->
                    val isActive = idx == activePage
                    val isDone = idx < activePage
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (isActive) 30.dp else 8.dp,
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
                        label = "onboardingDotWidth_$idx"
                    )
                    val indicatorColor by animateColorAsState(
                        targetValue = when {
                            isActive -> MaterialTheme.colorScheme.primary
                            isDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        },
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
                        label = "onboardingDotColor_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(height = 8.dp, width = indicatorWidth)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activePage > 0) {
                    HeroButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(0.4f)
                            .testTag("onboarding_back_btn"),
                        color = HeroColor.Default,
                        variant = HeroButtonVariant.Bordered,
                        size = HeroSize.Lg,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        text = stringResource(R.string.onboarding_back_action)
                    )
                }

                if (activePage < OnboardingTermsGate.TERMS_PAGE_INDEX) {
                    HeroButton(
                        onClick = onNext,
                        modifier = Modifier
                            .weight(if (activePage > 0) 0.6f else 1f)
                            .testTag("onboarding_next_btn"),
                        color = HeroColor.Primary,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Lg,
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        text = stringResource(R.string.onboarding_next_action)
                    )
                } else {
                    HeroButton(
                        onClick = onFinish,
                        enabled = canFinish,
                        modifier = Modifier
                            .weight(0.6f)
                            .testTag("onboarding_finish_btn"),
                        color = HeroColor.Primary,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Lg,
                        icon = Icons.Default.Check,
                        text = stringResource(R.string.onboarding_accept_continue)
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualWalkthroughSlide(
    model: WalkthroughPageModel,
    isCompact: Boolean
) {
    val frameShape = rememberExpressiveShape(model.shapeKind)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            shape = HeroUITheme.radius.xxl
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isCompact) 20.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(if (isCompact) 0.88f else 0.72f)
                        .aspectRatio(4f / 3f),
                    shape = frameShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Image(
                        painter = painterResource(id = model.illustrationRes),
                        contentDescription = model.contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(frameShape)
                    )
                }

                HeroChip(
                    text = model.badge,
                    color = HeroColor.Primary,
                    variant = HeroChipVariant.Flat
                )

                Text(
                    text = model.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = model.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

@Composable
private fun TermsAndConditionsSlide(
    hasReachedBottom: Boolean,
    onReachedBottom: () -> Unit,
    accepted: Boolean,
    onAcceptChanged: (Boolean) -> Unit
) {
    val termsScrollState = rememberScrollState()
    val emblemShape = rememberExpressiveShape(ExpressiveShapeKind.SQUIRCLE)

    LaunchedEffect(termsScrollState.value, termsScrollState.maxValue) {
        if (OnboardingTermsGate.hasReachedBottom(
                scrollValue = termsScrollState.value,
                maxValue = termsScrollState.maxValue,
                previouslyReached = hasReachedBottom
            )
        ) {
            onReachedBottom()
        }
    }

    val readProgress = OnboardingTermsGate.readingProgress(
        scrollValue = termsScrollState.value,
        maxValue = termsScrollState.maxValue,
        reachedBottom = hasReachedBottom
    )

    HeroCard(
        modifier = Modifier.fillMaxSize(),
        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = MaterialTheme.colorScheme.outlineVariant,
        shape = HeroUITheme.radius.xxl
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = emblemShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.onboarding_terms_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Version v$APP_VERSION · Effective November 2026",
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Reading progress + scroll-to-accept status banner
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpressiveSquiggleLinearProgress(
                    progress = readProgress,
                    color = if (hasReachedBottom) {
                        HeroUITheme.colors.success
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (hasReachedBottom) Icons.Default.Verified else Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = if (hasReachedBottom) HeroUITheme.colors.success else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (hasReachedBottom) {
                                stringResource(R.string.onboarding_terms_ready_badge)
                            } else {
                                stringResource(R.string.onboarding_terms_scroll_prompt)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (hasReachedBottom) HeroUITheme.colors.success else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("terms_scroll_status")
                        )
                    }
                    Text(
                        text = "${(readProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.tabular,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Scrollable Terms container taking remaining height gracefully on all screen sizes
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 180.dp),
                shape = ExpressiveLargeIncreasedShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(termsScrollState)
                        .padding(16.dp)
                        .testTag("terms_scroll_container"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TermsClause(
                        "1. Acceptance of Terms",
                        "By installing, configuring, or operating StorePoint POS, you (the store owner or authorized business operator) agree to these Terms & Conditions. If you do not agree, discontinue use and uninstall the application."
                    )
                    TermsClause(
                        "2. Offline-First Operation & Data Ownership",
                        "StorePoint runs entirely offline on this device. Your product catalog, sales transactions, daily dashboard metrics, supplier records, shift logs, and service ledgers live exclusively in your local SQLite database. You retain full ownership of all records; nothing is transmitted to external developer servers."
                    )
                    TermsClause(
                        "3. Backups & Data Loss Responsibility",
                        "Because StorePoint does not sync to a cloud server, clearing app storage, factory resetting, losing the terminal, or uninstalling the app permanently removes stored data unless restored from a backup. Export regular backups from Admin Center → Settings → Database Backup & Restore and store copies safely."
                    )
                    TermsClause(
                        "4. Tax, VAT & Regulatory Compliance",
                        "StorePoint calculates inclusive VAT breakdowns and produces retail summaries as a bookkeeping utility only. You remain solely responsible for receipt accuracy, tax filings, and compliance with local regulations (including BIR requirements for Philippine retailers)."
                    )
                    TermsClause(
                        "5. Digital Wallets, Prepaid Load & Cash Handling",
                        "GCash, Maya, and prepaid mobile load balances recorded in StorePoint are internal bookkeeping ledgers only — they do not hold real funds or connect to financial institutions. You are responsible for verifying actual wallet balances and counting cash drawer floats at shift open and close."
                    )
                    TermsClause(
                        "6. Returns, Refunds, Exchanges & Stock Alerts",
                        "StorePoint records customer returns, refunds, exchanges, and low-stock product alerts according to thresholds you configure. Your store sets and enforces its own return policy and verifies physical inventory counts."
                    )
                    TermsClause(
                        "7. Two-Stage Sign-In, Badges, Biometrics & Kiosk Security",
                        "Staff sign-in uses a two-stage flow (username followed by a salted PBKDF2-hashed PIN) with optional scannable staff badges and Android hardware fingerprint verification. Biometric verification is performed entirely by Android's secure hardware; raw biometric data never enters StorePoint. Device Administrator mode helps deter unauthorized uninstallation and kiosk exit, while you remain responsible for physical terminal security and safeguarding administrator PINs."
                    )
                    TermsClause(
                        "8. Role-Based Access & Audit Accountability",
                        "StorePoint distinguishes Administrator and Cashier permissions and records local operational events. You are responsible for issuing unique staff accounts, rotating PINs when staff leave, and periodically reviewing shift and sales logs."
                    )
                    TermsClause(
                        "9. Open-Source License & Warranty Disclaimer",
                        "StorePoint is distributed under the Apache License 2.0 \"AS IS\", without warranties of any kind, express or implied. To the fullest extent permitted by law, contributors are not liable for lost profits, data loss, business interruption, or indirect or consequential damages."
                    )
                    TermsClause(
                        "10. Updates to These Terms",
                        "These terms may be revised alongside future StorePoint releases. The active version number and effective date are displayed at the top of this agreement. Continued use after an update constitutes acceptance of the updated terms."
                    )
                }
            }

            // Agreement Checkbox (locked until reader reaches bottom)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (hasReachedBottom) 1f else 0.58f)
                    .clickable(enabled = hasReachedBottom) { onAcceptChanged(!accepted) },
                shape = RoundedCornerShape(16.dp),
                color = when {
                    accepted && hasReachedBottom -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    width = if (accepted && hasReachedBottom) 1.5.dp else 1.dp,
                    color = if (accepted && hasReachedBottom) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    HeroCheckbox(
                        checked = accepted,
                        enabled = hasReachedBottom,
                        onCheckedChange = { onAcceptChanged(it) },
                        modifier = Modifier.testTag("terms_cb")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.onboarding_terms_checkbox_label),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (accepted && hasReachedBottom) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TermsClause(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
    }
}
