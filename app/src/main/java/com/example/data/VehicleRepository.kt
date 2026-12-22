package com.example.data

import kotlinx.coroutines.flow.Flow

class VehicleRepository(private val database: AppDatabase) {
    private val vehicleDao = database.vehicleDao()
    private val serviceDao = database.serviceRecordDao()
    private val reminderDao = database.reminderDao()
    private val expenseDao = database.expenseDao()
    private val documentDao = database.documentDao()

    // Vehicles
    val allVehicles: Flow<List<Vehicle>> = vehicleDao.getAllVehicles()
    fun getVehicleById(id: Int): Flow<Vehicle?> = vehicleDao.getVehicleById(id)
    suspend fun insertVehicle(vehicle: Vehicle): Long = vehicleDao.insertVehicle(vehicle)
    suspend fun updateVehicle(vehicle: Vehicle) = vehicleDao.updateVehicle(vehicle)
    suspend fun deleteVehicle(vehicle: Vehicle) = vehicleDao.deleteVehicle(vehicle)

    // Service Records
    val allServiceRecords: Flow<List<ServiceRecord>> = serviceDao.getAllServiceRecords()
    fun getServiceRecordsForVehicle(vehicleId: Int): Flow<List<ServiceRecord>> = serviceDao.getServiceRecordsForVehicle(vehicleId)
    suspend fun insertServiceRecord(record: ServiceRecord) = serviceDao.insertServiceRecord(record)
    suspend fun deleteServiceRecord(record: ServiceRecord) = serviceDao.deleteServiceRecord(record)

    // Reminders
    val allReminders: Flow<List<Reminder>> = reminderDao.getAllReminders()
    fun getRemindersForVehicle(vehicleId: Int): Flow<List<Reminder>> = reminderDao.getRemindersForVehicle(vehicleId)
    suspend fun insertReminder(reminder: Reminder) = reminderDao.insertReminder(reminder)
    suspend fun deleteReminder(reminder: Reminder) = reminderDao.deleteReminder(reminder)

    // Expenses
    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()
    fun getExpensesForVehicle(vehicleId: Int): Flow<List<Expense>> = expenseDao.getExpensesForVehicle(vehicleId)
    suspend fun insertExpense(expense: Expense) = expenseDao.insertExpense(expense)
    suspend fun deleteExpense(expense: Expense) = expenseDao.deleteExpense(expense)

    // Documents
    val allDocuments: Flow<List<Document>> = documentDao.getAllDocuments()
    fun getDocumentsForVehicle(vehicleId: Int): Flow<List<Document>> = documentDao.getDocumentsForVehicle(vehicleId)
    suspend fun insertDocument(document: Document): Long = documentDao.insertDocument(document)
    suspend fun deleteDocument(document: Document) = documentDao.deleteDocument(document)
}
