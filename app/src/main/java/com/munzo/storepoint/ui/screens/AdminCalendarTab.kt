package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarTab(viewModel: StorePointViewModel) {
    val items by viewModel.allPaymentSchedules.collectAsStateWithLifecycle()
    val config by viewModel.storeConfig.collectAsStateWithLifecycle()
    val curr = config?.currencySymbol ?: "₱"
    val colorScheme = HyperOsTheme.colorScheme

    val currentLocale = LocalLocale.current.platformLocale
    val todayCalendar = Calendar.getInstance()
    val currentYear = todayCalendar.get(Calendar.YEAR)
    val currentMonth = todayCalendar.get(Calendar.MONTH) + 1
    val currentDay = todayCalendar.get(Calendar.DAY_OF_MONTH)
    val todayDateStr = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth, currentDay)

    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedMonth by remember { mutableIntStateOf(currentMonth) }
    var selectedDay by remember { mutableStateOf<Int?>(currentDay) }
    var statusFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    var showAddDialog by remember { mutableStateOf(false) }

    var newTitle by remember { mutableStateOf("") }
    var newAmount by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("Distributor Credit") }
    var newPriority by remember { mutableStateOf("Medium") }
    var newPayMethod by remember { mutableStateOf("CASH") }

    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, selectedYear)
        set(Calendar.MONTH, selectedMonth - 1)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val monthName = when (selectedMonth) {
        1 -> "January"; 2 -> "February"; 3 -> "March"; 4 -> "April"; 5 -> "May"; 6 -> "June"
        7 -> "July"; 8 -> "August"; 9 -> "September"; 10 -> "October"; 11 -> "November"; else -> "December"
    }

    Column(modifier = Modifier.fillMaxSize().padding(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Store Payables & Bill Calendar",
                    style = HyperOsTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Schedule Rent, Meralco/Water Overheads & Distributor Credit",
                    style = HyperOsTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            HeroButton(
                onClick = { showAddDialog = true },
                text = "Add Bill",
                icon = Icons.Default.Add,
                modifier = Modifier.testTag("add_schedule_btn")
            )
        }

        val monthPrefix = remember(selectedYear, selectedMonth) {
            String.format(Locale.US, "%04d-%02d-", selectedYear, selectedMonth)
        }
        val monthItems = remember(items, monthPrefix) {
            items.filter { it.dueDate.startsWith(monthPrefix) }
        }
        val unpaidMonthCount = remember(monthItems) { monthItems.count { !it.isPaid } }
        val paidMonthCount = remember(monthItems) { monthItems.count { it.isPaid } }
        val unpaidMonthTotal = remember(monthItems) {
            monthItems.filter { !it.isPaid }.sumOf { it.amount }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .hyperOsOverscrollHorizontal()
                .horizontalScroll(rememberScrollState())
                .testTag("calendar_payables_kpi_strip"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroChip(
                text = "$monthName $selectedYear: $unpaidMonthCount Unpaid ($curr${String.format(currentLocale, "%.2f", unpaidMonthTotal)})",
                color = if (unpaidMonthCount > 0) HeroColor.Warning else HeroColor.Primary,
                variant = HeroChipVariant.Flat
            )
            HeroChip(
                text = "$paidMonthCount Settled",
                color = HeroColor.Success,
                variant = HeroChipVariant.Flat
            )
        }

        val expressive = expressiveColors()
        val isTablet = !LocalAdaptiveMetrics.current.isCompactWidth

        @Composable
        fun CalendarGridCard(modifier: Modifier) {
            HeroCard(
                modifier = modifier,
                colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
                shape = HyperOsSquircleShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (selectedMonth == 1) {
                                    selectedMonth = 12
                                    selectedYear--
                                } else {
                                    selectedMonth--
                                }
                            },
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Prev", tint = colorScheme.onSurface)
                        }

                        Text(
                            text = "$monthName $selectedYear",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )

                        IconButton(
                            onClick = {
                                if (selectedMonth == 12) {
                                    selectedMonth = 1
                                    selectedYear++
                                } else {
                                    selectedMonth++
                                }
                            },
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = colorScheme.onSurface)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                style = HyperOsTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.outline,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val days = mutableListOf<Int?>()
                    for (i in 1 until firstDayOfWeek) days.add(null)
                    for (i in 1..maxDays) days.add(i)
                    while (days.size % 7 != 0) days.add(null)

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(days.size) { index ->
                            val day = days[index]
                            if (day != null) {
                                val dateStr = String.format(Locale.US, "%04d-%02d-%02d", selectedYear, selectedMonth, day)
                                val hasPaymentDue = items.any { it.dueDate == dateStr && !it.isPaid }
                                val hasCriticalDue = items.any {
                                    it.dueDate == dateStr && !it.isPaid &&
                                        (it.priority.equals("Critical", ignoreCase = true) || it.priority.equals("High", ignoreCase = true))
                                }
                                val hasPaidPayment = items.any { it.dueDate == dateStr && it.isPaid }
                                val isSelected = selectedDay == day

                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(HyperOsSquircleShape(10.dp))
                                        .background(
                                            when {
                                                isSelected -> colorScheme.primaryContainer
                                                hasCriticalDue -> colorScheme.errorContainer.copy(alpha = 0.8f)
                                                hasPaymentDue -> colorScheme.errorContainer.copy(alpha = 0.45f)
                                                hasPaidPayment -> colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 2.dp else if (hasPaymentDue) 1.5.dp else 0.dp,
                                            color = if (isSelected) colorScheme.primary
                                            else if (hasCriticalDue) colorScheme.error
                                            else if (hasPaymentDue) colorScheme.error.copy(alpha = 0.7f)
                                            else Color.Transparent,
                                            shape = HyperOsSquircleShape(10.dp)
                                        )
                                        .clickable { selectedDay = day },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = day.toString(),
                                            style = HyperOsTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected || hasPaymentDue) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> colorScheme.onPrimaryContainer
                                                hasCriticalDue -> colorScheme.error
                                                hasPaymentDue -> colorScheme.error
                                                else -> colorScheme.onSurface
                                            }
                                        )
                                        if (hasPaymentDue) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (hasCriticalDue) colorScheme.error else expressive.warning)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.aspectRatio(1f))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Indicator Legends", style = ExpressiveType.labelSmall, color = colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(colorScheme.error))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Unpaid Due", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(expressive.success))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Settled/Paid", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(colorScheme.primary))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Active Focus", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        @Composable
        fun ScheduleListCard(modifier: Modifier) {
            val filterDateStr = selectedDay?.let { String.format(Locale.US, "%04d-%02d-%02d", selectedYear, selectedMonth, it) }
            val q = searchQuery.trim().lowercase()

            val filteredItems = items.filter { item ->
                val dateMatch = filterDateStr == null || item.dueDate == filterDateStr
                val statusMatch = when (statusFilter) {
                    "Unpaid" -> !item.isPaid
                    "Paid" -> item.isPaid
                    else -> true
                }
                val queryMatch = q.isEmpty() || item.title.lowercase().contains(q) || item.category.lowercase().contains(q)
                dateMatch && statusMatch && queryMatch
            }

            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedDay != null) "Schedules for $monthName $selectedDay, $selectedYear" else "All Scheduled Store Overheads",
                        style = HyperOsTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )

                    if (selectedDay != null) {
                        HeroTextButton(
                            onClick = { selectedDay = null },
                            size = HeroSize.Sm,
                            text = "Show All Dates"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("All", "Unpaid", "Paid").forEach { statusOption ->
                        HeroFilterChip(
                            selected = statusFilter == statusOption,
                            onClick = { statusFilter = statusOption },
                            label = statusOption
                        )
                    }

                    val unpaidCount = items.count { !it.isPaid }
                    if (unpaidCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.errorContainer,
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Text(
                                text = "$unpaidCount Unpaid",
                                style = HyperOsTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.error,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    ExpressiveEmptyState(
                        icon = Icons.Default.EventNote,
                        title = "No Scheduled Payments",
                        subtitle = "Tap 'Add Bill' to log upcoming rent, utilities, or distributor credit.",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .hyperOsOverscrollVertical(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredItems) { item ->
                            val isPastDue = !item.isPaid && item.dueDate < todayDateStr
                            val isCritical = item.priority.equals("Critical", ignoreCase = true) || item.priority.equals("High", ignoreCase = true)

                            HeroCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = HyperOsSquircleShape(18.dp),
                                colors = HyperOsCardDefaults.cardColors(
                                    containerColor = if (item.isPaid) colorScheme.surfaceContainerLow.copy(alpha = 0.65f) else colorScheme.surfaceContainerLow
                                ),
                                border = if (isPastDue || (isCritical && !item.isPaid)) {
                                    BorderStroke(1.5.dp, colorScheme.error)
                                } else null
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = ExpressiveType.titleMedium,
                                                color = if (item.isPaid) colorScheme.onSurfaceVariant else colorScheme.onSurface
                                            )

                                            val (badgeBg, badgeText) = when {
                                                item.priority.equals("Critical", ignoreCase = true) || item.priority.equals("High", ignoreCase = true) ->
                                                    colorScheme.errorContainer to colorScheme.onErrorContainer
                                                item.priority.equals("Medium", ignoreCase = true) ->
                                                    expressive.warningContainer to expressive.onWarningContainer
                                                else ->
                                                    colorScheme.surfaceContainerHigh to colorScheme.onSurfaceVariant
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(badgeBg)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    item.priority.uppercase(),
                                                    style = ExpressiveType.labelSmall,
                                                    color = badgeText
                                                )
                                            }

                                            if (isPastDue) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(colorScheme.errorContainer)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        "OVERDUE",
                                                        style = HyperOsTheme.typography.labelSmall,
                                                        color = colorScheme.error,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = "Category: ${item.category} • Method: ${item.paymentMethod}",
                                            style = HyperOsTheme.typography.bodySmall,
                                            color = colorScheme.outline
                                        )

                                        Text(
                                            text = "Due Date: ${item.dueDate}",
                                            style = HyperOsTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isPastDue) colorScheme.error else colorScheme.outline
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "$curr${String.format(currentLocale, "%.2f", item.amount)}",
                                            style = ExpressiveType.titleMedium.tabular,
                                            color = if (item.isPaid) colorScheme.onSurfaceVariant else colorScheme.primary
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(
                                                onClick = { viewModel.togglePaymentScheduleStatus(item) },
                                                modifier = Modifier
                                                    .minTouchTarget()
                                                    .testTag("toggle_bill_paid_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (item.isPaid) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                    contentDescription = "Toggle Paid",
                                                    tint = if (item.isPaid) expressive.success else colorScheme.outline
                                                )
                                            }

                                            IconButton(
                                                onClick = { viewModel.deletePaymentSchedule(item) },
                                                modifier = Modifier
                                                    .minTouchTarget()
                                                    .testTag("delete_bill_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Schedule",
                                                    tint = colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isTablet) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CalendarGridCard(modifier = Modifier.weight(1.2f).fillMaxHeight())
                ScheduleListCard(modifier = Modifier.weight(1.5f).fillMaxHeight())
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CalendarGridCard(modifier = Modifier.fillMaxWidth().wrapContentHeight())
                ScheduleListCard(modifier = Modifier.weight(1f).fillMaxWidth())
            }
        }
    }

    if (showAddDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showAddDialog = false },
            adaptiveSheetOnCompact = true,
            icon = {
                Icon(
                    imageVector = Icons.Default.EventNote,
                    contentDescription = null,
                    tint = colorScheme.primary
                )
            },
            title = { Text("Schedule Store Bill / Overhead", style = ExpressiveType.headlineSmall, color = colorScheme.onSurface) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroInput(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Bill Description / Vendor Name *") },
                        placeholder = { Text("e.g. Meralco Electric, Water Bill, Store Rent") },
                        modifier = Modifier.fillMaxWidth().testTag("bill_title_input"),
                        singleLine = true
                    )

                    HeroInput(
                        value = newAmount,
                        onValueChange = { newAmount = it },
                        label = { Text("Amount Due ($curr) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("bill_amount_input"),
                        singleLine = true
                    )

                    Text("Urgency Level / Priority:", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Low", "Medium", "Critical").forEach { item ->
                            HeroFilterChip(
                                selected = newPriority == item,
                                onClick = { newPriority = item },
                                label = item,
                                modifier = Modifier.testTag("priority_chip_$item")
                            )
                        }
                    }

                    Text("Overhead Category:", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperOsOverscrollHorizontal()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Rent",
                            "Electricity / Meralco",
                            "Water",
                            "Distributor Credit",
                            "Salaries",
                            "Taxes / Licenses",
                            "Internet / Telco",
                            "Other Overheads"
                        ).forEach { item ->
                            HeroFilterChip(
                                selected = newCategory == item,
                                onClick = { newCategory = item },
                                label = item,
                                modifier = Modifier.testTag("category_chip_$item")
                            )
                        }
                    }

                    Text("Fund Source (Outflow Deduct):", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("CASH" to "Cash Register Drawer", "GCASH" to "Store GCash Account").forEach { (code, label) ->
                            HeroFilterChip(
                                selected = newPayMethod == code,
                                onClick = { newPayMethod = code },
                                label = label
                            )
                        }
                    }
                }
            },
            confirmButton = {
                HeroButton(
                    onClick = {
                        val amt = newAmount.toDoubleOrNull() ?: 0.0
                        if (newTitle.isNotBlank() && amt > 0) {
                            val activeDay = selectedDay ?: 1
                            val dateStr = String.format(Locale.US, "%04d-%02d-%02d", selectedYear, selectedMonth, activeDay)
                            viewModel.addPaymentSchedule(
                                title = newTitle.trim(),
                                amount = amt,
                                dueDate = dateStr,
                                category = newCategory,
                                priority = newPriority,
                                paymentMethod = newPayMethod
                            )
                            showAddDialog = false
                            newTitle = ""
                            newAmount = ""
                        }
                    },
                    text = "Schedule Bill",
                    modifier = Modifier.testTag("submit_bill_schedule_btn")
                )
            },
            dismissButton = {
                HeroTextButton(onClick = { showAddDialog = false }, text = "Cancel")
            }
        )
    }
}
