package com.munzo.storepoint.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.ui.KioskStatusBar
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveModalBottomSheet
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.MiuixDropdownMenuItem
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.layout.AdminNavMode
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsBadgeTone
import com.munzo.storepoint.ui.theme.HyperOsIconBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.springStretchPress
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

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
    val section: AdminNavSection,
    val tone: HyperOsBadgeTone = HyperOsBadgeTone.Blue
)

internal fun adminTabDestinations(isPhilippines: Boolean): List<AdminTabDestination> = listOf(
    AdminTabDestination("dashboard", "Main Dashboard", "Dashboard", StorePointIcons.Dashboard, AdminNavSection.OVERVIEW, HyperOsBadgeTone.Blue),
    AdminTabDestination("analytics", "Analytics", "Analytics", StorePointIcons.ChartIncreasing, AdminNavSection.OVERVIEW, HyperOsBadgeTone.Indigo),
    AdminTabDestination("products", "Catalog Inventory", "Catalog", StorePointIcons.Package, AdminNavSection.INVENTORY, HyperOsBadgeTone.Emerald),
    AdminTabDestination("receipts", "Receipt History", "Receipts", StorePointIcons.ReceiptText, AdminNavSection.OVERVIEW, HyperOsBadgeTone.Teal),
    AdminTabDestination("movements", "Stock Audit Log", "Stock Log", StorePointIcons.History, AdminNavSection.INVENTORY, HyperOsBadgeTone.Amber),
    AdminTabDestination("audits", "Shifts & Returns", "Shifts", StorePointIcons.ClipboardCheck, AdminNavSection.OPERATIONS, HyperOsBadgeTone.Violet),
    AdminTabDestination(
        id = "suki",
        label = RegionCatalog.creditAdminLabel(isPhilippines),
        shortLabel = RegionCatalog.creditShortLabel(isPhilippines),
        icon = StorePointIcons.BookOpen,
        section = AdminNavSection.OPERATIONS,
        tone = HyperOsBadgeTone.Amber
    ),
    AdminTabDestination("suppliers", "Suppliers & POs", "Suppliers", StorePointIcons.Truck, AdminNavSection.INVENTORY, HyperOsBadgeTone.Blue),
    AdminTabDestination("categories", "Categories", "Categories", StorePointIcons.Layers, AdminNavSection.INVENTORY, HyperOsBadgeTone.Indigo),
    AdminTabDestination("users", "Staff Accounts", "Staff", StorePointIcons.Users, AdminNavSection.SYSTEM, HyperOsBadgeTone.Teal),
    AdminTabDestination("calendar", "Payment Calendar", "Calendar", StorePointIcons.Calendar, AdminNavSection.OPERATIONS, HyperOsBadgeTone.Coral),
    AdminTabDestination("security", "Settings & Security", "Settings", StorePointIcons.ShieldCheck, AdminNavSection.SYSTEM, HyperOsBadgeTone.Slate),
    AdminTabDestination("about", "About Information", "About", StorePointIcons.Info, AdminNavSection.SYSTEM, HyperOsBadgeTone.Slate)
)

internal val ADMIN_TAB_DESTINATIONS: List<AdminTabDestination> = adminTabDestinations(isPhilippines = true)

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
    val colorScheme = HyperOsTheme.colorScheme
    var showOverflowMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isKioskActive) {
                KioskStatusBar(viewModel = viewModel)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isKioskActive) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars)
                    )
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onBackToPOS()
                    },
                    modifier = Modifier
                        .minTouchTarget()
                        .testTag("admin_back_to_pos_btn")
                ) {
                    Icon(
                        imageVector = StorePointIcons.ArrowLeft,
                        contentDescription = "POS Register",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(Modifier.width(4.dp))

                Text(
                    text = "Admin Center",
                    style = ExpressiveType.titleLarge,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (onNavigateToInventoryPortal != null) {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onNavigateToInventoryPortal()
                        },
                        modifier = Modifier
                            .minTouchTarget()
                            .testTag("admin_open_inventory_portal_btn")
                    ) {
                        Icon(
                            imageVector = StorePointIcons.PackageSearch,
                            contentDescription = "Inventory Portal",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            showOverflowMenu = true
                        },
                        modifier = Modifier
                            .minTouchTarget()
                            .testTag("admin_top_bar_more_btn")
                    ) {
                        Icon(
                            imageVector = StorePointIcons.MoreVertical,
                            contentDescription = "More Admin Actions",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    MiuixDropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        MiuixDropdownMenuItem(
                            text = "Bulk Production",
                            leadingIcon = StorePointIcons.Factory,
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onOpenBulkProduction()
                            },
                            modifier = Modifier.testTag("admin_open_production_btn")
                        )
                        MiuixDropdownMenuItem(
                            text = "Export Audit PDF",
                            leadingIcon = StorePointIcons.FileDown,
                            onClick = {
                                showOverflowMenu = false
                                tactile.perform(TactileHapticRole.Tap)
                                onExportReportPdf()
                            },
                            modifier = Modifier.testTag("export_report_button")
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        }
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
    val colorScheme = HyperOsTheme.colorScheme
    val primaryTabs = tabs.take(4)
    val moreTabs = tabs.drop(4)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(68.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                primaryTabs.forEach { tab ->
                    val isSelected = activeTab == tab.id
                    AdminBottomBarItem(
                        icon = tab.icon,
                        label = tab.shortLabel,
                        contentDescription = tab.label,
                        selected = isSelected,
                        badgeText = if (tab.id == "dashboard" && lowStockAlertCount > 0) {
                            if (lowStockAlertCount > 99) "99+" else "$lowStockAlertCount"
                        } else null,
                        badgePopKey = lowStockAlertCount,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onSelectTab(tab.id)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_${tab.id}")
                    )
                }

                val moreSelected = moreTabs.any { it.id == activeTab }
                AdminBottomBarItem(
                    icon = StorePointIcons.MoreHorizontal,
                    label = "More",
                    contentDescription = "More sections",
                    selected = moreSelected,
                    badgeText = if (moreSelected) "•" else null,
                    badgePopKey = moreSelected,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onOpenMore()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_bottom_more_btn")
                )
            }
        }
    }
}

@Composable
private fun AdminBottomBarItem(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    selected: Boolean,
    badgeText: String?,
    badgePopKey: Any,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = HyperOsTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = HyperOsSquircleShape(14.dp),
        color = Color.Transparent,
        modifier = modifier.minTouchTarget()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .width(52.dp)
                        .height(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            tint = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (badgeText != null) {
                    HyperOsCountBadge(
                        text = badgeText,
                        containerColor = if (badgeText == "•") colorScheme.primary else colorScheme.error,
                        contentColor = if (badgeText == "•") colorScheme.onPrimary else colorScheme.onError,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-6).dp, y = (-3).dp)
                            .elasticValuePop(badgePopKey)
                    )
                }
            }
            Text(
                text = label,
                style = if (selected) {
                    ExpressiveType.labelSmall.copy(fontWeight = FontWeight.Bold)
                } else {
                    HyperOsTheme.typography.labelSmall
                },
                color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HyperOsCountBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = HyperOsTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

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
    val colorScheme = HyperOsTheme.colorScheme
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
        color = colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .hyperOsOverscrollVertical()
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
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Surface(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        isExpanded = !isExpanded
                    },
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .minTouchTarget()
                        .testTag("admin_rail_toggle_btn")
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isExpanded) StorePointIcons.PanelClose else StorePointIcons.PanelOpen,
                            contentDescription = if (isExpanded) "Collapse navigation rail" else "Expand navigation rail",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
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
                    SmallTitle(
                        text = section.title,
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(
                            start = 12.dp,
                            end = 8.dp,
                            top = if (sectionIndex == 0) 6.dp else 14.dp,
                            bottom = 4.dp
                        )
                    )
                } else if (sectionIndex > 0) {
                    HorizontalDivider(
                        modifier = Modifier
                            .width(36.dp)
                            .padding(vertical = 4.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                }

                sectionTabs.forEach { tab ->
                    val selected = activeTab == tab.id
                    val interactionSource = remember { MutableInteractionSource() }
                    if (isExpanded) {
                        Surface(
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                onSelectTab(tab.id)
                            },
                            interactionSource = interactionSource,
                            shape = HyperOsSquircleShape(14.dp),
                            color = if (selected) colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minTouchTarget()
                                .springStretchPress(interactionSource = interactionSource)
                                .testTag("tab_${tab.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HyperOsIconBadge(
                                    icon = tab.icon,
                                    tone = tab.tone,
                                    containerColor = if (selected) colorScheme.primary else null,
                                    tint = if (selected) colorScheme.onPrimary else null,
                                    size = 32.dp,
                                    iconSize = 17.dp,
                                    cornerRadius = 10.dp,
                                    contentDescription = tab.label
                                )
                                Text(
                                    text = tab.label,
                                    style = if (selected) ExpressiveType.labelLarge else HyperOsTheme.typography.labelLarge,
                                    color = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (tab.id == "dashboard" && lowStockAlertCount > 0) {
                                    HyperOsCountBadge(
                                        text = if (lowStockAlertCount > 99) "99+" else "$lowStockAlertCount",
                                        containerColor = colorScheme.error,
                                        contentColor = colorScheme.onError,
                                        modifier = Modifier.elasticValuePop(lowStockAlertCount)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                onSelectTab(tab.id)
                            },
                            interactionSource = interactionSource,
                            shape = HyperOsSquircleShape(16.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minTouchTarget()
                                .springStretchPress(interactionSource = interactionSource)
                                .testTag("tab_${tab.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) colorScheme.primaryContainer else Color.Transparent,
                                        modifier = Modifier
                                            .width(56.dp)
                                            .height(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    if (tab.id == "dashboard" && lowStockAlertCount > 0) {
                                        HyperOsCountBadge(
                                            text = if (lowStockAlertCount > 99) "99+" else "$lowStockAlertCount",
                                            containerColor = colorScheme.error,
                                            contentColor = colorScheme.onError,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 4.dp, y = (-4).dp)
                                                .elasticValuePop(lowStockAlertCount)
                                        )
                                    }
                                }
                                Text(
                                    text = tab.shortLabel,
                                    style = if (selected) ExpressiveType.labelSmall else HyperOsTheme.typography.labelSmall,
                                    color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
    val colorScheme = HyperOsTheme.colorScheme

    ExpressiveModalBottomSheet(
        onDismissRequest = onDismiss,
        title = "More Admin Tools",
        subtitle = "Jump directly to any back-office module",
        icon = StorePointIcons.Dashboard,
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
                color = colorScheme.onSurfaceVariant,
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
                    shape = HyperOsSquircleShape(18.dp),
                    color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minTouchTarget()
                        .testTag("admin_more_tab_${tab.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HyperOsIconBadge(
                            icon = tab.icon,
                            tone = tab.tone,
                            containerColor = if (selected) colorScheme.primary else null,
                            tint = if (selected) colorScheme.onPrimary else null,
                            size = 38.dp,
                            iconSize = 19.dp,
                            cornerRadius = 11.dp,
                            contentDescription = tab.label
                        )
                        Text(
                            text = tab.label,
                            style = if (selected) ExpressiveType.titleSmall else HyperOsTheme.typography.bodyLarge,
                            color = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = StorePointIcons.ChevronRight,
                            contentDescription = null,
                            tint = if (selected) colorScheme.onPrimaryContainer.copy(alpha = 0.7f) else colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
