package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.*
import com.munzo.storepoint.ui.theme.ExpressiveSectionHeader
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.tactileBounce
import com.munzo.storepoint.util.APP_VERSION
import com.munzo.storepoint.util.UpdateDownloadState
import androidx.compose.material.icons.filled.SystemUpdate
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    viewModel: StorePointViewModel? = null,
    modifier: Modifier = Modifier
) {
    Scaffold(
        containerColor = HyperOsTheme.colorScheme.background,
        topBar = {
            Surface(
                color = HyperOsTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.minTouchTarget().testTag("about_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Navigate back",
                                tint = HyperOsTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            "About StorePoint",
                            style = HyperOsTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onSurface
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        AboutScreenContent(
            viewModel = viewModel,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}

@Composable
fun AboutScreenContent(
    viewModel: StorePointViewModel? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var privacyExpanded by remember { mutableStateOf(false) }
    var termsExpanded by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    // Updater states
    val isCheckingUpdate = viewModel?.updateCheckInProgress?.collectAsStateWithLifecycle()?.value ?: false
    val updateInfo = viewModel?.updateInfo?.collectAsStateWithLifecycle()?.value
    val updateError = viewModel?.updateErrorMessage?.collectAsStateWithLifecycle()?.value
    val downloadState = viewModel?.updateDownloadState?.collectAsStateWithLifecycle()?.value ?: UpdateDownloadState.Idle

    var showUpdateDialog by remember { mutableStateOf(false) }
    val currentVersion = APP_VERSION

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.16f),
                        HyperOsTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .hyperOsOverscrollVertical()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // --- HEADER BRAND LOGO CARD ---
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(92.dp)
                        .tactileBounce()
                        .testTag("about_storepoint_brand_icon"),
                    shape = HyperOsSquircleShape(24.dp),
                    color = Color.Transparent,
                    shadowElevation = 6.dp
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.img_storepoint_logo),
                        contentDescription = "StorePoint App Icon",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = "StorePoint POS",
                    style = HyperOsTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
                Text(
                    text = "Made by uznom • GitHub: @uznom",
                    style = HyperOsTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = HyperOsTheme.colorScheme.primary
                )
                Text(
                    text = "Version v${currentVersion.removePrefix("v").removePrefix("V")}",
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )

                // In-App Updater Button
                if (viewModel != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    HeroFilledTonalButton(
                        onClick = {
                            viewModel.checkForAppUpdates(currentVersion) { _ ->
                                showUpdateDialog = true
                            }
                        },
                        enabled = !isCheckingUpdate,
                        shape = CircleShape,
                        modifier = Modifier.testTag("check_for_updates_button")
                    ) {
                        if (isCheckingUpdate) {
                            HeroSpinner(size = 16.dp, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking GitHub Releases...")
                        } else {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Check for Updates")
                        }
                    }
                }
            }

            HeroDivider(
                color = HyperOsTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // --- DEVELOPER GITHUB PROFILE CARD ---
            ExpressiveSectionHeader(
                title = "GitHub Profile",
                subtitle = "Open Source Creator & Maintainer",
                icon = Icons.Default.Code,
                modifier = Modifier.align(Alignment.Start)
            )

            HeroCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("developer_profile_card"),
                colors = HyperOsCardDefaults.cardColors(
                    containerColor = HyperOsTheme.colorScheme.surface
                ),
                border = androidx.compose.foundation.BorderStroke(
                    0.75.dp,
                    HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                ),
                shape = HyperOsSquircleShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(HyperOsTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = "GitHub Icon",
                                tint = HyperOsTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "uznom",
                                style = HyperOsTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "GitHub: @uznom",
                                style = HyperOsTheme.typography.bodyMedium,
                                color = HyperOsTheme.colorScheme.primary
                            )
                        }
                    }

                    HeroDivider(color = HyperOsTheme.colorScheme.onSurface.copy(alpha = 0.06f))

                    Text(
                        text = "Builds reliable, offline-first open-source software for small business point-of-sale terminals.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroButton(
                            onClick = {
                                com.munzo.storepoint.util.ExternalLinkHelper.openExternalUrl(
                                    context,
                                    "https://github.com/uznom/StorePoint",
                                    "AboutScreen"
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("star_on_github_button"),
                            icon = Icons.Default.Star,
                            text = "Star StorePoint on GitHub"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroFilledTonalButton(
                                onClick = {
                                    com.munzo.storepoint.util.ExternalLinkHelper.openExternalUrl(
                                        context,
                                        "https://github.com/uznom",
                                        "AboutScreen"
                                    )
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("github_profile_uznom_button"),
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                text = "Profile"
                            )

                            HeroOutlinedButton(
                                onClick = {
                                    com.munzo.storepoint.util.ExternalLinkHelper.openExternalUrl(
                                        context,
                                        "https://github.com/uznom/StorePoint",
                                        "AboutScreen"
                                    )
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("github_repository_button"),
                                icon = Icons.Default.FolderZip,
                                text = "Repository"
                            )
                        }
                    }
                }
            }

            // --- INTERACTIVE / EXPANDABLE PRIVACY POLICY CARD ---
            HeroCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { privacyExpanded = !privacyExpanded }
                    .testTag("privacy_policy_expandable_card"),
                colors = HyperOsCardDefaults.cardColors(
                    containerColor = HyperOsTheme.colorScheme.surface
                ),
                border = androidx.compose.foundation.BorderStroke(
                    0.75.dp,
                    HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                ),
                shape = HyperOsSquircleShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PrivacyTip,
                                contentDescription = "Privacy Policy Icon",
                                tint = HyperOsTheme.colorScheme.primary
                            )
                            Text(
                                text = "Google Play User-Data Compliance",
                                style = HyperOsTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { privacyExpanded = !privacyExpanded },
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Icon(
                                imageVector = if (privacyExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (privacyExpanded) "Collapse" else "Expand",
                                tint = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "StorePoint keeps all of your data on this device. Tap to see how your information is handled.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )

                    AnimatedVisibility(
                        visible = privacyExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HeroDivider(color = HyperOsTheme.colorScheme.primary.copy(alpha = 0.15f))

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "100% Local Offline Processing",
                                        style = HyperOsTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    "Your PINs, product catalog, sales records, and staff accounts never leave this device. Everything is stored in a local database protected by Android.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderZip,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Scoped Secure Media Access",
                                        style = HyperOsTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    "Backups and PDF reports are saved only to this app's own storage folders, and are shared only when you choose to share them.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Zero Data Telemetry & Analytics Tracker",
                                        style = HyperOsTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    "StorePoint does not collect crash reports, usage statistics, advertising identifiers, or any other telemetry. The app has no analytics and no tracking of any kind.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "No user data is collected, shared, or sold.",
                                style = HyperOsTheme.typography.labelSmall,
                                color = HyperOsTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // --- INTERACTIVE / EXPANDABLE TERMS AND CONDITIONS CARD ---
            HeroCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { termsExpanded = !termsExpanded }
                    .testTag("terms_conditions_expandable_card"),
                colors = HyperOsCardDefaults.cardColors(
                    containerColor = HyperOsTheme.colorScheme.surface
                ),
                border = androidx.compose.foundation.BorderStroke(
                    0.75.dp,
                    HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                ),
                shape = HyperOsSquircleShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gavel,
                                contentDescription = "Terms and Conditions Icon",
                                tint = HyperOsTheme.colorScheme.primary
                            )
                            Text(
                                text = "Terms & Conditions of System Use",
                                style = HyperOsTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { termsExpanded = !termsExpanded },
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Icon(
                                imageVector = if (termsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (termsExpanded) "Collapse" else "Expand",
                                tint = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "By using the system, you acknowledge and agree to operational, data custody, and liability policies. Tap to read.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )

                    AnimatedVisibility(
                        visible = termsExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HeroDivider(color = HyperOsTheme.colorScheme.primary.copy(alpha = 0.15f))

                            Text(
                                text = "By using the system, you acknowledge and agree that:",
                                style = HyperOsTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.primary
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "1. Local Data Sovereignty & Backup Custody",
                                    style = HyperOsTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.onSurface
                                )
                                Text(
                                    "StorePoint runs 100% locally on your hardware. You maintain exclusive custody and control of all sales transactions, customer records, and inventory data. You are solely responsible for exporting periodic database backups and safeguarding terminal PINs.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "2. 'As-Is' Software Disclaimer",
                                    style = HyperOsTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.onSurface
                                )
                                Text(
                                    "StorePoint POS is provided 'as is' and 'as available' without warranties of any kind, whether express or implied, including merchantability, fitness for a particular business purpose, or uninterrupted error-free operation.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "3. Operational Limitation of Liability",
                                    style = HyperOsTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.onSurface
                                )
                                Text(
                                    "In no event shall the developer (@uznom) or open-source contributors be liable for any loss of revenue, financial discrepancies, inventory imbalances, hardware failures, or business interruptions arising from terminal use or downtime.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "4. Tax & Commercial Compliance",
                                    style = HyperOsTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Terminal operators are solely responsible for ensuring that all issued receipts, applied tax percentages (e.g., VAT or sales tax exemptions), and business reports conform to applicable regional commercial and tax authority requirements.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Usage constitutes full acceptance of these terms.",
                                style = HyperOsTheme.typography.labelSmall,
                                color = HyperOsTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer branding
            Text(
                text = "StorePoint POS is free and open source, licensed under the Apache License 2.0.",
                style = HyperOsTheme.typography.labelSmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // --- SOFTWARE UPDATE MODAL DIALOGS ---
        if (showUpdateDialog && viewModel != null) {
            AboutAppUpdateDialogs(
                context = context,
                viewModel = viewModel,
                currentVersion = currentVersion,
                updateInfo = updateInfo,
                updateError = updateError,
                downloadState = downloadState,
                onDismiss = {
                    showUpdateDialog = false
                    viewModel.clearUpdateState()
                }
            )
        }
    }
}

