package com.example.ui

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.Document
import com.example.ui.theme.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
private fun vaultDialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SpeedTealDark,
    unfocusedBorderColor = TextMutedDark.copy(alpha = 0.4f),
    focusedLabelColor = SpeedTealDark,
    unfocusedLabelColor = TextMutedDark,
    focusedTextColor = TextLight,
    unfocusedTextColor = TextLight,
    cursorColor = SpeedTealDark
)

fun copyUriToVaultStorage(context: Context, uri: Uri): String {
    return try {
        val dir = File(context.filesDir, "vault_docs").apply { mkdirs() }
        val mime = context.contentResolver.getType(uri)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.let { ".$it" } ?: ".bin"
        val destFile = File(dir, "doc_${System.currentTimeMillis()}$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
        destFile.absolutePath
    } catch (_: Exception) {
        uri.toString()
    }
}

fun isImageAttachment(path: String): Boolean {
    val lower = path.lowercase(Locale.ROOT)
    return lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
        lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".gif")
}

fun openStoredDocument(context: Context, localPath: String) {
    if (localPath.isBlank()) {
        Toast.makeText(context, "No file attached to this record.", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val file = File(localPath)
        val (uri, mime) = if (file.exists()) {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val ext = file.extension.lowercase(Locale.ROOT)
            val resolvedMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: if (isImageAttachment(localPath)) "image/*" else "application/pdf"
            contentUri to resolvedMime
        } else {
            val parsed = Uri.parse(localPath)
            val resolvedMime = context.contentResolver.getType(parsed) ?: "*/*"
            parsed to resolvedMime
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open Document"))
    } catch (_: Exception) {
        Toast.makeText(context, "No compatible viewer app found for this file.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun AddOrRenewDocumentDialog(
    existingDocument: Document? = null,
    initialType: String = "Insurance",
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, path: String, expiryDate: Long, notes: String, scheduleAlert: Boolean, leadDays: Int) -> Unit
) {
    val context = LocalContext.current
    val isRenew = existingDocument != null

    var name by remember { mutableStateOf(existingDocument?.name ?: "") }
    var type by remember { mutableStateOf(existingDocument?.type ?: initialType) }
    var path by remember { mutableStateOf(existingDocument?.localPath ?: "") }
    var notes by remember { mutableStateOf(existingDocument?.notes ?: "") }
    var expiryDateMillis by remember {
        mutableStateOf(
            if (existingDocument != null && existingDocument.expiryDate > System.currentTimeMillis()) {
                existingDocument.expiryDate + (365L * 24 * 60 * 60 * 1000)
            } else {
                System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000)
            }
        )
    }
    var noExpiry by remember { mutableStateOf(existingDocument?.expiryDate == 0L) }
    var scheduleAlert by remember { mutableStateOf(true) }
    var leadDays by remember { mutableStateOf(14) }
    var validationError by remember { mutableStateOf("") }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            path = copyUriToVaultStorage(context, uri)
            if (name.isBlank()) {
                name = uri.lastPathSegment?.substringAfterLast('/') ?: "$type Document"
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            path = copyUriToVaultStorage(context, uri)
            if (name.isBlank()) {
                name = "$type Photo Scan"
            }
        }
    }

    val types = listOf("Insurance", "Driver License", "Vehicle Registration", "PUC", "Invoice", "Other")
    val expiryPresets = listOf(
        "6M" to 180L,
        "1Y" to 365L,
        "3Y" to 1095L,
        "5Y" to 1825L
    )
    val leadOptions = listOf(7, 14, 30)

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
                    text = if (isRenew) "Renew Document" else "Store Wallet Document",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = TextLight,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                Text("Document Category", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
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

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = "" },
                    label = { Text("Document Title (e.g. Comprehensive Insurance)*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("document_name_input"),
                    colors = vaultDialogFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Policy / License / Reg Number & Issuer") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("document_notes_input"),
                    colors = vaultDialogFieldColors()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text("Validity & Expiry Date", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    expiryPresets.forEach { (label, days) ->
                        FilterChip(
                            selected = !noExpiry && kotlin.math.abs((expiryDateMillis - System.currentTimeMillis()) / (24L * 60 * 60 * 1000) - days) <= 2,
                            onClick = {
                                noExpiry = false
                                expiryDateMillis = System.currentTimeMillis() + (days * 24L * 60 * 60 * 1000)
                            },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                    FilterChip(
                        selected = noExpiry,
                        onClick = { noExpiry = true },
                        label = { Text("No Expiry", fontSize = 12.sp) }
                    )
                }

                if (!noExpiry) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = expiryDateMillis }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val picked = Calendar.getInstance().apply { set(y, m, d, 9, 0, 0) }
                                    expiryDateMillis = picked.timeInMillis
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
                        Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Pick expiry date", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Expires: ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(expiryDateMillis))}")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Renewal Notification", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextLight)
                            Text("Schedule reminder before expiry", fontSize = 11.sp, color = TextMutedDark)
                        }
                        Switch(
                            checked = scheduleAlert,
                            onCheckedChange = { scheduleAlert = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = BackgroundDark, checkedTrackColor = SpeedTealDark)
                        )
                    }

                    if (scheduleAlert) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            leadOptions.forEach { d ->
                                FilterChip(
                                    selected = leadDays == d,
                                    onClick = { leadDays = d },
                                    label = { Text("${d}d before", fontSize = 11.sp) },
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text("Secure Attachment (Private App Vault)", color = TextMutedDark, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { documentPicker.launch(arrayOf("application/pdf", "image/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attach_pdf_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SpeedTealDark),
                        border = BorderStroke(1.dp, SpeedTealDark.copy(alpha = 0.55f))
                    ) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = "Attach PDF", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF / File", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attach_photo_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RacingBlueDark),
                        border = BorderStroke(1.dp, RacingBlueDark.copy(alpha = 0.55f))
                    ) {
                        Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = "Pick Photo", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo", fontSize = 12.sp)
                    }
                }

                if (path.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SpeedTealDark.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SpeedTealDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Stored securely: ${path.substringAfterLast('/')}",
                                fontSize = 11.sp,
                                color = SpeedTealDark,
                                maxLines = 1
                            )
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

                Spacer(modifier = Modifier.height(18.dp))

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
                            if (name.isBlank()) {
                                validationError = "Please enter a document title."
                            } else {
                                onConfirm(
                                    name.trim(),
                                    type,
                                    path.trim(),
                                    if (noExpiry) 0L else expiryDateMillis,
                                    notes.trim(),
                                    scheduleAlert && !noExpiry,
                                    leadDays
                                )
                            }
                        },
                        modifier = Modifier.testTag("save_document_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SpeedTealDark, contentColor = BackgroundDark)
                    ) {
                        Text(if (isRenew) "UPDATE & RENEW" else "SAVE TO WALLET", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentPreviewDialog(
    document: Document,
    onDismiss: () -> Unit,
    onRenew: () -> Unit,
    onScheduleAlert: () -> Unit
) {
    val context = LocalContext.current
    val now = System.currentTimeMillis()
    val isExpired = document.expiryDate in 1L until now
    val daysLeft = if (document.expiryDate > 0L) ((document.expiryDate - now) / (24L * 60 * 60 * 1000)).toInt() else null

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RacingBlueDark.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = document.type.uppercase(Locale.getDefault()),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = RacingBlueDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close preview", tint = TextMutedDark)
                    }
                }

                Text(
                    text = document.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextLight
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when {
                        document.expiryDate == 0L -> "Permanent / No Expiry"
                        isExpired -> "Expired ${-daysLeft!!} day(s) ago (${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(document.expiryDate))})"
                        else -> "Expires ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(document.expiryDate))} ($daysLeft day(s) left)"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        isExpired -> CoralRedDark
                        daysLeft != null && daysLeft <= 30 -> Color(0xFFFFB74D)
                        else -> SpeedTealDark
                    }
                )

                if (document.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BackgroundDark.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Document Details / ID", fontSize = 10.sp, color = TextMutedDark)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(document.notes, fontSize = 13.sp, color = TextLight)
                        }
                    }
                }

                if (document.localPath.isNotBlank() && isImageAttachment(document.localPath) && File(document.localPath).exists()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AsyncImage(
                        model = File(document.localPath),
                        contentDescription = "Attached document preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BackgroundDark)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (document.localPath.isNotBlank()) {
                        OutlinedButton(
                            onClick = { openStoredDocument(context, document.localPath) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SpeedTealDark),
                            border = BorderStroke(1.dp, SpeedTealDark.copy(alpha = 0.6f))
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open File", fontSize = 12.sp)
                        }
                    }

                    if (document.expiryDate > 0L) {
                        OutlinedButton(
                            onClick = onScheduleAlert,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RacingBlueDark),
                            border = BorderStroke(1.dp, RacingBlueDark.copy(alpha = 0.6f))
                        ) {
                            Icon(imageVector = Icons.Default.NotificationAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Alert 14d", fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onRenew,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SpeedTealDark, contentColor = BackgroundDark)
                ) {
                    Icon(imageVector = Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Update / Renew Document", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun VaultPinSetupDialog(
    isPinEnabled: Boolean,
    onDismiss: () -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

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
                    text = if (isPinEnabled) "Wallet PIN Security" else "Protect Wallet with PIN",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = TextLight
                )
                Text(
                    text = "Set a 4-digit PIN to lock sensitive insurance policies, driver licenses, and vehicle registrations.",
                    fontSize = 12.sp,
                    color = TextMutedDark,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) { pin = it; error = "" } },
                    label = { Text("New 4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("setup_vault_pin_input"),
                    colors = vaultDialogFieldColors(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) { confirmPin = it; error = "" } },
                    label = { Text("Confirm 4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                    colors = vaultDialogFieldColors(),
                    singleLine = true
                )

                if (error.isNotEmpty()) {
                    Text(error, color = CoralRedDark, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPinEnabled) {
                        TextButton(onClick = onDisablePin) {
                            Text("Remove PIN", color = CoralRedDark, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) {
                            Text("CANCEL", color = TextMutedDark)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                when {
                                    pin.length != 4 -> error = "Enter exactly 4 digits."
                                    pin != confirmPin -> error = "PIN entries do not match."
                                    else -> onSetPin(pin)
                                }
                            },
                            modifier = Modifier.testTag("save_vault_pin_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SpeedTealDark, contentColor = BackgroundDark)
                        ) {
                            Text("SAVE PIN", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
