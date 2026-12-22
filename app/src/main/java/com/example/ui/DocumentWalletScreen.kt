package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Document
import com.example.notifications.DocumentRenewalNotifier
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class WalletFilter(val label: String) {
    ALL("All"),
    INSURANCE("Insurance"),
    LICENSE("Driver License"),
    REGISTRATION("Registration"),
    EXPIRING("Expiring Soon"),
    OTHER("Other")
}

@Composable
fun DocumentWalletScreen(
    viewModel: VehicleViewModel,
    onAddDocumentClick: () -> Unit
) {
    val context = LocalContext.current
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val allDocs by viewModel.documents.collectAsStateWithLifecycle()
    val isPinEnabled by viewModel.isVaultPinEnabled.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()

    var maskSensitive by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf(WalletFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var statusBannerMsg by remember { mutableStateOf("") }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var quickCreateType by remember { mutableStateOf<String?>(null) }
    var previewDocument by remember { mutableStateOf<Document?>(null) }
    var renewTargetDocument by remember { mutableStateOf<Document?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(DocumentRenewalNotifier.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted && activeVehicle != null) {
            val vehicleDocs = allDocs.filter { it.vehicleId == activeVehicle!!.id }
            val sent = viewModel.sendExpirySummaryNotification(activeVehicle!!, vehicleDocs)
            statusBannerMsg = if (sent) "Renewal notification enabled and sent." else "Permission granted."
        } else if (!granted) {
            statusBannerMsg = "Notification permission denied. In-app expiry badges remain active."
        }
    }

    // Lock Gate if PIN is enabled
    if (isPinEnabled && !isUnlocked) {
        VaultLockGate(
            onUnlock = { pin -> viewModel.unlockVault(pin) }
        )
        return
    }

    if (activeVehicle == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = "Document Wallet",
                    tint = TextMutedDark,
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Select or register a vehicle to store insurance policies, driver licenses, and registrations.",
                    color = TextMutedDark,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val vehicle = activeVehicle!!
    val vehicleDocs = remember(vehicle.id, allDocs) {
        allDocs.filter { it.vehicleId == vehicle.id }
    }
    val compliance = remember(vehicleDocs) {
        viewModel.getDocumentComplianceSummary(vehicleDocs)
    }

    val now = System.currentTimeMillis()
    val soonWindowMs = 30L * 24 * 60 * 60 * 1000

    val filteredDocs = remember(vehicleDocs, selectedFilter, searchQuery) {
        vehicleDocs.filter { doc ->
            val catMatch = when (selectedFilter) {
                WalletFilter.ALL -> true
                WalletFilter.INSURANCE -> doc.type.equals("Insurance", ignoreCase = true)
                WalletFilter.LICENSE -> doc.type.equals("Driver License", ignoreCase = true) ||
                    doc.type.equals("Driving Licence", ignoreCase = true)
                WalletFilter.REGISTRATION -> doc.type.equals("Vehicle Registration", ignoreCase = true) ||
                    doc.type.equals("RC Book", ignoreCase = true)
                WalletFilter.EXPIRING -> doc.expiryDate > 0L && (doc.expiryDate - now) <= soonWindowMs
                WalletFilter.OTHER -> doc.type !in listOf(
                    "Insurance", "Driver License", "Driving Licence", "Vehicle Registration", "RC Book"
                )
            }
            val queryMatch = searchQuery.isBlank() ||
                doc.name.contains(searchQuery, ignoreCase = true) ||
                doc.type.contains(searchQuery, ignoreCase = true) ||
                doc.notes.contains(searchQuery, ignoreCase = true)
            catMatch && queryMatch
        }.sortedWith(compareBy<Document> { if (it.expiryDate == 0L) Long.MAX_VALUE else it.expiryDate })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 92.dp)
    ) {
        // Header + Security Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Document Wallet",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextLight
                    )
                    Text(
                        text = "${vehicle.name} • Encrypted local vault",
                        fontSize = 13.sp,
                        color = TextMutedDark
                    )
                }

                Row {
                    IconButton(
                        onClick = { maskSensitive = !maskSensitive },
                        modifier = Modifier.testTag("wallet_mask_toggle")
                    ) {
                        Icon(
                            imageVector = if (maskSensitive) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (maskSensitive) "Reveal policy numbers" else "Mask policy numbers",
                            tint = if (maskSensitive) TextMutedDark else SpeedTealDark
                        )
                    }
                    IconButton(
                        onClick = { showPinSetupDialog = true },
                        modifier = Modifier.testTag("wallet_pin_settings_button")
                    ) {
                        Icon(
                            imageVector = if (isPinEnabled) Icons.Default.VerifiedUser else Icons.Default.LockOpen,
                            contentDescription = "Configure Wallet PIN Lock",
                            tint = if (isPinEnabled) SpeedTealDark else TextMutedDark
                        )
                    }
                    if (isPinEnabled) {
                        IconButton(
                            onClick = { viewModel.lockVault() },
                            modifier = Modifier.testTag("wallet_lock_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Lock Wallet Now",
                                tint = RacingBlueDark
                            )
                        }
                    }
                }
            }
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
                            label = { Text(v.name, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        // Renewal Notifications Card
        item {
            val urgentCount = compliance.expiredCount + compliance.expiringSoonCount
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(
                    1.dp,
                    when {
                        compliance.expiredCount > 0 -> CoralRedDark.copy(alpha = 0.55f)
                        compliance.expiringSoonCount > 0 -> Color(0xFFFFB74D).copy(alpha = 0.5f)
                        else -> SpeedTealDark.copy(alpha = 0.35f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    RacingBlueDark.copy(alpha = 0.12f),
                                    SurfaceDark
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        (if (urgentCount > 0) Color(0xFFFFB74D) else SpeedTealDark).copy(alpha = 0.15f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Renewal Notifications",
                                    tint = if (urgentCount > 0) Color(0xFFFFB74D) else SpeedTealDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (urgentCount > 0) "$urgentCount Renewal Alert(s)" else "Renewal Alerts Active",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextLight
                                )
                                Text(
                                    text = if (hasNotifPermission) {
                                        "Push reminders scheduled 14 days before expiry"
                                    } else {
                                        "Grant notification access for system expiry alerts"
                                    },
                                    fontSize = 11.sp,
                                    color = TextMutedDark
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val sent = viewModel.sendExpirySummaryNotification(vehicle, vehicleDocs)
                                    statusBannerMsg = if (sent) {
                                        "Renewal status notification sent to your device."
                                    } else {
                                        "Enable notifications in system settings to receive alerts."
                                    }
                                }
                            },
                            modifier = Modifier.testTag("send_renewal_alert_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SpeedTealDark,
                                contentColor = BackgroundDark
                            )
                        ) {
                            Text(
                                text = if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) "Enable" else "Notify",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (statusBannerMsg.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusBannerMsg,
                            fontSize = 11.sp,
                            color = SpeedTealDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Compliance Telemetry Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WalletStatusPillCard(
                    modifier = Modifier.weight(1f),
                    label = "Valid",
                    count = compliance.validCount,
                    accent = SpeedTealDark
                )
                WalletStatusPillCard(
                    modifier = Modifier.weight(1f),
                    label = "Due <=30d",
                    count = compliance.expiringSoonCount,
                    accent = Color(0xFFFFB74D)
                )
                WalletStatusPillCard(
                    modifier = Modifier.weight(1f),
                    label = "Expired",
                    count = compliance.expiredCount,
                    accent = CoralRedDark
                )
            }
        }

        // Quick Add Document Shortcuts
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickDocActionChip(
                    label = "+ Insurance",
                    icon = Icons.Default.VerifiedUser,
                    accent = RacingBlueDark,
                    tag = "quick_add_insurance_doc",
                    onClick = { quickCreateType = "Insurance" }
                )
                QuickDocActionChip(
                    label = "+ Driver License",
                    icon = Icons.Default.Badge,
                    accent = SpeedTealDark,
                    tag = "quick_add_license_doc",
                    onClick = { quickCreateType = "Driver License" }
                )
                QuickDocActionChip(
                    label = "+ Registration",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    accent = Color(0xFFFFB74D),
                    tag = "quick_add_registration_doc",
                    onClick = { quickCreateType = "Vehicle Registration" }
                )
                QuickDocActionChip(
                    label = "+ Upload Any",
                    icon = Icons.Default.UploadFile,
                    accent = TextLight,
                    tag = "quick_add_any_doc",
                    onClick = onAddDocumentClick
                )
            }
        }

        // Filter Chips + Search
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletFilter.entries.forEach { filter ->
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
                label = { Text("Search insurance, license, registration, or ID", color = TextMutedDark) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search documents") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpeedTealDark,
                    unfocusedBorderColor = TextMutedDark.copy(alpha = 0.3f),
                    focusedTextColor = TextLight,
                    unfocusedTextColor = TextLight
                ),
                singleLine = true
            )
        }

        if (filteredDocs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.CloudQueue, contentDescription = null, tint = TextMutedDark, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No wallet documents match this view. Tap '+ Insurance', '+ Driver License', or '+ Registration' above to add one.",
                            color = TextMutedDark,
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        items(filteredDocs, key = { it.id }) { doc ->
            WalletDocumentCard(
                document = doc,
                nowMillis = now,
                maskSensitive = maskSensitive,
                onClick = { previewDocument = doc },
                onRenew = { renewTargetDocument = doc },
                onScheduleAlert = {
                    viewModel.scheduleDocumentRenewalAlert(doc, 14)
                    statusBannerMsg = "Renewal reminder scheduled for ${doc.name} (14 days prior)."
                },
                onDelete = { viewModel.deleteDocument(doc) }
            )
        }
    }

    quickCreateType?.let { initialCat ->
        AddOrRenewDocumentDialog(
            initialType = initialCat,
            onDismiss = { quickCreateType = null },
            onConfirm = { name, type, path, expiry, notes, scheduleAlert, leadDays ->
                viewModel.addDocument(
                    vehicleId = vehicle.id,
                    name = name,
                    type = type,
                    localPath = path,
                    expiryDate = expiry,
                    notes = notes,
                    scheduleAlert = scheduleAlert,
                    leadDays = leadDays
                )
                quickCreateType = null
            }
        )
    }

    previewDocument?.let { doc ->
        DocumentPreviewDialog(
            document = doc,
            onDismiss = { previewDocument = null },
            onRenew = {
                previewDocument = null
                renewTargetDocument = doc
            },
            onScheduleAlert = {
                viewModel.scheduleDocumentRenewalAlert(doc, 14)
                statusBannerMsg = "Renewal reminder scheduled for ${doc.name} (14 days prior)."
                previewDocument = null
            }
        )
    }

    renewTargetDocument?.let { doc ->
        AddOrRenewDocumentDialog(
            existingDocument = doc,
            onDismiss = { renewTargetDocument = null },
            onConfirm = { _, _, path, expiry, notes, scheduleAlert, leadDays ->
                viewModel.renewDocument(
                    document = doc,
                    newExpiryDate = expiry,
                    newPath = path,
                    updatedNotes = notes,
                    scheduleAlert = scheduleAlert,
                    leadDays = leadDays
                )
                statusBannerMsg = "${doc.name} renewed and expiry updated."
                renewTargetDocument = null
            }
        )
    }

    if (showPinSetupDialog) {
        VaultPinSetupDialog(
            isPinEnabled = isPinEnabled,
            onDismiss = { showPinSetupDialog = false },
            onSetPin = { newPin ->
                viewModel.setVaultPin(newPin)
                statusBannerMsg = "4-digit Wallet PIN enabled."
                showPinSetupDialog = false
            },
            onDisablePin = {
                viewModel.disableVaultPin()
                statusBannerMsg = "Wallet PIN lock removed."
                showPinSetupDialog = false
            }
        )
    }
}

@Composable
private fun VaultLockGate(
    onUnlock: (String) -> Boolean
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, SpeedTealDark.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(SpeedTealDark.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Wallet Locked",
                        tint = SpeedTealDark,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Document Wallet Locked",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextLight
                )
                Text(
                    text = "Enter your 4-digit PIN to access insurance policies, driver licenses, and vehicle registrations.",
                    fontSize = 12.sp,
                    color = TextMutedDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                            pinInput = it
                            errorMsg = ""
                        }
                    },
                    label = { Text("4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_pin_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpeedTealDark,
                        unfocusedBorderColor = TextMutedDark.copy(alpha = 0.4f),
                        focusedLabelColor = SpeedTealDark,
                        unfocusedLabelColor = TextMutedDark,
                        focusedTextColor = TextLight,
                        unfocusedTextColor = TextLight
                    ),
                    singleLine = true
                )

                if (errorMsg.isNotEmpty()) {
                    Text(
                        text = errorMsg,
                        color = CoralRedDark,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (!onUnlock(pinInput)) {
                            errorMsg = "Incorrect PIN. Please try again."
                            pinInput = ""
                        }
                    },
                    enabled = pinInput.length == 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("vault_unlock_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpeedTealDark,
                        contentColor = BackgroundDark
                    )
                ) {
                    Text("UNLOCK WALLET", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun WalletStatusPillCard(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = accent
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = TextMutedDark,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun QuickDocActionChip(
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
private fun WalletDocumentCard(
    document: Document,
    nowMillis: Long,
    maskSensitive: Boolean,
    onClick: () -> Unit,
    onRenew: () -> Unit,
    onScheduleAlert: () -> Unit,
    onDelete: () -> Unit
) {
    val dayMs = 24L * 60 * 60 * 1000
    val daysLeft = if (document.expiryDate > 0L) ((document.expiryDate - nowMillis) / dayMs).toInt() else null
    val isExpired = document.expiryDate in 1L until nowMillis
    val isExpiringSoon = daysLeft != null && !isExpired && daysLeft <= 30

    val statusColor = when {
        isExpired -> CoralRedDark
        isExpiringSoon -> Color(0xFFFFB74D)
        else -> SpeedTealDark
    }
    val statusText = when {
        document.expiryDate == 0L -> "PERMANENT"
        isExpired -> "EXPIRED"
        daysLeft == 0 -> "DUE TODAY"
        isExpiringSoon -> "DUE IN ${daysLeft}d"
        else -> "${daysLeft}d LEFT"
    }

    val typeIcon = when (document.type) {
        "Driver License", "Driving Licence" -> Icons.Default.Badge
        "Insurance" -> Icons.Default.VerifiedUser
        "Vehicle Registration", "RC Book" -> Icons.AutoMirrored.Filled.MenuBook
        else -> Icons.Default.SnippetFolder
    }

    val displayedNotes = remember(document.notes, maskSensitive) {
        if (!maskSensitive || document.notes.isBlank()) {
            document.notes
        } else {
            document.notes.replace(Regex("[A-Za-z0-9]{4,}")) { match ->
                val v = match.value
                if (v.any { it.isDigit() } && v.length >= 5) {
                    "••••" + v.takeLast(3)
                } else v
            }
        }
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = if (isExpired || isExpiringSoon) BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(statusColor.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = document.type,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = document.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = document.type,
                            fontSize = 11.sp,
                            color = RacingBlueDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = statusText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (displayedNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = displayedNotes,
                    fontSize = 12.sp,
                    color = TextMutedDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (document.expiryDate > 0L) {
                Spacer(modifier = Modifier.height(10.dp))
                val progress = ((365f - (daysLeft ?: 0).coerceIn(0, 365)) / 365f).coerceIn(0.06f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(BackgroundDark)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (isExpired) 1f else progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isExpired) {
                        "Expired on ${formatWalletDate(document.expiryDate)}"
                    } else {
                        "Valid until ${formatWalletDate(document.expiryDate)}"
                    },
                    fontSize = 11.sp,
                    color = TextMutedDark
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = TextMutedDark.copy(alpha = 0.12f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (document.localPath.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BackgroundDark
                        ) {
                            Text(
                                text = if (isImageAttachment(document.localPath)) "IMAGE" else "FILE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SpeedTealDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (document.expiryDate > 0L) {
                        TextButton(onClick = onScheduleAlert) {
                            Text("Alert", fontSize = 12.sp, color = RacingBlueDark, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = onRenew) {
                        Text("Renew", fontSize = 12.sp, color = SpeedTealDark, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete document",
                            tint = CoralRedDark.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatWalletDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
