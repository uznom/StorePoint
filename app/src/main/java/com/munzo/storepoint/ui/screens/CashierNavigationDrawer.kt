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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.APP_VERSION

@OptIn(ExperimentalMaterial3Api::class)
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

    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        if (isKioskActive) {
            KioskStatusBar(viewModel = viewModel)
        }
        TopAppBar(
            windowInsets = if (isKioskActive) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
            navigationIcon = {
                IconButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onOpenDrawer()
                    },
                    modifier = Modifier.testTag("hamburger_menu_button")
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Open Sidebar Navigation")
                }
            },
            title = {
                Column {
                    Text(
                        text = storeName,
                        style = com.munzo.storepoint.ui.theme.ExpressiveType.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeUser?.username ?: "Cashier",
                        style = com.munzo.storepoint.ui.theme.ExpressiveType.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            actions = {
                if (activeUser?.role?.equals("ADMIN", ignoreCase = true) == true && onAdminDashboardNavigate != null) {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onAdminDashboardNavigate()
                        },
                        modifier = Modifier.testTag("top_bar_dashboard_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (lowStockAlertCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.elasticValuePop(lowStockAlertCount)
                                    ) {
                                        Text(if (lowStockAlertCount > 99) "99+" else "$lowStockAlertCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dashboard,
                                contentDescription = "Main Dashboard ($lowStockAlertCount low stock alerts)",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else if (activeUser?.role?.equals("ADMIN", ignoreCase = true) != true) {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onCallAdmin()
                        },
                        modifier = Modifier.testTag("top_bar_call_admin_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Call Admin / Supervisor Assistance",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                IconButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onParked()
                    },
                    modifier = Modifier.testTag("parked_sidebar_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (parkedCount > 0) {
                                Badge(modifier = Modifier.elasticValuePop(parkedCount)) {
                                    Text("$parkedCount")
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.HourglassEmpty, contentDescription = "Held Transactions ($parkedCount)")
                    }
                }
                Box {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            showOverflowMenu = true
                        },
                        modifier = Modifier.testTag("top_bar_more_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (pendingPrintCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.elasticValuePop(pendingPrintCount)
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Actions")
                        }
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Returns & Refunds") },
                            leadingIcon = { Icon(Icons.Default.AssignmentReturn, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onReturns()
                            },
                            modifier = Modifier.testTag("top_bar_return_btn")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(if (pendingPrintCount > 0) "Print Queue ($pendingPrintCount)" else "Print Queue")
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Print,
                                    contentDescription = null,
                                    tint = if (pendingPrintCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onPrintQueue()
                            },
                            modifier = Modifier.testTag("top_bar_print_queue_btn")
                        )
                        DropdownMenuItem(
                            text = { Text("Terminal Apps") },
                            leadingIcon = { Icon(Icons.Default.Apps, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onTerminalApps()
                            },
                            modifier = Modifier.testTag("top_bar_terminal_apps_btn")
                        )
                        DropdownMenuItem(
                            text = { Text("About StorePoint") },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onAbout()
                            },
                            modifier = Modifier.testTag("top_bar_about_btn")
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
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

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .widthIn(max = 328.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                            color = MaterialTheme.colorScheme.onSurface,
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
                                        color = if (isShiftActive) roles.success else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                text = if (isShiftActive) "Shift active" else "No active shift",
                                style = ExpressiveType.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isShiftActive) roles.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { tactile.perform(TactileHapticRole.Tap); onCloseDrawer() }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close sidebar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Compact active cashier profile card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = activeUser?.username ?: "Cashier",
                                style = ExpressiveType.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeUser?.role ?: "CASHIER",
                                style = ExpressiveType.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { tactile.perform(TactileHapticRole.Tap); onFastCashierSwitch() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("switch_cashier_btn")
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = "Fast Cashier Switch", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            HeroDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Scrollable Grouped Navigation Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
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
                    icon = Icons.Default.ReceiptLong,
                    label = "Receipt History",
                    tag = "drawer_receipt_history",
                    onClick = { onCloseDrawer(); onReceiptHistory() }
                )
                DrawerNavRow(
                    icon = Icons.Default.AssignmentReturn,
                    label = "Returns & Refunds",
                    tag = "drawer_returns_refunds",
                    onClick = { onCloseDrawer(); onReturns() }
                )
                DrawerNavRow(
                    icon = Icons.Default.MenuBook,
                    label = RegionCatalog.creditDrawerLabel(isPhilippinesRegion),
                    tag = "drawer_suki_tab",
                    onClick = { onCloseDrawer(); onSukiTab() }
                )

                DrawerSectionLabel("DRAWER & OPERATIONS")
                DrawerNavRow(
                    icon = Icons.Default.PointOfSale,
                    label = "Cash In / Out",
                    tag = "drawer_cash_in_out",
                    onClick = { onCloseDrawer(); onCashInOut() }
                )
                DrawerNavRow(
                    icon = Icons.Default.Assessment,
                    label = "Mid-Shift X-Reading",
                    tag = "drawer_x_reading",
                    onClick = { onCloseDrawer(); onXReading() }
                )
                DrawerNavRow(
                    icon = Icons.Default.Transform,
                    label = "Bulk Repackaging",
                    tag = "drawer_bulk_production",
                    onClick = { onCloseDrawer(); onBulkProduction() }
                )

                DrawerSectionLabel("STAFF & ACCESS")
                DrawerNavRow(
                    icon = Icons.Default.SwapHoriz,
                    label = "Switch Cashier",
                    tag = "drawer_switch_cashier",
                    onClick = { onCloseDrawer(); onFastCashierSwitch() }
                )
                if (!isAdmin) {
                    DrawerNavRow(
                        icon = Icons.Default.AdminPanelSettings,
                        label = "Call Admin",
                        tag = "drawer_call_admin",
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        iconBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        badgeText = "HELP",
                        badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        badgeContent = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { onCloseDrawer(); onCallAdmin() }
                    )
                }
                if (isAdmin) {
                    DrawerNavRow(
                        icon = Icons.Default.Dashboard,
                        label = "Admin Dashboard",
                        tag = "drawer_admin_dashboard",
                        onClick = { onCloseDrawer(); onAdminDashboardNavigate() }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            // Pinned Bottom Action Footer (always accessible without scrolling)
            HeroDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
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
                        icon = Icons.Default.Assessment,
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
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        color = HeroColor.Default,
                        variant = HeroButtonVariant.Bordered,
                        size = HeroSize.Md
                    )
                }
                Text(
                    text = "StorePoint v$APP_VERSION · @uznom",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    Text(
        text = text,
        style = ExpressiveType.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 10.dp, top = topPadding, bottom = 3.dp)
    )
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconBg: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    badgeText: String? = null,
    badgeContainer: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeContent: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val tactile = rememberTactileFeedback()
    Surface(
        onClick = {
            tactile.perform(TactileHapticRole.Tap)
            onClick()
        },
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconBg,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badgeText != null) {
                Surface(shape = CircleShape, color = badgeContainer) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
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
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
