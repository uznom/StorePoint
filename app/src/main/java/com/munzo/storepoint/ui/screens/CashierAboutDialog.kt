package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.util.ExternalLinkHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun CashierAboutDialog(
    appVersion: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        confirmButton = {
            HeroButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("about_dialog_close")
            ) {
                Text("Awesome")
            }
        },
        icon = {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null
            )
        },
        title = { Text("About App & Creator") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // StorePoint Brand Logo
                Image(
                    painter = painterResource(id = R.drawable.img_storepoint_logo),
                    contentDescription = "StorePoint App Icon",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(76.dp)
                        .testTag("cashier_about_brand_logo")
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Made by uznom",
                        style = ExpressiveType.titleLarge,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "GitHub: @uznom",
                        fontWeight = FontWeight.Medium,
                        style = HyperOsTheme.typography.bodyMedium,
                        color = HyperOsTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    HeroTextButton(
                        onClick = {
                            ExternalLinkHelper.openExternalUrl(
                                context,
                                "https://github.com/uznom",
                                "CashierAboutDialog"
                            )
                        }
                    ) {
                        Text(
                            text = "https://github.com/uznom",
                            style = HyperOsTheme.typography.labelMedium,
                            color = HyperOsTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    HeroButton(
                        onClick = {
                            ExternalLinkHelper.openExternalUrl(
                                context,
                                "https://github.com/uznom/StorePoint",
                                "CashierAboutDialog"
                            )
                        },
                        modifier = Modifier.testTag("cashier_about_star_github_btn")
                    ) {
                        Text("★ Star the Project on GitHub")
                    }
                }

                HeroDivider(
                    color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                // App Technical Highlights
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SYSTEM INFO & DETAILS",
                        style = HyperOsTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.primary
                    )

                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = HyperOsSquircleShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "• StorePoint POS Terminal v$appVersion",
                                style = HyperOsTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• Powered by Jetpack Compose & HyperOS Miuix design system",
                                style = HyperOsTheme.typography.bodySmall
                            )
                            Text(
                                text = "• Advanced Room Local Cache database offline-first stability",
                                style = HyperOsTheme.typography.bodySmall
                            )
                            Text(
                                text = "• Live camera barcode engine powered by Google ML Kit scanner SDK",
                                style = HyperOsTheme.typography.bodySmall
                            )
                            Text(
                                text = "• PDF Exports of receipts, cashier badges, and full shop audits instantly",
                                style = HyperOsTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Text(
                    text = "Crafted with dedication for robust offline retail administration.",
                    style = HyperOsTheme.typography.labelSmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    )
}
