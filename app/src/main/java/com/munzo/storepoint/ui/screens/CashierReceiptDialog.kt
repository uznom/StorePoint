package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.munzo.storepoint.ui.components.*
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveType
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
import java.util.Locale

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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Saved offline • ${transaction.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (transaction.customerName.isNotBlank()) {
                    Text(
                        text = "Customer: ${transaction.customerName}",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Peak-End Isolated Change / Paid Highlight Card (Von Restorff Effect)
                if (transaction.changeAmount > 0.009) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receipt_change_highlight_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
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
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "$curr${String.format(currentLocale, "%.2f", transaction.changeAmount)}",
                                style = ExpressiveType.headlineMedium.tabular,
                                color = MaterialTheme.colorScheme.primary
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
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Amount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(currentLocale, "%.2f", transaction.totalAmount)}",
                                style = ExpressiveType.titleSmall.tabular,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Amount Tendered", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(currentLocale, "%.2f", transaction.cashPaid)}",
                                style = MaterialTheme.typography.bodyMedium.tabular,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Change", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(currentLocale, "%.2f", transaction.changeAmount)}",
                                style = ExpressiveType.titleSmall.tabular,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Secondary Receipt Output Actions (Fitts's Law: >=48dp touch targets, subordinate to Next Sale)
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
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = RoundedCornerShape(16.dp)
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
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "DIGITAL SERVICE READY TO SEND",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = "Customer has paid. Launch external app now to complete ${pendingDigitalServices.size} service(s).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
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
