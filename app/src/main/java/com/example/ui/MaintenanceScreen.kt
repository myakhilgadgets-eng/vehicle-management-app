package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Reminder
import com.example.data.ServiceRecord
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MaintenanceFilter(val label: String) {
    ALL("All"),
    ALERTS("Interval Alerts"),
    REPAIR_LOGS("Repair & Service")
}

@Composable
fun MaintenanceScreen(
    viewModel: VehicleViewModel,
    onAddServiceClick: () -> Unit,
    onAddAlertClick: () -> Unit
) {
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val allServices by viewModel.serviceRecords.collectAsStateWithLifecycle()
    val allReminders by viewModel.reminders.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(MaintenanceFilter.ALL) }
    var quickServicePreset by remember { mutableStateOf<String?>(null) }

    if (activeVehicle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = "Maintenance",
                    tint = TextMutedDark,
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Select or register a vehicle to track repairs and service intervals.",
                    color = TextMutedDark,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val vehicle = activeVehicle!!
    val vehicleServicesAll = remember(vehicle.id, allServices) {
        allServices.filter { it.vehicleId == vehicle.id }
    }
    val filteredServices = remember(vehicleServicesAll, searchQuery) {
        vehicleServicesAll.filter {
            searchQuery.isBlank() ||
                it.serviceType.contains(searchQuery, ignoreCase = true) ||
                it.serviceCenter.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
        }
    }
    val vehicleReminders = remember(vehicle.id, allReminders, searchQuery) {
        allReminders
            .filter { it.vehicleId == vehicle.id }
            .filter {
                searchQuery.isBlank() ||
                    it.type.contains(searchQuery, ignoreCase = true) ||
                    it.notes.contains(searchQuery, ignoreCase = true)
            }
    }
    val intervalStatuses = remember(vehicle, vehicleServicesAll) {
        viewModel.getServiceIntervalAlerts(vehicle, vehicleServicesAll)
    }

    val now = System.currentTimeMillis()
    val dayMs = 24L * 60 * 60 * 1000
    val totalMaintenanceSpend = vehicleServicesAll.sumOf { it.cost }
    val activeReminders = vehicleReminders.filter { !it.isCompleted }
    val overdueRemindersCount = activeReminders.count { it.dueDate < now }
    val overdueIntervalsCount = intervalStatuses.count { it.isOverdue }
    val totalUrgentCount = overdueRemindersCount + overdueIntervalsCount
    val dueSoonCount = activeReminders.count { it.dueDate >= now && ((it.dueDate - now) / dayMs) <= 14 } +
        intervalStatuses.count { it.isDueSoon }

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
                text = "Maintenance & Service",
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextLight
            )
            Text(
                text = "${vehicle.name} • ${vehicle.odometer} km odometer",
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
                        val selected = v.id == vehicle.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectVehicle(v.id) },
                            label = { Text("${v.name} (${v.odometer} km)", fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddServiceClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("maintenance_log_service_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpeedTealDark,
                        contentColor = BackgroundDark
                    )
                ) {
                    Icon(imageVector = Icons.Default.Build, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log Repair", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = onAddAlertClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("maintenance_add_alert_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SpeedTealDark),
                    border = BorderStroke(1.2.dp, SpeedTealDark.copy(alpha = 0.7f))
                ) {
                    Icon(imageVector = Icons.Default.NotificationAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Alert", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Summary Telemetry Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Maintenance Spend", fontSize = 11.sp, color = TextMutedDark)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = String.format(Locale.getDefault(), "$%.2f", totalMaintenanceSpend),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SpeedTealDark
                        )
                        Text(
                            text = "${vehicleServicesAll.size} repair & service logs",
                            fontSize = 11.sp,
                            color = TextMutedDark
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    val alertColor = when {
                        totalUrgentCount > 0 -> CoralRedDark
                        dueSoonCount > 0 -> Color(0xFFFFB74D)
                        else -> SpeedTealDark
                    }
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Interval Status", fontSize = 11.sp, color = TextMutedDark)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                totalUrgentCount > 0 -> "$totalUrgentCount Overdue"
                                dueSoonCount > 0 -> "$dueSoonCount Due Soon"
                                else -> "On Schedule"
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = alertColor
                        )
                        Text(
                            text = "${activeReminders.size} active alert(s)",
                            fontSize = 11.sp,
                            color = TextMutedDark
                        )
                    }
                }
            }
        }

        // Filter Chips & Search
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaintenanceFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label, fontSize = 12.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search repairs, workshops, or alerts", color = TextMutedDark) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpeedTealDark,
                    unfocusedBorderColor = TextMutedDark.copy(alpha = 0.3f),
                    focusedTextColor = TextLight,
                    unfocusedTextColor = TextLight
                ),
                singleLine = true
            )
        }

        // UPCOMING INTERVAL ALERTS SECTION
        if (activeFilter == MaintenanceFilter.ALL || activeFilter == MaintenanceFilter.ALERTS) {
            if (intervalStatuses.isNotEmpty() || vehicleReminders.isNotEmpty()) {
                item {
                    Text(
                        text = "UPCOMING INTERVAL ALERTS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SpeedTealDark,
                        letterSpacing = 1.2.sp
                    )
                }
            }

            // Distance-based Interval Progress Cards
            items(intervalStatuses, key = { "interval_${it.serviceType}" }) { status ->
                val accent = when {
                    status.isOverdue -> CoralRedDark
                    status.isDueSoon -> Color(0xFFFFB74D)
                    else -> SpeedTealDark
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = if (status.isOverdue) BorderStroke(1.dp, CoralRedDark.copy(alpha = 0.55f)) else null
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = status.serviceType,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextLight
                                )
                                Text(
                                    text = if (status.targetKm > 0) "Target: ${status.targetKm} km • ${formatMaintenanceDate(status.targetDate)}"
                                    else "Target Date: ${formatMaintenanceDate(status.targetDate)}",
                                    fontSize = 11.sp,
                                    color = TextMutedDark
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = when {
                                        status.isOverdue && status.targetKm > 0 && status.kmRemaining <= 0 -> "OVERDUE ${-status.kmRemaining} km"
                                        status.isOverdue -> "OVERDUE"
                                        status.targetKm > 0 -> "${status.kmRemaining} km left"
                                        else -> "${status.daysRemaining}d left"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (status.targetKm > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(BackgroundDark)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(status.progressFraction)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Last done at ${status.lastOdometer} km",
                                fontSize = 11.sp,
                                color = TextMutedDark
                            )
                            TextButton(
                                onClick = { quickServicePreset = status.serviceType },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("Log Completed", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SpeedTealDark)
                            }
                        }
                    }
                }
            }

            // Scheduled Date/Recurrence Reminders
            items(vehicleReminders, key = { "rem_${it.id}" }) { reminder ->
                ReminderAlertCard(
                    reminder = reminder,
                    nowMillis = now,
                    onComplete = { viewModel.completeReminder(reminder) },
                    onSnooze = { viewModel.snoozeReminder(reminder, 7) },
                    onDelete = { viewModel.deleteReminder(reminder) }
                )
            }

            if (activeFilter == MaintenanceFilter.ALERTS && intervalStatuses.isEmpty() && vehicleReminders.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No interval alerts scheduled yet. Tap 'Add Alert' above to set a maintenance reminder.",
                            color = TextMutedDark,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }
        }

        // REPAIR & SERVICE LOGS TIMELINE
        if (activeFilter == MaintenanceFilter.ALL || activeFilter == MaintenanceFilter.REPAIR_LOGS) {
            item {
                Text(
                    text = "REPAIR & SERVICE LOGS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SpeedTealDark,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (filteredServices.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                    ) {
                        Text(
                            text = "No repair or service logs found. Tap 'Log Repair' to record your maintenance history.",
                            color = TextMutedDark,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(22.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            items(filteredServices, key = { "svc_${it.id}" }) { record ->
                RepairTimelineCard(
                    record = record,
                    currentOdometer = vehicle.odometer,
                    onDelete = { viewModel.deleteServiceRecord(record) }
                )
            }
        }
    }

    quickServicePreset?.let { presetType ->
        AddServiceDialog(
            currentOdometer = vehicle.odometer,
            initialServiceType = presetType,
            onDismiss = { quickServicePreset = null },
            onConfirm = { type, odo, center, cost, desc, date, nextDate, nextOdo ->
                viewModel.addServiceRecord(vehicle.id, type, odo, center, cost, desc, date, nextDate, nextOdo)
                quickServicePreset = null
            }
        )
    }
}

@Composable
private fun ReminderAlertCard(
    reminder: Reminder,
    nowMillis: Long,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onDelete: () -> Unit
) {
    val dayMs = 24L * 60 * 60 * 1000
    val daysDiff = ((reminder.dueDate - nowMillis) / dayMs).toInt()
    val isOverdue = !reminder.isCompleted && reminder.dueDate < nowMillis
    val isDueSoon = !reminder.isCompleted && !isOverdue && daysDiff <= 14

    val badgeColor = when {
        reminder.isCompleted -> SpeedTealDark
        isOverdue -> CoralRedDark
        isDueSoon -> Color(0xFFFFB74D)
        else -> RacingBlueDark
    }
    val statusLabel = when {
        reminder.isCompleted -> "DONE"
        isOverdue -> "OVERDUE ${-daysDiff}d"
        daysDiff == 0 -> "DUE TODAY"
        else -> "IN ${daysDiff}d"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = if (isOverdue) BorderStroke(1.dp, CoralRedDark.copy(alpha = 0.5f)) else null
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(badgeColor.copy(alpha = 0.15f), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (reminder.isCompleted) Icons.Default.CheckCircle else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = reminder.type,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (reminder.isCompleted) TextMutedDark else TextLight
                        )
                        Text(
                            text = "Due ${formatMaintenanceDate(reminder.dueDate)} • ${reminder.interval}",
                            fontSize = 11.sp,
                            color = TextMutedDark
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            if (reminder.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = reminder.notes,
                    fontSize = 12.sp,
                    color = TextMutedDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!reminder.isCompleted) {
                    TextButton(onClick = onSnooze) {
                        Text("Snooze +7d", fontSize = 12.sp, color = TextMutedDark)
                    }
                    TextButton(onClick = onComplete) {
                        Icon(imageVector = Icons.Default.Done, contentDescription = null, modifier = Modifier.size(15.dp), tint = SpeedTealDark)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Complete", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SpeedTealDark)
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete alert",
                        tint = CoralRedDark.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RepairTimelineCard(
    record: ServiceRecord,
    currentOdometer: Int,
    onDelete: () -> Unit
) {
    val isRepair = record.serviceType.contains("repair", ignoreCase = true) ||
        record.serviceType.contains("brake", ignoreCase = true) ||
        record.serviceType.contains("engine", ignoreCase = true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(end = 12.dp, top = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(if (isRepair) CoralRedDark else RacingBlueDark, shape = CircleShape)
                    .border(2.5.dp, BackgroundDark, CircleShape)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(128.dp)
                    .background(RacingBlueDark.copy(alpha = 0.25f))
            )
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (isRepair) CoralRedDark else RacingBlueDark).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (isRepair) "REPAIR" else "SERVICE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isRepair) CoralRedDark else RacingBlueDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = record.serviceType,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TextLight
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Delete log",
                            tint = CoralRedDark.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.LocationOn, contentDescription = "Workshop", tint = SpeedTealDark, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = record.serviceCenter, fontSize = 12.sp, color = TextMutedDark)
                }

                if (record.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = record.description,
                        fontSize = 13.sp,
                        color = TextLight,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "Date", fontSize = 10.sp, color = TextMutedDark)
                        Text(text = formatMaintenanceDate(record.serviceDate), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextLight)
                    }
                    Column {
                        Text(text = "Odometer", fontSize = 10.sp, color = TextMutedDark)
                        Text(text = "${record.odometer} km", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextLight)
                    }
                    Column {
                        Text(text = "Cost", fontSize = 10.sp, color = TextMutedDark)
                        Text(
                            text = String.format(Locale.getDefault(), "$%.2f", record.cost),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SpeedTealDark
                        )
                    }
                }

                if (record.nextServiceKm > 0) {
                    val remaining = record.nextServiceKm - currentOdometer
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = TextMutedDark.copy(alpha = 0.12f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (remaining > 0) {
                            "Next Interval: ${record.nextServiceKm} km ($remaining km left) • ${formatMaintenanceDate(record.nextServiceDate)}"
                        } else {
                            "Interval Reached: ${record.nextServiceKm} km (${-remaining} km past)"
                        },
                        fontSize = 11.sp,
                        color = if (remaining > 0) SpeedTealDark else CoralRedDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun formatMaintenanceDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
