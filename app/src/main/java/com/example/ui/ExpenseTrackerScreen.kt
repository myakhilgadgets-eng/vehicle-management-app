package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Expense
import com.example.data.ServiceRecord
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ExpenseCategoryFilter(val label: String) {
    ALL("All"),
    INSURANCE("Insurance"),
    TOLL("Toll"),
    PARKING("Parking"),
    FUEL("Fuel"),
    MAINTENANCE("Service & Repair"),
    OTHER("Other")
}

private sealed class LedgerEntry(val sortDate: Long, val keyId: String) {
    class ExpenseItem(val expense: Expense) : LedgerEntry(expense.date, "exp_${expense.id}")
    class ServiceItem(val record: ServiceRecord) : LedgerEntry(record.serviceDate, "svc_${record.id}")
}

@Composable
fun ExpenseTrackerScreen(
    viewModel: VehicleViewModel,
    onOpenFuelTracker: () -> Unit,
    onNavigateToServices: () -> Unit
) {
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val allExpenses by viewModel.expenses.collectAsStateWithLifecycle()
    val allServices by viewModel.serviceRecords.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf(ExpenseCategoryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var dialogPresetCategory by remember { mutableStateOf<String?>(null) }

    if (activeVehicle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = "No vehicle selected",
                    tint = TextMutedDark,
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Select or register a vehicle to track insurance, tolls, parking, and total ownership cost.",
                    color = TextMutedDark,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val vehicle = activeVehicle!!
    val vehicleExpenses = remember(vehicle.id, allExpenses) {
        allExpenses.filter { it.vehicleId == vehicle.id }
    }
    val vehicleServices = remember(vehicle.id, allServices) {
        allServices.filter { it.vehicleId == vehicle.id }
    }
    val tco = remember(vehicle, vehicleExpenses, vehicleServices) {
        viewModel.computeTcoSummary(vehicle, vehicleExpenses, vehicleServices)
    }

    val filteredLedger = remember(vehicleExpenses, vehicleServices, selectedFilter, searchQuery) {
        val expItems = vehicleExpenses.filter { exp ->
            val catMatch = when (selectedFilter) {
                ExpenseCategoryFilter.ALL -> true
                ExpenseCategoryFilter.INSURANCE -> exp.category.equals("Insurance", ignoreCase = true)
                ExpenseCategoryFilter.TOLL -> exp.category.equals("Toll", ignoreCase = true)
                ExpenseCategoryFilter.PARKING -> exp.category.equals("Parking", ignoreCase = true)
                ExpenseCategoryFilter.FUEL -> exp.category.equals("Fuel", ignoreCase = true)
                ExpenseCategoryFilter.MAINTENANCE -> exp.category.equals("Repair", ignoreCase = true) ||
                    exp.category.equals("Service", ignoreCase = true)
                ExpenseCategoryFilter.OTHER -> exp.category !in listOf("Insurance", "Toll", "Parking", "Fuel", "Repair", "Service")
            }
            val queryMatch = searchQuery.isBlank() ||
                exp.category.contains(searchQuery, ignoreCase = true) ||
                exp.notes.contains(searchQuery, ignoreCase = true)
            catMatch && queryMatch
        }.map { LedgerEntry.ExpenseItem(it) }

        val svcItems = if (selectedFilter == ExpenseCategoryFilter.ALL || selectedFilter == ExpenseCategoryFilter.MAINTENANCE) {
            vehicleServices.filter { svc ->
                searchQuery.isBlank() ||
                    svc.serviceType.contains(searchQuery, ignoreCase = true) ||
                    svc.serviceCenter.contains(searchQuery, ignoreCase = true) ||
                    svc.description.contains(searchQuery, ignoreCase = true)
            }.map { LedgerEntry.ServiceItem(it) }
        } else emptyList()

        (expItems + svcItems).sortedByDescending { it.sortDate }
    }

    val chartPalette = listOf(
        SpeedTealDark,
        RacingBlueDark,
        CoralRedDark,
        Color(0xFFFFB74D),
        Color(0xFFBA68C8),
        Color(0xFF4CAF50)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 92.dp)
    ) {
        // Header
        item {
            Text(
                text = "Expenses & Total Cost",
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextLight
            )
            Text(
                text = "${vehicle.name} • Total Cost of Ownership (TCO)",
                fontSize = 13.sp,
                color = TextMutedDark,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Vehicle Switcher
        if (vehicles.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    vehicles.forEach { v ->
                        FilterChip(
                            selected = v.id == vehicle.id,
                            onClick = { viewModel.selectVehicle(v.id) },
                            label = { Text("${v.name} (${v.odometer} km)", fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        // Quick Log Shortcuts (Insurance, Toll, Parking, General Expense)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickExpenseActionChip(
                    label = "+ Insurance",
                    icon = Icons.Default.Shield,
                    accent = RacingBlueDark,
                    tag = "quick_log_insurance_button",
                    onClick = { dialogPresetCategory = "Insurance" }
                )
                QuickExpenseActionChip(
                    label = "+ Toll",
                    icon = Icons.AutoMirrored.Filled.CompareArrows,
                    accent = SpeedTealDark,
                    tag = "quick_log_toll_button",
                    onClick = { dialogPresetCategory = "Toll" }
                )
                QuickExpenseActionChip(
                    label = "+ Parking",
                    icon = Icons.Default.LocalParking,
                    accent = Color(0xFFFFB74D),
                    tag = "quick_log_parking_button",
                    onClick = { dialogPresetCategory = "Parking" }
                )
                QuickExpenseActionChip(
                    label = "+ Other",
                    icon = Icons.Default.AddCard,
                    accent = TextLight,
                    tag = "quick_log_other_button",
                    onClick = { dialogPresetCategory = "Other" }
                )
            }
        }

        // Total Cost of Ownership (TCO) Hero Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, SpeedTealDark.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tco_hero_card")
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    SpeedTealDark.copy(alpha = 0.12f),
                                    RacingBlueDark.copy(alpha = 0.06f),
                                    SurfaceDark
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL COST OF OWNERSHIP",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SpeedTealDark,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = String.format(Locale.getDefault(), "$%,.2f", tco.totalOwnershipCost),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                color = TextLight
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RacingBlueDark.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${tco.ownershipDays}d tracked",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = RacingBlueDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = TextMutedDark.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TcoMiniStat(
                            label = "Cost / km",
                            value = tco.costPerKm?.let { String.format(Locale.getDefault(), "$%.2f/km", it) } ?: "--",
                            accent = SpeedTealDark
                        )
                        TcoMiniStat(
                            label = "Monthly Avg",
                            value = String.format(Locale.getDefault(), "$%.2f/mo", tco.monthlyAverageCost),
                            accent = RacingBlueDark
                        )
                        TcoMiniStat(
                            label = "Daily Burn",
                            value = String.format(Locale.getDefault(), "$%.2f/day", tco.costPerDay),
                            accent = Color(0xFFFFB74D)
                        )
                    }
                }
            }
        }

        // Category Highlights Row (Insurance, Tolls & Parking, Fuel, Service)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TcoBucketCard(
                    modifier = Modifier.weight(1f),
                    title = "Insurance",
                    amount = tco.insuranceCost,
                    icon = Icons.Default.Shield,
                    accent = RacingBlueDark
                )
                TcoBucketCard(
                    modifier = Modifier.weight(1f),
                    title = "Tolls & Parking",
                    amount = tco.tollAndParkingCost,
                    icon = Icons.Default.LocalParking,
                    accent = Color(0xFFFFB74D)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TcoBucketCard(
                    modifier = Modifier.weight(1f),
                    title = "Fuel & Energy",
                    amount = tco.fuelCost,
                    icon = Icons.Default.LocalGasStation,
                    accent = SpeedTealDark
                )
                TcoBucketCard(
                    modifier = Modifier.weight(1f),
                    title = "Service & Repair",
                    amount = tco.maintenanceCost,
                    icon = Icons.Default.Build,
                    accent = CoralRedDark
                )
            }
        }

        // Fuel Tracker Shortcut Card
        item {
            Card(
                onClick = onOpenFuelTracker,
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, SpeedTealDark.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expenses_fuel_tracker_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.LocalGasStation,
                            contentDescription = "Fuel Tracker",
                            tint = SpeedTealDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Fuel & Mileage Tracker",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextLight
                            )
                            Text(
                                text = "Log fill-ups, odometer & efficiency trend charts",
                                fontSize = 11.sp,
                                color = TextMutedDark
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open Fuel Tracker",
                        tint = SpeedTealDark
                    )
                }
            }
        }

        // TCO Category Distribution Donut + Breakdown Bars
        if (tco.categoryBreakdown.isNotEmpty()) {
            item {
                Text(
                    text = "COST BREAKDOWN BY CATEGORY",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SpeedTealDark,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(110.dp)
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("tco_donut_chart")
                                ) {
                                    var currentAngle = -90f
                                    tco.categoryBreakdown.forEachIndexed { idx, item ->
                                        val sweep = ((item.percentage / 100.0) * 360.0).toFloat()
                                        val color = chartPalette[idx % chartPalette.size]
                                        drawArc(
                                            color = color,
                                            startAngle = currentAngle,
                                            sweepAngle = sweep.coerceAtLeast(3f),
                                            useCenter = false,
                                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        currentAngle += sweep
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${tco.categoryBreakdown.size}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = TextLight
                                    )
                                    Text("Buckets", fontSize = 10.sp, color = TextMutedDark)
                                }
                            }

                            Spacer(modifier = Modifier.width(18.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tco.categoryBreakdown.forEachIndexed { idx, item ->
                                    val color = chartPalette[idx % chartPalette.size]
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .background(color, CircleShape)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = item.category,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextLight,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = String.format(Locale.getDefault(), "$%.0f (%.0f%%)", item.amount, item.percentage),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextMutedDark
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(BackgroundDark)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth((item.percentage / 100.0).toFloat().coerceIn(0.04f, 1f))
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(color)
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

        // 6-Month Ownership Spend Trend Bar Chart
        if (tco.monthlyTrend.any { it.amount > 0.0 }) {
            item {
                Text(
                    text = "6-MONTH OWNERSHIP SPEND",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SpeedTealDark,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val maxMonthly = (tco.monthlyTrend.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)
                    Column(modifier = Modifier.padding(18.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(115.dp)
                                .testTag("tco_monthly_bar_chart")
                        ) {
                            val count = tco.monthlyTrend.size.coerceAtLeast(1)
                            val slotWidth = size.width / count
                            val barWidth = (slotWidth * 0.45f).coerceAtMost(32.dp.toPx())
                            val maxH = size.height - 8.dp.toPx()

                            tco.monthlyTrend.forEachIndexed { idx, point ->
                                val ratio = (point.amount / maxMonthly).toFloat()
                                val barH = if (point.amount > 0) (maxH * ratio).coerceAtLeast(8.dp.toPx()) else 4.dp.toPx()
                                val x = slotWidth * idx + (slotWidth - barWidth) / 2f
                                val y = size.height - barH

                                drawRoundRect(
                                    brush = if (point.amount > 0) {
                                        Brush.verticalGradient(listOf(SpeedTealDark, RacingBlueDark))
                                    } else {
                                        Brush.verticalGradient(listOf(TextMutedDark.copy(alpha = 0.25f), TextMutedDark.copy(alpha = 0.2f)))
                                    },
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            tco.monthlyTrend.forEach { pt ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (pt.amount > 0) "$${pt.amount.toInt()}" else "-",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pt.amount > 0) TextLight else TextMutedDark
                                    )
                                    Text(
                                        text = pt.monthLabel,
                                        fontSize = 10.sp,
                                        color = TextMutedDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Filter Chips + Search Bar
        item {
            Text(
                text = "OWNERSHIP LEDGER",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SpeedTealDark,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseCategoryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label, fontSize = 12.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search insurance, tolls, parking, or notes", color = TextMutedDark) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search expenses") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpeedTealDark,
                    unfocusedBorderColor = TextMutedDark.copy(alpha = 0.3f),
                    focusedTextColor = TextLight,
                    unfocusedTextColor = TextLight
                ),
                singleLine = true
            )
        }

        if (filteredLedger.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No expense records match this filter. Use the quick buttons above or the + button to log insurance, tolls, or parking.",
                        color = TextMutedDark,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(22.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        items(filteredLedger, key = { it.keyId }) { entry ->
            when (entry) {
                is LedgerEntry.ExpenseItem -> {
                    val exp = entry.expense
                    ExpenseLedgerRow(
                        title = exp.category,
                        subtitle = "${formatExpenseDate(exp.date)} • ${exp.notes.ifBlank { "Recorded expense" }}",
                        amount = exp.amount,
                        badge = null,
                        icon = expenseCategoryIcon(exp.category),
                        accent = expenseCategoryColor(exp.category),
                        onDelete = { viewModel.deleteExpense(exp) },
                        onClick = null
                    )
                }
                is LedgerEntry.ServiceItem -> {
                    val svc = entry.record
                    ExpenseLedgerRow(
                        title = svc.serviceType,
                        subtitle = "${formatExpenseDate(svc.serviceDate)} • ${svc.serviceCenter} • ${svc.odometer} km",
                        amount = svc.cost,
                        badge = "SERVICE LOG",
                        icon = Icons.Default.Build,
                        accent = CoralRedDark,
                        onDelete = null,
                        onClick = onNavigateToServices
                    )
                }
            }
        }
    }

    dialogPresetCategory?.let { preset ->
        AddExpenseDialog(
            initialCategory = preset,
            currentOdometer = vehicle.odometer,
            onDismiss = { dialogPresetCategory = null },
            onConfirm = { cat, amt, date, notes, odo, fuelPrice, fuelQty ->
                viewModel.addExpense(vehicle.id, cat, amt, date, notes, odo, fuelPrice, fuelQty)
                dialogPresetCategory = null
            }
        )
    }
}

@Composable
private fun QuickExpenseActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextLight)
        }
    }
}

@Composable
private fun TcoMiniStat(label: String, value: String, accent: Color) {
    Column {
        Text(text = label, fontSize = 11.sp, color = TextMutedDark)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = accent)
    }
}

@Composable
private fun TcoBucketCard(
    modifier: Modifier = Modifier,
    title: String,
    amount: Double,
    icon: ImageVector,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, fontSize = 11.sp, color = TextMutedDark, fontWeight = FontWeight.Medium)
                Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = String.format(Locale.getDefault(), "$%,.2f", amount),
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpenseLedgerRow(
    title: String,
    subtitle: String,
    amount: Double,
    badge: String?,
    icon: ImageVector,
    accent: Color,
    onDelete: (() -> Unit)?,
    onClick: (() -> Unit)?
) {
    Card(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(accent.copy(alpha = 0.14f), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (badge != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = badge,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = TextMutedDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = String.format(Locale.getDefault(), "$%.2f", amount),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = SpeedTealDark
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete expense",
                            tint = CoralRedDark.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
        }
    }
}

private fun expenseCategoryIcon(category: String): ImageVector = when (category) {
    "Fuel" -> Icons.Default.LocalGasStation
    "Insurance" -> Icons.Default.Shield
    "Toll" -> Icons.AutoMirrored.Filled.CompareArrows
    "Parking" -> Icons.Default.LocalParking
    "Repair", "Service" -> Icons.Default.Build
    "Accessories" -> Icons.Default.Style
    else -> Icons.Default.Receipt
}

private fun expenseCategoryColor(category: String): Color = when (category) {
    "Fuel" -> SpeedTealDark
    "Insurance" -> RacingBlueDark
    "Toll" -> SpeedTealDark
    "Parking" -> Color(0xFFFFB74D)
    "Repair", "Service" -> CoralRedDark
    "Accessories" -> Color(0xFFBA68C8)
    else -> RacingBlueDark
}

private fun formatExpenseDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
