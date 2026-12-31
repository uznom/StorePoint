package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.munzo.storepoint.data.InventoryMovementEntity
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.LazyPaginationFooter
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberOffThreadFilteredList
import com.munzo.storepoint.ui.components.rememberPaginatedList
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StockMovementFilter(val label: String) {
    ALL("All"),
    SALE("Sales"),
    RESTOCK("Restocks"),
    REPACK("Repackaging"),
    ADJUSTMENT("Adjustments")
}

object StockMovementAuditFilter {
    fun filter(
        movements: List<InventoryMovementEntity>,
        query: String,
        typeFilter: StockMovementFilter
    ): List<InventoryMovementEntity> {
        val trimmed = query.trim().lowercase()
        return movements
            .asSequence()
            .filter { mv ->
                val type = mv.movementType.uppercase()
                when (typeFilter) {
                    StockMovementFilter.ALL -> true
                    StockMovementFilter.SALE -> type.contains("SALE")
                    StockMovementFilter.RESTOCK -> type.contains("RESTOCK") || type.contains("RECEIVE")
                    StockMovementFilter.REPACK -> type.contains("REPACK") || type.contains("BOM")
                    StockMovementFilter.ADJUSTMENT -> type.contains("ADJUST") || type.contains("AUDIT") || type.contains("RETURN")
                }
            }
            .filter { mv ->
                trimmed.isEmpty() ||
                    mv.productName.lowercase().contains(trimmed) ||
                    mv.actorUsername.lowercase().contains(trimmed) ||
                    mv.reference.lowercase().contains(trimmed) ||
                    mv.notes.lowercase().contains(trimmed)
            }
            .sortedByDescending { it.timestamp }
            .toList()
    }
}

/**
 * Full searchable Inventory Movement Audit Ledger for Admin Dashboard.
 */
@Composable
fun InventoryMovementAuditTab(
    viewModel: StorePointViewModel,
    modifier: Modifier = Modifier
) {
    val tactile = rememberTactileFeedback()
    val movements by viewModel.allInventoryMovements.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(StockMovementFilter.ALL) }

    val filtered = rememberOffThreadFilteredList(
        source = movements,
        query = searchQuery,
        selectedFilter
    ) { list, q ->
        StockMovementAuditFilter.filter(list, q, selectedFilter)
    }
    val listState = rememberLazyListState()
    val paginatedWindow = rememberPaginatedList(
        items = filtered,
        listState = listState,
        resetKey = Pair(searchQuery, selectedFilter)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("stock_movement_audit_root"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.stock_audit_log_title),
                style = HyperOsTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = HyperOsTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.stock_audit_log_subtitle),
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )
        }

        HeroInput(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search product, staff, or reference") },
            placeholder = { Text("e.g. Rice, admin, PO-102") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.minTouchTarget()
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stock_audit_search_input"),
            shape = HeroUITheme.radius.md
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .hyperOsOverscrollHorizontal()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StockMovementFilter.entries.forEach { filter ->
                HeroFilterChip(
                    selected = selectedFilter == filter,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        selectedFilter = filter
                    },
                    label = { Text(filter.label, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("stock_audit_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = HyperOsTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "No stock movements recorded yet",
                        style = HyperOsTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sales, restocks, purchase receipts, and repackaging runs will appear here automatically.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .hyperOsOverscrollVertical(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = paginatedWindow.visibleItems,
                    key = { it.id },
                    contentType = { "stock_movement_row" }
                ) { mv ->
                    StockMovementRowCard(movement = mv)
                }
                if (paginatedWindow.hasMore) {
                    item(key = "stock_movement_pagination_footer", contentType = "pagination_footer") {
                        LazyPaginationFooter(
                            shownCount = paginatedWindow.visibleItems.size,
                            totalCount = paginatedWindow.totalCount,
                            onLoadMore = paginatedWindow.onLoadMore
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StockMovementRowCard(movement: InventoryMovementEntity) {
    val isPositive = movement.quantityDelta >= 0.0
    val deltaText = buildString {
        if (isPositive) append("+")
        val asLong = movement.quantityDelta.toLong()
        if (movement.quantityDelta == asLong.toDouble()) append(asLong) else append(String.format(Locale.US, "%.2f", movement.quantityDelta))
    }
    val currentLocale = LocalLocale.current.platformLocale
    val formattedDate = remember(movement.timestamp, currentLocale) {
        SimpleDateFormat("MMM dd, yyyy · hh:mm a", currentLocale).format(Date(movement.timestamp))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_movement_row_${movement.id}"),
        shape = ExpressiveLargeIncreasedShape,
        color = HyperOsTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = movement.productName,
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                HeroChip(
                    text = deltaText,
                    color = if (isPositive) HeroColor.Success else HeroColor.Danger,
                    variant = HeroChipVariant.Flat
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroChip(
                    text = movement.movementType.replace('_', ' '),
                    color = HeroColor.Primary,
                    variant = HeroChipVariant.Flat
                )
                Text(
                    text = "Stock: ${movement.stockBefore} → ${movement.stockAfter}",
                    style = HyperOsTheme.typography.labelMedium.tabular,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "$formattedDate · @${movement.actorUsername}" +
                    if (movement.reference.isNotBlank()) " · Ref: ${movement.reference}" else "",
                style = HyperOsTheme.typography.labelSmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (movement.notes.isNotBlank()) {
                Text(
                    text = movement.notes,
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
