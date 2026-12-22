package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Vehicle
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FuelTrackerScreen(
    viewModel: VehicleViewModel,
    onBack: () -> Unit
) {
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val allExpenses by viewModel.expenses.collectAsStateWithLifecycle()

    var showFillUpDialog by remember { mutableStateOf(false) }
    var showMileageDialog by remember { mutableStateOf(false) }
    var selectedChartIndex by remember { mutableStateOf<Int?>(null) }

    val vehicleStats = remember(activeVehicle?.id, allExpenses) {
        val v = activeVehicle ?: return@remember emptyList()
        viewModel.getFuelFillUpStats(v.id, allExpenses)
    }

    val efficiencyPoints = remember(vehicleStats) {
        vehicleStats.filter { it.efficiencyKmPerUnit != null }
    }

    LaunchedEffect(activeVehicle?.id, efficiencyPoints.size) {
        selectedChartIndex = if (efficiencyPoints.isNotEmpty()) efficiencyPoints.lastIndex else null
    }

    val isEv = activeVehicle?.fuelType.equals("EV", ignoreCase = true)
    val unitLabel = if (isEv) "kWh" else "L"
    val economyUnit = if (isEv) "km/kWh" else "km/L"

    val totalSpend = vehicleStats.sumOf { it.expense.amount }
    val totalVolume = vehicleStats.sumOf { it.expense.fuelUnits }
    val avgEfficiency = if (efficiencyPoints.isNotEmpty()) {
        efficiencyPoints.mapNotNull { it.efficiencyKmPerUnit }.average()
    } else 0.0
    val bestEfficiency = efficiencyPoints.maxOfOrNull { it.efficiencyKmPerUnit ?: 0.0 } ?: 0.0
    val latestEfficiency = efficiencyPoints.lastOrNull()?.efficiencyKmPerUnit ?: 0.0
    val totalTrackedKm = vehicleStats.sumOf { it.tripDistanceKm ?: 0 }
    val avgCostPerKm = if (totalTrackedKm > 0) {
        val trackedSpend = vehicleStats.filter { it.tripDistanceKm != null }.sumOf { it.expense.amount }
        trackedSpend / totalTrackedKm
    } else 0.0
    val avgPricePerUnit = if (totalVolume > 0.0) totalSpend / totalVolume else 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .background(SurfaceDark, shape = RoundedCornerShape(12.dp))
                            .testTag("fuel_tracker_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Dashboard",
                            tint = TextLight
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Fuel & Mileage Tracker",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextLight
                        )
                        Text(
                            text = if (isEv) "Charging sessions, mileage & efficiency" else "Fill-ups, odometer & efficiency analytics",
                            fontSize = 12.sp,
                            color = TextMutedDark
                        )
                    }
                }
            }
        }

        // Vehicle Switcher Strip
        if (vehicles.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    vehicles.forEach { vehicle ->
                        val isSelected = activeVehicle?.id == vehicle.id
                        Card(
                            onClick = { viewModel.selectVehicle(vehicle.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) RacingBlueDark else SurfaceDark
                            ),
                            border = if (!isSelected) BorderStroke(1.dp, TextMutedDark.copy(alpha = 0.15f)) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (vehicle.fuelType == "EV") Icons.Default.EvStation else Icons.Default.LocalGasStation,
                                    contentDescription = vehicle.fuelType,
                                    tint = if (isSelected) BackgroundDark else SpeedTealDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = vehicle.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) BackgroundDark else TextLight
                                    )
                                    Text(
                                        text = "${vehicle.odometer} km • ${vehicle.fuelType}",
                                        fontSize = 11.sp,
                                        color = if (isSelected) BackgroundDark.copy(alpha = 0.75f) else TextMutedDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeVehicle == null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalGasStation,
                            contentDescription = null,
                            tint = TextMutedDark,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Add or select a vehicle in the Vehicles tab to start tracking fuel and mileage.",
                            color = TextMutedDark,
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // Quick Action Buttons: Log Fill-Up & Log Mileage
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { showFillUpDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("log_fillup_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpeedTealDark,
                        contentColor = BackgroundDark
                    )
                ) {
                    Icon(
                        imageVector = if (isEv) Icons.Default.EvStation else Icons.Default.LocalGasStation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isEv) "Log Charge" else "Log Fill-Up",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                OutlinedButton(
                    onClick = { showMileageDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("update_mileage_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SpeedTealDark),
                    border = BorderStroke(1.2.dp, SpeedTealDark.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Log Mileage",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Telemetry Bento Summary (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FuelMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Avg Efficiency",
                        value = if (avgEfficiency > 0) String.format(Locale.getDefault(), "%.2f %s", avgEfficiency, economyUnit) else "--",
                        subtitle = if (bestEfficiency > 0) String.format(Locale.getDefault(), "Peak %.1f %s", bestEfficiency, economyUnit) else "Need 2+ fill-ups",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accent = SpeedTealDark
                    )
                    FuelMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Latest Economy",
                        value = if (latestEfficiency > 0) String.format(Locale.getDefault(), "%.2f %s", latestEfficiency, economyUnit) else "--",
                        subtitle = if (latestEfficiency > 0 && avgEfficiency > 0) {
                            val diff = latestEfficiency - avgEfficiency
                            if (diff >= 0) String.format(Locale.getDefault(), "+%.1f vs avg", diff)
                            else String.format(Locale.getDefault(), "%.1f vs avg", diff)
                        } else "Odometer ${activeVehicle!!.odometer} km",
                        icon = Icons.Default.Speed,
                        accent = if (latestEfficiency >= avgEfficiency) SpeedTealDark else CoralRedDark
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FuelMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Total Fuel Spend",
                        value = String.format(Locale.getDefault(), "$%.2f", totalSpend),
                        subtitle = String.format(Locale.getDefault(), "%.1f %s across %d logs", totalVolume, unitLabel, vehicleStats.size),
                        icon = Icons.Default.Payments,
                        accent = RacingBlueDark
                    )
                    FuelMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Running Cost",
                        value = if (avgCostPerKm > 0) String.format(Locale.getDefault(), "$%.3f/km", avgCostPerKm) else "--",
                        subtitle = if (avgPricePerUnit > 0) String.format(Locale.getDefault(), "Avg $%.2f/%s", avgPricePerUnit, unitLabel) else "$totalTrackedKm km tracked",
                        icon = Icons.Default.Timeline,
                        accent = RacingBlueDark
                    )
                }
            }
        }

        // Fuel Efficiency Trend Line Chart
        item {
            Text(
                text = "FUEL EFFICIENCY TREND",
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
                    if (efficiencyPoints.size >= 2) {
                        val values = efficiencyPoints.mapNotNull { it.efficiencyKmPerUnit }
                        val minVal = (values.minOrNull() ?: 0.0) * 0.85
                        val maxVal = (values.maxOrNull() ?: 1.0) * 1.12

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Efficiency Over Fill-Ups ($economyUnit)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextLight
                            )
                            Text(
                                text = String.format(Locale.getDefault(), "Avg %.1f", avgEfficiency),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SpeedTealDark
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .testTag("fuel_efficiency_chart")
                        ) {
                            val padLeft = 16.dp.toPx()
                            val padRight = 16.dp.toPx()
                            val padTop = 14.dp.toPx()
                            val padBottom = 16.dp.toPx()
                            val chartWidth = (size.width - padLeft - padRight).coerceAtLeast(1f)
                            val chartHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
                            val range = (maxVal - minVal).coerceAtLeast(0.5)

                            // Horizontal subtle grid lines
                            for (step in 0..3) {
                                val y = padTop + chartHeight * (step / 3f)
                                drawLine(
                                    color = TextMutedDark.copy(alpha = 0.14f),
                                    start = Offset(padLeft, y),
                                    end = Offset(size.width - padRight, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            // Average dashed baseline
                            val avgNorm = ((avgEfficiency - minVal) / range).toFloat().coerceIn(0f, 1f)
                            val avgY = padTop + chartHeight * (1f - avgNorm)
                            drawLine(
                                color = SpeedTealDark.copy(alpha = 0.45f),
                                start = Offset(padLeft, avgY),
                                end = Offset(size.width - padRight, avgY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )

                            val coords = values.mapIndexed { idx, v ->
                                val x = if (values.size == 1) padLeft + chartWidth / 2f
                                else padLeft + chartWidth * (idx.toFloat() / (values.size - 1).toFloat())
                                val norm = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
                                val y = padTop + chartHeight * (1f - norm)
                                Offset(x, y)
                            }

                            // Area fill path
                            val areaPath = Path().apply {
                                moveTo(coords.first().x, padTop + chartHeight)
                                coords.forEach { pt -> lineTo(pt.x, pt.y) }
                                lineTo(coords.last().x, padTop + chartHeight)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        SpeedTealDark.copy(alpha = 0.35f),
                                        RacingBlueDark.copy(alpha = 0.02f)
                                    ),
                                    startY = padTop,
                                    endY = padTop + chartHeight
                                )
                            )

                            // Line path
                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    lineTo(coords[i].x, coords[i].y)
                                }
                            }
                            drawPath(
                                path = linePath,
                                color = SpeedTealDark,
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Data nodes
                            coords.forEachIndexed { idx, pt ->
                                val isPicked = selectedChartIndex == idx
                                drawCircle(
                                    color = BackgroundDark,
                                    radius = if (isPicked) 7.dp.toPx() else 5.dp.toPx(),
                                    center = pt
                                )
                                drawCircle(
                                    color = if (isPicked) RacingBlueDark else SpeedTealDark,
                                    radius = if (isPicked) 5.dp.toPx() else 3.5.dp.toPx(),
                                    center = pt
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Interactive point selector chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            efficiencyPoints.forEachIndexed { idx, stat ->
                                val isSelected = selectedChartIndex == idx
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedChartIndex = idx },
                                    label = {
                                        Text(
                                            text = "${formatFuelShortDate(stat.expense.date)} • ${String.format(Locale.getDefault(), "%.1f", stat.efficiencyKmPerUnit ?: 0.0)}",
                                            fontSize = 11.sp
                                        )
                                    }
                                )
                            }
                        }

                        selectedChartIndex?.let { idx ->
                            efficiencyPoints.getOrNull(idx)?.let { stat ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(BackgroundDark.copy(alpha = 0.65f))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${formatFuelFullDate(stat.expense.date)} • ${stat.expense.notes.ifBlank { "Fuel Fill-Up" }}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextLight
                                        )
                                        Text(
                                            text = "+${stat.tripDistanceKm ?: 0} km driven • ${String.format(Locale.getDefault(), "%.2f %s", stat.expense.fuelUnits, unitLabel)} • $${String.format(Locale.getDefault(), "%.2f", stat.expense.amount)}",
                                            fontSize = 11.sp,
                                            color = TextMutedDark
                                        )
                                    }
                                    Text(
                                        text = String.format(Locale.getDefault(), "%.2f %s", stat.efficiencyKmPerUnit ?: 0.0, economyUnit),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SpeedTealDark
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = TextMutedDark,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Log at least 3 odometer-tagged fill-ups (2+ trips) to plot your efficiency trend chart.",
                                color = TextMutedDark,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Fuel Spend Bar Chart
        if (vehicleStats.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT FILL-UP SPEND",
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
                    val recentStats = vehicleStats.takeLast(6)
                    val maxSpend = (recentStats.maxOfOrNull { it.expense.amount } ?: 1.0).coerceAtLeast(1.0)
                    Column(modifier = Modifier.padding(18.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .testTag("fuel_spend_bar_chart")
                        ) {
                            val count = recentStats.size.coerceAtLeast(1)
                            val slotWidth = size.width / count
                            val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                            val maxBarHeight = size.height - 10.dp.toPx()

                            recentStats.forEachIndexed { idx, stat ->
                                val ratio = (stat.expense.amount / maxSpend).toFloat().coerceIn(0.08f, 1f)
                                val barHeight = maxBarHeight * ratio
                                val x = slotWidth * idx + (slotWidth - barWidth) / 2f
                                val y = size.height - barHeight

                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(SpeedTealDark, RacingBlueDark)
                                    ),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            recentStats.forEach { stat ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "$${stat.expense.amount.toInt()}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextLight
                                    )
                                    Text(
                                        text = formatFuelShortDate(stat.expense.date),
                                        fontSize = 10.sp,
                                        color = TextMutedDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fill-Up Ledger Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FILL-UP HISTORY",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SpeedTealDark,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "${vehicleStats.size} entries",
                    fontSize = 12.sp,
                    color = TextMutedDark
                )
            }
        }

        if (vehicleStats.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No fill-ups logged yet for ${activeVehicle!!.name}. Tap 'Log Fill-Up' above to record your first refuel.",
                        color = TextMutedDark,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }

        items(vehicleStats.reversed(), key = { it.expense.id }) { stat ->
            val exp = stat.expense
            val eff = stat.efficiencyKmPerUnit
            val isGoodEff = eff != null && avgEfficiency > 0 && eff >= avgEfficiency
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(RacingBlueDark.copy(alpha = 0.14f), shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isEv) Icons.Default.EvStation else Icons.Default.LocalGasStation,
                                    contentDescription = "Fuel log",
                                    tint = SpeedTealDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = exp.notes.ifBlank { if (isEv) "EV Charging" else "Fuel Fill-Up" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatFuelFullDate(exp.date)} • ${if (exp.odometer > 0) "${exp.odometer} km" else "No odometer"}",
                                    fontSize = 12.sp,
                                    color = TextMutedDark
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = String.format(Locale.getDefault(), "$%.2f", exp.amount),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = SpeedTealDark
                            )
                            IconButton(
                                onClick = { viewModel.deleteExpense(exp) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete fill-up",
                                    tint = CoralRedDark.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                if (exp.fuelUnits > 0.0) {
                                    append(String.format(Locale.getDefault(), "%.2f %s", exp.fuelUnits, unitLabel))
                                }
                                if (exp.fuelPricePerUnit > 0.0) {
                                    if (isNotEmpty()) append(" @ ")
                                    append(String.format(Locale.getDefault(), "$%.2f/%s", exp.fuelPricePerUnit, unitLabel))
                                }
                                if (stat.tripDistanceKm != null) {
                                    if (isNotEmpty()) append(" • ")
                                    append("+${stat.tripDistanceKm} km")
                                }
                            }.ifBlank { "Manual fuel expense" },
                            fontSize = 12.sp,
                            color = TextMutedDark
                        )

                        if (eff != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = (if (isGoodEff) SpeedTealDark else CoralRedDark).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = String.format(Locale.getDefault(), "%.2f %s", eff, economyUnit),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isGoodEff) SpeedTealDark else CoralRedDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFillUpDialog && activeVehicle != null) {
        LogFuelFillUpDialog(
            vehicle = activeVehicle!!,
            lastFuelOdometer = vehicleStats.lastOrNull { it.expense.odometer > 0 }?.expense?.odometer ?: activeVehicle!!.odometer,
            onDismiss = { showFillUpDialog = false },
            onConfirm = { amount, odo, pricePerUnit, units, notes ->
                viewModel.addExpense(
                    vehicleId = activeVehicle!!.id,
                    category = "Fuel",
                    amount = amount,
                    date = System.currentTimeMillis(),
                    notes = notes,
                    odometer = odo,
                    fuelPricePerUnit = pricePerUnit,
                    fuelUnits = units
                )
                showFillUpDialog = false
            }
        )
    }

    if (showMileageDialog && activeVehicle != null) {
        LogMileageDialog(
            vehicle = activeVehicle!!,
            onDismiss = { showMileageDialog = false },
            onConfirm = { newOdo ->
                viewModel.updateVehicleOdometer(activeVehicle!!.id, newOdo)
                showMileageDialog = false
            }
        )
    }
}

@Composable
private fun FuelMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = TextMutedDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LogFuelFillUpDialog(
    vehicle: Vehicle,
    lastFuelOdometer: Int,
    onDismiss: () -> Unit,
    onConfirm: (Double, Int, Double, Double, String) -> Unit
) {
    val isEv = vehicle.fuelType.equals("EV", ignoreCase = true)
    val unitLabel = if (isEv) "kWh" else "Liters"
    val economyUnit = if (isEv) "km/kWh" else "km/L"

    var odometer by remember { mutableStateOf("") }
    var units by remember { mutableStateOf("") }
    var pricePerUnit by remember { mutableStateOf("") }
    var totalAmount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf("") }

    val parsedOdo = odometer.toIntOrNull()
    val parsedUnits = units.toDoubleOrNull()
    val parsedPrice = pricePerUnit.toDoubleOrNull()
    val parsedTotal = totalAmount.toDoubleOrNull()

    val previewTripKm = if (parsedOdo != null && parsedOdo > lastFuelOdometer) parsedOdo - lastFuelOdometer else null
    val previewEff = if (previewTripKm != null && parsedUnits != null && parsedUnits > 0.0) {
        previewTripKm / parsedUnits
    } else null

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SpeedTealDark,
        unfocusedBorderColor = TextMutedDark.copy(alpha = 0.4f),
        focusedLabelColor = SpeedTealDark,
        unfocusedLabelColor = TextMutedDark,
        focusedTextColor = TextLight,
        unfocusedTextColor = TextLight,
        cursorColor = SpeedTealDark
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (isEv) "Log Charging Session" else "Log Fuel Fill-Up",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = TextLight
                )
                Text(
                    text = "${vehicle.name} • Previous odometer: $lastFuelOdometer km",
                    fontSize = 12.sp,
                    color = TextMutedDark,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                )

                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it; validationError = "" },
                    label = { Text("Odometer Reading (km)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("fillup_odometer_input"),
                    colors = fieldColors,
                    singleLine = true
                )

                OutlinedTextField(
                    value = units,
                    onValueChange = {
                        units = it
                        validationError = ""
                        val u = it.toDoubleOrNull()
                        val p = pricePerUnit.toDoubleOrNull()
                        if (u != null && p != null && u > 0 && p > 0) {
                            totalAmount = String.format(Locale.US, "%.2f", u * p)
                        }
                    },
                    label = { Text("Volume ($unitLabel)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("fillup_units_input"),
                    colors = fieldColors,
                    singleLine = true
                )

                OutlinedTextField(
                    value = pricePerUnit,
                    onValueChange = {
                        pricePerUnit = it
                        validationError = ""
                        val p = it.toDoubleOrNull()
                        val u = units.toDoubleOrNull()
                        if (u != null && p != null && u > 0 && p > 0) {
                            totalAmount = String.format(Locale.US, "%.2f", u * p)
                        }
                    },
                    label = { Text("Price per $unitLabel ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("fillup_price_input"),
                    colors = fieldColors,
                    singleLine = true
                )

                OutlinedTextField(
                    value = totalAmount,
                    onValueChange = { totalAmount = it; validationError = "" },
                    label = { Text("Total Cost ($)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("fillup_total_input"),
                    colors = fieldColors,
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Station / Fuel Grade (optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = fieldColors,
                    singleLine = true
                )

                if (previewTripKm != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SpeedTealDark.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Trip: +$previewTripKm km",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SpeedTealDark
                            )
                            if (previewEff != null) {
                                Text(
                                    text = String.format(Locale.getDefault(), "Est. %.2f %s", previewEff, economyUnit),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SpeedTealDark
                                )
                            }
                        }
                    }
                }

                if (validationError.isNotEmpty()) {
                    Text(
                        text = validationError,
                        color = CoralRedDark,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", color = TextMutedDark)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val finalUnits = parsedUnits ?: 0.0
                            val finalPrice = parsedPrice ?: if (parsedTotal != null && finalUnits > 0) parsedTotal / finalUnits else 0.0
                            val finalTotal = parsedTotal ?: if (finalUnits > 0 && finalPrice > 0) finalUnits * finalPrice else null

                            when {
                                parsedOdo == null || parsedOdo <= 0 -> {
                                    validationError = "Enter a valid odometer reading."
                                }
                                finalUnits <= 0.0 -> {
                                    validationError = "Enter fuel volume ($unitLabel)."
                                }
                                finalTotal == null || finalTotal <= 0.0 -> {
                                    validationError = "Enter total cost or price per unit."
                                }
                                else -> {
                                    onConfirm(finalTotal, parsedOdo, finalPrice, finalUnits, notes.trim())
                                }
                            }
                        },
                        modifier = Modifier.testTag("save_fillup_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SpeedTealDark,
                            contentColor = BackgroundDark
                        )
                    ) {
                        Text("SAVE FILL-UP", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun LogMileageDialog(
    vehicle: Vehicle,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var odometer by remember { mutableStateOf(vehicle.odometer.toString()) }
    var validationError by remember { mutableStateOf("") }

    val parsedOdo = odometer.toIntOrNull()
    val tripDelta = if (parsedOdo != null && parsedOdo > vehicle.odometer) parsedOdo - vehicle.odometer else null

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SpeedTealDark,
        unfocusedBorderColor = TextMutedDark.copy(alpha = 0.4f),
        focusedLabelColor = SpeedTealDark,
        unfocusedLabelColor = TextMutedDark,
        focusedTextColor = TextLight,
        unfocusedTextColor = TextLight,
        cursorColor = SpeedTealDark
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "Log Odometer Mileage",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = TextLight
                )
                Text(
                    text = "${vehicle.name} • Current: ${vehicle.odometer} km",
                    fontSize = 12.sp,
                    color = TextMutedDark,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                )

                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it; validationError = "" },
                    label = { Text("New Odometer Reading (km)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mileage_odometer_input"),
                    colors = fieldColors,
                    singleLine = true
                )

                if (tripDelta != null) {
                    Text(
                        text = "+$tripDelta km added since last reading",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SpeedTealDark,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (validationError.isNotEmpty()) {
                    Text(
                        text = validationError,
                        color = CoralRedDark,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", color = TextMutedDark)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            if (parsedOdo == null || parsedOdo < 0) {
                                validationError = "Enter a valid odometer value."
                            } else {
                                onConfirm(parsedOdo)
                            }
                        },
                        modifier = Modifier.testTag("save_mileage_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SpeedTealDark,
                            contentColor = BackgroundDark
                        )
                    ) {
                        Text("UPDATE MILEAGE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatFuelShortDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun formatFuelFullDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
