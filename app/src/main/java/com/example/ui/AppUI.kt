package com.example.ui

import android.app.DatePickerDialog
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

// Main App Navigation Shell state
enum class AppScreen {
    Onboarding,
    Auth,
    Dashboard,
    Vehicles,
    Services,
    Expenses,
    FuelTracker,
    AIInsights,
    Documents,
    Settings
}

@Composable
fun MainAppShell(viewModel: VehicleViewModel) {
    var currentScreen by remember { mutableStateOf(AppScreen.Onboarding) }
    var activeTab by remember { mutableStateOf(AppScreen.Dashboard) }
    var userEmail by remember { mutableStateOf("") }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
            fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
        },
        label = "ScreenTransition"
    ) { screen ->
        when (screen) {
            AppScreen.Onboarding -> OnboardingScreen(
                onFinish = { currentScreen = AppScreen.Auth }
            )
            AppScreen.Auth -> {
                BackHandler { currentScreen = AppScreen.Onboarding }
                AuthScreen(
                    onLoginSuccess = { email ->
                        userEmail = email
                        currentScreen = AppScreen.Dashboard
                    }
                )
            }
            else -> {
                BackHandler(enabled = activeTab != AppScreen.Dashboard) {
                    activeTab = AppScreen.Dashboard
                }
                DashboardShell(
                    viewModel = viewModel,
                    userEmail = userEmail,
                    activeTab = activeTab,
                    onTabSelected = { activeTab = it },
                    onLogout = {
                        currentScreen = AppScreen.Auth
                        activeTab = AppScreen.Dashboard
                    }
                )
            }
        }
    }
}

// ========================
// ONBOARDING SCREEN
// ========================
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val steps = listOf(
        Triple(
            "Track Maintenance",
            "Effortlessly log every service, oil change, and parts replacement to keep your vehicle in prime racing condition.",
            Icons.Default.Build
        ),
        Triple(
            "Fuel & Expense Insights",
            "Monitor fuel mileage efficiency and log general expenses with clean, high-contrast monthly breakdown charts.",
            Icons.Default.Star
        ),
        Triple(
            "AI Mechanics Garage",
            "Unlock instant vehicle health scoring, diagnostic checkers, and cost predictions powered by Gemini.",
            Icons.Default.AutoAwesome
        )
    )
    var currentStep by remember { mutableStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(DarkSleekGradient))
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = "App Icon",
                    tint = SpeedTealDark,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "VEHICLE CARE",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = TextLight,
                    letterSpacing = 2.sp
                )
            }

            // Body
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                // Interactive Icon Container
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(140.dp)
                        .background(
                            Brush.linearGradient(PremiumGradient),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .padding(24.dp)
                ) {
                    Icon(
                        imageVector = steps[currentStep].third,
                        contentDescription = "Feature Icon",
                        tint = BackgroundDark,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(40.dp))

                Text(
                    text = steps[currentStep].first,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    color = TextLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = steps[currentStep].second,
                    fontSize = 15.sp,
                    color = TextMutedDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                    lineHeight = 22.sp
                )
            }

            // Footer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Step Indicators
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 32.dp)
                ) {
                    steps.forEachIndexed { index, _ ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (index == currentStep) 24.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (index == currentStep) SpeedTealDark else TextMutedDark.copy(alpha = 0.5f))
                        )
                    }
                }

                Button(
                    onClick = {
                        if (currentStep < steps.size - 1) {
                            currentStep++
                        } else {
                            onFinish()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("onboarding_next_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RacingBlueDark,
                        contentColor = BackgroundDark
                    )
                ) {
                    Text(
                        text = if (currentStep == steps.size - 1) "GET STARTED" else "CONTINUE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next Icon"
                    )
                }
            }
        }
    }
}

// ========================
// AUTHENTICATION SCREEN
// ========================
@Composable
fun AuthScreen(onLoginSuccess: (String) -> Unit) {
    var email by remember { mutableStateOf("driver@vehiclecare.com") }
    var password by remember { mutableStateOf("premiumPass") }
    var errorMessage by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(DarkSleekGradient))
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon
            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = "Car Icon",
                tint = RacingBlueDark,
                modifier = Modifier
                    .size(80.dp)
                    .padding(bottom = 16.dp)
            )

            Text(
                text = if (isSignUp) "Create Account" else "Welcome Back",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 32.sp,
                color = TextLight
            )

            Text(
                text = if (isSignUp) "Sign up for premium garage diagnostics" else "Log in to manage your active fleet",
                fontSize = 14.sp,
                color = TextMutedDark,
                modifier = Modifier.padding(top = 4.dp, bottom = 32.dp)
            )

            // Form Cards
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address", color = TextMutedDark) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpeedTealDark,
                            unfocusedBorderColor = TextMutedDark.copy(alpha = 0.5f),
                            focusedLabelColor = SpeedTealDark,
                            unfocusedLabelColor = TextMutedDark,
                            focusedTextColor = TextLight,
                            unfocusedTextColor = TextLight
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password", color = TextMutedDark) },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpeedTealDark,
                            unfocusedBorderColor = TextMutedDark.copy(alpha = 0.5f),
                            focusedLabelColor = SpeedTealDark,
                            unfocusedLabelColor = TextMutedDark,
                            focusedTextColor = TextLight,
                            unfocusedTextColor = TextLight
                        ),
                        singleLine = true
                    )

                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = CoralRedDark,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (email.isEmpty() || password.isEmpty()) {
                                errorMessage = "Fields cannot be empty"
                            } else {
                                onLoginSuccess(email)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RacingBlueDark, contentColor = BackgroundDark)
                    ) {
                        Text(
                            text = if (isSignUp) "SIGN UP" else "LOG IN",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { onLoginSuccess("driver@vehiclecare.com") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("guest_continue_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SpeedTealDark),
                        border = BorderStroke(1.dp, SpeedTealDark)
                    ) {
                        Icon(imageVector = Icons.Default.DirectionsCar, contentDescription = "Quick Garage Entry")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("CONTINUE TO GARAGE", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            TextButton(
                onClick = { isSignUp = !isSignUp }
            ) {
                Text(
                    text = if (isSignUp) "Already have an account? Log In" else "New to Vehicle Care? Create Account",
                    color = SpeedTealDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ========================
// CORE DASHBOARD SHELL
// ========================
@Composable
fun DashboardShell(
    viewModel: VehicleViewModel,
    userEmail: String,
    activeTab: AppScreen,
    onTabSelected: (AppScreen) -> Unit,
    onLogout: () -> Unit
) {
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var showAddServiceDialog by remember { mutableStateOf(false) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }
    var showAddDocumentDialog by remember { mutableStateOf(false) }

    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()

    // Auto-select first vehicle if none selected
    LaunchedEffect(vehicles) {
        if (vehicles.isNotEmpty() && viewModel.selectedVehicleId.value == null) {
            viewModel.selectVehicle(vehicles.first().id)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                modifier = Modifier.navigationBarsPadding()
            ) {
                val items = listOf(
                    Triple(AppScreen.Dashboard, Icons.Default.Dashboard, "Dashboard"),
                    Triple(AppScreen.Vehicles, Icons.Default.DirectionsCar, "Vehicles"),
                    Triple(AppScreen.Services, Icons.Default.Build, "Services"),
                    Triple(AppScreen.Expenses, Icons.AutoMirrored.Filled.ReceiptLong, "Expenses"),
                    Triple(AppScreen.AIInsights, Icons.Default.AutoAwesome, "AI Garage"),
                    Triple(AppScreen.Documents, Icons.Default.FolderOpen, "Vault")
                )
                items.forEach { (tab, icon, label) ->
                    val isSelected = activeTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { onTabSelected(tab) },
                        icon = { Icon(imageVector = icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp, overflow = TextOverflow.Ellipsis, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SpeedTealDark,
                            unselectedIconColor = TextMutedDark,
                            selectedTextColor = SpeedTealDark,
                            unselectedTextColor = TextMutedDark,
                            indicatorColor = RacingBlueDark.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            // Dynamic FAB based on selected tab
            when (activeTab) {
                AppScreen.Vehicles -> {
                    FloatingActionButton(
                        onClick = { showAddVehicleDialog = true },
                        containerColor = SpeedTealDark,
                        contentColor = BackgroundDark
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Vehicle")
                    }
                }
                AppScreen.Services -> {
                    if (activeVehicle != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            SmallFloatingActionButton(
                                onClick = { showAddReminderDialog = true },
                                containerColor = RacingBlueDark,
                                contentColor = BackgroundDark,
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.NotificationAdd, contentDescription = "New Reminder")
                            }
                            FloatingActionButton(
                                onClick = { showAddServiceDialog = true },
                                containerColor = SpeedTealDark,
                                contentColor = BackgroundDark
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Service")
                            }
                        }
                    }
                }
                AppScreen.Expenses -> {
                    if (activeVehicle != null) {
                        FloatingActionButton(
                            onClick = { showAddExpenseDialog = true },
                            containerColor = SpeedTealDark,
                            contentColor = BackgroundDark
                        ) {
                            Icon(imageVector = Icons.Default.PostAdd, contentDescription = "Add Expense")
                        }
                    }
                }
                AppScreen.Documents -> {
                    if (activeVehicle != null && isVaultUnlocked) {
                        FloatingActionButton(
                            onClick = { showAddDocumentDialog = true },
                            containerColor = SpeedTealDark,
                            contentColor = BackgroundDark
                        ) {
                            Icon(imageVector = Icons.Default.UploadFile, contentDescription = "Upload Document")
                        }
                    }
                }
                else -> {} // No FAB for Dashboard, AI Insights, Settings
            }
        },
        containerColor = BackgroundDark
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(250))
                },
                label = "TabContent"
            ) { tab ->
                when (tab) {
                    AppScreen.Dashboard -> DashboardTab(
                        viewModel = viewModel,
                        onNavigateToSettings = { onTabSelected(AppScreen.Settings) },
                        onNavigateToTab = { onTabSelected(it) }
                    )
                    AppScreen.Vehicles -> VehiclesTab(
                        viewModel = viewModel,
                        onAddClicked = { showAddVehicleDialog = true }
                    )
                    AppScreen.Services -> MaintenanceScreen(
                        viewModel = viewModel,
                        onAddServiceClick = { showAddServiceDialog = true },
                        onAddAlertClick = { showAddReminderDialog = true }
                    )
                    AppScreen.Expenses -> ExpenseTrackerScreen(
                        viewModel = viewModel,
                        onOpenFuelTracker = { onTabSelected(AppScreen.FuelTracker) },
                        onNavigateToServices = { onTabSelected(AppScreen.Services) }
                    )
                    AppScreen.FuelTracker -> FuelTrackerScreen(
                        viewModel = viewModel,
                        onBack = { onTabSelected(AppScreen.Dashboard) }
                    )
                    AppScreen.AIInsights -> AIInsightsTab(viewModel = viewModel)
                    AppScreen.Documents -> DocumentWalletScreen(
                        viewModel = viewModel,
                        onAddDocumentClick = { showAddDocumentDialog = true }
                    )
                    AppScreen.Settings -> SettingsTab(
                        viewModel = viewModel,
                        userEmail = userEmail,
                        onLogout = onLogout
                    )
                    else -> DashboardTab(viewModel = viewModel, onNavigateToSettings = { onTabSelected(AppScreen.Settings) }, onNavigateToTab = { onTabSelected(it) })
                }
            }
        }
    }

    // --- DIALOGS FOR MUTATIONS ---
    if (showAddVehicleDialog) {
        AddVehicleDialog(
            onDismiss = { showAddVehicleDialog = false },
            onConfirm = { name, type, brand, model, year, plate, odo, ins, fuel ->
                viewModel.addVehicle(name, type, brand, model, year, plate, odo, ins, fuel)
                showAddVehicleDialog = false
            }
        )
    }

    if (showAddServiceDialog && activeVehicle != null) {
        AddServiceDialog(
            currentOdometer = activeVehicle!!.odometer,
            onDismiss = { showAddServiceDialog = false },
            onConfirm = { type, odo, center, cost, desc, date, nextDate, nextOdo ->
                viewModel.addServiceRecord(activeVehicle!!.id, type, odo, center, cost, desc, date, nextDate, nextOdo)
                showAddServiceDialog = false
            }
        )
    }

    if (showAddExpenseDialog && activeVehicle != null) {
        AddExpenseDialog(
            currentOdometer = activeVehicle!!.odometer,
            onDismiss = { showAddExpenseDialog = false },
            onConfirm = { cat, amt, date, notes, odo, fuelPrice, fuelQty ->
                viewModel.addExpense(activeVehicle!!.id, cat, amt, date, notes, odo, fuelPrice, fuelQty)
                showAddExpenseDialog = false
            }
        )
    }

    if (showAddReminderDialog && activeVehicle != null) {
        AddReminderDialog(
            onDismiss = { showAddReminderDialog = false },
            onConfirm = { type, dueDate, interval, notes ->
                viewModel.addReminder(activeVehicle!!.id, type, dueDate, interval, notes)
                showAddReminderDialog = false
            }
        )
    }

    if (showAddDocumentDialog && activeVehicle != null) {
        AddOrRenewDocumentDialog(
            onDismiss = { showAddDocumentDialog = false },
            onConfirm = { name, type, path, expiry, notes, scheduleAlert, leadDays ->
                viewModel.addDocument(
                    vehicleId = activeVehicle!!.id,
                    name = name,
                    type = type,
                    localPath = path,
                    expiryDate = expiry,
                    notes = notes,
                    scheduleAlert = scheduleAlert,
                    leadDays = leadDays
                )
                showAddDocumentDialog = false
            }
        )
    }
}

// ========================
// TAB 1: DASHBOARD
// ========================
@Composable
fun DashboardTab(
    viewModel: VehicleViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToTab: (AppScreen) -> Unit
) {
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val services by viewModel.serviceRecords.collectAsStateWithLifecycle()

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // App Bar & Welcome Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Welcome, Fleet Manager",
                    fontSize = 14.sp,
                    color = TextMutedDark,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Garage Overview",
                    fontSize = 24.sp,
                    color = TextLight,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { onNavigateToTab(AppScreen.FuelTracker) },
                    modifier = Modifier
                        .background(SurfaceDark, shape = RoundedCornerShape(12.dp))
                        .size(44.dp)
                        .testTag("dashboard_fuel_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalGasStation,
                        contentDescription = "Fuel Tracker",
                        tint = SpeedTealDark
                    )
                }
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier
                        .background(SurfaceDark, shape = RoundedCornerShape(12.dp))
                        .size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings Icon",
                        tint = TextLight
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Vehicle Selector Quick Bar
        if (vehicles.isNotEmpty()) {
            Text(
                text = "Active Vehicle Focus",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextMutedDark,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) RacingBlueDark else SurfaceDark
                        ),
                        modifier = Modifier.widthIn(min = 120.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Icon(
                                imageVector = when (vehicle.type) {
                                    "Bike" -> Icons.Default.TwoWheeler
                                    "Truck" -> Icons.Default.LocalShipping
                                    "Scooter" -> Icons.Default.ElectricMoped
                                    else -> Icons.Default.DirectionsCar
                                },
                                contentDescription = vehicle.type,
                                tint = if (isSelected) BackgroundDark else SpeedTealDark,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = vehicle.name,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) BackgroundDark else TextLight,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = vehicle.plateNumber,
                                fontSize = 11.sp,
                                color = if (isSelected) BackgroundDark.copy(alpha = 0.7f) else TextMutedDark,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No vehicles registered yet. Tap 'Vehicles' to register your first drive.",
                    color = TextMutedDark,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(20.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Total Statistics Banner Cards (2x2 Grid Layout)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Expenses Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp)
                    .testTag("dashboard_total_expenses_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                onClick = { onNavigateToTab(AppScreen.Expenses) }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Icon(imageVector = Icons.Default.MonetizationOn, contentDescription = "Total Spent", tint = SpeedTealDark)
                    Column {
                        Text(text = "Total Expenses", fontSize = 12.sp, color = TextMutedDark)
                        Text(
                            text = String.format("$%.2f", viewModel.getTotalExpenses()),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextLight
                        )
                    }
                }
            }

            // Monthly Fuel Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp)
                    .testTag("dashboard_fuel_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                onClick = { onNavigateToTab(AppScreen.FuelTracker) }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.LocalGasStation, contentDescription = "Fuel", tint = CoralRedDark)
                        Text(text = "Tracker →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SpeedTealDark)
                    }
                    Column {
                        Text(text = "Fuel Cost (Month)", fontSize = 12.sp, color = TextMutedDark)
                        Text(
                            text = String.format("$%.2f", viewModel.getFuelCostThisMonth()),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextLight
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Reminders Count Card
            val activeRemindersCount = reminders.filter { !it.isCompleted }.size
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                onClick = { onNavigateToTab(AppScreen.Services) }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Active Reminders",
                        tint = if (activeRemindersCount > 0) CoralRedDark else TextMutedDark
                    )
                    Column {
                        Text(text = "Active Reminders", fontSize = 12.sp, color = TextMutedDark)
                        Text(
                            text = "$activeRemindersCount Scheduled",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeRemindersCount > 0) CoralRedDark else TextLight
                        )
                    }
                }
            }

            // Fleet Health Gauge Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                onClick = { onNavigateToTab(AppScreen.AIInsights) }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Fleet Health", tint = SpeedTealDark)
                    Column {
                        Text(text = "AI Health Index", fontSize = 12.sp, color = TextMutedDark)
                        Text(
                            text = "Analyze Health",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SpeedTealDark
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Fleet Health Gauge Visual
        val vehicleServicesForHealth = activeVehicle?.let { v -> services.filter { it.vehicleId == v.id } } ?: emptyList()
        val vehicleRemindersForHealth = activeVehicle?.let { v -> reminders.filter { it.vehicleId == v.id } } ?: emptyList()
        val (healthScore, healthRating, healthSummary) = viewModel.computeHealthScore(
            activeVehicle,
            vehicleServicesForHealth,
            vehicleRemindersForHealth
        )
        val healthColor = when {
            healthScore >= 80 -> SpeedTealDark
            healthScore >= 50 -> RacingBlueDark
            else -> CoralRedDark
        }
        Text(
            text = "Oil Life & Engine Health Status",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TextMutedDark,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Custom Arc Drawing
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(90.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = Color(0xFF23283E),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = healthColor,
                            startAngle = 135f,
                            sweepAngle = 270f * (healthScore / 100f),
                            useCenter = false,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "$healthScore%", fontSize = 18.sp, fontWeight = FontWeight.Black, color = TextLight)
                        Text(text = healthRating, fontSize = 10.sp, color = TextMutedDark)
                    }
                }

                Spacer(modifier = Modifier.width(20.dp))

                Column {
                    Text(
                        text = activeVehicle?.name ?: "No Vehicle Selected",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextLight
                    )
                    Text(
                        text = healthSummary,
                        fontSize = 12.sp,
                        color = TextMutedDark,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Upcoming Alerts Timeline Scroll
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Critical Reminders",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextMutedDark,
                letterSpacing = 1.sp
            )
            TextButton(onClick = { onNavigateToTab(AppScreen.Services) }) {
                Text(text = "View All", color = SpeedTealDark, fontSize = 12.sp)
            }
        }

        val incompleteReminders = reminders.filter { !it.isCompleted }
        if (incompleteReminders.isNotEmpty()) {
            incompleteReminders.take(3).forEach { reminder ->
                val vehicleName = vehicles.find { it.id == reminder.vehicleId }?.name ?: "Vehicle"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(CoralRedDark.copy(alpha = 0.15f), shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (reminder.type) {
                                        "Oil Change" -> Icons.Default.Opacity
                                        "Insurance Renewal" -> Icons.Default.Shield
                                        "PUC" -> Icons.Default.CloudQueue
                                        else -> Icons.Default.Warning
                                    },
                                    contentDescription = null,
                                    tint = CoralRedDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(text = reminder.type, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextLight)
                                Text(text = "$vehicleName • Due ${formatDate(reminder.dueDate)}", fontSize = 12.sp, color = TextMutedDark)
                            }
                        }
                        IconButton(
                            onClick = { viewModel.completeReminder(reminder) },
                            modifier = Modifier
                                .background(RacingBlueDark.copy(alpha = 0.15f), shape = CircleShape)
                                .size(36.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = "Complete Reminder", tint = RacingBlueDark, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No pending alerts. All vehicle compliance looks perfect!",
                    color = TextMutedDark,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ========================
// TAB 2: VEHICLES FOCUS
// ========================
@Composable
fun VehiclesTab(
    viewModel: VehicleViewModel,
    onAddClicked: () -> Unit
) {
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }

    val filteredVehicles = vehicles.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
                it.brand.contains(searchQuery, ignoreCase = true) ||
                it.plateNumber.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Vehicle Management",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextLight
            )
            Text(
                text = "Add, edit or audit your multiple vehicle profiles",
                fontSize = 14.sp,
                color = TextMutedDark,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search brand, plate number or name", color = TextMutedDark) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search icon") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpeedTealDark,
                    unfocusedBorderColor = TextMutedDark.copy(alpha = 0.3f),
                    focusedTextColor = TextLight,
                    unfocusedTextColor = TextLight
                )
            )
        }

        if (filteredVehicles.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.NoCrash,
                        contentDescription = "Empty Car",
                        tint = TextMutedDark,
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No vehicle matched your search.", color = TextMutedDark)
                }
            }
        }

        items(filteredVehicles) { vehicle ->
            val isActive = activeVehicle?.id == vehicle.id
            Card(
                shape = RoundedCornerShape(24.dp),
                border = if (isActive) BorderStroke(1.5.dp, SpeedTealDark) else null,
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(RacingBlueDark.copy(alpha = 0.15f), shape = RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (vehicle.type) {
                                        "Bike" -> Icons.Default.TwoWheeler
                                        "Truck" -> Icons.Default.LocalShipping
                                        "Scooter" -> Icons.Default.ElectricMoped
                                        else -> Icons.Default.DirectionsCar
                                    },
                                    contentDescription = "Vehicle Type",
                                    tint = SpeedTealDark,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = vehicle.name,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = TextLight
                                )
                                Text(
                                    text = "${vehicle.brand} • ${vehicle.model} (${vehicle.year})",
                                    fontSize = 13.sp,
                                    color = TextMutedDark
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.deleteVehicle(vehicle) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Vehicle",
                                tint = CoralRedDark.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Odometer", fontSize = 11.sp, color = TextMutedDark)
                            Text(text = "${vehicle.odometer} km", fontWeight = FontWeight.Bold, color = TextLight, fontSize = 14.sp)
                        }
                        Column {
                            Text(text = "Plate Number", fontSize = 11.sp, color = TextMutedDark)
                            Text(text = vehicle.plateNumber, fontWeight = FontWeight.Bold, color = TextLight, fontSize = 14.sp)
                        }
                        Column {
                            Text(text = "Fuel Type", fontSize = 11.sp, color = TextMutedDark)
                            Text(text = vehicle.fuelType, fontWeight = FontWeight.Bold, color = SpeedTealDark, fontSize = 14.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider(color = TextMutedDark.copy(alpha = 0.15f))

                    Spacer(modifier = Modifier.height(12.dp))

                    // Dynamic detail tags
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SuggestionChip(
                            onClick = { viewModel.selectVehicle(vehicle.id) },
                            label = { Text(if (isActive) "Active Focus" else "Focus Vehicle") },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                labelColor = if (isActive) SpeedTealDark else TextMutedDark
                            )
                        )
                        if (vehicle.chassisNumber.isNotEmpty()) {
                            SuggestionChip(
                                onClick = {},
                                label = { Text("Chassis Validated") }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ========================
// TAB 5: AI INSIGHTS & DIAGNOSTICS (GEMINI)
// ========================
@Composable
fun AIInsightsTab(viewModel: VehicleViewModel) {
    val activeVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGeneratingAI.collectAsStateWithLifecycle()
    val healthReport by viewModel.aiHealthReport.collectAsStateWithLifecycle()
    val costReport by viewModel.aiCostPrediction.collectAsStateWithLifecycle()
    val diagnosticAnswer by viewModel.aiDiagnosticAnswer.collectAsStateWithLifecycle()

    var userQuery by remember { mutableStateOf("") }

    if (activeVehicle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = TextMutedDark, modifier = Modifier.size(60.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Select or register a vehicle to run AI audits.", color = TextMutedDark)
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "AI Diagnostics Garage",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextLight
        )
        Text(
            text = "Instant health audits and telemetry powered by Gemini 3.5 Flash",
            fontSize = 13.sp,
            color = TextMutedDark,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        // Loading indicator
        if (isGenerating) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                color = SpeedTealDark,
                trackColor = SurfaceDark
            )
        }

        // Action Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { viewModel.runAIHealthCheck() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = RacingBlueDark),
                enabled = !isGenerating,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Run Health Scan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { viewModel.runAICostForecast() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = RacingBlueDark),
                enabled = !isGenerating,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.QueryStats, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Predict Costs", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // AI Output Cards
        if (healthReport != null) {
            Text(
                text = "Vehicle Health Audit",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SpeedTealDark,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = healthReport!!,
                        fontSize = 13.sp,
                        color = TextLight,
                        lineHeight = 20.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        if (costReport != null) {
            Text(
                text = "Operational Cost Forecast",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SpeedTealDark,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = costReport!!,
                        fontSize = 13.sp,
                        color = TextLight,
                        lineHeight = 20.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Mechanics Diagnostic Chat Section
        Text(
            text = "Ask Master Mechanic AI",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SpeedTealDark,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Describe any active warnings, system codes, or vehicle behavior issues (e.g. 'Vibration on front brakes during downhill drives'):",
                    fontSize = 12.sp,
                    color = TextMutedDark,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = userQuery,
                    onValueChange = { userQuery = it },
                    placeholder = { Text("E.g., engine making ticking sound on start...", color = TextMutedDark) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpeedTealDark,
                        unfocusedBorderColor = TextMutedDark.copy(alpha = 0.3f),
                        focusedTextColor = TextLight,
                        unfocusedTextColor = TextLight
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (userQuery.isNotEmpty()) {
                            viewModel.askDiagnosticQuestion(userQuery)
                        }
                    },
                    modifier = Modifier.align(Alignment.End).testTag("ask_ai_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SpeedTealDark, contentColor = BackgroundDark),
                    enabled = !isGenerating && userQuery.isNotEmpty()
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask Assistant", fontWeight = FontWeight.Bold)
                }

                if (diagnosticAnswer != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = TextMutedDark.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "AI Diagnostic Report:",
                        fontWeight = FontWeight.Bold,
                        color = SpeedTealDark,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = diagnosticAnswer!!,
                        fontSize = 13.sp,
                        color = TextLight,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

// ========================
// TAB 7: SETTINGS
// ========================
@Composable
fun SettingsTab(
    viewModel: VehicleViewModel,
    userEmail: String,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var exportStatusMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "System Settings",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextLight
        )
        Text(
            text = "Export garage logs and manage your local driver profile",
            fontSize = 13.sp,
            color = TextMutedDark,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        // Profile Audit Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(Brush.linearGradient(PremiumGradient), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userEmail.ifBlank { "DR" }.take(2).uppercase(),
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = BackgroundDark
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(text = "Active Pilot Profile", fontSize = 11.sp, color = TextMutedDark)
                    Text(text = userEmail.ifBlank { "driver@vehiclecare.com" }, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextLight)
                    Text(text = "Local Room Storage Active", fontSize = 11.sp, color = SpeedTealDark, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // System Action List
        Text(
            text = "Data & Export",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SpeedTealDark,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Export & Share Data as CSV
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("export_csv_button"),
            onClick = {
                val csvContent = viewModel.exportDataAsCSV()
                exportStatusMessage = "CSV Ready (${csvContent.length} bytes) — opening share sheet"
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "Vehicle Care Garage Logs")
                    putExtra(Intent.EXTRA_TEXT, csvContent)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Export Vehicle Care CSV"))
            }
        ) {
            ListItem(
                headlineContent = { Text("Export & Share Garage Logs", color = TextLight, fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Share complete vehicle, fuel, and service logs as CSV", color = TextMutedDark) },
                leadingContent = { Icon(Icons.Default.Download, contentDescription = "Export CSV", tint = SpeedTealDark) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }

        if (exportStatusMessage.isNotEmpty()) {
            Text(
                text = exportStatusMessage,
                color = SpeedTealDark,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Danger Zone
        Text(
            text = "Session",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CoralRedDark,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Log out button
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("logout_button"),
            onClick = onLogout
        ) {
            ListItem(
                headlineContent = { Text("Log Out Profile", color = CoralRedDark, fontWeight = FontWeight.Bold) },
                supportingContent = { Text("Return to driver login screen", color = TextMutedDark) },
                leadingContent = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Log out", tint = CoralRedDark) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        // App details footer
        Text(
            text = "Vehicle Care • Version 1.0.0\nOffline-first Room Database with Gemini AI Diagnostics.",
            fontSize = 11.sp,
            color = TextMutedDark,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            lineHeight = 16.sp
        )
    }
}

// ========================
// DIALOGS & FORM UTILS
// ========================

@Composable
private fun dialogTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SpeedTealDark,
    unfocusedBorderColor = TextMutedDark.copy(alpha = 0.4f),
    focusedLabelColor = SpeedTealDark,
    unfocusedLabelColor = TextMutedDark,
    focusedTextColor = TextLight,
    unfocusedTextColor = TextLight,
    cursorColor = SpeedTealDark
)

@Composable
fun AddVehicleDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, Int, String, Int, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Car") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2024") }
    var plate by remember { mutableStateOf("") }
    var odo by remember { mutableStateOf("") }
    var ins by remember { mutableStateOf("") }
    var fuel by remember { mutableStateOf("Petrol") }
    var validationError by remember { mutableStateOf("") }

    val types = listOf("Car", "Bike", "Truck", "Scooter")
    val fuels = listOf("Petrol", "Diesel", "CNG", "EV")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Add Vehicle Profile",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = TextLight,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = "" },
                    label = { Text("Vehicle Nickname*") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = dialogTextFieldColors(),
                    singleLine = true
                )

                Text("Vehicle Type", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    types.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t) },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it; validationError = "" },
                    label = { Text("Brand / Manufacturer*") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = dialogTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it; validationError = "" },
                    label = { Text("Model Name*") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = dialogTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it },
                    label = { Text("Manufacturing Year") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = dialogTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    label = { Text("Plate License Number") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = dialogTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = odo,
                    onValueChange = { odo = it },
                    label = { Text("Current Odometer (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = dialogTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = ins,
                    onValueChange = { ins = it },
                    label = { Text("Insurance Company Provider") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = dialogTextFieldColors(),
                    singleLine = true
                )

                Text("Fuel Type", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    fuels.forEach { f ->
                        FilterChip(
                            selected = fuel == f,
                            onClick = { fuel = f },
                            label = { Text(f) },
                            modifier = Modifier.padding(horizontal = 4.dp)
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

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", color = TextMutedDark)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (name.isBlank() || brand.isBlank() || model.isBlank()) {
                                validationError = "Please enter nickname, brand, and model."
                            } else {
                                onConfirm(
                                    name.trim(),
                                    type,
                                    brand.trim(),
                                    model.trim(),
                                    year.toIntOrNull() ?: 2024,
                                    plate.trim().uppercase(),
                                    odo.toIntOrNull() ?: 0,
                                    ins.trim(),
                                    fuel
                                )
                            }
                        },
                        modifier = Modifier.testTag("save_vehicle_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SpeedTealDark, contentColor = BackgroundDark)
                    ) {
                        Text("SAVE VEHICLE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
