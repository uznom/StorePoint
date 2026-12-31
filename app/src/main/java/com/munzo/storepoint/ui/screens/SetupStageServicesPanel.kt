package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.runtime.Composable
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.ui.components.HeroCardHeader
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion

/**
 * Stage 3 of Initial Setup: Digital Services (GCash, Maya, Prepaid Load) & Fee Tuning.
 */
@Composable
fun SetupStageServicesPanel(
    formData: SetupFormData,
    isExpanded: Boolean,
    onUpdate: (SetupFormData) -> Unit
) {
    val currency = formData.currencySymbol

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HeroCardHeader(
            title = stringResource(R.string.setup_stage3_title),
            subtitle = stringResource(R.string.setup_stage3_subtitle),
            icon = Icons.Default.AccountBalanceWallet,
            iconColor = HyperOsTheme.colorScheme.primary
        )

        ServiceToggleCard(
            title = "GCash Retailing",
            subtitle = "Cash In & Cash Out ledger with tiered service fees",
            icon = Icons.Default.AccountBalanceWallet,
            checked = formData.hasGCash,
            checkboxTag = "setup_has_gcash_checkbox",
            onCheckedChange = { onUpdate(formData.copy(hasGCash = it)) }
        ) {
            HeroInput(
                value = formData.gcashFeeStr,
                onValueChange = { v ->
                    if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                        onUpdate(formData.copy(gcashFeeStr = v))
                    }
                },
                label = { Text("GCash Service Fee ($currency)") },
                supportingText = { Text("Base rate per ${currency}1,000 tier (e.g. ${currency}10.00)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_gcash_fee_input"),
                shape = HeroUITheme.radius.md,
                singleLine = true
            )
        }

        ServiceToggleCard(
            title = "Maya Services",
            subtitle = "Digital payments and bank transfer surcharges",
            icon = Icons.Default.Payment,
            checked = formData.hasMaya,
            checkboxTag = "setup_has_maya_checkbox",
            onCheckedChange = { onUpdate(formData.copy(hasMaya = it)) }
        ) {
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroInput(
                        value = formData.mayaFeeStr,
                        onValueChange = { v ->
                            if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(mayaFeeStr = v))
                            }
                        },
                        label = { Text("Maya Fee ($currency)") },
                        supportingText = { Text("Store fee") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_maya_fee_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                    HeroInput(
                        value = formData.mayaBankFeeStr,
                        onValueChange = { v ->
                            if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(mayaBankFeeStr = v))
                            }
                        },
                        label = { Text("Bank Fee ($currency)") },
                        supportingText = { Text("Transfer fee") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_maya_bank_fee_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroInput(
                        value = formData.mayaFeeStr,
                        onValueChange = { v ->
                            if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(mayaFeeStr = v))
                            }
                        },
                        label = { Text("Maya Store Fee ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_maya_fee_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                    HeroInput(
                        value = formData.mayaBankFeeStr,
                        onValueChange = { v ->
                            if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(mayaBankFeeStr = v))
                            }
                        },
                        label = { Text("Maya Bank Transfer Fee ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_maya_bank_fee_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                }
            }
        }

        ServiceToggleCard(
            title = "Prepaid Mobile Load",
            subtitle = "Smart, TNT, Globe, and TM e-loading wallets (2% rebate)",
            icon = Icons.Default.PhoneAndroid,
            checked = formData.hasLoad,
            checkboxTag = "setup_has_load_checkbox",
            onCheckedChange = { onUpdate(formData.copy(hasLoad = it)) }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroInput(
                        value = formData.smartLoadBalStr,
                        onValueChange = { v ->
                            if (v.length <= 12 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(smartLoadBalStr = v))
                            }
                        },
                        label = { Text("Smart/TNT ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_smart_load_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                    HeroInput(
                        value = formData.globeLoadBalStr,
                        onValueChange = { v ->
                            if (v.length <= 12 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(globeLoadBalStr = v))
                            }
                        },
                        label = { Text("Globe/TM ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_globe_load_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                }
                HeroInput(
                    value = formData.loadFeeStr,
                    onValueChange = { v ->
                        if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                            onUpdate(formData.copy(loadFeeStr = v))
                        }
                    },
                    label = { Text("Prepaid Load Charge ($currency)") },
                    supportingText = { Text("Default customer surcharge (e.g. ${currency}2.00)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_load_fee_input"),
                    shape = HeroUITheme.radius.md,
                    singleLine = true
                )
            }
        }

        if (!formData.hasGCash && !formData.hasMaya && !formData.hasLoad) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveLargeIncreasedShape,
                color = HyperOsTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = stringResource(R.string.setup_services_none_hint),
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ServiceToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    checkboxTag: String,
    onCheckedChange: (Boolean) -> Unit,
    expandedContent: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val containerColor by animateColorAsState(
        targetValue = if (checked) {
            HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
        } else {
            HyperOsTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "serviceCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) {
            HyperOsTheme.colorScheme.primary
        } else {
            HyperOsTheme.colorScheme.outlineVariant
        },
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastEffects(),
        label = "serviceCardBorder"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveLargeIncreasedShape,
        color = containerColor,
        border = BorderStroke(if (checked) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCheckedChange(!checked) }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (checked) {
                                HyperOsTheme.colorScheme.primaryContainer
                            } else {
                                HyperOsTheme.colorScheme.surfaceContainerHighest
                            },
                            shape = HyperOsSquircleShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) {
                            HyperOsTheme.colorScheme.onPrimaryContainer
                        } else {
                            HyperOsTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = HyperOsTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
                HeroCheckbox(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(checkboxTag)
                )
            }

            AnimatedVisibility(
                visible = checked,
                enter = expandVertically(ExpressiveMotion.defaultSpatial()) + fadeIn(ExpressiveMotion.fastEffects()),
                exit = shrinkVertically(ExpressiveMotion.defaultSpatial()) + fadeOut(ExpressiveMotion.fastEffects())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    expandedContent()
                }
            }
        }
    }
}
