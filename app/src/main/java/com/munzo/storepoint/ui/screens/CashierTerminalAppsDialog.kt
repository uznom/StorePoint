package com.munzo.storepoint.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.util.DigitalServicesHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun CashierTerminalAppsDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val adminPrefs = remember { context.getSharedPreferences(DigitalServicesHelper.PREFS_NAME, Context.MODE_PRIVATE) }
    val allowedPackages = remember(adminPrefs) { DigitalServicesHelper.getAllowedApps(adminPrefs) }
    val pm = context.packageManager
    val launchableApps = remember(allowedPackages) {
        allowedPackages.mapNotNull { pkg ->
            try {
                val info = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(info).toString()
                pkg to label
            } catch (e: Exception) {
                null
            }
        }
    }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        icon = { Icon(Icons.Default.Apps, contentDescription = null) },
        title = { Text("Authorized Terminal Apps") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Admin-whitelisted applications authorized for launch on this register terminal:",
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )

                if (launchableApps.isEmpty()) {
                    ExpressiveEmptyState(
                        icon = Icons.Default.Apps,
                        title = "No Authorized Apps",
                        subtitle = "No external apps are currently authorized by admin."
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for ((pkg, label) in launchableApps) {
                            HeroCard(
                                onClick = {
                                    DigitalServicesHelper.launchAppByPackage(context, pkg)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = HyperOsSquircleShape(16.dp),
                                colors = HyperOsCardDefaults.cardColors(
                                    containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodyMedium)
                                        Text(pkg, style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.Launch, contentDescription = "Launch", tint = HyperOsTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            HeroTextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
