package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.shakeOnTrigger
import com.munzo.storepoint.ui.theme.tabular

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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        HeroInput(
            value = amountPaidInput,
            onValueChange = onAmountPaidChange,
            label = { Text("Tendered Cash Paid Amount ($curr)") },
            placeholder = { Text(String.format(currentLocale, "%.2f", if (effectiveTotal < 0.0) 0.0 else effectiveTotal)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .shakeOnTrigger(shakeTrigger)
                .testTag("tendered_cash_input"),
            trailingIcon = {
                if (amountPaidInput.isNotEmpty()) {
                    IconButton(onClick = { onAmountPaidChange("") }) {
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
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val changeLabel = if (effectiveTotal < 0.0) "CASH TO PAY OUT:" else "CHANGE TO RETURN:"
                    Text(
                        changeLabel,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$curr${String.format(currentLocale, "%.2f", calculatedChange)}",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleLarge.tabular,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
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
            Text(
                "Insufficient tender cash paid (Short by $curr${String.format(currentLocale, "%.2f", effectiveTotal - parsedPayAmount)}).",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
