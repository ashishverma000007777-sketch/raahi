package `in`.raahi.app.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import `in`.raahi.app.data.BluetoothVehicleManager
import `in`.raahi.app.data.DrivingTrackingService
import `in`.raahi.app.data.OfflineDriveSyncManager
import `in`.raahi.app.data.PairedBluetoothDeviceItem
import `in`.raahi.app.ui.theme.*

/**
 * Clean modal dialog for linking/remembering the user's car Bluetooth device
 * and verifying Android battery optimization & background permissions.
 */
@Composable
fun BluetoothVehicleLinkDialog(
    onDismiss: () -> Unit,
    onRememberDevice: (name: String, address: String) -> Unit,
    onForgetDevice: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasBtPerm by remember { mutableStateOf(BluetoothVehicleManager.hasBluetoothPermission(context)) }
    var remembered by remember { mutableStateOf(BluetoothVehicleManager.getRememberedVehicle(context)) }
    var pairedDevices by remember { mutableStateOf<List<PairedBluetoothDeviceItem>>(emptyList()) }
    var batteryUnrestricted by remember { mutableStateOf(BluetoothVehicleManager.isIgnoringBatteryOptimizations(context)) }
    var pendingOfflineCount by remember { mutableStateOf(OfflineDriveSyncManager.getPendingDrives(context).size) }

    fun refreshState() {
        hasBtPerm = BluetoothVehicleManager.hasBluetoothPermission(context)
        remembered = BluetoothVehicleManager.getRememberedVehicle(context)
        pairedDevices = if (hasBtPerm) BluetoothVehicleManager.getPairedDevices(context) else emptyList()
        batteryUnrestricted = BluetoothVehicleManager.isIgnoringBatteryOptimizations(context)
        pendingOfflineCount = OfflineDriveSyncManager.getPendingDrives(context).size
    }

    LaunchedEffect(Unit) { refreshState() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshState()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val btPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasBtPerm = granted
        refreshState()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            color = RaahiBg2,
            border = BorderStroke(1.dp, RaahiBorderSoft),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(RaahiPrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.BluetoothConnected, contentDescription = null, tint = RaahiPrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Car Bluetooth Detection",
                                color = RaahiText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont
                            )
                            Text(
                                text = "Auto-detect drives via BT + GPS speed",
                                color = RaahiTextDim,
                                fontSize = 12.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = RaahiTextDim, modifier = Modifier.size(18.dp))
                    }
                }

                // Active Remembered Car Bluetooth Card
                remembered?.let { saved ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RaahiSuccessBg,
                        border = BorderStroke(1.dp, RaahiGreen.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.BluetoothConnected, contentDescription = null, tint = RaahiGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = saved.deviceName,
                                    color = RaahiText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Linked · ${saved.deviceAddress}",
                                    color = RaahiTextDim,
                                    fontSize = 11.sp
                                )
                            }
                            TextButton(
                                onClick = {
                                    onForgetDevice()
                                    refreshState()
                                }
                            ) {
                                Text("Unlink", color = RaahiRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Battery Optimization & Offline Sync Health Strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, RaahiBorderSoft)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (batteryUnrestricted) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryAlert,
                            contentDescription = null,
                            tint = if (batteryUnrestricted) RaahiGreen else RaahiAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (batteryUnrestricted) "Background battery unrestricted" else "Battery optimization active",
                                color = RaahiText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (pendingOfflineCount > 0) {
                                    "$pendingOfflineCount offline trip(s) waiting to sync"
                                } else {
                                    "Prevents Android from pausing auto-drive detection"
                                },
                                color = RaahiTextDim,
                                fontSize = 11.sp
                            )
                        }
                        if (!batteryUnrestricted) {
                            Text(
                                text = "Allow",
                                color = RaahiOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { BluetoothVehicleManager.requestIgnoreBatteryOptimizations(context) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (!hasBtPerm) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RaahiGlass,
                        border = BorderStroke(1.dp, RaahiBorderSoft)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Allow Nearby Devices access to see your paired car Bluetooth",
                                color = RaahiTextDim,
                                fontSize = 13.sp
                            )
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                    } else {
                                        btPermLauncher.launch(Manifest.permission.BLUETOOTH)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RaahiPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Allow Bluetooth Access", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PAIRED BLUETOOTH DEVICES",
                            color = RaahiTextFaint,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Pair new device",
                            color = RaahiOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { BluetoothVehicleManager.openBluetoothSettings(context) }
                        )
                    }

                    if (pairedDevices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No paired Bluetooth devices found. Pair your car stereo in Bluetooth settings first.",
                                color = RaahiTextDim,
                                fontSize = 12.5.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(pairedDevices, key = { it.address }) { dev ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onRememberDevice(dev.name, dev.address)
                                            if (dev.isConnectedNow) {
                                                DrivingTrackingService.sendCommand(
                                                    context = context,
                                                    action = DrivingTrackingService.ACTION_BLUETOOTH_CONNECTED,
                                                    extraDeviceName = dev.name,
                                                    extraDeviceAddress = dev.address,
                                                )
                                            }
                                            refreshState()
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (dev.isRememberedVehicle) RaahiSelectionBg else RaahiGlass,
                                    border = BorderStroke(
                                        1.dp,
                                        if (dev.isRememberedVehicle) RaahiPrimary else RaahiBorderSoft
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (dev.isConnectedNow) RaahiGreen.copy(alpha = 0.14f)
                                                    else RaahiGlassStrong
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (dev.isConnectedNow) Icons.Filled.BluetoothConnected else Icons.Filled.Bluetooth,
                                                contentDescription = null,
                                                tint = if (dev.isConnectedNow) RaahiGreen else RaahiTextDim,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = dev.name,
                                                    color = RaahiText,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (dev.isLikelyCarAudio) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = RaahiOrange.copy(alpha = 0.15f)
                                                    ) {
                                                        Text(
                                                            text = "Car Audio",
                                                            color = RaahiOrange,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = buildString {
                                                    append(dev.address)
                                                    if (dev.isConnectedNow) append(" · Connected")
                                                },
                                                color = RaahiTextDim,
                                                fontSize = 11.sp
                                            )
                                        }
                                        if (dev.isRememberedVehicle) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(RaahiPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
