package com.munzo.storepoint.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.KioskStatusBar
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveModalBottomSheet
import com.munzo.storepoint.ui.layout.AdminNavMode
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveShapeKind
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.rememberExpressiveShape
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.springStretchPress

import androidx.compose.material3.HorizontalDivider

internal enum class AdminNavSection(val title: String) {
    OVERVIEW("SALES & OVERVIEW"),
    INVENTORY("INVENTORY & SUPPLY"),
    OPERATIONS("SHIFTS & ACCOUNTS"),
    SYSTEM("TERMINAL & SYSTEM")
}

internal data class AdminTabDestination(
    val id: String,
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val section: AdminNavSection
)

internal fun adminTabDestinations(isPhilippines: Boolean): List<AdminTabDestination> = listOf(
    // First 4 remain primary bottom-bar destinations on compact screens (Hick's Law)
    AdminTabDestination("dashboard", "Main Dashboard", "Dashboard", Icons.Default.Dashboard, AdminNavSection.OVERVIEW),
    AdminTabDestination("analytics", "Analytics", "Analytics", Icons.Default.Assessment, AdminNavSection.OVERVIEW),
    AdminTabDestination("products", "Catalog Inventory", "Catalog", Icons.Default.Inventory, AdminNavSection.INVENTORY),
    AdminTabDestination("receipts", "Receipt History", "Receipts", Icons.Default.ReceiptLong, AdminNavSection.OVERVIEW),
    AdminTabDestination("movements", "Stock Audit Log", "Stock Log", Icons.Default.History, AdminNavSection.INVENTORY),
    AdminTabDestination("audits", "Shifts & Returns", "Shifts", Icons.Default.FactCheck, AdminNavSection.OPERATIONS),
    AdminTabDestination(
        id = "suki",
        label = com.munzo.storepoint.data.RegionCatalog.creditAdminLabel(isPhilippines),
        shortLabel = com.munzo.storepoint.data.RegionCatalog.creditShortLabel(isPhilippines),
        icon = Icons.Default.MenuBook,
        section = AdminNavSection.OPERATIONS
    ),
    AdminTabDestination("suppliers", "Suppliers & POs", "Suppliers", Icons.Default.LocalShipping, AdminNavSection.INVENTORY),
    AdminTabDestination("categories", "Categories", "Categories", Icons.Default.Category, AdminNavSection.INVENTORY),
    AdminTabDestination("users", "Staff Accounts", "Staff", Icons.Default.People, AdminNavSection.SYSTEM),
    AdminTabDestination("calendar", "Payment Calendar", "Calendar", Icons.Default.CalendarMonth, AdminNavSection.OPERATIONS),
    AdminTabDestination("security", "Settings & Security", "Settings", Icons.Default.Security, AdminNavSection.SYSTEM),
    AdminTabDestination("about", "About Information", "About", Icons.Default.Info, AdminNavSection.SYSTEM)
)

internal val ADMIN_TAB_DESTINATIONS: List<AdminTabDestination> = adminTabDestinations(isPhilippines = true)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminTopAppBar(
    viewModel: StorePointViewModel,
    isKioskActive: Boolean,
    onBackToPOS: () -> Unit,
    onNavigateToInventoryPortal: (() -> Unit)?,
    onOpenBulkProduction: () -> Unit,
    onExportReportPdf: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    var showOverflowMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        if (isKioskActive) {
            KioskStatusBar(viewModel = viewModel)
        }
        TopAppBar(
            windowInsets = if (isKioskActive) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
            title = {
                Text(
                    text = "Admin Center",
                    style = ExpressiveType.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onBackToPOS()
                    },
                    modifier = Modifier.testTag("admin_back_to_pos_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "POS Register")
                }
            },
            actions = {
                if (onNavigateToInventoryPortal != null) {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onNavigateToInventoryPortal()
                        },
                        modifier = Modifier.testTag("admin_open_inventory_portal_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Inventory Portal",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            showOverflowMenu = true
                        },
                        modifier = Modifier.testTag("admin_top_bar_more_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More Admin Actions"
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Bulk Production") },
                            leadingIcon = { Icon(Icons.Default.PrecisionManufacturing, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onOpenBulkProduction()
                            },
                            modifier = Modifier.testTag("admin_open_production_btn")
                        )
                        DropdownMenuItem(
                            text = { Text("Export Audit PDF") },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onExportReportPdf()
                            },
                            modifier = Modifier.testTag("export_report_button")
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
internal fun AdminCompactBottomBar(
    tabs: List<AdminTabDestination>,
    activeTab: String,
    lowStockAlertCount: Int = 0,
    onSelectTab: (String) -> Unit,
    onOpenMore: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val primaryTabs = tabs.take(4)
    val moreTabs = tabs.drop(4)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp
    ) {
        NavigationBar(
            modifier = Modifier.fillMaxWidth(),
            containerColor = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            val itemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            primaryTabs.forEach { tab ->
                val isSelected = activeTab == tab.id
                NavigationBarItem(
                    selected = isSelected,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onSelectTab(tab.id)
                    },
                    colors = itemColors,
                    icon = {
                        if (tab.id == "dashboard" && lowStockAlertCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.elasticValuePop(lowStockAlertCount)
                                    ) {
                                        Text(if (lowStockAlertCount > 99) "99+" else "$lowStockAlertCount")
                                    }
                                }
                            ) {
                                Icon(tab.icon, contentDescription = tab.label)
                            }
                        } else {
                            Icon(tab.icon, contentDescription = tab.label)
                        }
                    },
                    label = {
                        Text(
                            tab.shortLabel,
                            style = if (isSelected) ExpressiveType.labelSmall else MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("tab_${tab.id}")
                )
            }
            val moreSelected = moreTabs.any { it.id == activeTab }
            NavigationBarItem(
                selected = moreSelected,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenMore()
                },
                colors = itemColors,
                icon = {
                    BadgedBox(
                        badge = {
                            if (moreSelected) {
                                Badge { Text("•") }
                            }
                        }
                    ) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = "More sections")
                    }
                },
                label = {
                    Text(
                        "More",
                        style = if (moreSelected) ExpressiveType.labelSmall else MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                modifier = Modifier.testTag("admin_bottom_more_btn")
            )
        }
    }
}

/**
 * Material 3 1.5.0 Expressive collapsible Wide Navigation Rail with spring width animation,
 * pill-shaped active indicators, and zero-border tonal container depth.
 */
@Composable
internal fun AdminSideNavigationRail(
    navMode: AdminNavMode,
    tabs: List<AdminTabDestination>,
    activeTab: String,
    lowStockAlertCount: Int = 0,
    onSelectTab: (String) -> Unit
) {
    val tactile = rememberTactileFeedback()
    val reduceMotion = LocalReduceMotion.current
    var isExpanded by remember(navMode) { mutableStateOf(navMode == AdminNavMode.LabeledRail) }
    val railWidth by animateDpAsState(
        targetValue = if (isExpanded) 236.dp else 88.dp,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial(),
        label = "wideRailWidth"
    )

    Surface(
        modifier = Modifier
            .width(railWidth)
            .fillMaxHeight(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = if (isExpanded) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isExpanded) Arrangement.SpaceBetween else Arrangement.Center
            ) {
                if (isExpanded) {
                    Text(
                        text = "ADMIN MENU",
                        style = ExpressiveType.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        isExpanded = !isExpanded
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("admin_rail_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Menu,
                        contentDescription = if (isExpanded) "Collapse navigation rail" else "Expand navigation rail"
                    )
                }
            }

            val groupedSections = remember(tabs) {
                AdminNavSection.entries.mapNotNull { section ->
                    val sectionTabs = tabs.filter { it.section == section }
                    if (sectionTabs.isEmpty()) null else section to sectionTabs
                }
            }

            groupedSections.forEachIndexed { sectionIndex, (section, sectionTabs) ->
                if (isExpanded) {
                    Text(
                        text = section.title,
                        style = ExpressiveType.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            start = 12.dp,
                            top = if (sectionIndex == 0) 6.dp else 12.dp,
                            bottom = 2.dp
                        )
                    )
                } else if (sectionIndex > 0) {
                    HorizontalDivider(
                        modifier = Modifier
                            .width(36.dp)
                            .padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                }

                sectionTabs.forEach { tab ->
                    val selected = activeTab == tab.id
                    val interactionSource = remember { MutableInteractionSource() }
                    if (isExpanded) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .springStretchPress(interactionSource = interactionSource)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = {
                                        tactile.perform(TactileHapticRole.Tap)
                                        onSelectTab(tab.id)
                                    }
                                )
                                .testTag("tab_${tab.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tab.label,
                                    style = if (selected) ExpressiveType.labelLarge else MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (tab.id == "dashboard" && lowStockAlertCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.elasticValuePop(lowStockAlertCount)
                                    ) {
                                        Text(if (lowStockAlertCount > 99) "99+" else "$lowStockAlertCount")
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .springStretchPress(interactionSource = interactionSource)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = {
                                        tactile.perform(TactileHapticRole.Tap)
                                        onSelectTab(tab.id)
                                    }
                                )
                                .padding(vertical = 4.dp)
                                .testTag("tab_${tab.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (tab.id == "dashboard" && lowStockAlertCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    contentColor = MaterialTheme.colorScheme.onError,
                                                    modifier = Modifier.elasticValuePop(lowStockAlertCount)
                                                ) {
                                                    Text(if (lowStockAlertCount > 99) "99+" else "$lowStockAlertCount")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = tab.shortLabel,
                                style = if (selected) ExpressiveType.labelSmall else MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun AdminMoreNavigationSheet(
    moreTabs: List<AdminTabDestination>,
    activeTab: String,
    onSelectTab: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tactile = rememberTactileFeedback()

    ExpressiveModalBottomSheet(
        onDismissRequest = onDismiss,
        title = "More Admin Tools",
        subtitle = "Jump directly to any back-office module",
        icon = Icons.Default.Dashboard,
        scrollable = true
    ) {
        val groupedMoreTabs = remember(moreTabs) {
            AdminNavSection.entries.mapNotNull { section ->
                val sectionTabs = moreTabs.filter { it.section == section }
                if (sectionTabs.isEmpty()) null else section to sectionTabs
            }
        }
        groupedMoreTabs.forEachIndexed { sectionIndex, (section, sectionTabs) ->
            Text(
                text = section.title,
                style = ExpressiveType.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = 4.dp,
                    top = if (sectionIndex == 0) 2.dp else 8.dp,
                    bottom = 2.dp
                )
            )
            sectionTabs.forEach { tab ->
                val selected = activeTab == tab.id
                Surface(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onSelectTab(tab.id)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("admin_more_tab_${tab.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tab.label,
                            style = if (selected) ExpressiveType.titleSmall else MaterialTheme.typography.bodyLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
