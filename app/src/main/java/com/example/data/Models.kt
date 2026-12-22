package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // Car, Bike, Truck, Scooter
    val brand: String,
    val model: String,
    val year: Int,
    val plateNumber: String,
    val odometer: Int,
    val insuranceCompany: String,
    val purchaseDate: Long, // timestamp
    val chassisNumber: String,
    val engineNumber: String,
    val fuelType: String, // Petrol, Diesel, CNG, EV
    val photoUri: String? = null
)

@Entity(tableName = "service_records")
data class ServiceRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val vehicleId: Int,
    val serviceDate: Long,
    val odometer: Int,
    val serviceCenter: String,
    val serviceType: String,
    val description: String,
    val cost: Double,
    val nextServiceDate: Long,
    val nextServiceKm: Int
)

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val vehicleId: Int,
    val type: String, // Oil Change, Insurance Renewal, PUC, Tyre Change, Battery, Driving Licence, RC Renewal, Fitness Certificate, Custom Reminder
    val dueDate: Long,
    val interval: String, // Once, Daily, Weekly, Monthly, Yearly
    val isCompleted: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val vehicleId: Int,
    val date: Long,
    val category: String, // Repair, Accessories, Parking, Toll, Insurance, Service, Fuel, Other
    val amount: Double,
    val notes: String = "",
    val odometer: Int = 0,
    // Fuel specific
    val fuelPricePerUnit: Double = 0.0,
    val fuelUnits: Double = 0.0
)

@Entity(tableName = "documents")
data class Document(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val vehicleId: Int,
    val name: String,
    val type: String, // Insurance, RC Book, PUC, Driving Licence, Invoice, Photo, Other
    val localPath: String,
    val notes: String = "",
    val expiryDate: Long = 0L
)
