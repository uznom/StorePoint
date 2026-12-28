package com.munzo.storepoint.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.ExpressiveType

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
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.img_storepoint_logo),
                    contentDescription = "StorePoint App Icon",
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier
                        .size(76.dp)
                        .testTag("cashier_about_brand_logo")
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Made by uznom",
                        style = ExpressiveType.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "GitHub: @uznom",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    HeroTextButton(
                        onClick = {
                            com.munzo.storepoint.util.ExternalLinkHelper.openExternalUrl(
                                context,
                                "https://github.com/uznom",
                                "CashierAboutDialog"
                            )
                        }
                    ) {
                        Text(
                            text = "https://github.com/uznom",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    HeroButton(
                        onClick = {
                            com.munzo.storepoint.util.ExternalLinkHelper.openExternalUrl(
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
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                // App Technical Highlights
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SYSTEM INFO & DETAILS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "• StorePoint POS Terminal v$appVersion",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• Powered by Jetpack Compose & Material 3 Expressive design system",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• Advanced Room Local Cache database offline-first stability",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• Live camera barcode engine powered by Google ML Kit scanner SDK",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• PDF Exports of receipts, cashier badges, and full shop audits instantly",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Text(
                    text = "Crafted with dedication for robust offline retail administration.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    )
}
