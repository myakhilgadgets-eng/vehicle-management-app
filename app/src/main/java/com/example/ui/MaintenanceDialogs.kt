package com.example.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
private fun maintenanceFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SpeedTealDark,
    unfocusedBorderColor = TextMutedDark.copy(alpha = 0.4f),
    focusedLabelColor = SpeedTealDark,
    unfocusedLabelColor = TextMutedDark,
    focusedTextColor = TextLight,
    unfocusedTextColor = TextLight,
    cursorColor = SpeedTealDark
)

@Composable
fun AddServiceDialog(
    currentOdometer: Int = 0,
    initialServiceType: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String, Double, String, Long, Long, Int) -> Unit
) {
    val presets = listOf(
        "Oil & Filter Change",
        "Brake Pads Repair",
        "Tire Rotation",
        "Battery Service",
        "Engine Repair",
        "General Inspection"
    )
    val kmIntervalOptions = listOf(5000, 10000, 15000, 0)
    val monthIntervalOptions = listOf(3, 6, 12)

    var type by remember { mutableStateOf(initialServiceType) }
    var odo by remember { mutableStateOf(if (currentOdometer > 0) currentOdometer.toString() else "") }
    var center by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var selectedKmInterval by remember { mutableStateOf(5000) }
    var selectedMonthsInterval by remember { mutableStateOf(6) }
    var validationError by remember { mutableStateOf("") }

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
                    text = "Log Service or Repair",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = TextLight,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Text(
                    text = "Quick Category",
                    color = TextMutedDark,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = type.equals(preset, ignoreCase = true),
                            onClick = { type = preset; validationError = "" },
                            label = { Text(preset, fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = type,
                    onValueChange = { type = it; validationError = "" },
                    label = { Text("Service / Repair Type*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("service_type_input"),
                    colors = maintenanceFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = odo,
                    onValueChange = { odo = it; validationError = "" },
                    label = { Text("Odometer Reading (km)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("service_odometer_input"),
                    colors = maintenanceFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = center,
                    onValueChange = { center = it },
                    label = { Text("Workshop / Service Center") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = maintenanceFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it; validationError = "" },
                    label = { Text("Total Repair / Service Cost ($)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("service_cost_input"),
                    colors = maintenanceFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Parts replaced / work notes") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = maintenanceFieldColors()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Next Interval Target (Distance)",
                    color = TextMutedDark,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    kmIntervalOptions.forEach { km ->
                        FilterChip(
                            selected = selectedKmInterval == km,
                            onClick = { selectedKmInterval = km },
                            label = { Text(if (km > 0) "+$km km" else "None", fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Next Interval Target (Time)",
                    color = TextMutedDark,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    monthIntervalOptions.forEach { months ->
                        FilterChip(
                            selected = selectedMonthsInterval == months,
                            onClick = { selectedMonthsInterval = months },
                            label = { Text("$months Months", fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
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
                            val parsedOdo = odo.toIntOrNull()
                            val parsedCost = cost.toDoubleOrNull()
                            when {
                                type.isBlank() -> validationError = "Enter a service or repair type."
                                parsedOdo == null || parsedOdo < 0 -> validationError = "Enter a valid odometer reading."
                                parsedCost == null || parsedCost < 0.0 -> validationError = "Enter a valid cost."
                                else -> {
                                    val now = System.currentTimeMillis()
                                    val nextDate = now + (selectedMonthsInterval * 30L * 24 * 60 * 60 * 1000)
                                    val nextKm = if (selectedKmInterval > 0) parsedOdo + selectedKmInterval else 0
                                    onConfirm(
                                        type.trim(),
                                        parsedOdo,
                                        center.trim().ifBlank { "Independent Workshop" },
                                        parsedCost,
                                        desc.trim().ifBlank { "Standard maintenance & inspection completed." },
                                        now,
                                        nextDate,
                                        nextKm
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("save_service_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SpeedTealDark, contentColor = BackgroundDark)
                    ) {
                        Text("SAVE LOG", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddReminderDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Long, String, String) -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf("Oil Change") }
    var interval by remember { mutableStateOf("Monthly") }
    var notes by remember { mutableStateOf("") }
    var dueDateMillis by remember {
        mutableStateOf(System.currentTimeMillis() + (15L * 24 * 60 * 60 * 1000))
    }
    var selectedDaysPreset by remember { mutableStateOf<Int?>(15) }

    val types = listOf(
        "Oil Change",
        "Brake Inspection",
        "Tyre Change",
        "Battery",
        "Insurance Renewal",
        "PUC",
        "RC Renewal",
        "Fitness Certificate",
        "Custom Reminder"
    )
    val intervals = listOf("Once", "Weekly", "Monthly", "Yearly")
    val dayPresets = listOf(7, 15, 30, 90)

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
                    text = "Add Interval Alert",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = TextLight,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                Text("Alert Category", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    types.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t, fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text("Recurrence", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    intervals.forEach { i ->
                        FilterChip(
                            selected = interval == i,
                            onClick = { interval = i },
                            label = { Text(i, fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text("Due In", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    dayPresets.forEach { days ->
                        FilterChip(
                            selected = selectedDaysPreset == days,
                            onClick = {
                                selectedDaysPreset = days
                                dueDateMillis = System.currentTimeMillis() + (days * 24L * 60 * 60 * 1000)
                            },
                            label = { Text("${days}d", fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = dueDateMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply { set(y, m, d, 9, 0, 0) }
                                dueDateMillis = picked.timeInMillis
                                selectedDaysPreset = null
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SpeedTealDark),
                    border = BorderStroke(1.dp, SpeedTealDark.copy(alpha = 0.5f))
                ) {
                    Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Pick due date", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Due Date: ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(dueDateMillis))}")
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Alert notes / target mileage") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = maintenanceFieldColors()
                )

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
                        onClick = { onConfirm(type, dueDateMillis, interval, notes.trim()) },
                        modifier = Modifier.testTag("save_reminder_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SpeedTealDark, contentColor = BackgroundDark)
                    ) {
                        Text("SET ALERT", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
