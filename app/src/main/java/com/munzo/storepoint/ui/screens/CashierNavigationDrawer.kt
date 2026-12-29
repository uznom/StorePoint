package com.munzo.storepoint.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.ExitToApp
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
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.User
import com.munzo.storepoint.ui.KioskStatusBar
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.theme.ExpressiveButtonShape
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.expressiveGlassCard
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

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .widthIn(max = 328.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Drawer Header
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = storeConfig?.storeName ?: "StorePoint POS",
                    style = com.munzo.storepoint.ui.theme.ExpressiveType.titleMedium,
                    letterSpacing = (-0.2).sp
                )
                Text(
                    text = "Secure Cashier Drawer",
                    style = com.munzo.storepoint.ui.theme.ExpressiveType.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HeroDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Text(
                text = "ACTIVE CASHIER PROFILE",
                style = com.munzo.storepoint.ui.theme.ExpressiveType.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 0.6.sp
            )

            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeUser?.username ?: "Cashier",
                            style = com.munzo.storepoint.ui.theme.ExpressiveType.titleSmall
                        )
                        Text(
                            text = activeUser?.role ?: "CASHIER",
                            style = com.munzo.storepoint.ui.theme.ExpressiveType.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onFastCashierSwitch,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("switch_cashier_btn")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Fast Cashier Switch", modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "SECURE CASH & DIGITAL BALANCES",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.outline,
                letterSpacing = 0.5.sp
            )

            activeSession?.let { session ->
                CashierDrawerBalancesCard(
                    session = session,
                    storeConfig = storeConfig,
                    curr = curr,
                    isSensitiveDataVisible = isSensitiveDataVisible,
                    viewModel = viewModel,
                    onCashInOut = onCashInOut
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HeroDivider()

            NavigationDrawerItem(
                icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                label = { Text("Receipt History & Reprint", fontWeight = FontWeight.SemiBold) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onReceiptHistory()
                },
                modifier = Modifier.testTag("drawer_receipt_history")
            )

            NavigationDrawerItem(
                icon = { Icon(Icons.Default.AssignmentReturn, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                label = { Text("Returns & Refunds", fontWeight = FontWeight.SemiBold) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onReturns()
                },
                modifier = Modifier.testTag("drawer_returns_refunds")
            )

            NavigationDrawerItem(
                icon = { Icon(Icons.Default.Transform, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                label = { Text("Bulk Repackaging (BOM)", fontWeight = FontWeight.SemiBold) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onBulkProduction()
                },
                modifier = Modifier.testTag("drawer_bulk_production")
            )

            NavigationDrawerItem(
                icon = { Icon(Icons.Default.PointOfSale, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                label = { Text("Cash In / Cash Out", fontWeight = FontWeight.SemiBold) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onCashInOut()
                },
                modifier = Modifier.testTag("drawer_cash_in_out")
            )

            val isPhilippinesRegion = storeConfig?.countryCode?.equals(com.munzo.storepoint.data.RegionCatalog.COUNTRY_PH, ignoreCase = true) ?: true
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                label = { Text(com.munzo.storepoint.data.RegionCatalog.creditDrawerLabel(isPhilippinesRegion), fontWeight = FontWeight.SemiBold) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onSukiTab()
                },
                modifier = Modifier.testTag("drawer_suki_tab")
            )

            NavigationDrawerItem(
                icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                label = { Text("Mid-Shift X-Reading", fontWeight = FontWeight.SemiBold) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onXReading()
                },
                modifier = Modifier.testTag("drawer_x_reading")
            )

            NavigationDrawerItem(
                icon = { Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                label = { Text("Switch Staff / Cashier", fontWeight = FontWeight.SemiBold) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onFastCashierSwitch()
                },
                modifier = Modifier.testTag("drawer_switch_cashier")
            )

            if (activeUser?.role?.equals("ADMIN", ignoreCase = true) != true) {
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Call Admin", fontWeight = FontWeight.Bold)
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.padding(start = 4.dp)
                            ) {
                                Text(
                                    text = "HELP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onCallAdmin()
                    },
                    modifier = Modifier.testTag("drawer_call_admin")
                )
            }

            if (activeUser?.role == "ADMIN") {
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                    label = { Text("Admin Dashboard") },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onAdminDashboardNavigate()
                    },
                    modifier = Modifier.testTag("drawer_admin_dashboard")
                )
            }

            HeroDivider(
                modifier = Modifier.padding(horizontal = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Shift Session",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = CircleShape,
                    color = if (activeSession != null) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = if (activeSession != null) "SHIFT ACTIVE" else "NO ACTIVE SHIFT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        ),
                        color = if (activeSession != null) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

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
                    .fillMaxWidth()
                    .testTag("drawer_end_shift_btn"),
                text = "End of Day Close Shift",
                icon = Icons.Default.Assessment,
                color = HeroColor.Danger,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Md,
                enabled = activeSession != null
            )

            HeroButton(
                onClick = {
                    onCloseDrawer()
                    onRequestLogout()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_logout_btn"),
                text = "Log Out Terminal",
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                color = HeroColor.Default,
                variant = HeroButtonVariant.Bordered,
                size = HeroSize.Md
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "StorePoint POS Terminal v$APP_VERSION",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                text = "Developed by uznom (GitHub: @uznom)",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
                    .clickable {
                        onCloseDrawer()
                        onShowAbout()
                    }
            )
        }
    }
}
