package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.springStretchPress
import com.munzo.storepoint.ui.theme.tabular
import java.util.Locale

private data class CompactWorkspaceTab(
    val index: Int,
    val catalogSection: Int?,
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val badgeCount: Int = 0
)

@Composable
internal fun CashierCompactWorkspace(
    showDigital: Boolean,
    activePortraitTab: Int,
    cartLineCount: Int,
    totalItemUnits: Int,
    totalAmount: Double,
    curr: String,
    canCharge: Boolean,
    onSelectPortraitTab: (tabIndex: Int, catalogSection: Int?) -> Unit,
    onQuickCharge: () -> Unit,
    registerContent: @Composable () -> Unit,
    catalogContent: @Composable () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val currentLocale = LocalLocale.current.platformLocale
    val selectedIndex = if (!showDigital && activePortraitTab == 2) 1 else activePortraitTab

    val tabs = buildList {
        add(CompactWorkspaceTab(0, null, "Cart ($cartLineCount)", Icons.Default.ShoppingCart, "tab_checkout_cart", totalItemUnits))
        add(CompactWorkspaceTab(1, 0, "Catalog", Icons.Default.Storefront, "tab_standard_products"))
        if (showDigital) {
            add(CompactWorkspaceTab(2, 1, "Digital", Icons.Default.PhoneAndroid, "tab_digital_services"))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("pos_portrait_tab_row"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { i, tab ->
                    val isSelected = selectedIndex == tab.index
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val cornerDp by animateDpAsState(
                        targetValue = when {
                            isSelected -> 24.dp
                            isPressed -> 12.dp
                            else -> 8.dp
                        },
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
                        label = "compactTabCorner"
                    )
                    val segShape = if (isSelected) {
                        RoundedCornerShape(cornerDp)
                    } else {
                        when (i) {
                            0 -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = cornerDp, bottomEnd = cornerDp)
                            tabs.lastIndex -> RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp, topStart = cornerDp, bottomStart = cornerDp)
                            else -> RoundedCornerShape(cornerDp)
                        }
                    }
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                        label = "compactTabBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                        label = "compactTabFg"
                    )

                    Surface(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onSelectPortraitTab(tab.index, tab.catalogSection)
                        },
                        interactionSource = interactionSource,
                        shape = segShape,
                        color = bg,
                        contentColor = fg,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .springStretchPress(interactionSource = interactionSource)
                            .testTag(tab.tag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            if (tab.index == 0) {
                                BadgedBox(badge = {
                                    if (cartLineCount > 0) {
                                        Badge(
                                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.elasticValuePop(tab.badgeCount)
                                        ) {
                                            AnimatedContent(
                                                targetState = tab.badgeCount,
                                                transitionSpec = {
                                                    (slideInVertically { height -> height } + fadeIn()).togetherWith(
                                                        slideOutVertically { height -> -height } + fadeOut()
                                                    )
                                                },
                                                label = "cartBadgeCount"
                                            ) { count ->
                                                Text("$count")
                                            }
                                        }
                                    }
                                }) {
                                    Icon(tab.icon, null, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Icon(tab.icon, null, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = if (isSelected) ExpressiveType.labelMedium else MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = selectedIndex == 0,
                transitionSpec = { ExpressiveMotion.tabTransition(reduceMotion, intensity) },
                label = "compactWorkspacePane"
            ) { isCartPane ->
                if (isCartPane) {
                    registerContent()
                } else {
                    catalogContent()
                }
            }
        }

        // Ergonomic Persistent Bottom Cart Dock while browsing Catalog/Digital on compact screens
        AnimatedVisibility(
            visible = selectedIndex != 0 && cartLineCount > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("compact_cart_dock"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                ),
                shadowElevation = 8.dp,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            tactile.perform(TactileHapticRole.Tap)
                            onSelectPortraitTab(0, null)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$totalItemUnits item${if (totalItemUnits == 1) "" else "s"} · Review cart",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$curr${String.format(currentLocale, "%.2f", totalAmount)}",
                            style = ExpressiveType.titleLarge.tabular,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.elasticValuePop(totalAmount)
                        )
                    }

                    HeroButton(
                        onClick = onQuickCharge,
                        enabled = canCharge,
                        text = "Charge",
                        icon = Icons.Default.ShoppingBag,
                        color = HeroColor.Primary,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Md
                    )
                }
            }
        }
    }
}
