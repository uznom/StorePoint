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
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.hyperOsGlassSurface
import com.munzo.storepoint.ui.theme.rememberHyperOsSinkFeedback
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.ui.draw.clip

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
    val sinkFeedback = rememberHyperOsSinkFeedback()
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val currentLocale = LocalLocale.current.platformLocale
    val selectedIndex = if (!showDigital && activePortraitTab == 2) 1 else activePortraitTab

    val tabs = buildList {
        add(CompactWorkspaceTab(0, null, "Cart ($cartLineCount)", StorePointIcons.Cart, "tab_checkout_cart", totalItemUnits))
        add(CompactWorkspaceTab(1, 0, "Catalog", StorePointIcons.Store, "tab_standard_products"))
        if (showDigital) {
            add(CompactWorkspaceTab(2, 1, "Digital", StorePointIcons.Smartphone, "tab_digital_services"))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Authentic HyperOS 2.0 recessed segmented control with floating active thumb
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("pos_portrait_tab_row"),
            shape = HyperOsSquircleShape(14.dp),
            color = HyperOsTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = selectedIndex == tab.index
                    val interactionSource = remember { MutableInteractionSource() }
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) HyperOsTheme.colorScheme.surface else Color.Transparent,
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                        label = "compactTabBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.onSurfaceVariant,
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                        label = "compactTabFg"
                    )
                    val thumbShape = HyperOsSquircleShape(11.dp)

                    Surface(
                        shape = thumbShape,
                        color = bg,
                        contentColor = fg,
                        shadowElevation = if (isSelected) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(thumbShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = sinkFeedback
                            ) {
                                tactile.perform(TactileHapticRole.Tap)
                                onSelectPortraitTab(tab.index, tab.catalogSection)
                            }
                            .testTag(tab.tag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(tab.icon, null, modifier = Modifier.size(18.dp), tint = fg)
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = fg,
                                style = if (isSelected) ExpressiveType.labelMedium else HyperOsTheme.typography.labelMedium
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

        // Borderless floating HyperOS frosted cart dock while browsing Catalog/Digital
        AnimatedVisibility(
            visible = selectedIndex != 0 && cartLineCount > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .hyperOsGlassSurface(
                        cornerRadius = 22.dp,
                        tintColor = HyperOsTheme.colorScheme.surface,
                        showRim = true
                    )
                    .testTag("compact_cart_dock")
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
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$curr${String.format(currentLocale, "%.2f", totalAmount)}",
                            style = ExpressiveType.titleLarge.tabular,
                            color = HyperOsTheme.colorScheme.primary,
                            modifier = Modifier.elasticValuePop(totalAmount)
                        )
                    }

                    HeroButton(
                        onClick = onQuickCharge,
                        enabled = canCharge,
                        text = "Charge",
                        icon = StorePointIcons.Bag,
                        color = HeroColor.Primary,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Md
                    )
                }
            }
        }
    }
}
