package com.munzo.storepoint.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.util.ActionTapGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/**
 * Pure domain logic for incremental list/grid windowing and scroll-threshold pagination.
 */
object LazyPaginationEngine {
    const val DEFAULT_PAGE_SIZE = 40
    const val PREFETCH_THRESHOLD = 8
    const val DEFAULT_SEARCH_DEBOUNCE_MS = 200L
    const val OFF_THREAD_FILTER_THRESHOLD = 0

    fun <T> sliceWindow(items: List<T>, currentLimit: Int): List<T> {
        if (items.isEmpty()) return emptyList()
        val safeLimit = currentLimit.coerceAtLeast(1)
        return if (items.size <= safeLimit) items else items.subList(0, safeLimit)
    }

    fun shouldLoadMore(
        lastVisibleIndex: Int,
        currentWindowSize: Int,
        totalItemCount: Int,
        prefetchThreshold: Int = PREFETCH_THRESHOLD
    ): Boolean {
        if (lastVisibleIndex < 0) return false
        if (currentWindowSize >= totalItemCount || totalItemCount <= 0) return false
        val triggerIndex = (currentWindowSize - prefetchThreshold).coerceAtLeast(0)
        return lastVisibleIndex >= triggerIndex
    }

    fun nextWindowLimit(
        currentLimit: Int,
        totalItemCount: Int,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Int {
        val step = pageSize.coerceAtLeast(1)
        val target = currentLimit.coerceAtLeast(step) + step
        return if (totalItemCount > 0) target.coerceAtMost(totalItemCount) else target
    }
}

@Stable
class PaginatedWindow<T>(
    val visibleItems: List<T>,
    val totalCount: Int,
    val hasMore: Boolean,
    val onLoadMore: () -> Unit
)

/**
 * Incrementally paginates [items] for a [LazyColumn] backed by [listState], automatically
 * expanding the window when scrolling within [LazyPaginationEngine.PREFETCH_THRESHOLD] items
 * of the bottom.
 */
@Composable
fun <T> rememberPaginatedList(
    items: List<T>,
    listState: LazyListState,
    pageSize: Int = LazyPaginationEngine.DEFAULT_PAGE_SIZE,
    resetKey: Any? = null
): PaginatedWindow<T> {
    var currentLimit by remember(resetKey, pageSize) {
        mutableIntStateOf(pageSize.coerceAtLeast(1))
    }

    val visibleItems = remember(items, currentLimit) {
        LazyPaginationEngine.sliceWindow(items, currentLimit)
    }

    LaunchedEffect(listState, items.size, currentLimit, pageSize) {
        if (visibleItems.size >= items.size) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        }
            .distinctUntilChanged()
            .collect { lastIndex ->
                if (LazyPaginationEngine.shouldLoadMore(lastIndex, visibleItems.size, items.size)) {
                    currentLimit = LazyPaginationEngine.nextWindowLimit(currentLimit, items.size, pageSize)
                }
            }
    }

    return remember(visibleItems, items.size, currentLimit, pageSize) {
        PaginatedWindow(
            visibleItems = visibleItems,
            totalCount = items.size,
            hasMore = visibleItems.size < items.size,
            onLoadMore = {
                currentLimit = LazyPaginationEngine.nextWindowLimit(currentLimit, items.size, pageSize)
            }
        )
    }
}

/**
 * Incrementally paginates [items] for a [LazyVerticalGrid] backed by [gridState], automatically
 * expanding the window when scrolling within [LazyPaginationEngine.PREFETCH_THRESHOLD] items
 * of the bottom.
 */
@Composable
fun <T> rememberPaginatedGrid(
    items: List<T>,
    gridState: LazyGridState,
    pageSize: Int = LazyPaginationEngine.DEFAULT_PAGE_SIZE,
    resetKey: Any? = null
): PaginatedWindow<T> {
    var currentLimit by remember(resetKey, pageSize) {
        mutableIntStateOf(pageSize.coerceAtLeast(1))
    }

    val visibleItems = remember(items, currentLimit) {
        LazyPaginationEngine.sliceWindow(items, currentLimit)
    }

    LaunchedEffect(gridState, items.size, currentLimit, pageSize) {
        if (visibleItems.size >= items.size) return@LaunchedEffect
        snapshotFlow {
            gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        }
            .distinctUntilChanged()
            .collect { lastIndex ->
                if (LazyPaginationEngine.shouldLoadMore(lastIndex, visibleItems.size, items.size)) {
                    currentLimit = LazyPaginationEngine.nextWindowLimit(currentLimit, items.size, pageSize)
                }
            }
    }

    return remember(visibleItems, items.size, currentLimit, pageSize) {
        PaginatedWindow(
            visibleItems = visibleItems,
            totalCount = items.size,
            hasMore = visibleItems.size < items.size,
            onLoadMore = {
                currentLimit = LazyPaginationEngine.nextWindowLimit(currentLimit, items.size, pageSize)
            }
        )
    }
}

/**
 * Debounces a search input string by [delayMs] (default 200ms) across all catalog sizes.
 * Clearing the query to blank emits immediately so reset feels instantaneous.
 */
@Composable
fun rememberDebouncedQuery(
    query: String,
    delayMs: Long = LazyPaginationEngine.DEFAULT_SEARCH_DEBOUNCE_MS
): String {
    var debounced by remember { mutableStateOf(query) }
    LaunchedEffect(query, delayMs) {
        if (query.isEmpty() || delayMs <= 0L) {
            debounced = query
        } else {
            delay(delayMs)
            debounced = query
        }
    }
    return debounced
}

/**
 * Remembers a double-tap [ActionTapGuard] scoped to the current composition.
 */
@Composable
fun rememberActionTapGuard(
    cooldownMs: Long = ActionTapGuard.DEFAULT_COOLDOWN_MS
): ActionTapGuard = remember(cooldownMs) { ActionTapGuard(cooldownMs) }

/**
 * Filters and sorts [source] off the main UI thread ([Dispatchers.Default]) with a uniform
 * 200ms debounce across **all** list sizes when [query] is non-empty.
 * Initial empty-query renders resolve synchronously so screens and tests never flash empty.
 */
@Composable
fun <T, R> rememberOffThreadFilteredList(
    source: List<T>,
    query: String,
    vararg extraKeys: Any?,
    debounceMs: Long = LazyPaginationEngine.DEFAULT_SEARCH_DEBOUNCE_MS,
    transform: (List<T>, String) -> List<R>
): List<R> {
    val emptyQueryResult = remember(source, *extraKeys) {
        if (query.isEmpty()) transform(source, "") else emptyList()
    }
    var filteredState by remember {
        mutableStateOf(if (query.isEmpty()) emptyQueryResult else transform(source, query))
    }

    LaunchedEffect(source, query, *extraKeys) {
        if (query.isEmpty()) {
            filteredState = emptyQueryResult
            return@LaunchedEffect
        }
        if (debounceMs > 0L) {
            delay(debounceMs)
        }
        val computed = withContext(Dispatchers.Default) {
            transform(source, query)
        }
        filteredState = computed
    }

    return if (query.isEmpty()) emptyQueryResult else filteredState
}

/**
 * Interactive footer pill rendered at the end of a paginated list or grid when more items remain.
 */
@Composable
fun LazyPaginationFooter(
    window: PaginatedWindow<*>,
    itemLabel: String = "items",
    modifier: Modifier = Modifier
) {
    LazyPaginationFooter(
        shownCount = window.visibleItems.size,
        totalCount = window.totalCount,
        onLoadMore = window.onLoadMore,
        itemLabel = itemLabel,
        modifier = modifier
    )
}

@Composable
fun LazyPaginationFooter(
    shownCount: Int,
    totalCount: Int,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    itemLabel: String = "items"
) {
    if (shownCount >= totalCount) return

    HeroCard(
        onClick = onLoadMore,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("lazy_pagination_load_more_btn"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Showing $shownCount of $totalCount $itemLabel • Tap or scroll for more",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = "Load more items",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
