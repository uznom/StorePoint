package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilledTonalButton
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.MotionIntensity
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.celebratePulse
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.EscPosHelper
import com.munzo.storepoint.util.PdfExportUtil
import com.munzo.storepoint.util.PendingDigitalService
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun CashierReceiptDialog(
    transaction: Transaction,
    items: List<TransactionItem>,
    pendingDigitalServices: List<PendingDigitalService>,
    curr: String,
    viewModel: StorePointViewModel,
    storeConfig: StoreConfig?,
    onDismiss: () -> Unit,
    onOpenDigitalServices: () -> Unit
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val tactile = rememberTactileFeedback()
    val expressive = expressiveColors()
    val celebrateTrigger by remember { mutableIntStateOf(1) }
    val currentPrinterType by viewModel.printerType.collectAsStateWithLifecycle()

    val completeFlowAction: () -> Unit = {
        tactile.perform(TactileHapticRole.Tap)
        if (pendingDigitalServices.isNotEmpty()) {
            onOpenDigitalServices()
        } else {
            onDismiss()
        }
    }

    ExpressiveAlertDialog(
        onDismissRequest = completeFlowAction,
        adaptiveSheetOnCompact = true,
        confirmButton = {
            HeroButton(
                onClick = completeFlowAction,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Lg,
                icon = if (pendingDigitalServices.isNotEmpty()) Icons.Default.ElectricBolt else Icons.AutoMirrored.Filled.ArrowForward,
                text = if (pendingDigitalServices.isNotEmpty()) "Next: Fulfill Digital Service" else "Next Sale",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("receipt_done")
            )
        },
        title = { Text("Sale Completed") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Peak-End Celebratory Success Badge with Expanding Radial Burst Ring
                val reduceMotion = LocalReduceMotion.current
                val intensity = LocalMotionIntensity.current
                val ringScale = remember { Animatable(if (reduceMotion) 1f else 0.65f) }
                val ringAlpha = remember { Animatable(if (reduceMotion) 0f else 0.55f) }
                val checkScale = remember { Animatable(if (reduceMotion) 1f else 0.4f) }
                LaunchedEffect(celebrateTrigger, reduceMotion, intensity) {
                    if (reduceMotion) return@LaunchedEffect
                    ringScale.snapTo(0.75f)
                    ringAlpha.snapTo(intensity.let { if (it == MotionIntensity.PLAYFUL) 0.65f else 0.45f })
                    checkScale.snapTo(0.35f)
                }
                LaunchedEffect(celebrateTrigger, reduceMotion, intensity) {
                    if (reduceMotion) return@LaunchedEffect
                    checkScale.animateTo(1f, ExpressiveMotion.defaultSpatial(intensity))
                }
                LaunchedEffect(celebrateTrigger, reduceMotion, intensity) {
                    if (reduceMotion) return@LaunchedEffect
                    ringScale.animateTo(if (intensity == MotionIntensity.PLAYFUL) 1.55f else 1.38f, tween(durationMillis = 560))
                }
                LaunchedEffect(celebrateTrigger, reduceMotion, intensity) {
                    if (reduceMotion) return@LaunchedEffect
                    ringAlpha.animateTo(0f, tween(durationMillis = 560))
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(88.dp)
                ) {
                    if (!reduceMotion && ringAlpha.value > 0.01f) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .graphicsLayer {
                                    scaleX = ringScale.value
                                    scaleY = ringScale.value
                                    alpha = ringAlpha.value
                                }
                                .background(expressive.success.copy(alpha = 0.35f), CircleShape)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = expressive.successContainer,
                        modifier = Modifier
                            .size(72.dp)
                            .celebratePulse(celebrateTrigger)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Checkout succeeded",
                                tint = expressive.success,
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer {
                                        scaleX = checkScale.value
                                        scaleY = checkScale.value
                                    }
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Transaction #STP-${transaction.id}",
                        style = ExpressiveType.titleMedium.tabular,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Saved offline • ${transaction.paymentMethod}",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (transaction.customerName.isNotBlank()) {
                    Text(
                        text = "Customer: ${transaction.customerName}",
                        fontWeight = FontWeight.SemiBold,
                        style = HyperOsTheme.typography.bodyMedium,
                        color = HyperOsTheme.colorScheme.primary
                    )
                }

                // Peak-End Isolated Change / Paid Highlight Card
                if (transaction.changeAmount > 0.009) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receipt_change_highlight_card"),
                        shape = HyperOsSquircleShape(18.dp),
                        color = HyperOsTheme.colorScheme.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "CHANGE TO RETURN",
                                style = ExpressiveType.labelSmall,
                                color = HyperOsTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "$curr${String.format(currentLocale, "%.2f", transaction.changeAmount)}",
                                style = ExpressiveType.headlineMedium.tabular,
                                color = HyperOsTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = expressive.successContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = expressive.onSuccessContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Paid in Full · ${transaction.paymentMethod}",
                                style = ExpressiveType.labelMedium,
                                color = expressive.onSuccessContainer
                            )
                        }
                    }
                }

                // Clean Tabular Breakdown Card
                HeroCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.surfaceContainerLow),
                    shape = HyperOsSquircleShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Amount", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(currentLocale, "%.2f", transaction.totalAmount)}",
                                style = ExpressiveType.titleSmall.tabular,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Amount Tendered", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(currentLocale, "%.2f", transaction.cashPaid)}",
                                style = HyperOsTheme.typography.bodyMedium.tabular,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Change", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(currentLocale, "%.2f", transaction.changeAmount)}",
                                style = ExpressiveType.titleSmall.tabular,
                                color = HyperOsTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Secondary Receipt Output Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentPrinterType != EscPosHelper.PrinterType.SYSTEM_SPOOLER.name) {
                        HeroFilledTonalButton(
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                viewModel.printReceiptHardware(transaction, items) { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("receipt_thermal_print")
                        ) {
                            Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ESC/POS")
                        }
                    }

                    HeroOutlinedButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            storeConfig?.let { config ->
                                PdfExportUtil.exportReceiptPdf(context, config, transaction, items)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("receipt_share_pdf")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF Receipt")
                    }
                }

                // Prominent banner if pay-first digital service items need fulfillment
                if (pendingDigitalServices.isNotEmpty()) {
                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = HyperOsTheme.colorScheme.primaryContainer
                        ),
                        shape = HyperOsSquircleShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ElectricBolt,
                                    contentDescription = null,
                                    tint = HyperOsTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "DIGITAL SERVICE READY TO SEND",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = HyperOsTheme.typography.labelMedium,
                                    color = HyperOsTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = "Customer has paid. Launch external app now to complete ${pendingDigitalServices.size} service(s).",
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.onPrimaryContainer
                            )
                            HeroButton(
                                onClick = {
                                    tactile.perform(TactileHapticRole.Tap)
                                    onOpenDigitalServices()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Launch, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Service App Now")
                            }
                        }
                    }
                }
            }
        }
    )
}
