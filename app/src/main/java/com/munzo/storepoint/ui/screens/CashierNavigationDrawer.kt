package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.User
import com.munzo.storepoint.ui.KioskStatusBar
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.MiuixDropdownMenuItem
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsBadgeTone
import com.munzo.storepoint.ui.theme.HyperOsIconBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.APP_VERSION
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun CashierTopAppBar(
    viewModel: StorePointViewModel,
    isKioskActive: Boolean,
    storeName: String,
    activeUser: User?,
    parkedCount: Int,
    pendingPrintCount: Int,
    lowStockAlertCount: Int = 0,
    onOpenDrawer: () -> Unit,
    onAdminDashboardNavigate: (() -> Unit)? = null,
    onCallAdmin: () -> Unit,
    onReturns: () -> Unit,
    onParked: () -> Unit,
    onPrintQueue: () -> Unit,
    onTerminalApps: () -> Unit,
    onAbout: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    var showOverflowMenu by remember { mutableStateOf(false) }

    Surface(
        color = HyperOsTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isKioskActive) {
                KioskStatusBar(viewModel = viewModel)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isKioskActive) Modifier else Modifier.statusBarsPadding())
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onOpenDrawer()
                    },
                    modifier = Modifier.minTouchTarget().testTag("hamburger_menu_button")
                ) {
                    Icon(
                        StorePointIcons.Menu,
                        contentDescription = "Open Sidebar Navigation",
                        tint = HyperOsTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = storeName,
                        style = ExpressiveType.titleMedium,
                        color = HyperOsTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeUser?.username ?: "Cashier",
                        style = ExpressiveType.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (activeUser?.role?.equals("ADMIN", ignoreCase = true) == true && onAdminDashboardNavigate != null) {
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                onAdminDashboardNavigate()
                            },
                            modifier = Modifier.minTouchTarget().testTag("top_bar_dashboard_btn")
                        ) {
                            Icon(
                                imageVector = StorePointIcons.Dashboard,
                                contentDescription = "Main Dashboard ($lowStockAlertCount low stock alerts)",
                                tint = HyperOsTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        if (lowStockAlertCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = HyperOsTheme.colorScheme.error,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 4.dp)
                                    .elasticValuePop(lowStockAlertCount)
                            ) {
                                Text(
                                    text = if (lowStockAlertCount > 99) "99+" else "$lowStockAlertCount",
                                    style = HyperOsTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = HyperOsTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                } else if (activeUser?.role?.equals("ADMIN", ignoreCase = true) != true) {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onCallAdmin()
                        },
                        modifier = Modifier.minTouchTarget().testTag("top_bar_call_admin_btn")
                    ) {
                        Icon(
                            imageVector = StorePointIcons.ShieldAlert,
                            contentDescription = "Call Admin / Supervisor Assistance",
                            tint = HyperOsTheme.colorScheme.tertiary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onParked()
                        },
                        modifier = Modifier.minTouchTarget().testTag("parked_sidebar_button")
                    ) {
                        Icon(
                            StorePointIcons.Pause,
                            contentDescription = "Held Transactions ($parkedCount)",
                            tint = HyperOsTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (parkedCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = HyperOsTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 5.dp)
                                .elasticValuePop(parkedCount)
                        ) {
                            Text(
                                text = "$parkedCount",
                                style = HyperOsTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = HyperOsTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            showOverflowMenu = true
                        },
                        modifier = Modifier.minTouchTarget().testTag("top_bar_more_btn")
                    ) {
                        Icon(
                            StorePointIcons.MoreVertical,
                            contentDescription = "More Actions",
                            tint = HyperOsTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (pendingPrintCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(8.dp)
                                .background(HyperOsTheme.colorScheme.error, CircleShape)
                                .elasticValuePop(pendingPrintCount)
                        )
                    }
                    MiuixDropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        MiuixDropdownMenuItem(
                            text = "Returns & Refunds",
                            leadingIcon = StorePointIcons.ReturnOrder,
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onReturns()
                            },
                            modifier = Modifier.testTag("top_bar_return_btn")
                        )
                        MiuixDropdownMenuItem(
                            text = if (pendingPrintCount > 0) "Print Queue ($pendingPrintCount)" else "Print Queue",
                            leadingIcon = StorePointIcons.Print,
                            tint = if (pendingPrintCount > 0) HyperOsTheme.colorScheme.error else HyperOsTheme.colorScheme.onSurface,
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onPrintQueue()
                            },
                            modifier = Modifier.testTag("top_bar_print_queue_btn")
                        )
                        MiuixDropdownMenuItem(
                            text = "Terminal Apps",
                            leadingIcon = StorePointIcons.Grid,
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onTerminalApps()
                            },
                            modifier = Modifier.testTag("top_bar_terminal_apps_btn")
                        )
                        MiuixDropdownMenuItem(
                            text = "About StorePoint",
                            leadingIcon = StorePointIcons.Info,
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onAbout()
                            },
                            modifier = Modifier.testTag("top_bar_about_btn")
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.6.dp,
                color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
internal fun CashierDrawerContent(
    storeConfig: StoreConfig?,
    activeUser: User?,
    activeSession: CashierSession?,
    curr: String,
    isSensitiveDataVisible: Boolean,
    viewModel: StorePointViewModel,
    onCloseDrawer: () -> Unit,
    onFastCashierSwitch: () -> Unit,
    onCashInOut: () -> Unit,
    onSukiTab: () -> Unit,
    onXReading: () -> Unit,
    onReceiptHistory: () -> Unit,
    onReturns: () -> Unit,
    onBulkProduction: () -> Unit,
    onCallAdmin: () -> Unit,
    onAdminDashboardNavigate: () -> Unit,
    onRequestShiftClose: () -> Unit,
    onRequestLogout: () -> Unit,
    onShowAbout: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val roles = expressiveColors()
    val isShiftActive = activeSession != null
    val isAdmin = activeUser?.role?.equals("ADMIN", ignoreCase = true) == true
    val isPhilippinesRegion = storeConfig?.countryCode?.equals(RegionCatalog.COUNTRY_PH, ignoreCase = true) ?: true

    Surface(
        color = HyperOsTheme.colorScheme.background,
        shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .widthIn(max = 328.dp)
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Fixed Top Header: store title + live semantic shift status + close button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = storeConfig?.storeName ?: "StorePoint POS",
                            style = ExpressiveType.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = HyperOsTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(
                                        color = if (isShiftActive) roles.success else HyperOsTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                text = if (isShiftActive) "Shift active" else "No active shift",
                                style = ExpressiveType.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isShiftActive) roles.success else HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { tactile.perform(TactileHapticRole.Tap); onCloseDrawer() },
                        modifier = Modifier.minTouchTarget()
                    ) {
                        Icon(
                            imageVector = StorePointIcons.Close,
                            contentDescription = "Close sidebar",
                            tint = HyperOsTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Compact active cashier profile card
                Surface(
                    shape = HyperOsSquircleShape(18.dp),
                    color = HyperOsTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            color = HyperOsTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = StorePointIcons.UserRound,
                                    contentDescription = null,
                                    tint = HyperOsTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = activeUser?.username ?: "Cashier",
                                style = ExpressiveType.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeUser?.role ?: "CASHIER",
                                style = ExpressiveType.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HyperOsTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            onClick = { tactile.perform(TactileHapticRole.Tap); onFastCashierSwitch() },
                            shape = CircleShape,
                            color = HyperOsTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .minTouchTarget()
                                .testTag("switch_cashier_btn")
                        ) {
                            Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    StorePointIcons.Refresh,
                                    contentDescription = "Fast Cashier Switch",
                                    tint = HyperOsTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            HeroDivider(thickness = 0.75.dp, color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Scrollable Grouped Navigation Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .hyperOsOverscrollVertical()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                activeSession?.let { session ->
                    DrawerSectionLabel("DRAWER BALANCES", topPadding = 2.dp)
                    CashierDrawerBalancesCard(
                        session = session,
                        storeConfig = storeConfig,
                        curr = curr,
                        isSensitiveDataVisible = isSensitiveDataVisible,
                        viewModel = viewModel,
                        onCashInOut = onCashInOut
                    )
                    Spacer(Modifier.height(6.dp))
                }

                DrawerSectionLabel("TRANSACTIONS", topPadding = if (isShiftActive) 6.dp else 2.dp)
                DrawerNavRow(
                    icon = StorePointIcons.ReceiptText,
                    label = "Receipt History",
                    tag = "drawer_receipt_history",
                    tone = HyperOsBadgeTone.Teal,
                    onClick = { onCloseDrawer(); onReceiptHistory() }
                )
                DrawerNavRow(
                    icon = StorePointIcons.ReturnOrder,
                    label = "Returns & Refunds",
                    tag = "drawer_returns_refunds",
                    tone = HyperOsBadgeTone.Coral,
                    onClick = { onCloseDrawer(); onReturns() }
                )
                DrawerNavRow(
                    icon = StorePointIcons.BookOpen,
                    label = RegionCatalog.creditDrawerLabel(isPhilippinesRegion),
                    tag = "drawer_suki_tab",
                    tone = HyperOsBadgeTone.Amber,
                    onClick = { onCloseDrawer(); onSukiTab() }
                )

                DrawerSectionLabel("DRAWER & OPERATIONS")
                DrawerNavRow(
                    icon = StorePointIcons.Wallet,
                    label = "Cash In / Out",
                    tag = "drawer_cash_in_out",
                    tone = HyperOsBadgeTone.Emerald,
                    onClick = { onCloseDrawer(); onCashInOut() }
                )
                DrawerNavRow(
                    icon = StorePointIcons.ChartColumn,
                    label = "Mid-Shift X-Reading",
                    tag = "drawer_x_reading",
                    tone = HyperOsBadgeTone.Indigo,
                    onClick = { onCloseDrawer(); onXReading() }
                )
                DrawerNavRow(
                    icon = StorePointIcons.Factory,
                    label = "Bulk Repackaging",
                    tag = "drawer_bulk_production",
                    tone = HyperOsBadgeTone.Violet,
                    onClick = { onCloseDrawer(); onBulkProduction() }
                )

                DrawerSectionLabel("STAFF & ACCESS")
                DrawerNavRow(
                    icon = StorePointIcons.Refresh,
                    label = "Switch Cashier",
                    tag = "drawer_switch_cashier",
                    tone = HyperOsBadgeTone.Slate,
                    onClick = { onCloseDrawer(); onFastCashierSwitch() }
                )
                if (!isAdmin) {
                    DrawerNavRow(
                        icon = StorePointIcons.ShieldAlert,
                        label = "Call Admin",
                        tag = "drawer_call_admin",
                        tone = HyperOsBadgeTone.Amber,
                        badgeText = "HELP",
                        badgeContainer = HyperOsTheme.colorScheme.tertiaryContainer,
                        badgeContent = HyperOsTheme.colorScheme.onTertiaryContainer,
                        onClick = { onCloseDrawer(); onCallAdmin() }
                    )
                }
                if (isAdmin) {
                    DrawerNavRow(
                        icon = StorePointIcons.Dashboard,
                        label = "Admin Dashboard",
                        tag = "drawer_admin_dashboard",
                        tone = HyperOsBadgeTone.Blue,
                        onClick = { onCloseDrawer(); onAdminDashboardNavigate() }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            // Pinned Bottom Action Footer (always accessible without scrolling)
            HeroDivider(thickness = 0.75.dp, color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HyperOsTheme.colorScheme.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroButton(
                        onClick = {
                            onCloseDrawer()
                            if (activeSession != null) {
                                onRequestShiftClose()
                            } else {
                                Toast.makeText(context, "No active shift running. Start a shift first.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_end_shift_btn"),
                        text = "End Shift",
                        icon = StorePointIcons.ChartColumn,
                        color = HeroColor.Danger,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Md,
                        enabled = activeSession != null
                    )
                    HeroButton(
                        onClick = { onCloseDrawer(); onRequestLogout() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_logout_btn"),
                        text = "Log Out",
                        icon = StorePointIcons.LogOut,
                        color = HeroColor.Default,
                        variant = HeroButtonVariant.Flat,
                        size = HeroSize.Md
                    )
                }
                Text(
                    text = "StorePoint v$APP_VERSION · @uznom",
                    style = HyperOsTheme.typography.labelSmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onCloseDrawer(); onShowAbout() }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String, topPadding: androidx.compose.ui.unit.Dp = 10.dp) {
    SmallTitle(
        text = text,
        insideMargin = androidx.compose.foundation.layout.PaddingValues(
            start = 10.dp,
            end = 10.dp,
            top = topPadding,
            bottom = 3.dp
        )
    )
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    tone: HyperOsBadgeTone = HyperOsBadgeTone.Blue,
    badgeText: String? = null,
    badgeContainer: Color = HyperOsTheme.colorScheme.primaryContainer,
    badgeContent: Color = HyperOsTheme.colorScheme.onPrimaryContainer
) {
    val tactile = rememberTactileFeedback()
    Surface(
        onClick = {
            tactile.perform(TactileHapticRole.Tap)
            onClick()
        },
        shape = HyperOsSquircleShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .minTouchTarget()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HyperOsIconBadge(
                icon = icon,
                tone = tone,
                size = 34.dp,
                iconSize = 17.dp,
                cornerRadius = 10.dp
            )
            Text(
                text = label,
                style = HyperOsTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = HyperOsTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badgeText != null) {
                Surface(shape = CircleShape, color = badgeContainer) {
                    Text(
                        text = badgeText,
                        style = HyperOsTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        ),
                        color = badgeContent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = StorePointIcons.ChevronRight,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
