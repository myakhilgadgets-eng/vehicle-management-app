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
private fun expenseDialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SpeedTealDark,
    unfocusedBorderColor = TextMutedDark.copy(alpha = 0.4f),
    focusedLabelColor = SpeedTealDark,
    unfocusedLabelColor = TextMutedDark,
    focusedTextColor = TextLight,
    unfocusedTextColor = TextLight,
    cursorColor = SpeedTealDark
)

@Composable
fun AddExpenseDialog(
    initialCategory: String = "Insurance",
    currentOdometer: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Long, String, Int, Double, Double) -> Unit
) {
    val context = LocalContext.current
    val categories = listOf("Insurance", "Toll", "Parking", "Fuel", "Repair", "Service", "Accessories", "Other")

    var category by remember { mutableStateOf(initialCategory) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var odo by remember { mutableStateOf(if (currentOdometer > 0 && initialCategory == "Fuel") currentOdometer.toString() else "") }
    var fuelPrice by remember { mutableStateOf("") }
    var fuelQty by remember { mutableStateOf("") }
    var expenseDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var validationError by remember { mutableStateOf("") }

    val quickNotesByCategory = when (category) {
        "Insurance" -> listOf("Comprehensive Annual Policy", "6-Month Renewal", "Third-Party Coverage")
        "Toll" -> listOf("Highway Express Toll", "Bridge / Tunnel Pass", "Monthly Toll Tag Reload")
        "Parking" -> listOf("Airport Parking Garage", "Downtown Meter / Garage", "Monthly Reserved Spot")
        "Fuel" -> listOf("Full Tank Refuel", "Highway Pitstop", "Fast Charger Session")
        "Repair" -> listOf("Tire Puncture / Alignment", "Electrical / Sensor Fix", "Body & Glass Repair")
        "Service" -> listOf("Car Wash & Detailing", "Fluid Top-Up", "Wiper & Filter Swap")
        "Accessories" -> listOf("Dashcam / Mount", "All-Weather Mats", "Safety Kit")
        else -> listOf("Registration / Tax Fee", "Roadside Assistance", "Miscellaneous")
    }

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
                    text = "Log Vehicle Expense",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = TextLight,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                Text("Expense Category", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    categories.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c; validationError = "" },
                            label = { Text(c, fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; validationError = "" },
                    label = { Text("Amount ($)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("expense_amount_input"),
                    colors = expenseDialogFieldColors(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = expenseDateMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }
                                expenseDateMillis = picked.timeInMillis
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
                    Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Pick expense date", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Date: ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(expenseDateMillis))}")
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text("Quick Description", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    quickNotesByCategory.forEach { preset ->
                        FilterChip(
                            selected = notes.equals(preset, ignoreCase = true),
                            onClick = { notes = preset },
                            label = { Text(preset, fontSize = 11.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Policy / Provider / Location") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("expense_notes_input"),
                    colors = expenseDialogFieldColors()
                )

                if (category == "Fuel") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Refuel Telemetry (Optional)", color = SpeedTealDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                    OutlinedTextField(
                        value = odo,
                        onValueChange = { odo = it },
                        label = { Text("Odometer Reading (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = expenseDialogFieldColors(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = fuelPrice,
                        onValueChange = {
                            fuelPrice = it
                            val p = it.toDoubleOrNull()
                            val q = fuelQty.toDoubleOrNull()
                            if (p != null && q != null && p > 0 && q > 0) {
                                amount = String.format(Locale.US, "%.2f", p * q)
                            }
                        },
                        label = { Text("Price per Unit ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = expenseDialogFieldColors(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = fuelQty,
                        onValueChange = {
                            fuelQty = it
                            val q = it.toDoubleOrNull()
                            val p = fuelPrice.toDoubleOrNull()
                            if (p != null && q != null && p > 0 && q > 0) {
                                amount = String.format(Locale.US, "%.2f", p * q)
                            }
                        },
                        label = { Text("Volume Filled (L / kWh)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = expenseDialogFieldColors(),
                        singleLine = true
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
                            val parsedAmount = amount.toDoubleOrNull()
                            if (parsedAmount == null || parsedAmount <= 0.0) {
                                validationError = "Please enter a valid positive amount."
                            } else {
                                onConfirm(
                                    category,
                                    parsedAmount,
                                    expenseDateMillis,
                                    notes.trim().ifBlank { "$category entry" },
                                    odo.toIntOrNull() ?: 0,
                                    fuelPrice.toDoubleOrNull() ?: 0.0,
                                    fuelQty.toDoubleOrNull() ?: 0.0
                                )
                            }
                        },
                        modifier = Modifier.testTag("save_expense_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SpeedTealDark, contentColor = BackgroundDark)
                    ) {
                        Text("LOG EXPENSE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
