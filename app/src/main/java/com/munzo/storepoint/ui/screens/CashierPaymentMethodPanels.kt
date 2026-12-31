package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.shakeOnTrigger
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/**
 * Cash-only tender entry panel with change calculation and insufficient-cash feedback.
 * Quick-pay denomination chips were intentionally removed per store configuration.
 */
@Composable
internal fun CashPaymentPanel(
    curr: String,
    effectiveTotal: Double,
    amountPaidInput: String,
    parsedPayAmount: Double,
    calculatedChange: Double,
    shakeTrigger: Int,
    onAmountPaidChange: (String) -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    val roles = expressiveColors()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        HeroInput(
            value = amountPaidInput,
            onValueChange = onAmountPaidChange,
            label = { Text("Cash Tendered ($curr)") },
            placeholder = { Text(String.format(currentLocale, "%.2f", if (effectiveTotal < 0.0) 0.0 else effectiveTotal)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Payments,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .shakeOnTrigger(shakeTrigger)
                .testTag("tendered_cash_input"),
            trailingIcon = {
                if (amountPaidInput.isNotEmpty()) {
                    IconButton(
                        onClick = { onAmountPaidChange("") },
                        modifier = Modifier.minTouchTarget()
                    ) {
                        Icon(Icons.Default.Clear, "Clear")
                    }
                }
            }
        )

        AnimatedVisibility(
            visible = effectiveTotal < 0.0 || (amountPaidInput.isNotBlank() && parsedPayAmount >= effectiveTotal),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = roles.successContainer,
                border = BorderStroke(1.dp, roles.success.copy(alpha = 0.45f)),
                shape = HyperOsSquircleShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = roles.success,
                            modifier = Modifier.size(22.dp)
                        )
                        val changeLabel = if (effectiveTotal < 0.0) "CASH PAYOUT" else "CHANGE RETURN"
                        Text(
                            changeLabel,
                            fontWeight = FontWeight.ExtraBold,
                            style = HyperOsTheme.typography.labelLarge,
                            color = roles.onSuccessContainer
                        )
                    }
                    Text(
                        text = "$curr${String.format(currentLocale, "%.2f", calculatedChange)}",
                        fontWeight = FontWeight.Black,
                        style = ExpressiveType.headlineSmall.tabular,
                        color = roles.onSuccessContainer,
                        modifier = Modifier.elasticValuePop(calculatedChange)
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = amountPaidInput.isNotBlank() && parsedPayAmount < effectiveTotal,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = HyperOsTheme.colorScheme.errorContainer,
                shape = HyperOsSquircleShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = HyperOsTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Short by $curr${String.format(currentLocale, "%.2f", effectiveTotal - parsedPayAmount)}",
                        color = HyperOsTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold,
                        style = HyperOsTheme.typography.bodySmall.tabular
                    )
                }
            }
        }
    }
}
