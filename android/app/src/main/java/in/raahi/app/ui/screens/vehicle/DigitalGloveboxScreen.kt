package `in`.raahi.app.ui.screens.vehicle

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.raahi.app.data.DigitalGloveboxStore
import `in`.raahi.app.data.DocExpiryStatus
import `in`.raahi.app.data.GloveboxDocType
import `in`.raahi.app.data.GloveboxDocument
import `in`.raahi.app.ui.theme.*
import java.io.File
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalGloveboxScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var docs by remember { mutableStateOf(DigitalGloveboxStore.loadAll(context)) }
    var editingDoc by remember { mutableStateOf<GloveboxDocument?>(null) }
    var viewingPhoto by remember { mutableStateOf<GloveboxDocument?>(null) }

    fun reload() {
        docs = DigitalGloveboxStore.loadAll(context)
    }

    val savedCount = docs.count { it.isAdded }
    val attentionCount = docs.count {
        val (st, _) = DigitalGloveboxStore.computeExpiryStatus(it.expiryDate, it.type.warningDays)
        st == DocExpiryStatus.EXPIRED || st == DocExpiryStatus.EXPIRING_SOON
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Digital Glovebox",
                            color = RaahiText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            fontFamily = RaahiDisplayFont,
                        )
                        Text(
                            "RC, Insurance, PUC & DL · Offline ready",
                            color = RaahiTextDim,
                            fontSize = 12.sp,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RaahiText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = RaahiBg,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val accent = if (attentionCount > 0) RaahiAmber else RaahiGreen
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (attentionCount > 0) Icons.Outlined.WarningAmber else Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "$savedCount of ${docs.size} documents saved",
                                color = RaahiText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                fontFamily = RaahiDisplayFont,
                            )
                            Text(
                                text = when {
                                    attentionCount > 0 -> "$attentionCount document(s) expired or expiring soon"
                                    savedCount == 0 -> "Add your RC, Insurance, PUC & DL for instant offline access"
                                    else -> "All saved documents look valid"
                                },
                                color = RaahiTextDim,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            items(docs, key = { it.type.name }) { doc ->
                GloveboxDocCard(
                    doc = doc,
                    onEdit = { editingDoc = doc },
                    onViewPhoto = { if (!doc.photoPath.isNullOrBlank()) viewingPhoto = doc },
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Documents are stored privately on this device so you can open them even without internet at highway checkpoints.",
                    color = RaahiTextDim,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    editingDoc?.let { target ->
        EditGloveboxDocDialog(
            doc = target,
            onDismiss = { editingDoc = null },
            onSave = { updated ->
                DigitalGloveboxStore.save(context, updated)
                reload()
                editingDoc = null
            },
            onDeletePhoto = {
                DigitalGloveboxStore.deletePhoto(context, target.type)
                reload()
                editingDoc = DigitalGloveboxStore.load(context, target.type)
            },
        )
    }

    viewingPhoto?.let { target ->
        FullScreenDocViewer(
            doc = target,
            onDismiss = { viewingPhoto = null },
        )
    }
}

@Composable
private fun GloveboxDocCard(
    doc: GloveboxDocument,
    onEdit: () -> Unit,
    onViewPhoto: () -> Unit,
) {
    val (status, daysLeft) = DigitalGloveboxStore.computeExpiryStatus(doc.expiryDate, doc.type.warningDays)
    val (badgeText, badgeColor) = when (status) {
        DocExpiryStatus.EXPIRED -> "EXPIRED · ${abs(daysLeft ?: 0L)}d ago" to RaahiRed
        DocExpiryStatus.EXPIRING_SOON -> "DUE IN ${daysLeft ?: 0L}d" to RaahiAmber
        DocExpiryStatus.VALID -> "VALID" to RaahiGreen
        DocExpiryStatus.MISSING -> if (doc.isAdded) "SAVED" to RaahiCyan else "NOT ADDED" to RaahiTextDim
    }
    val docIcon = when (doc.type) {
        GloveboxDocType.RC -> Icons.Outlined.DirectionsCar
        GloveboxDocType.INSURANCE -> Icons.Outlined.Shield
        GloveboxDocType.PUC -> Icons.Outlined.Eco
        GloveboxDocType.DRIVING_LICENSE -> Icons.Outlined.Badge
    }
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = doc.photoPath) {
        value = withContext(Dispatchers.IO) {
            doc.photoPath?.let { DigitalGloveboxStore.decodeSampledBitmap(it, maxSide = 800) }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(18.dp),
        color = RaahiCardBg,
        border = BorderStroke(1.dp, RaahiBorderSoft),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaahiOrange.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(docIcon, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = doc.type.label,
                        color = RaahiText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        fontFamily = RaahiDisplayFont,
                    )
                    Text(
                        text = doc.type.subtitle,
                        color = RaahiTextDim,
                        fontSize = 11.5.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(badgeText, color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (doc.docNumber.isNotBlank() || doc.expiryDate.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (doc.docNumber.isNotBlank()) {
                        Column {
                            Text("Number", color = RaahiTextDim, fontSize = 10.5.sp)
                            Text(doc.docNumber, color = RaahiText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                    if (doc.expiryDate.isNotBlank()) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Valid Until", color = RaahiTextDim, fontSize = 10.5.sp)
                            Text(doc.expiryDate, color = RaahiText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }

            val previewBitmap = bitmap
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = doc.type.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, RaahiBorderSoft, RoundedCornerShape(12.dp))
                        .clickable(onClick = onViewPhoto),
                )
            }

            HorizontalDivider(color = RaahiBorderSoft)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (doc.isAdded) "Edit details" else "Add document",
                    color = RaahiOrange,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onEdit),
                )
                if (bitmap != null) {
                    Text(
                        text = "View full photo",
                        color = RaahiCyan,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onViewPhoto),
                    )
                }
            }
        }
    }
}

@Composable
private fun EditGloveboxDocDialog(
    doc: GloveboxDocument,
    onDismiss: () -> Unit,
    onSave: (GloveboxDocument) -> Unit,
    onDeletePhoto: () -> Unit,
) {
    val context = LocalContext.current
    var number by remember(doc) { mutableStateOf(doc.docNumber) }
    var expiry by remember(doc) { mutableStateOf(doc.expiryDate) }
    var photoPath by remember(doc) { mutableStateOf(doc.photoPath) }
    var error by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val savedPath = DigitalGloveboxStore.copyPhotoFromUri(context, doc.type, uri)
            if (savedPath != null) {
                photoPath = savedPath
                error = null
            } else {
                error = "Could not load selected image"
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            val savedPath = DigitalGloveboxStore.saveBitmapPhoto(context, doc.type, bmp)
            if (savedPath != null) {
                photoPath = savedPath
                error = null
            } else {
                error = "Could not save captured photo"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RaahiCardBg,
        title = {
            Text(
                doc.type.label,
                color = RaahiText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                fontFamily = RaahiDisplayFont,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.uppercase() },
                    label = { Text("Document Number (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = RaahiText,
                        unfocusedTextColor = RaahiText,
                        focusedBorderColor = RaahiOrange,
                        unfocusedBorderColor = RaahiBorderSoft,
                    ),
                )
                OutlinedTextField(
                    value = expiry,
                    onValueChange = { expiry = it.trim(); error = null },
                    label = { Text("Expiry Date (YYYY-MM-DD)") },
                    placeholder = { Text("e.g. 2027-08-15", color = RaahiTextDim) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = RaahiText,
                        unfocusedTextColor = RaahiText,
                        focusedBorderColor = RaahiOrange,
                        unfocusedBorderColor = RaahiBorderSoft,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Camera", fontSize = 12.sp)
                    }
                }
                if (!photoPath.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Photo attached", color = RaahiGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Remove",
                            color = RaahiRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                photoPath = null
                                onDeletePhoto()
                            },
                        )
                    }
                }
                if (error != null) {
                    Text(error!!, color = RaahiRed, fontSize = 11.5.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!DigitalGloveboxStore.isValidIsoDate(expiry)) {
                        error = "Use YYYY-MM-DD format (e.g. 2027-08-15)"
                        return@Button
                    }
                    onSave(
                        doc.copy(
                            docNumber = number.trim(),
                            expiryDate = expiry.trim(),
                            photoPath = photoPath,
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RaahiOrange),
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RaahiTextDim)
            }
        },
    )
}

@Composable
private fun FullScreenDocViewer(
    doc: GloveboxDocument,
    onDismiss: () -> Unit,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = doc.photoPath) {
        value = withContext(Dispatchers.IO) {
            doc.photoPath?.let { DigitalGloveboxStore.decodeSampledBitmap(it, maxSide = 1600) }
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            val previewBitmap = bitmap
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = doc.type.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(doc.type.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (doc.docNumber.isNotBlank()) {
                        Text(doc.docNumber, color = Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }
}
