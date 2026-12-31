package com.munzo.storepoint.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroFilledTonalButton
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.GCashColor
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LoadColor
import com.munzo.storepoint.ui.theme.MayaColor
import com.munzo.storepoint.util.DigitalServicesHelper
import com.munzo.storepoint.util.PendingDigitalService
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun CashierPostCheckoutDigitalDialog(
    pendingDigitalServices: List<PendingDigitalService>,
    curr: String,
    onDismiss: () -> Unit,
    onAllCompleted: () -> Unit
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val adminPrefs = remember { context.getSharedPreferences(DigitalServicesHelper.PREFS_NAME, Context.MODE_PRIVATE) }
    val preferredLoadApp = remember(adminPrefs) { DigitalServicesHelper.getPreferredLoadApp(adminPrefs) }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        icon = {
            Icon(
                Icons.Default.Payments,
                contentDescription = null
            )
        },
        title = { Text("Fulfill Digital Services (Paid)") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Customer payment has been recorded. Fulfill external transfer or load top-up below:",
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )

                for (item in pendingDigitalServices) {
                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = HyperOsSquircleShape(16.dp),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.service} ${item.action}" + if (item.network.isNotBlank()) " (${item.network})" else "",
                                    fontWeight = FontWeight.Bold,
                                    style = HyperOsTheme.typography.titleSmall,
                                    color = when (item.service) {
                                        "GCash" -> GCashColor
                                        "Maya" -> MayaColor
                                        else -> LoadColor
                                    }
                                )
                                Text(
                                    text = "$curr${String.format(currentLocale, "%.2f", item.amount)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = HyperOsTheme.typography.titleSmall
                                )
                            }

                            if (item.action == "Cash Out") {
                                Text(
                                    text = "Verify customer transferred $curr${String.format(currentLocale, "%.2f", item.amount)} to store wallet before releasing cash.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.error
                                )
                            } else {
                                Text(
                                    text = "Customer paid fee. Send $curr${String.format(currentLocale, "%.2f", item.amount)} to recipient.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.primary
                                )
                            }

                            if (item.mobileNumber.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(HyperOsTheme.colorScheme.surfaceContainer, HyperOsSquircleShape(10.dp))
                                        .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Phone, null, modifier = Modifier.size(16.dp), tint = HyperOsTheme.colorScheme.outline)
                                        Text(item.mobileNumber, fontWeight = FontWeight.SemiBold, style = HyperOsTheme.typography.bodyMedium)
                                    }
                                    IconButton(
                                        onClick = {
                                            DigitalServicesHelper.copyToClipboard(context, "Mobile Number", item.mobileNumber)
                                        },
                                        modifier = Modifier.minTouchTarget()
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy number", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            when (item.service) {
                                "GCash" -> {
                                    HeroButton(
                                        onClick = {
                                            DigitalServicesHelper.launchGCash(context)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Launch, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (item.action == "Cash Out") "Open GCash (Verify Transfer)"
                                            else "Open GCash (Send $curr${String.format(currentLocale, "%.2f", item.amount)})"
                                        )
                                    }
                                    if (item.mobileNumber.isNotBlank()) {
                                        HeroOutlinedButton(
                                            onClick = {
                                                val smsMsg = "GCash ${item.action}: $curr${String.format(currentLocale, "%.2f", item.amount)} processed at store."
                                                DigitalServicesHelper.launchSms(context, item.mobileNumber, smsMsg)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Direct SMS Confirmation", style = HyperOsTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                "Maya" -> {
                                    HeroButton(
                                        onClick = {
                                            DigitalServicesHelper.launchMaya(context)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Launch, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (item.action == "Cash Out") "Open Maya (Verify Transfer)"
                                            else "Open Maya (Send $curr${String.format(currentLocale, "%.2f", item.amount)})"
                                        )
                                    }
                                    if (item.mobileNumber.isNotBlank()) {
                                        HeroOutlinedButton(
                                            onClick = {
                                                val smsMsg = "Maya ${item.action}: $curr${String.format(currentLocale, "%.2f", item.amount)} processed at store."
                                                DigitalServicesHelper.launchSms(context, item.mobileNumber, smsMsg)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Direct SMS Confirmation", style = HyperOsTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                "Load" -> {
                                    val ussdCode = DigitalServicesHelper.getUssdCodeForNetwork(item.network)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HeroButton(
                                            onClick = {
                                                DigitalServicesHelper.launchDialer(context, ussdCode)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Call, null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Dial ($ussdCode)", style = HyperOsTheme.typography.labelSmall)
                                        }
                                        HeroOutlinedButton(
                                            onClick = {
                                                DigitalServicesHelper.launchSimToolkit(context)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.SimCard, null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("SIM Toolkit", style = HyperOsTheme.typography.labelSmall)
                                        }
                                    }

                                    if (item.mobileNumber.isNotBlank()) {
                                        val smsCmd = DigitalServicesHelper.getSmsCommand(item.service, item.network, item.mobileNumber, item.amount)
                                        HeroOutlinedButton(
                                            onClick = {
                                                DigitalServicesHelper.launchSms(context, item.mobileNumber, smsCmd)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Direct SMS Trigger (${item.network})", style = HyperOsTheme.typography.labelSmall)
                                        }
                                    }

                                    if (preferredLoadApp.isNotBlank()) {
                                        val pm = context.packageManager
                                        val appName = try {
                                            val info = pm.getApplicationInfo(preferredLoadApp, 0)
                                            pm.getApplicationLabel(info).toString()
                                        } catch (e: Exception) {
                                            preferredLoadApp
                                        }
                                        HeroFilledTonalButton(
                                            onClick = {
                                                DigitalServicesHelper.launchAppByPackage(context, preferredLoadApp)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.AppShortcut, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Open $appName (Admin Load App)")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            HeroButton(
                onClick = onAllCompleted
            ) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("All Services Completed")
            }
        }
    )
}
