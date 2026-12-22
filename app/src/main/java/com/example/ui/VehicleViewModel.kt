package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.notifications.DocumentRenewalNotifier
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class FuelFillUpStat(
    val expense: Expense,
    val tripDistanceKm: Int?,
    val efficiencyKmPerUnit: Double?,
    val costPerKm: Double?
)

data class ServiceIntervalStatus(
    val serviceType: String,
    val lastOdometer: Int,
    val targetKm: Int,
    val targetDate: Long,
    val kmRemaining: Int,
    val daysRemaining: Int,
    val progressFraction: Float,
    val isOverdue: Boolean,
    val isDueSoon: Boolean
)

data class MonthlySpendPoint(
    val monthLabel: String,
    val amount: Double
)

data class TcoCategoryItem(
    val category: String,
    val amount: Double,
    val percentage: Double
)

data class TcoSummary(
    val totalOwnershipCost: Double,
    val fuelCost: Double,
    val maintenanceCost: Double,
    val insuranceCost: Double,
    val tollAndParkingCost: Double,
    val otherCost: Double,
    val costPerKm: Double?,
    val monthlyAverageCost: Double,
    val costPerDay: Double,
    val ownershipDays: Int,
    val categoryBreakdown: List<TcoCategoryItem>,
    val monthlyTrend: List<MonthlySpendPoint>
)

data class DocumentComplianceSummary(
    val totalCount: Int,
    val expiredCount: Int,
    val expiringSoonCount: Int,
    val validCount: Int,
    val nextExpiringDocument: Document?
)

class VehicleViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = AppDatabase.getDatabase(application)
    private val repository = VehicleRepository(database)
    private val geminiRepository = GeminiRepository()
    private val vaultPrefs = appContext.getSharedPreferences("vehicle_care_vault_prefs", Context.MODE_PRIVATE)

    // State Flows from Repository
    val vehicles: StateFlow<List<Vehicle>> = repository.allVehicles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val serviceRecords: StateFlow<List<ServiceRecord>> = repository.allServiceRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<Reminder>> = repository.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documents: StateFlow<List<Document>> = repository.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Selection State
    private val _selectedVehicleId = MutableStateFlow<Int?>(null)
    val selectedVehicleId: StateFlow<Int?> = _selectedVehicleId.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedVehicle: StateFlow<Vehicle?> = _selectedVehicleId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.getVehicleById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // AI States
    private val _aiHealthReport = MutableStateFlow<String?>(null)
    val aiHealthReport: StateFlow<String?> = _aiHealthReport.asStateFlow()

    private val _aiCostPrediction = MutableStateFlow<String?>(null)
    val aiCostPrediction: StateFlow<String?> = _aiCostPrediction.asStateFlow()

    private val _aiDiagnosticAnswer = MutableStateFlow<String?>(null)
    val aiDiagnosticAnswer: StateFlow<String?> = _aiDiagnosticAnswer.asStateFlow()

    private val _isGeneratingAI = MutableStateFlow(false)
    val isGeneratingAI: StateFlow<Boolean> = _isGeneratingAI.asStateFlow()

    // Document Wallet Security State (PIN Lock)
    private val _isVaultPinEnabled = MutableStateFlow(vaultPrefs.contains("vault_pin_hash"))
    val isVaultPinEnabled: StateFlow<Boolean> = _isVaultPinEnabled.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(!vaultPrefs.contains("vault_pin_hash"))
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    init {
        // Auto-seed sample vehicles if database is empty to present a glorious dashboard out-of-the-box
        viewModelScope.launch {
            vehicles.first() // Wait for initial emission
            if (vehicles.value.isEmpty()) {
                seedMockData()
            }
        }
    }

    fun selectVehicle(vehicleId: Int?) {
        _selectedVehicleId.value = vehicleId
        // Reset AI responses for the new vehicle
        _aiHealthReport.value = null
        _aiCostPrediction.value = null
        _aiDiagnosticAnswer.value = null
    }

    // --- DB Mutations ---
    fun addVehicle(
        name: String,
        type: String,
        brand: String,
        model: String,
        year: Int,
        plateNumber: String,
        odometer: Int,
        insuranceCompany: String,
        fuelType: String,
        chassisNumber: String = "",
        engineNumber: String = "",
        purchaseDate: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            repository.insertVehicle(
                Vehicle(
                    name = name,
                    type = type,
                    brand = brand,
                    model = model,
                    year = year,
                    plateNumber = plateNumber,
                    odometer = odometer,
                    insuranceCompany = insuranceCompany,
                    purchaseDate = purchaseDate,
                    chassisNumber = chassisNumber,
                    engineNumber = engineNumber,
                    fuelType = fuelType
                )
            )
        }
    }

    fun deleteVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            repository.deleteVehicle(vehicle)
            if (_selectedVehicleId.value == vehicle.id) {
                _selectedVehicleId.value = null
            }
        }
    }

    fun updateVehicleOdometer(vehicleId: Int, newOdometer: Int) {
        viewModelScope.launch {
            val currentVehicle = vehicles.value.find { it.id == vehicleId } ?: return@launch
            if (newOdometer >= 0) {
                repository.updateVehicle(currentVehicle.copy(odometer = newOdometer))
            }
        }
    }

    fun addServiceRecord(
        vehicleId: Int,
        type: String,
        odometer: Int,
        center: String,
        cost: Double,
        description: String,
        date: Long = System.currentTimeMillis(),
        nextServiceDate: Long = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000),
        nextServiceKm: Int = odometer + 5000
    ) {
        viewModelScope.launch {
            repository.insertServiceRecord(
                ServiceRecord(
                    vehicleId = vehicleId,
                    serviceType = type,
                    odometer = odometer,
                    serviceCenter = center,
                    cost = cost,
                    description = description,
                    serviceDate = date,
                    nextServiceDate = nextServiceDate,
                    nextServiceKm = nextServiceKm
                )
            )
            // Update vehicle current odometer to match the latest service record if it is higher
            val currentVehicle = vehicles.value.find { it.id == vehicleId }
            if (currentVehicle != null && odometer > currentVehicle.odometer) {
                repository.updateVehicle(currentVehicle.copy(odometer = odometer))
            }
        }
    }

    fun deleteServiceRecord(record: ServiceRecord) {
        viewModelScope.launch {
            repository.deleteServiceRecord(record)
        }
    }

    fun addReminder(
        vehicleId: Int,
        type: String,
        dueDate: Long,
        interval: String,
        notes: String = ""
    ) {
        viewModelScope.launch {
            repository.insertReminder(
                Reminder(
                    vehicleId = vehicleId,
                    type = type,
                    dueDate = dueDate,
                    interval = interval,
                    notes = notes
                )
            )
        }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    fun completeReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.insertReminder(reminder.copy(isCompleted = true))
            val nextIntervalMs = when (reminder.interval) {
                "Daily" -> 1L * 24 * 60 * 60 * 1000
                "Weekly" -> 7L * 24 * 60 * 60 * 1000
                "Monthly" -> 30L * 24 * 60 * 60 * 1000
                "Yearly" -> 365L * 24 * 60 * 60 * 1000
                else -> 0L
            }
            if (nextIntervalMs > 0L) {
                val base = maxOf(reminder.dueDate, System.currentTimeMillis())
                repository.insertReminder(
                    Reminder(
                        vehicleId = reminder.vehicleId,
                        type = reminder.type,
                        dueDate = base + nextIntervalMs,
                        interval = reminder.interval,
                        isCompleted = false,
                        notes = reminder.notes
                    )
                )
            }
        }
    }

    fun snoozeReminder(reminder: Reminder, days: Int = 7) {
        viewModelScope.launch {
            val base = maxOf(reminder.dueDate, System.currentTimeMillis())
            repository.insertReminder(
                reminder.copy(dueDate = base + (days * 24L * 60 * 60 * 1000))
            )
        }
    }

    fun addExpense(
        vehicleId: Int,
        category: String,
        amount: Double,
        date: Long = System.currentTimeMillis(),
        notes: String = "",
        odometer: Int = 0,
        fuelPricePerUnit: Double = 0.0,
        fuelUnits: Double = 0.0
    ) {
        viewModelScope.launch {
            repository.insertExpense(
                Expense(
                    vehicleId = vehicleId,
                    category = category,
                    amount = amount,
                    date = date,
                    notes = notes,
                    odometer = odometer,
                    fuelPricePerUnit = fuelPricePerUnit,
                    fuelUnits = fuelUnits
                )
            )
            // If odometer is higher, update vehicle current odometer
            val currentVehicle = vehicles.value.find { it.id == vehicleId }
            if (currentVehicle != null && odometer > currentVehicle.odometer) {
                repository.updateVehicle(currentVehicle.copy(odometer = odometer))
            }
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("vc_vault_$pin".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun setVaultPin(pin: String) {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            vaultPrefs.edit().putString("vault_pin_hash", hashPin(pin)).apply()
            _isVaultPinEnabled.value = true
            _isVaultUnlocked.value = true
        }
    }

    fun unlockVault(pin: String): Boolean {
        val savedHash = vaultPrefs.getString("vault_pin_hash", null) ?: return true
        val ok = savedHash == hashPin(pin)
        if (ok) {
            _isVaultUnlocked.value = true
        }
        return ok
    }

    fun lockVault() {
        if (_isVaultPinEnabled.value) {
            _isVaultUnlocked.value = false
        }
    }

    fun disableVaultPin() {
        vaultPrefs.edit().remove("vault_pin_hash").apply()
        _isVaultPinEnabled.value = false
        _isVaultUnlocked.value = true
    }

    fun getDocumentComplianceSummary(vehicleDocs: List<Document>): DocumentComplianceSummary {
        val now = System.currentTimeMillis()
        val soonWindowMs = 30L * 24 * 60 * 60 * 1000
        val expiredCount = vehicleDocs.count { it.expiryDate in 1L until now }
        val expiringSoonCount = vehicleDocs.count { it.expiryDate >= now && (it.expiryDate - now) <= soonWindowMs }
        val validCount = vehicleDocs.count { it.expiryDate == 0L || (it.expiryDate - now) > soonWindowMs }
        val nextExpiring = vehicleDocs
            .filter { it.expiryDate > 0L }
            .minByOrNull { it.expiryDate }

        return DocumentComplianceSummary(
            totalCount = vehicleDocs.size,
            expiredCount = expiredCount,
            expiringSoonCount = expiringSoonCount,
            validCount = validCount,
            nextExpiringDocument = nextExpiring
        )
    }

    fun addDocument(
        vehicleId: Int,
        name: String,
        type: String,
        localPath: String,
        expiryDate: Long = 0L,
        notes: String = "",
        scheduleAlert: Boolean = true,
        leadDays: Int = 14
    ) {
        viewModelScope.launch {
            val newDoc = Document(
                vehicleId = vehicleId,
                name = name,
                type = type,
                localPath = localPath,
                expiryDate = expiryDate,
                notes = notes
            )
            val insertedId = repository.insertDocument(newDoc).toInt()
            if (scheduleAlert && expiryDate > 0L) {
                scheduleDocumentRenewalAlertInternal(newDoc.copy(id = insertedId), leadDays)
            }
        }
    }

    fun renewDocument(
        document: Document,
        newExpiryDate: Long,
        newPath: String? = null,
        updatedNotes: String = document.notes,
        scheduleAlert: Boolean = true,
        leadDays: Int = 14
    ) {
        viewModelScope.launch {
            val updated = document.copy(
                expiryDate = newExpiryDate,
                localPath = newPath?.takeIf { it.isNotBlank() } ?: document.localPath,
                notes = updatedNotes
            )
            repository.insertDocument(updated)
            if (scheduleAlert && newExpiryDate > 0L) {
                scheduleDocumentRenewalAlertInternal(updated, leadDays)
            }
        }
    }

    fun scheduleDocumentRenewalAlert(document: Document, leadDays: Int = 14) {
        viewModelScope.launch {
            scheduleDocumentRenewalAlertInternal(document, leadDays)
        }
    }

    private suspend fun scheduleDocumentRenewalAlertInternal(document: Document, leadDays: Int) {
        if (document.expiryDate <= 0L) return
        val dayMs = 24L * 60 * 60 * 1000
        val leadMs = leadDays * dayMs
        val now = System.currentTimeMillis()
        val triggerAt = (document.expiryDate - leadMs).coerceAtLeast(now + 10_000L)
        val formattedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(document.expiryDate))
        val vehicleName = vehicles.value.find { it.id == document.vehicleId }?.name ?: "Vehicle"

        val reminderType = when (document.type) {
            "Insurance" -> "Insurance Renewal"
            "Driver License" -> "Driving Licence"
            "Vehicle Registration", "RC Book" -> "RC Renewal"
            "PUC" -> "PUC"
            else -> "${document.type} Renewal"
        }

        repository.insertReminder(
            Reminder(
                vehicleId = document.vehicleId,
                type = reminderType,
                dueDate = document.expiryDate,
                interval = "Yearly",
                notes = "${document.name} expires on $formattedDate"
            )
        )

        DocumentRenewalNotifier.scheduleRenewalNotification(
            context = appContext,
            docId = document.id.coerceAtLeast(1),
            title = "$vehicleName • ${document.name} Renewal",
            body = "${document.type} expires on $formattedDate. Tap to review and renew in your Document Wallet.",
            triggerAtMillis = triggerAt
        )
    }

    fun sendExpirySummaryNotification(vehicle: Vehicle, vehicleDocs: List<Document>): Boolean {
        val now = System.currentTimeMillis()
        val soonWindowMs = 30L * 24 * 60 * 60 * 1000
        val urgentDocs = vehicleDocs.filter { it.expiryDate > 0L && (it.expiryDate - now) <= soonWindowMs }
        val targetDoc = urgentDocs.minByOrNull { it.expiryDate } ?: vehicleDocs.filter { it.expiryDate > 0L }.minByOrNull { it.expiryDate }

        val (title, body) = if (urgentDocs.isNotEmpty() && targetDoc != null) {
            val daysLeft = ((targetDoc.expiryDate - now) / (24L * 60 * 60 * 1000)).toInt()
            val statusText = if (daysLeft < 0) "expired ${-daysLeft} day(s) ago" else "expires in $daysLeft day(s)"
            "${vehicle.name} Document Renewal Alert" to "${urgentDocs.size} document(s) need attention. ${targetDoc.name} (${targetDoc.type}) $statusText."
        } else if (targetDoc != null) {
            val formatted = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(targetDoc.expiryDate))
            "${vehicle.name} Compliance Active" to "All documents are valid. Next renewal: ${targetDoc.name} on $formatted."
        } else {
            "${vehicle.name} Document Wallet" to "Add expiry dates to insurance, license, and registration documents to receive renewal alerts."
        }

        return DocumentRenewalNotifier.showNotification(
            context = appContext,
            notificationId = 8000 + vehicle.id,
            title = title,
            body = body
        )
    }

    fun deleteDocument(document: Document) {
        viewModelScope.launch {
            DocumentRenewalNotifier.cancelScheduledNotification(appContext, document.id)
            if (document.localPath.contains("vault_docs")) {
                runCatching { File(document.localPath).delete() }
            }
            repository.deleteDocument(document)
        }
    }

    // --- AI Operations ---
    fun runAIHealthCheck() {
        val vehicle = selectedVehicle.value ?: return
        _isGeneratingAI.value = true
        _aiHealthReport.value = null
        viewModelScope.launch {
            val vehicleServices = serviceRecords.value.filter { it.vehicleId == vehicle.id }
            val vehicleExpenses = expenses.value.filter { it.vehicleId == vehicle.id }
            _aiHealthReport.value = geminiRepository.getVehicleHealthAnalysis(
                vehicle = vehicle,
                services = vehicleServices,
                expenses = vehicleExpenses
            )
            _isGeneratingAI.value = false
        }
    }

    fun runAICostForecast() {
        val vehicle = selectedVehicle.value ?: return
        _isGeneratingAI.value = true
        _aiCostPrediction.value = null
        viewModelScope.launch {
            val vehicleServices = serviceRecords.value.filter { it.vehicleId == vehicle.id }
            val vehicleExpenses = expenses.value.filter { it.vehicleId == vehicle.id }
            _aiCostPrediction.value = geminiRepository.getCostPrediction(
                vehicle = vehicle,
                services = vehicleServices,
                expenses = vehicleExpenses
            )
            _isGeneratingAI.value = false
        }
    }

    fun askDiagnosticQuestion(question: String) {
        val vehicle = selectedVehicle.value ?: return
        _isGeneratingAI.value = true
        _aiDiagnosticAnswer.value = null
        viewModelScope.launch {
            val vehicleServices = serviceRecords.value.filter { it.vehicleId == vehicle.id }
            val prompt = """
                You are an expert mechanic AI. Provide quick, accurate, safe car diagnostics.
                Vehicle: ${vehicle.brand} ${vehicle.model} (${vehicle.year}), Odometer: ${vehicle.odometer} km
                User's active symptom/question: "$question"
                
                Please answer in elegant bullet points:
                1. **Likely Cause(s)**: What is causing this?
                2. **Severity / Safety Level**: Is it safe to drive? (Low, Medium, Critical)
                3. **Diagnostic Check**: What should the driver check or ask their local mechanic?
                Keep it highly concise and clear.
            """.trimIndent()
            _aiDiagnosticAnswer.value = geminiRepository.getAIResponse(prompt)
            _isGeneratingAI.value = false
        }
    }

    // --- Analytics Helper Calculations ---
    fun getTotalExpenses(): Double {
        val servicesSum = serviceRecords.value.sumOf { it.cost }
        val expensesSum = expenses.value.sumOf { it.amount }
        return servicesSum + expensesSum
    }

    fun getFuelCostThisMonth(): Double {
        val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val cal = Calendar.getInstance()

        return expenses.value
            .filter { it.category == "Fuel" }
            .filter {
                cal.timeInMillis = it.date
                cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
            }
            .sumOf { it.amount }
    }

    fun getFuelMileageList(vehicleId: Int? = null): List<Pair<Long, Double>> {
        // Returns a list of Date and Mileage (Efficiency) calculated between consecutive fuel fillups
        val fuelExpenses = expenses.value
            .filter {
                (vehicleId == null || it.vehicleId == vehicleId) &&
                    it.category == "Fuel" && it.odometer > 0 && it.fuelUnits > 0.0
            }
            .sortedBy { it.odometer }

        if (fuelExpenses.size < 2) return emptyList()

        val results = mutableListOf<Pair<Long, Double>>()
        for (i in 1 until fuelExpenses.size) {
            val prev = fuelExpenses[i - 1]
            val curr = fuelExpenses[i]
            val dist = curr.odometer - prev.odometer
            if (dist > 0) {
                val efficiency = dist / curr.fuelUnits // km per liter
                results.add(Pair(curr.date, efficiency))
            }
        }
        return results
    }

    fun getFuelFillUpStats(
        vehicleId: Int,
        allExpenses: List<Expense> = expenses.value
    ): List<FuelFillUpStat> {
        val fuelEntries = allExpenses
            .filter { it.vehicleId == vehicleId && it.category == "Fuel" }
            .sortedWith(compareBy<Expense> { it.date }.thenBy { it.odometer })

        if (fuelEntries.isEmpty()) return emptyList()

        val stats = mutableListOf<FuelFillUpStat>()
        var lastOdometerEntry: Expense? = null

        for (entry in fuelEntries) {
            var tripDistance: Int? = null
            var efficiency: Double? = null
            var costPerKm: Double? = null

            if (entry.odometer > 0 && lastOdometerEntry != null && entry.odometer > lastOdometerEntry.odometer) {
                val dist = entry.odometer - lastOdometerEntry.odometer
                tripDistance = dist
                if (entry.fuelUnits > 0.0) {
                    efficiency = dist / entry.fuelUnits
                }
                if (entry.amount > 0.0) {
                    costPerKm = entry.amount / dist
                }
            }

            if (entry.odometer > 0) {
                lastOdometerEntry = entry
            }

            stats.add(
                FuelFillUpStat(
                    expense = entry,
                    tripDistanceKm = tripDistance,
                    efficiencyKmPerUnit = efficiency,
                    costPerKm = costPerKm
                )
            )
        }
        return stats
    }

    fun computeHealthScore(
        vehicle: Vehicle?,
        vehicleServices: List<ServiceRecord>,
        vehicleReminders: List<Reminder>
    ): Triple<Int, String, String> {
        if (vehicle == null) {
            return Triple(0, "N/A", "Select or add a vehicle to monitor oil life and maintenance status.")
        }
        val now = System.currentTimeMillis()
        val overdueCount = vehicleReminders.count { !it.isCompleted && it.dueDate < now }
        val latestService = vehicleServices.maxByOrNull { it.serviceDate }
        val kmSinceService = if (latestService != null) {
            (vehicle.odometer - latestService.odometer).coerceAtLeast(0)
        } else {
            vehicle.odometer
        }
        val nextTargetKm = latestService?.nextServiceKm?.takeIf { it > 0 } ?: (vehicle.odometer + 5000)
        val kmRemaining = (nextTargetKm - vehicle.odometer).coerceAtLeast(0)

        var score = 95
        score -= (kmSinceService / 500).coerceAtMost(35)
        score -= overdueCount * 15
        if (vehicleServices.isEmpty()) score -= 10
        score = score.coerceIn(20, 100)

        val rating = when {
            score >= 80 -> "Optimal"
            score >= 60 -> "Good"
            score >= 40 -> "Fair"
            else -> "Due Soon"
        }

        val summary = if (overdueCount > 0) {
            "$overdueCount overdue reminder(s). Check your service schedule and next milestone in ${kmRemaining} km."
        } else if (latestService != null) {
            "Last serviced at ${latestService.odometer} km. Next milestone in $kmRemaining km."
        } else {
            "No service history logged yet. Next inspection recommended in $kmRemaining km."
        }

        return Triple(score, rating, summary)
    }

    fun getServiceIntervalAlerts(
        vehicle: Vehicle,
        vehicleServices: List<ServiceRecord>
    ): List<ServiceIntervalStatus> {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60 * 60 * 1000
        return vehicleServices
            .filter { it.nextServiceKm > 0 || it.nextServiceDate > 0L }
            .groupBy { it.serviceType }
            .values
            .mapNotNull { group -> group.maxByOrNull { it.serviceDate } }
            .map { latest ->
                val kmTarget = latest.nextServiceKm
                val kmRemaining = if (kmTarget > 0) kmTarget - vehicle.odometer else Int.MAX_VALUE
                val intervalSpan = (kmTarget - latest.odometer).coerceAtLeast(1)
                val kmProgress = if (kmTarget > 0) {
                    ((vehicle.odometer - latest.odometer).toFloat() / intervalSpan.toFloat()).coerceIn(0f, 1.2f)
                } else 0f

                val daysRemaining = if (latest.nextServiceDate > 0L) {
                    ((latest.nextServiceDate - now) / dayMs).toInt()
                } else Int.MAX_VALUE

                val isOverdue = (kmTarget > 0 && kmRemaining <= 0) || (latest.nextServiceDate > 0L && daysRemaining < 0)
                val isDueSoon = !isOverdue && ((kmTarget > 0 && kmRemaining <= 1000) || (latest.nextServiceDate > 0L && daysRemaining <= 14))

                ServiceIntervalStatus(
                    serviceType = latest.serviceType,
                    lastOdometer = latest.odometer,
                    targetKm = kmTarget,
                    targetDate = latest.nextServiceDate,
                    kmRemaining = kmRemaining,
                    daysRemaining = daysRemaining,
                    progressFraction = kmProgress.coerceIn(0f, 1f),
                    isOverdue = isOverdue,
                    isDueSoon = isDueSoon
                )
            }
            .sortedBy { it.kmRemaining }
    }

    fun computeTcoSummary(
        vehicle: Vehicle,
        vehicleExpenses: List<Expense>,
        vehicleServices: List<ServiceRecord>
    ): TcoSummary {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60 * 60 * 1000

        val fuelCost = vehicleExpenses.filter { it.category.equals("Fuel", ignoreCase = true) }.sumOf { it.amount }
        val insuranceCost = vehicleExpenses.filter { it.category.equals("Insurance", ignoreCase = true) }.sumOf { it.amount }
        val tollCost = vehicleExpenses.filter { it.category.equals("Toll", ignoreCase = true) }.sumOf { it.amount }
        val parkingCost = vehicleExpenses.filter { it.category.equals("Parking", ignoreCase = true) }.sumOf { it.amount }
        val expenseRepairServiceCost = vehicleExpenses
            .filter { it.category.equals("Repair", ignoreCase = true) || it.category.equals("Service", ignoreCase = true) }
            .sumOf { it.amount }
        val serviceRecordCost = vehicleServices.sumOf { it.cost }
        val maintenanceCost = expenseRepairServiceCost + serviceRecordCost
        val accessoriesCost = vehicleExpenses.filter { it.category.equals("Accessories", ignoreCase = true) }.sumOf { it.amount }
        val miscOtherCost = vehicleExpenses
            .filter {
                it.category !in listOf("Fuel", "Insurance", "Toll", "Parking", "Repair", "Service", "Accessories")
            }
            .sumOf { it.amount }
        val otherCost = accessoriesCost + miscOtherCost

        val totalOwnershipCost = fuelCost + maintenanceCost + insuranceCost + tollCost + parkingCost + otherCost

        val earliestTx = listOfNotNull(
            vehicle.purchaseDate.takeIf { it > 0L },
            vehicleExpenses.minOfOrNull { it.date },
            vehicleServices.minOfOrNull { it.serviceDate }
        ).minOrNull() ?: now

        val ownershipDays = (((now - earliestTx) / dayMs).toInt()).coerceAtLeast(1)
        val ownershipMonths = (ownershipDays / 30.0).coerceAtLeast(1.0)

        val costPerKm = if (vehicle.odometer > 0 && totalOwnershipCost > 0.0) {
            totalOwnershipCost / vehicle.odometer.toDouble()
        } else null
        val monthlyAverageCost = totalOwnershipCost / ownershipMonths
        val costPerDay = totalOwnershipCost / ownershipDays.toDouble()

        val rawCategories = listOf(
            "Fuel" to fuelCost,
            "Service & Repair" to maintenanceCost,
            "Insurance" to insuranceCost,
            "Tolls" to tollCost,
            "Parking" to parkingCost,
            "Accessories & Other" to otherCost
        ).filter { it.second > 0.0 }
            .sortedByDescending { it.second }

        val categoryBreakdown = rawCategories.map { (cat, amt) ->
            TcoCategoryItem(
                category = cat,
                amount = amt,
                percentage = if (totalOwnershipCost > 0.0) (amt / totalOwnershipCost) * 100.0 else 0.0
            )
        }

        // Last 6 months spend trend (expenses + service records)
        val monthFormat = java.text.SimpleDateFormat("MMM", java.util.Locale.getDefault())
        val cal = Calendar.getInstance()
        val monthlyTrend = (5 downTo 0).map { offset ->
            val targetCal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val targetMonth = targetCal.get(Calendar.MONTH)
            val targetYear = targetCal.get(Calendar.YEAR)

            val expSum = vehicleExpenses.filter {
                cal.timeInMillis = it.date
                cal.get(Calendar.MONTH) == targetMonth && cal.get(Calendar.YEAR) == targetYear
            }.sumOf { it.amount }

            val svcSum = vehicleServices.filter {
                cal.timeInMillis = it.serviceDate
                cal.get(Calendar.MONTH) == targetMonth && cal.get(Calendar.YEAR) == targetYear
            }.sumOf { it.cost }

            MonthlySpendPoint(
                monthLabel = monthFormat.format(targetCal.time),
                amount = expSum + svcSum
            )
        }

        return TcoSummary(
            totalOwnershipCost = totalOwnershipCost,
            fuelCost = fuelCost,
            maintenanceCost = maintenanceCost,
            insuranceCost = insuranceCost,
            tollAndParkingCost = tollCost + parkingCost,
            otherCost = otherCost,
            costPerKm = costPerKm,
            monthlyAverageCost = monthlyAverageCost,
            costPerDay = costPerDay,
            ownershipDays = ownershipDays,
            categoryBreakdown = categoryBreakdown,
            monthlyTrend = monthlyTrend
        )
    }

    // --- Data Export to CSV ---
    fun exportDataAsCSV(): String {
        val sb = java.lang.StringBuilder()
        sb.append("VEHICLES EXPORT\n")
        sb.append("ID,Name,Type,Brand,Model,Plate,Odometer,FuelType\n")
        vehicles.value.forEach {
            sb.append("${it.id},${it.name},${it.type},${it.brand},${it.model},${it.plateNumber},${it.odometer},${it.fuelType}\n")
        }
        sb.append("\nEXPENSES EXPORT\n")
        sb.append("VehicleID,Date,Category,Amount,Notes\n")
        expenses.value.forEach {
            sb.append("${it.vehicleId},${it.date},${it.category},${it.amount},${it.notes}\n")
        }
        sb.append("\nSERVICE HISTORY EXPORT\n")
        sb.append("VehicleID,Date,Type,Center,Cost,Odometer\n")
        serviceRecords.value.forEach {
            sb.append("${it.vehicleId},${it.serviceDate},${it.serviceType},${it.serviceCenter},${it.cost},${it.odometer}\n")
        }
        return sb.toString()
    }

    // --- Seeding Prepopulated Database Mock ---
    private suspend fun seedMockData() {
        val now = System.currentTimeMillis()
        val oneMonthAgo = now - (30L * 24 * 60 * 60 * 1000)
        val threeMonthsAgo = now - (90L * 24 * 60 * 60 * 1000)

        // Seed Vehicle 1: Roadster Spark
        val vehicle1Id = repository.insertVehicle(
            Vehicle(
                name = "Cyber Tesla",
                type = "Car",
                brand = "Tesla",
                model = "Model 3 Performance",
                year = 2024,
                plateNumber = "AI-CHIP-77",
                odometer = 12450,
                insuranceCompany = "Progressive AI Safeco",
                purchaseDate = threeMonthsAgo,
                chassisNumber = "TSLA3X99201ASB",
                engineNumber = "DUAL-MOTOR-P",
                fuelType = "EV",
                photoUri = null
            )
        ).toInt()

        // Seed Vehicle 2: Adventure Beast
        val vehicle2Id = repository.insertVehicle(
            Vehicle(
                name = "Adventure Boxer",
                type = "Bike",
                brand = "BMW",
                model = "R 1250 GS",
                year = 2023,
                plateNumber = "M-GS-1250",
                odometer = 8320,
                insuranceCompany = "Allianz Moto Allianz",
                purchaseDate = threeMonthsAgo,
                chassisNumber = "BMWGS99018247",
                engineNumber = "BOXER-1254",
                fuelType = "Petrol",
                photoUri = null
            )
        ).toInt()

        // Seed Service Records
        repository.insertServiceRecord(
            ServiceRecord(
                vehicleId = vehicle1Id,
                serviceDate = oneMonthAgo,
                odometer = 10000,
                serviceCenter = "Tesla Gigaservice Austin",
                serviceType = "General Inspection",
                description = "Full battery cell diagnostic, cabin air filter swap, tyre rotation.",
                cost = 149.0,
                nextServiceDate = now + (180L * 24 * 60 * 60 * 1000),
                nextServiceKm = 20000
            )
        )

        repository.insertServiceRecord(
            ServiceRecord(
                vehicleId = vehicle2Id,
                serviceDate = oneMonthAgo,
                odometer = 5000,
                serviceCenter = "BMW Motorrad Munich",
                serviceType = "Oil & Filter Change",
                description = "Premium Synthetic Boxer Oil, shaft drive inspection, brake pad thickness validation.",
                cost = 210.0,
                nextServiceDate = now + (90L * 24 * 60 * 60 * 1000),
                nextServiceKm = 9000
            )
        )

        repository.insertServiceRecord(
            ServiceRecord(
                vehicleId = vehicle2Id,
                serviceDate = now - (10L * 24 * 60 * 60 * 1000),
                odometer = 7800,
                serviceCenter = "Alpine Moto Workshop",
                serviceType = "Brake Pads Repair",
                description = "Replaced front sintered brake pads and bled DOT 4 hydraulic fluid.",
                cost = 165.0,
                nextServiceDate = now + (180L * 24 * 60 * 60 * 1000),
                nextServiceKm = 18000
            )
        )

        // Seed Expenses
        repository.insertExpense(
            Expense(
                vehicleId = vehicle2Id,
                date = threeMonthsAgo + (15L * 24 * 60 * 60 * 1000),
                category = "Fuel",
                amount = 21.80,
                notes = "Shell V-Power 98",
                odometer = 4780,
                fuelPricePerUnit = 1.82,
                fuelUnits = 11.98
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle2Id,
                date = oneMonthAgo,
                category = "Fuel",
                amount = 22.50,
                notes = "Premium Unleaded 98 fillup",
                odometer = 5120,
                fuelPricePerUnit = 1.85,
                fuelUnits = 12.16
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle2Id,
                date = now - (15L * 24 * 60 * 60 * 1000),
                category = "Fuel",
                amount = 24.10,
                notes = "Premium Unleaded 98 fillup",
                odometer = 5480,
                fuelPricePerUnit = 1.90,
                fuelUnits = 12.68
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle2Id,
                date = now - (5L * 24 * 60 * 60 * 1000),
                category = "Fuel",
                amount = 25.40,
                notes = "Alpine Highway BP Ultimate",
                odometer = 5890,
                fuelPricePerUnit = 1.92,
                fuelUnits = 13.23
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle1Id,
                date = oneMonthAgo,
                category = "Fuel",
                amount = 18.20,
                notes = "Tesla Supercharger V3",
                odometer = 11420,
                fuelPricePerUnit = 0.35,
                fuelUnits = 52.0
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle1Id,
                date = now - (10L * 24 * 60 * 60 * 1000),
                category = "Fuel",
                amount = 19.60,
                notes = "Tesla Supercharger V3",
                odometer = 11850,
                fuelPricePerUnit = 0.36,
                fuelUnits = 54.4
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle1Id,
                date = now - (2L * 24 * 60 * 60 * 1000),
                category = "Fuel",
                amount = 17.50,
                notes = "Home Wall Connector",
                odometer = 12210,
                fuelPricePerUnit = 0.28,
                fuelUnits = 62.5
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle1Id,
                date = oneMonthAgo,
                category = "Accessories",
                amount = 350.0,
                notes = "All-weather luxury floor mats and glass roof shade mesh."
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle1Id,
                date = now - (5L * 24 * 60 * 60 * 1000),
                category = "Toll",
                amount = 12.40,
                notes = "Express lane toll auto-debit"
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle1Id,
                date = now - (45L * 24 * 60 * 60 * 1000),
                category = "Insurance",
                amount = 640.00,
                notes = "6-Month Comprehensive EV Policy"
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle1Id,
                date = now - (3L * 24 * 60 * 60 * 1000),
                category = "Parking",
                amount = 18.50,
                notes = "Downtown EV Garage & Charging Bay"
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle2Id,
                date = now - (60L * 24 * 60 * 60 * 1000),
                category = "Insurance",
                amount = 420.00,
                notes = "Allianz Moto Annual Coverage"
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle2Id,
                date = now - (7L * 24 * 60 * 60 * 1000),
                category = "Toll",
                amount = 16.00,
                notes = "Brenner Alpine Motorway Pass"
            )
        )

        repository.insertExpense(
            Expense(
                vehicleId = vehicle2Id,
                date = now - (2L * 24 * 60 * 60 * 1000),
                category = "Parking",
                amount = 9.00,
                notes = "City Center Covered Moto Parking"
            )
        )

        // Seed Reminders
        repository.insertReminder(
            Reminder(
                vehicleId = vehicle1Id,
                type = "Insurance Renewal",
                dueDate = now + (45L * 24 * 60 * 60 * 1000),
                interval = "Yearly",
                notes = "Check Allianz and Progressive quotes online."
            )
        )

        repository.insertReminder(
            Reminder(
                vehicleId = vehicle2Id,
                type = "Oil Change",
                dueDate = now + (15L * 24 * 60 * 60 * 1000),
                interval = "Monthly",
                notes = "BMW Motorrad recommends boxer oil swap every 5,000 km."
            )
        )

        repository.insertReminder(
            Reminder(
                vehicleId = vehicle1Id,
                type = "PUC",
                dueDate = now + (20L * 24 * 60 * 60 * 1000),
                interval = "Yearly",
                notes = "State emission certificate test required."
            )
        )

        // Seed Document Records
        repository.insertDocument(
            Document(
                vehicleId = vehicle1Id,
                name = "Comprehensive EV Policy",
                type = "Insurance",
                localPath = "",
                expiryDate = now + (12L * 24 * 60 * 60 * 1000),
                notes = "Policy #POL-8842-TSL • Progressive AI Safeco"
            )
        )

        repository.insertDocument(
            Document(
                vehicleId = vehicle1Id,
                name = "Primary Driver License",
                type = "Driver License",
                localPath = "",
                expiryDate = now + (240L * 24 * 60 * 60 * 1000),
                notes = "License #DL-TX-904812 • Class C Verified"
            )
        )

        repository.insertDocument(
            Document(
                vehicleId = vehicle1Id,
                name = "State Vehicle Registration",
                type = "Vehicle Registration",
                localPath = "",
                expiryDate = now + (620L * 24 * 60 * 60 * 1000),
                notes = "Reg #AI-CHIP-77 • State DMV Title & RC"
            )
        )

        repository.insertDocument(
            Document(
                vehicleId = vehicle2Id,
                name = "Allianz Moto Insurance",
                type = "Insurance",
                localPath = "",
                expiryDate = now + (190L * 24 * 60 * 60 * 1000),
                notes = "Policy #ALZ-MOTO-1250 • Full Touring Cover"
            )
        )

        repository.insertDocument(
            Document(
                vehicleId = vehicle2Id,
                name = "Motorcycle Registration (RC)",
                type = "Vehicle Registration",
                localPath = "",
                expiryDate = now + (22L * 24 * 60 * 60 * 1000),
                notes = "Reg #M-GS-1250 • Regional Transport Office"
            )
        )
    }
}

class VehicleViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VehicleViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return VehicleViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
